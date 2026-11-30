package io.github.villagersmustdie.pearlsignallab.block;

import io.github.villagersmustdie.pearlsignallab.Config;
import io.github.villagersmustdie.pearlsignallab.blockentity.MachineBlockEntity;
import io.github.villagersmustdie.pearlsignallab.menu.MachineMenu;
import io.github.villagersmustdie.pearlsignallab.registry.ModItems;
import io.github.villagersmustdie.pearlsignallab.signal.Dirs;
import io.github.villagersmustdie.pearlsignallab.signal.MachineKind;
import io.github.villagersmustdie.pearlsignallab.signal.MachinePorts;
import io.github.villagersmustdie.pearlsignallab.signal.SignalEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 三种信号机共用的方块类（两种变体各注册一个方块，行为差异由 {@link MachineKind} 决定）。
 * <p>
 * 端口自动开放：相邻是机器，或相邻是「另一端接着机器」的管道。
 */
public class MachineBlock extends BaseEntityBlock {

    public static final BooleanProperty LINK_EAST = BooleanProperty.create("link_east");
    public static final BooleanProperty LINK_SOUTH = BooleanProperty.create("link_south");
    public static final BooleanProperty LINK_WEST = BooleanProperty.create("link_west");
    public static final BooleanProperty LINK_NORTH = BooleanProperty.create("link_north");

    /** 索引与 {@link Dirs#ORDER} 对齐 */
    public static final BooleanProperty[] LINKS = {LINK_EAST, LINK_SOUTH, LINK_WEST, LINK_NORTH};

    /** 待机（未在发送信号）。与 {@link #LIGHT} 互斥使用。 */
    public static final BooleanProperty STANDBY = BooleanProperty.create("standby");
    /** 发送信号后的闪光状态，持续 {@link #FLASH_TICKS} tick 并给出光照。 */
    public static final BooleanProperty LIGHT = BooleanProperty.create("light");
    /** 挖掘机的待机（本回合没产珠）。与 {@link #OPEN} 互斥使用。 */
    public static final BooleanProperty CLOSED = BooleanProperty.create("closed");
    /** 挖掘机产出珍珠后的开启状态，持续 {@link #OPEN_TICKS} tick。 */
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    /** 转发机闪光持续时间（tick）。 */
    public static final int FLASH_TICKS = 10;
    /** 挖掘机开启持续时间（tick）。 */
    public static final int OPEN_TICKS = 20;
    /** 闪光时的光照等级。 */
    public static final int FLASH_LIGHT_LEVEL = 7;

    private final MachineKind kind;

    public MachineBlock(MachineKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
        BlockState state = this.stateDefinition.any()
                .setValue(STANDBY, Boolean.TRUE)
                .setValue(LIGHT, Boolean.FALSE)
                .setValue(CLOSED, Boolean.TRUE)
                .setValue(OPEN, Boolean.FALSE);
        for (BooleanProperty link : LINKS) {
            state = state.setValue(link, Boolean.FALSE);
        }
        registerDefaultState(state);
    }

    public MachineKind getKind() {
        return this.kind;
    }

    @Override
    protected com.mojang.serialization.MapCodec<? extends BaseEntityBlock> codec() {
        return simpleCodec(properties -> new MachineBlock(this.kind, properties));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LINK_EAST, LINK_SOUTH, LINK_WEST, LINK_NORTH, STANDBY, LIGHT, CLOSED, OPEN);
    }

    @Override
    public int getLightEmission(BlockState state, net.minecraft.world.level.BlockGetter level, BlockPos pos) {
        return state.getValue(LIGHT) ? FLASH_LIGHT_LEVEL : 0;
    }

    /** 定时把闪光 / 开启状态复位。 */
    @Override
    protected void tick(BlockState state, net.minecraft.server.level.ServerLevel level, BlockPos pos, net.minecraft.util.RandomSource random) {
        BlockState updated = state;
        if (state.getValue(LIGHT)) {
            updated = updated.setValue(LIGHT, Boolean.FALSE).setValue(STANDBY, Boolean.TRUE);
        }
        if (state.getValue(OPEN)) {
            updated = updated.setValue(OPEN, Boolean.FALSE).setValue(CLOSED, Boolean.TRUE);
        }
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        }
    }

    /**
     * 附近有没有玩家。没有玩家时完全跳过闪光/开启的方块状态切换：
     * 这些切换会排队光照更新、并让客户端重建区块网格，而没人看得见纯属浪费。
     */
    public static boolean visible(ServerLevel level, BlockPos pos) {
        if (!Config.FLASH_ONLY_NEAR_PLAYERS.get()) {
            return true;
        }
        return level.hasNearbyAlivePlayer(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, 64.0D);
    }

    /** 发送了信号：切到闪光贴图、点亮光照，并安排 FLASH_TICKS 后恢复。 */
    public void flash(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        if (!visible(level, pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MachineBlock)) {
            return;
        }
        if (state.getValue(STANDBY) || !state.getValue(LIGHT)) {
            level.setBlock(pos,
                    state.setValue(STANDBY, Boolean.FALSE).setValue(LIGHT, Boolean.TRUE),
                    Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, FLASH_TICKS);
    }

    /** 挖掘机产出珍珠：切到开启贴图，安排 OPEN_TICKS 后恢复。 */
    public void flashOpen(net.minecraft.server.level.ServerLevel level, BlockPos pos) {
        if (!visible(level, pos)) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MachineBlock)) {
            return;
        }
        if (state.getValue(CLOSED) || !state.getValue(OPEN)) {
            level.setBlock(pos,
                    state.setValue(CLOSED, Boolean.FALSE).setValue(OPEN, Boolean.TRUE),
                    Block.UPDATE_CLIENTS);
        }
        level.scheduleTick(pos, this, OPEN_TICKS);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MachineBlockEntity(pos, state);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState();
        for (int d = 0; d < 4; d++) {
            state = state.setValue(LINKS[d], MachinePorts.isOpen(level, pos, d));
        }
        return state;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        refreshPorts(level, pos);
    }

    /** 按邻居重算四个端口灯；只发客户端更新，避免递归。 */
    public static void refreshPorts(Level level, BlockPos pos) {
        if (level.isClientSide) {
            return;
        }
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof MachineBlock)) {
            return;
        }
        BlockState updated = state;
        for (int d = 0; d < 4; d++) {
            updated = updated.setValue(LINKS[d], MachinePorts.isOpen(level, pos, d));
        }
        if (updated != state) {
            level.setBlock(pos, updated, Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.openMenu(new SimpleMenuProvider(
                    (containerId, inventory, p) -> new MachineMenu(containerId, inventory, pos),
                    machine.getDisplayName()), pos);
        }
        return InteractionResult.CONSUME;
    }

    /** 手持珍珠券右键发送信号机 -> 投券。 */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof MachineBlockEntity machine)
                || !machine.getKind().isEmitter()
                || !stack.is(ModItems.PEARL_PAPER.get())) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide && level instanceof ServerLevel serverLevel) {
            int accepted = machine.insertTickets(stack.getCount());
            if (accepted > 0) {
                if (!player.getAbilities().instabuild) {
                    stack.shrink(accepted);
                }
                SignalEffects.ticketInserted(serverLevel, pos);
            }
        }
        return ItemInteractionResult.SUCCESS;
    }
}
