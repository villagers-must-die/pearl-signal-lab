package io.github.villagersmustdie.pearlsignallab.block.pipe;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 管道：信号的**中转站**。管道之间可以串联、分支，形成一张网络。
 * <p>
 * 每根管道有 2 个开口（I 管是两个相对方向，L 管是两个相邻方向）；
 * 开口朝向的方块（机器或另一根管道）就是它的连接点。
 */
public interface SignalPipe {

    /** 这根管道在该方向上是否有开口。 */
    boolean hasOpening(BlockState state, Direction direction);
}
