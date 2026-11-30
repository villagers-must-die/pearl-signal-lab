package io.github.villagersmustdie.pearlsignallab.registry;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PearlSignalLab.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + PearlSignalLab.MODID))
                    .icon(() -> new ItemStack(ModItems.SINGAL_MINER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.SINGAL_RELAY.get());
                        output.accept(ModItems.SINGAL_RELAY_ENHANCED.get());
                        output.accept(ModItems.SINGAL_MINER.get());
                        output.accept(ModItems.SINGAL_GENERATE.get());
                        output.accept(ModItems.SINGAL_GENERATE_EXTEND.get());
                        output.accept(ModItems.CONDUIT_I.get());
                        output.accept(ModItems.CONDUIT_L.get());
                        output.accept(ModItems.PEARL_PAPER.get());
                    })
                    .build());

    private ModCreativeTabs() {
    }
}
