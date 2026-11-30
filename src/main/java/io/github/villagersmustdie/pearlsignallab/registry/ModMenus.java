package io.github.villagersmustdie.pearlsignallab.registry;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;
import io.github.villagersmustdie.pearlsignallab.menu.MachineMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMenus {

    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, PearlSignalLab.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<MachineMenu>> MACHINE =
            MENUS.register("machine", () -> IMenuTypeExtension.<MachineMenu>create(
                    (containerId, inventory, data) ->
                            new MachineMenu(containerId, inventory, data.readBlockPos())));

    private ModMenus() {
    }
}
