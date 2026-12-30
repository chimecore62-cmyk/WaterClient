package com.example.watermark;

import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class WatermarkRenderer {

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.options.renderDebug) return; // не мешаем экрану F3

        int color = 0xFFFFFF;
        if (WatermarkConfig.RAINBOW.get()) {
            float hue = (System.currentTimeMillis() % 4000L) / 4000f;
            color = java.awt.Color.HSBtoRGB(hue, 0.8f, 1f);
        }

        mc.font.drawShadow(event.getMatrixStack(), WatermarkConfig.TEXT.get(),
                WatermarkConfig.X.get(), WatermarkConfig.Y.get(), color);
    }
}
