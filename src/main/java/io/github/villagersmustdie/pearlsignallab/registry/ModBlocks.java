package io.github.villagersmustdie.pearlsignallab.registry;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;
import io.github.villagersmustdie.pearlsignallab.block.MachineBlock;
import io.github.villagersmustdie.pearlsignallab.block.pipe.CornerPipeBlock;
import io.github.villagersmustdie.pearlsignallab.block.pipe.StraightPipeBlock;
import io.github.villagersmustdie.pearlsignallab.signal.MachineKind;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(PearlSignalLab.MODID);

    /** 转发信号机：n -> n */
    public static final DeferredHolder<Block, MachineBlock> SINGAL_RELAY =
            machine("singal_relay", MachineKind.RELAY, baseProperties());
    /** 强化转发信号机：n -> n+1 */
    public static final DeferredHolder<Block, MachineBlock> SINGAL_RELAY_ENHANCED =
            machine("singal_relay_enhanced", MachineKind.RELAY_BOOST, reinforcedProperties());
    /** 挖掘信号机：ceil(log2 n) 分 */
    public static final DeferredHolder<Block, MachineBlock> SINGAL_MINER =
            machine("singal_miner", MachineKind.MINER, baseProperties());
    /** 发送信号机：寿命 5 */
    public static final DeferredHolder<Block, MachineBlock> SINGAL_GENERATE =
            machine("singal_generate", MachineKind.EMITTER_SHORT, baseProperties());
    /** 延长发送信号机：寿命 7 */
    public static final DeferredHolder<Block, MachineBlock> SINGAL_GENERATE_EXTEND =
            machine("singal_generate_extend", MachineKind.EMITTER_LONG, reinforcedProperties());

    /** I 型导管：两个开口在相对方向 */
    public static final DeferredHolder<Block, StraightPipeBlock> CONDUIT_I =
            BLOCKS.register("coupling_conduit_i", () -> new StraightPipeBlock(conduitProperties()));
    /** L 型导管：两个开口在相邻方向 */
    public static final DeferredHolder<Block, CornerPipeBlock> CONDUIT_L =
            BLOCKS.register("coupling_conduit_l", () -> new CornerPipeBlock(conduitProperties()));

    private ModBlocks() {
    }

    private static DeferredHolder<Block, MachineBlock> machine(String name, MachineKind kind,
            BlockBehaviour.Properties props) {
        return BLOCKS.register(name, () -> new MachineBlock(kind, props));
    }

    /**
     * 基础机器（转发 / 挖掘 / 发送）。
     * <p>
     * 硬度 5、爆炸抗性 9、铁镐可挖（见 {@code data/minecraft/tags/block/needs_iron_tool.json}）。
     * 不能含水：方块没有 waterlogged 状态且不可替换，水无法进入。
     */
    private static BlockBehaviour.Properties baseProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(5.0F, 9.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .isRedstoneConductor((state, level, pos) -> false)
                .pushReaction(PushReaction.BLOCK);
    }

    /**
     * 强化机器（强化转发 / 延长发送）。
     * <p>
     * 硬度 30、爆炸抗性 50、钻石镐可挖（见 {@code needs_diamond_tool.json}）。
     */
    private static BlockBehaviour.Properties reinforcedProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.METAL)
                .strength(30.0F, 50.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .isRedstoneConductor((state, level, pos) -> false)
                .pushReaction(PushReaction.BLOCK);
    }

    /**
     * 导管。
     * <p>
     * 硬度 2、爆炸抗性 6、石镐可挖（见 {@code needs_stone_tool.json}）。
     * 细管模型（6×7 截面）必须关掉遮挡，否则相邻方块的接面会被剔除、露出空洞。
     */
    private static BlockBehaviour.Properties conduitProperties() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.COLOR_GRAY)
                .strength(2.0F, 6.0F)
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .isRedstoneConductor((state, level, pos) -> false)
                .pushReaction(PushReaction.BLOCK);
    }
}
