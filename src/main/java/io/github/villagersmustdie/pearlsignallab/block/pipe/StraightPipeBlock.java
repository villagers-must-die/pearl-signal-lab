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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import io.github.villagersmustdie.pearlsignallab.block.MachineBlock;
import io.github.villagersmustdie.pearlsignallab.signal.Dirs;

/**
 * I 管：两个开口在相对方向（东西 或 南北）。
 * <p>
 * 摆放时按玩家朝向决定轴向；放错可以**Shift + 空手右键**原地旋转（普通右键不旋转，避免误触）。
 */
public class StraightPipeBlock extends Block implements SignalPipe {

    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    public StraightPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(this.stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection();
        Direction.Axis axis = (facing.getAxis() == Direction.Axis.X) ? Direction.Axis.X : Direction.Axis.Z;
        return defaultBlockState().setValue(AXIS, axis);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            Direction.Axis next = state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
            level.setBlock(pos, state.setValue(AXIS, next), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.BLOCKS, 0.5F, 1.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /**
     * 管道状态变化会改变「谁和谁连通」，而两端机器离变化点可能隔了整条管道、收不到邻居更新，
     * 所以由管道主动刷新四周机器的端口。
     */
    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        for (int d = 0; d < 4; d++) {
            MachineBlock.refreshPorts(level, pos.relative(Dirs.ORDER[d]));
        }
    }

    @Override
    public boolean hasOpening(BlockState state, Direction direction) {
        return direction.getAxis() == state.getValue(AXIS);
    }

    /** 碰撞箱与选中框跟细管模型一致，而不是整格方块。 */
    @Override
    public net.minecraft.world.phys.shapes.VoxelShape getShape(BlockState state, net.minecraft.world.level.BlockGetter level,
            BlockPos pos, net.minecraft.world.phys.shapes.CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? PipeShapes.STRAIGHT_X : PipeShapes.STRAIGHT_Z;
    }
}
