package io.github.villagersmustdie.pearlsignallab.registry;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;
import io.github.villagersmustdie.pearlsignallab.item.DescribedBlockItem;
import io.github.villagersmustdie.pearlsignallab.item.PearlPaperItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(PearlSignalLab.MODID);

    /** 基础机器：uncommon（黄色） */
    public static final DeferredItem<BlockItem> SINGAL_RELAY =
            described("singal_relay", ModBlocks.SINGAL_RELAY, Rarity.UNCOMMON);
    public static final DeferredItem<BlockItem> SINGAL_MINER =
            described("singal_miner", ModBlocks.SINGAL_MINER, Rarity.UNCOMMON);
    public static final DeferredItem<BlockItem> SINGAL_GENERATE =
            described("singal_generate", ModBlocks.SINGAL_GENERATE, Rarity.UNCOMMON);

    /** 强化机器：rare（青色） */
    public static final DeferredItem<BlockItem> SINGAL_RELAY_ENHANCED =
            described("singal_relay_enhanced", ModBlocks.SINGAL_RELAY_ENHANCED, Rarity.RARE);
    public static final DeferredItem<BlockItem> SINGAL_GENERATE_EXTEND =
            described("singal_generate_extend", ModBlocks.SINGAL_GENERATE_EXTEND, Rarity.RARE);

    /** 导管：common（白色） */
    public static final DeferredItem<BlockItem> CONDUIT_I =
            described("coupling_conduit_i", ModBlocks.CONDUIT_I, Rarity.COMMON);
    public static final DeferredItem<BlockItem> CONDUIT_L =
            described("coupling_conduit_l", ModBlocks.CONDUIT_L, Rarity.COMMON);

    public static final DeferredItem<PearlPaperItem> PEARL_PAPER = ITEMS.register("pearl_paper",
            () -> new PearlPaperItem(new Item.Properties().stacksTo(16).rarity(Rarity.EPIC)));

    private ModItems() {
    }

    private static DeferredItem<BlockItem> described(String id,
            DeferredHolder<Block, ? extends Block> block, Rarity rarity) {
        return ITEMS.register(id,
                () -> new DescribedBlockItem(block.get(), new Item.Properties().rarity(rarity), id));
    }
}
