package io.github.villagersmustdie.pearlsignallab.block.pipe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import io.github.villagersmustdie.pearlsignallab.block.MachineBlock;
import io.github.villagersmustdie.pearlsignallab.signal.Dirs;

/**
 * L 管：两个开口在相邻方向，提供 90° 拐角。
 * <p>
 * 摆放时：第一端 = 玩家朝向，第二端 = 其顺时针 90°。
 * 放错可以**Shift + 空手右键**顺时针转 90°。
 */
public class CornerPipeBlock extends Block implements SignalPipe {

    public static final EnumProperty<PipeCorner> CORNER = EnumProperty.create("corner", PipeCorner.class);

    public CornerPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(CORNER, PipeCorner.NORTH_EAST));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(CORNER);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        return defaultBlockState().setValue(CORNER, PipeCorner.fromDirections(facing, facing.getClockWise()));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            PipeCorner next = PipeCorner.values()[(state.getValue(CORNER).ordinal() + 1) % PipeCorner.values().length];
            level.setBlock(pos, state.setValue(CORNER, next), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, 1.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** 同直管：管道状态变化时主动刷新四周机器端口。 */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        for (int d = 0; d < 4; d++) {
            MachineBlock.refreshPorts(level, pos.relative(Dirs.ORDER[d]));
        }
    }

    @Override
    public boolean hasOpening(BlockState state, Direction direction) {
        return state.getValue(CORNER).has(direction);
    }

    /** 碰撞箱与选中框跟 L 管模型一致（两条臂的并集），随拐角朝向旋转。 */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
            BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return PipeShapes.CORNER[state.getValue(CORNER).ordinal()];
    }
}
