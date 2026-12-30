package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;

/** Аниме-маскоты: четыре встроенных и своя картинка из config/waterclient/girl.png */
@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class Girls {
    public static final String[] NAMES = {"Без девочки", "Юки", "Хана", "Сора", "Ноэль", "Своя"};
    private static ResourceLocation own;
    private static int ownW, ownH;
    private static boolean tried;

    private static void loadOwn() {
        if (tried) return;
        tried = true;
        File file = new File(Minecraft.getInstance().gameDirectory, "config/waterclient/girl.png");
        if (!file.isFile()) return;
        try (InputStream in = new FileInputStream(file)) {
            NativeImage image = NativeImage.read(in);
            ownW = image.getWidth();
            ownH = image.getHeight();
            own = Minecraft.getInstance().getTextureManager().register("waterclient_girl", new DynamicTexture(image));
        } catch (Exception e) {
            System.out.println("[WaterClient] girl.png: " + e.getMessage());
        }
    }

    /** Рисует выбранную девочку: правый нижний угол в (right, bottom), высота h. */
    public static void draw(MatrixStack ms, int right, int bottom, int h) {
        int n = WatermarkConfig.GIRL.get();
        if (n == 0) return;
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation texture;
        int tw = 128, th = 192;
        if (n == 5) {
            loadOwn();
            if (own == null) return;
            texture = own;
            tw = ownW;
            th = ownH;
        } else {
            texture = new ResourceLocation(WatermarkMod.MOD_ID, "textures/girls/" + n + ".png");
        }
        int w = h * tw / th;
        int bob = (int) Math.round(Math.sin(System.currentTimeMillis() / 500.0) * 2); // лёгкое покачивание
        RenderSystem.enableBlend();
        RenderSystem.color4f(1, 1, 1, 1);
        mc.getTextureManager().bind(texture);
        AbstractGui.blit(ms, right - w, bottom - h + bob, w, h, 0, 0, tw, th, tw, th);
    }

    @SubscribeEvent
    public static void onHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || !WatermarkConfig.on("HudGirl")) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.renderDebug) return;
        draw(event.getMatrixStack(), mc.getWindow().getGuiScaledWidth() - 4,
                mc.getWindow().getGuiScaledHeight() - 4, 72);
    }
}
