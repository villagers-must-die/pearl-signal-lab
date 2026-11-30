package io.github.villagersmustdie.pearlsignallab.client;

import io.github.villagersmustdie.pearlsignallab.menu.MachineMenu;
import io.github.villagersmustdie.pearlsignallab.signal.Dirs;
import io.github.villagersmustdie.pearlsignallab.signal.MachineKind;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/**
 * 只读面板：端口示意 + 型号 + 上回合输入/输出 + 券。
 */
public class MachineScreen extends AbstractContainerScreen<MachineMenu> {

    private static final int WIDTH = 200;
    private static final int HEIGHT = 148;
    private static final int[][] DOT_POS = {{150, 40}, {94, 62}, {38, 40}, {94, 18}};

    public MachineScreen(MachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = WIDTH;
        this.imageHeight = HEIGHT;
        this.inventoryLabelY = 10000;
        this.titleLabelY = 6;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = this.leftPos;
        int y = this.topPos;
        graphics.fill(x, y, x + this.imageWidth, y + this.imageHeight, 0xE8101018);
        graphics.fill(x, y, x + this.imageWidth, y + 1, 0xFF555A66);
        graphics.fill(x, y + this.imageHeight - 1, x + this.imageWidth, y + this.imageHeight, 0xFF555A66);
        graphics.fill(x, y, x + 1, y + this.imageHeight, 0xFF555A66);
        graphics.fill(x + this.imageWidth - 1, y, x + this.imageWidth, y + this.imageHeight, 0xFF555A66);

        graphics.fill(x + 94, y + 36, x + 106, y + 48, 0xFF2A2F3A);
        graphics.fill(x + 94, y + 36, x + 106, y + 37, 0xFF6E7684);

        for (int d = 0; d < 4; d++) {
            boolean on = this.menu.isPortConnected(d);
            int color = on ? 0xFF4FD8E8 : 0xFF33383F;
            int dx = x + DOT_POS[d][0];
            int dy = y + DOT_POS[d][1];
            graphics.fill(dx, dy, dx + 6, dy + 6, color);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0xE6EDF7, false);

        MachineKind kind = kind();
        graphics.drawString(this.font,
                Component.translatable("gui.vmdiepearlsignallab.kind." + kind.name().toLowerCase()),
                8, 76, 0x9AA6B8, false);
        graphics.drawString(this.font,
                Component.translatable("gui.vmdiepearlsignallab.ports", portSummary()),
                8, 90, 0xC8D4E6, false);
        graphics.drawString(this.font,
                Component.translatable("gui.vmdiepearlsignallab.in", this.menu.getLastIn()),
                8, 102, 0xC8D4E6, false);
        graphics.drawString(this.font,
                Component.translatable("gui.vmdiepearlsignallab.out", this.menu.getLastOut()),
                8, 114, 0xC8D4E6, false);
        graphics.drawString(this.font,
                Component.translatable("gui.vmdiepearlsignallab.tickets",
                        this.menu.getTickets(), this.menu.getMaxTickets()),
                8, 126, 0xC8D4E6, false);
    }

    private MachineKind kind() {
        MachineKind[] values = MachineKind.values();
        int ordinal = this.menu.getKindOrdinal();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : MachineKind.RELAY;
    }

    private String portSummary() {
        StringBuilder builder = new StringBuilder();
        for (int d = 0; d < 4; d++) {
            if (d > 0) {
                builder.append(' ');
            }
            builder.append(Component.translatable("gui.vmdiepearlsignallab.dir." + Dirs.name(d)).getString());
            builder.append(this.menu.isPortConnected(d) ? '●' : '○');
        }
        return builder.toString();
    }
}
