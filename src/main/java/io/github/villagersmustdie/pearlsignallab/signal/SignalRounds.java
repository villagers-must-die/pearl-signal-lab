package io.github.villagersmustdie.pearlsignallab.signal;

import java.util.ArrayList;
import java.util.List;

import io.github.villagersmustdie.pearlsignallab.Config;
import io.github.villagersmustdie.pearlsignallab.blockentity.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 回合引擎（规则 v4）：所有维度共用一个时钟，每 {@code roundTicks}（默认 40）tick 结算一次。
 * <p>
 * 两阶段：全部计算 → 全部投递。计算阶段不产生世界副作用，结果与遍历顺序无关。
 * 管道在投递阶段瞬时解析，不消耗回合。
 */
public final class SignalRounds {

    private static final List<MachineBlockEntity> BUFFER = new ArrayList<>();
    private static long lostSignals;
    private static long lastRound = -1L;
    /** 上一次结算耗时（纳秒），用于排查卡顿。 */
    private static long lastRoundNanos;
    /** 历史最长结算耗时（纳秒）。 */
    private static long maxRoundNanos;

    private SignalRounds() {
    }

    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        if (server == null) {
            return;
        }
        ServerLevel overworld = server.overworld();
        if (overworld == null) {
            return;
        }
        int period = Math.max(1, Config.ROUND_TICKS.get());
        long time = overworld.getGameTime();
        if (time % period != 0L) {
            return;
        }
        long round = time / period;
        lastRound = round;
        long start = System.nanoTime();
        for (ServerLevel level : server.getAllLevels()) {
            runRound(level, round);
        }
        long took = System.nanoTime() - start;
        lastRoundNanos = took;
        if (took > maxRoundNanos) {
            maxRoundNanos = took;
        }
    }

    /** 上一次回合结算耗时（毫秒）。 */
    public static double lastRoundMillis() {
        return lastRoundNanos / 1_000_000.0;
    }

    /** 历史最长回合结算耗时（毫秒）。 */
    public static double maxRoundMillis() {
        return maxRoundNanos / 1_000_000.0;
    }

    public static void runRound(ServerLevel level, long round) {
        MachinePorts.clearCache();
        long[] packed = MachineIndex.snapshot(level);
        if (packed.length == 0) {
            return;
        }
        List<MachineBlockEntity> machines = BUFFER;
        machines.clear();
        for (long value : packed) {
            BlockPos pos = BlockPos.of(value);
            if (level.getBlockEntity(pos) instanceof MachineBlockEntity machine) {
                machines.add(machine);
            } else {
                MachineIndex.remove(level, pos);
            }
        }
        for (MachineBlockEntity machine : machines) {
            machine.computeRound(level, round);
        }
        for (MachineBlockEntity machine : machines) {
            machine.deliverRound(level);
        }
        machines.clear();
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        MachineIndex.clearAll();
        BUFFER.clear();
        lostSignals = 0L;
        lastRound = -1L;
        lastRoundNanos = 0L;
        maxRoundNanos = 0L;
    }

    public static long lostSignals() {
        return lostSignals;
    }

    public static void addLost(long amount) {
        lostSignals += amount;
    }

    public static long lastRound() {
        return lastRound;
    }

    public static long currentRound(MinecraftServer server) {
        int period = Math.max(1, Config.ROUND_TICKS.get());
        return server.overworld().getGameTime() / period;
    }

    public static long ticksToNextRound(MinecraftServer server) {
        int period = Math.max(1, Config.ROUND_TICKS.get());
        long time = server.overworld().getGameTime();
        long next = (time / period + 1L) * period;
        return next - time;
    }
}
