package io.github.villagersmustdie.pearlsignallab.signal;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import io.github.villagersmustdie.pearlsignallab.block.pipe.SignalPipe;
import io.github.villagersmustdie.pearlsignallab.blockentity.MachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 端口与管道网络解析。
 * <p>
 * 规则 v4.1：
 * <ul>
 *   <li>机器端口 = 相邻机器，或相邻「开口朝向自己」的管道。</li>
 *   <li>管道可以串成网络（信号经网络瞬时传递），一张网络上的所有机器互相连通。</li>
 *   <li>一个信号从某个端口进入网络后，会送到网络上**除自己以外的每一台机器**一份。</li>
 *   <li>因此同一台机器的两个端口接进同一张网络时，下游会收到**两份**。</li>
 * </ul>
 */
public final class MachinePorts {

    /** 每回合重建一次：管道坐标 → 该网络上的所有机器。 */
    private static final Map<Long, List<BlockPos>> NETWORK_CACHE = new HashMap<>();

    private MachinePorts() {
    }

    public static void clearCache() {
        NETWORK_CACHE.clear();
    }

    /** 端口是否打开（相邻机器，或开口朝向自己的管道）。 */
    public static boolean isOpen(Level level, BlockPos pos, int dirIndex) {
        Direction dir = Dirs.ORDER[dirIndex];
        BlockPos near = pos.relative(dir);
        if (level.getBlockEntity(near) instanceof MachineBlockEntity) {
            return true;
        }
        BlockState state = level.getBlockState(near);
        return state.getBlock() instanceof SignalPipe pipe && pipe.hasOpening(state, dir.getOpposite());
    }

    public static int mask(Level level, BlockPos pos) {
        int mask = 0;
        for (int d = 0; d < 4; d++) {
            if (isOpen(level, pos, d)) {
                mask |= 1 << d;
            }
        }
        return mask;
    }

    /**
     * 这台机器本回合要投递的目标列表。
     * <p>
     * 每个端口各算一次：端口直连机器就加一次；端口接管道就把整张网络上的机器各加一次
     * （不含自己）。所以两个端口接到同一张网络时，目标会出现两次。
     */
    public static List<BlockPos> deliveryTargets(Level level, BlockPos pos) {
        List<BlockPos> targets = new ArrayList<>(4);
        for (int d = 0; d < 4; d++) {
            Direction dir = Dirs.ORDER[d];
            BlockPos near = pos.relative(dir);
            if (level.getBlockEntity(near) instanceof MachineBlockEntity) {
                targets.add(near);
                continue;
            }
            BlockState state = level.getBlockState(near);
            if (state.getBlock() instanceof SignalPipe pipe && pipe.hasOpening(state, dir.getOpposite())) {
                for (BlockPos machine : networkMachines(level, near)) {
                    if (!machine.equals(pos)) {
                        targets.add(machine);
                    }
                }
            }
        }
        return targets;
    }

    /** 从任一管道出发，取出整张网络上的机器集合（同网络只算一次）。 */
    public static List<BlockPos> networkMachines(Level level, BlockPos pipePos) {
        long key = pipePos.asLong();
        List<BlockPos> cached = NETWORK_CACHE.get(key);
        if (cached != null) {
            return cached;
        }

        Set<BlockPos> machines = new LinkedHashSet<>();
        Set<BlockPos> visited = new HashSet<>();
        List<BlockPos> queue = new ArrayList<>();
        queue.add(pipePos);
        visited.add(pipePos);

        for (int head = 0; head < queue.size(); head++) {
            BlockPos current = queue.get(head);
            BlockState state = level.getBlockState(current);
            if (!(state.getBlock() instanceof SignalPipe pipe)) {
                continue;
            }
            for (int d = 0; d < 4; d++) {
                Direction dir = Dirs.ORDER[d];
                if (!pipe.hasOpening(state, dir)) {
                    continue;
                }
                BlockPos neighbour = current.relative(dir);
                if (level.getBlockEntity(neighbour) instanceof MachineBlockEntity) {
                    machines.add(neighbour.immutable());
                    continue;
                }
                BlockState neighbourState = level.getBlockState(neighbour);
                if (neighbourState.getBlock() instanceof SignalPipe neighbourPipe
                        && neighbourPipe.hasOpening(neighbourState, dir.getOpposite())
                        && visited.add(neighbour)) {
                    queue.add(neighbour.immutable());
                }
            }
        }

        List<BlockPos> result = new ArrayList<>(machines);
        for (BlockPos p : visited) {
            NETWORK_CACHE.put(p.asLong(), result);
        }
        return result;
    }

    /** 用于 GUI 显示的端口描述。 */
    public static String describe(int mask) {
        StringBuilder builder = new StringBuilder();
        for (int d = 0; d < 4; d++) {
            if (d > 0) {
                builder.append(' ');
            }
            builder.append(Dirs.name(d)).append((mask & (1 << d)) != 0 ? '●' : '○');
        }
        return builder.toString();
    }
}
