package io.github.villagersmustdie.pearlsignallab.item;

import java.util.List;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * 珍珠券（pearl_paper）：价值 2 分（2 颗末影珍珠）。发送信号机每回合消耗 1 张生成 1 个信号。
 */
public class PearlPaperItem extends Item {

    public PearlPaperItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item." + PearlSignalLab.MODID + ".pearl_paper.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item." + PearlSignalLab.MODID + ".pearl_paper.tip")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
