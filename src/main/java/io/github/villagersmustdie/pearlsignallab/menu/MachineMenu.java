package io.github.villagersmustdie.pearlsignallab.menu;

import io.github.villagersmustdie.pearlsignallab.blockentity.MachineBlockEntity;
import io.github.villagersmustdie.pearlsignallab.registry.ModMenus;
import io.github.villagersmustdie.pearlsignallab.signal.MachinePorts;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

/**
 * 只读状态面板：型号、端口、上回合输入/输出、券数量。
 */
public class MachineMenu extends AbstractContainerMenu {

    public static final int DATA_SIZE = 6;
    public static final int IDX_PORTS = 0;
    public static final int IDX_KIND = 1;
    public static final int IDX_IN = 2;
    public static final int IDX_OUT = 3;
    public static final int IDX_TICKETS = 4;
    public static final int IDX_MAX_TICKETS = 5;

    private final BlockPos pos;
    private final MachineBlockEntity machine;
    private final ContainerData data;

    public MachineMenu(int containerId, Inventory inventory, BlockPos pos) {
        super(ModMenus.MACHINE.get(), containerId);
        this.pos = pos;
        this.machine = inventory.player.level().getBlockEntity(pos) instanceof MachineBlockEntity be ? be : null;
        this.data = new SimpleContainerData(DATA_SIZE);
        this.addDataSlots(this.data);
        refresh();
    }

    private void refresh() {
        if (this.machine == null || !(this.machine.getLevel() instanceof ServerLevel level)) {
            return;
        }
        this.data.set(IDX_PORTS, MachinePorts.mask(level, this.pos));
        this.data.set(IDX_KIND, this.machine.getKind().ordinal());
        this.data.set(IDX_IN, this.machine.getLastIn());
        this.data.set(IDX_OUT, this.machine.getLastOut());
        this.data.set(IDX_TICKETS, this.machine.getTickets());
        this.data.set(IDX_MAX_TICKETS, this.machine.getMaxTickets());
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    public BlockPos getPos() {
        return this.pos;
    }

    public int getPorts() {
        return this.data.get(IDX_PORTS);
    }

    public boolean isPortConnected(int direction) {
        return (getPorts() & (1 << direction)) != 0;
    }

    public int getKindOrdinal() {
        return this.data.get(IDX_KIND);
    }

    public int getLastIn() {
        return this.data.get(IDX_IN);
    }

    public int getLastOut() {
        return this.data.get(IDX_OUT);
    }

    public int getTickets() {
        return this.data.get(IDX_TICKETS);
    }

    public int getMaxTickets() {
        return this.data.get(IDX_MAX_TICKETS);
    }

    @Override
    public boolean stillValid(Player player) {
        return player.distanceToSqr(this.pos.getX() + 0.5D, this.pos.getY() + 0.5D, this.pos.getZ() + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
