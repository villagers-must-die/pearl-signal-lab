package io.github.villagersmustdie.pearlsignallab;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import io.github.villagersmustdie.pearlsignallab.registry.ModBlockEntities;
import io.github.villagersmustdie.pearlsignallab.registry.ModBlocks;
import io.github.villagersmustdie.pearlsignallab.registry.ModCapabilities;
import io.github.villagersmustdie.pearlsignallab.registry.ModCreativeTabs;
import io.github.villagersmustdie.pearlsignallab.registry.ModItems;
import io.github.villagersmustdie.pearlsignallab.registry.ModMenus;
import io.github.villagersmustdie.pearlsignallab.signal.SignalRounds;
import io.github.villagersmustdie.pearlsignallab.command.SignalCommands;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;

/**
 * 珍珠信号机：同步回合制的方块信号网络。
 */
@Mod(PearlSignalLab.MODID)
public class PearlSignalLab {

    public static final String MODID = "vmdiepearlsignallab";
    public static final Logger LOGGER = LogUtils.getLogger();

    public PearlSignalLab(IEventBus modEventBus, ModContainer modContainer) {
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        modEventBus.addListener(ModCapabilities::register);

        NeoForge.EVENT_BUS.addListener(SignalRounds::onServerTick);
        NeoForge.EVENT_BUS.addListener(SignalRounds::onServerStopped);
        NeoForge.EVENT_BUS.addListener(SignalCommands::register);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        LOGGER.info("Pearl Signal Lab loaded: 5 machine types, {} tick per round", 40);
    }
}
