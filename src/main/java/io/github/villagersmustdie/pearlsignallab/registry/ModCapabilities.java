package io.github.villagersmustdie.pearlsignallab.registry;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public final class ModCapabilities {

    private ModCapabilities() {
    }

    public static void register(final RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.MACHINE.get(),
                (machine, side) -> machine.getTicketHandler());
    }
}
