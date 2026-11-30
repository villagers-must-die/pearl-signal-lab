package io.github.villagersmustdie.pearlsignallab.item;

import java.util.List;

import io.github.villagersmustdie.pearlsignallab.PearlSignalLab;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

/**
 * 带说明文字的方块物品。
 * <p>
 * 说明取自语言文件的 {@code block.<modid>.<id>.desc}，其中用 {@code \n} 分行。
 * 注意：Minecraft 的工具提示是"一个 Component 占一行"，字符串里的换行符不会自动断行，
 * 所以这里必须把翻译结果按 {@code \n} 拆开，逐行添加。
 */
public class DescribedBlockItem extends BlockItem {

    private final String descKey;

    public DescribedBlockItem(Block block, Properties properties, String id) {
        super(block, properties);
        this.descKey = "block." + PearlSignalLab.MODID + "." + id + ".desc";
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        String text = Component.translatable(this.descKey).getString();
        for (String line : text.split("\n")) {
            if (!line.isEmpty()) {
                tooltip.add(Component.literal(line).withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
