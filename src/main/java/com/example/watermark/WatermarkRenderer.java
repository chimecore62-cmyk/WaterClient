package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.play.NetworkPlayerInfo;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Ватермарка по центру сверху, восемь видов. */
@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class WatermarkRenderer {
    public static final String[] STYLES = {"Марка: стекло", "Марка: обводка", "Марка: градиент", "Марка: минимал",
            "Марка: капсулы", "Марка: неон", "Марка: telegram", "Марка: карточка"};

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.renderDebug || mc.player == null) return;

        NetworkPlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        String ping = (info == null ? 0 : info.getLatency()) + " ms";
        MatrixStack ms = event.getMatrixStack();
        int style = WatermarkConfig.MARK.get();
        int a = Gfx.a(), b = Gfx.b(), white = 0xFFFFFFFF;
        String name = WatermarkConfig.TEXT.get();
        float nw = Gfx.width(name, 10, true), pw = Gfx.width(ping, 9, true);
        float w = 28 + nw + 10 + 13 + pw + 10, x = (mc.getWindow().getGuiScaledWidth() - w) / 2;
        float y = WatermarkConfig.Y.get();

        if (style == 0) {
            Gfx.glass(ms, x, y, w, 22, 11, 0x80404654);
        } else if (style == 1) {
            Gfx.glass(ms, x, y, w, 22, 11, 0xE0141821);
            Gfx.outline(ms, x, y, w, 22, 11, a, b);
        } else if (style == 2) {
            Gfx.gradient(ms, x, y, w, 22, 11, a, b);
        } else if (style == 4) {
            Gfx.glass(ms, x - 3, y, nw + 38, 22, 11, 0xD010131A);
            Gfx.glass(ms, x + nw + 39, y, pw + 27, 22, 11, 0xD010131A);
        } else if (style == 5) {
            for (int i = 3; i > 0; i--) Gfx.rect(ms, x - i, y - i, w + i * 2, 22 + i * 2, 11 + i, a & 0x00FFFFFF | 0x30000000);
            Gfx.rect(ms, x, y, w, 22, 11, 0xF00A0D14);
            Gfx.outline(ms, x, y, w, 22, 11, a, b);
        } else if (style == 6) {
            Gfx.rect(ms, x, y, w, 22, 9, 0xF017212B);
            Gfx.rect(ms, x, y + 14, 10, 8, 2, 0xF017212B);
        } else if (style == 7) {
            Gfx.glass(ms, x, y, w, 22, 3, 0xE0101018);
            Gfx.gradient(ms, x, y, w, 2, 0, a, b);
        }

        if (style == 3) {
            Gfx.text(ms, name, x + 29, y + 5, 10, 0xFF000000, true);
            Gfx.text(ms, name, x + 28, y + 4, 10, a, true);
            Gfx.text(ms, "| " + ping, x + 34 + nw, y + 5, 9, white, true);
            return;
        }
        Gfx.rect(ms, x + 4, y + 3, 16, 16, 8, style == 2 ? 0x50FFFFFF : a);
        Gfx.text(ms, "W", x + 12 - Gfx.width("W", 10, true) / 2, y + 4, 10, white, true);
        Gfx.text(ms, name, x + 25, y + 4, 10, white, true);
        float px = x + 25 + nw + 12;
        for (int i = 0; i < 3; i++) Gfx.rect(ms, px + i * 3, y + 13 - i * 2.5f, 2, 3 + i * 2.5f, 0.5f, 0xFF6EE7B7);
        Gfx.text(ms, ping, px + 13, y + 5, 9, white, true);
    }
}
