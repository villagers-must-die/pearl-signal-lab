package io.github.villagersmustdie.pearlsignallab;

import io.github.villagersmustdie.pearlsignallab.client.MachineScreen;
import io.github.villagersmustdie.pearlsignallab.registry.ModBlocks;
import io.github.villagersmustdie.pearlsignallab.registry.ModMenus;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = PearlSignalLab.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = PearlSignalLab.MODID, value = Dist.CLIENT)
public class PearlSignalLabClient {

    public PearlSignalLabClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }

    @SubscribeEvent
    static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.MACHINE.get(), MachineScreen::new);
    }

    /**
     * 机器的自定义模型贴图里有透明部分（镂空窗、指示标志），必须用 cutout 渲染：
     * 否则透明像素会被当成不透明画出来，镂空处会变成黑块或底色。
     */
    @SubscribeEvent
    static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            RenderType cutout = RenderType.cutout();
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SINGAL_RELAY.get(), cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SINGAL_RELAY_ENHANCED.get(), cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SINGAL_MINER.get(), cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SINGAL_GENERATE.get(), cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.SINGAL_GENERATE_EXTEND.get(), cutout);
            // 管道的细管贴图同样带透明区域
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.CONDUIT_I.get(), cutout);
            ItemBlockRenderTypes.setRenderLayer(ModBlocks.CONDUIT_L.get(), cutout);
        });
    }
}
