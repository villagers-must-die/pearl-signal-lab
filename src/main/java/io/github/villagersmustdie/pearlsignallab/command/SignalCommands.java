package io.github.villagersmustdie.pearlsignallab.command;

import com.mojang.brigadier.context.CommandContext;

import io.github.villagersmustdie.pearlsignallab.block.pipe.PipeCorner;
import io.github.villagersmustdie.pearlsignallab.signal.MachineIndex;
import io.github.villagersmustdie.pearlsignallab.signal.SignalMath;
import io.github.villagersmustdie.pearlsignallab.signal.SignalRounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class SignalCommands {

    private SignalCommands() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("pearlsignal")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("status").executes(SignalCommands::status))
                .then(Commands.literal("selftest").executes(SignalCommands::selfTest)));
    }

    private static int status(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        long round = SignalRounds.currentRound(server);
        long next = SignalRounds.ticksToNextRound(server);
        int machines = 0;
        for (ServerLevel level : server.getAllLevels()) {
            machines += MachineIndex.size(level);
        }
        final int total = machines;
        final String timing = String.format("｜回合耗时 %.2f ms（峰值 %.2f）",
                SignalRounds.lastRoundMillis(), SignalRounds.maxRoundMillis());
        source.sendSuccess(() -> Component.literal(
                "回合 " + round + "｜下次结算还有 " + next + " tick｜已加载 " + total + " 台｜丢失信号 "
                        + SignalRounds.lostSignals() + timing), false);
        return 1;
    }

    private static int selfTest(CommandContext<CommandSourceStack> context) {
        int failures = 0;

        // 挖掘得分 ceil(log2 n)
        failures += expectScore(0, 0);
        failures += expectScore(1, 0);
        failures += expectScore(2, 1);
        failures += expectScore(3, 2);
        failures += expectScore(4, 2);
        failures += expectScore(5, 3);
        failures += expectScore(8, 3);
        failures += expectScore(9, 4);

        // 管道只连两个方向
        failures += expectCorner(PipeCorner.NORTH_EAST, Direction.NORTH, Direction.EAST);
        failures += expectCorner(PipeCorner.EAST_SOUTH, Direction.EAST, Direction.SOUTH);
        failures += expectCorner(PipeCorner.SOUTH_WEST, Direction.SOUTH, Direction.WEST);
        failures += expectCorner(PipeCorner.WEST_NORTH, Direction.WEST, Direction.NORTH);

        final int failed = failures;
        if (failed == 0) {
            context.getSource().sendSuccess(
                    () -> Component.literal("§a珍珠信号机自检通过：挖掘得分 8 项、管道拐角 4 项"), false);
            return 1;
        }
        context.getSource().sendFailure(Component.literal("§c珍珠信号机自检失败 " + failed + " 项"));
        return 0;
    }

    private static int expectScore(int input, int want) {
        int got = SignalMath.score(input);
        if (got == want) {
            return 0;
        }
        warn("score", "f(" + input + ") 期望 " + want + " 实得 " + got);
        return 1;
    }

    private static int expectCorner(PipeCorner corner, Direction a, Direction b) {
        if (corner.other(a) != b || corner.other(b) != a) {
            warn("pipe", corner.name() + " 两端应为 " + a + "/" + b);
            return 1;
        }
        if (corner.other(Direction.UP) != null) {
            warn("pipe", corner.name() + " 不应响应非端口方向");
            return 1;
        }
        return 0;
    }

    private static void warn(String rule, String message) {
        org.slf4j.LoggerFactory.getLogger("pearlsignal-selftest").warn("{}: {}", rule, message);
    }
}
