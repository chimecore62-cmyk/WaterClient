package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Всплывающие уведомления о включении функций. */
@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class Notify {
    private static class Note {
        final String text;
        final boolean on;
        final long start = System.currentTimeMillis();
        Note(String text, boolean on) {
            this.text = text;
            this.on = on;
        }
    }

    private static final List<Note> NOTES = new ArrayList<>();

    public static void push(String name, boolean on) {
        NOTES.add(new Note(name + (on ? " включён" : " выключен"), on));
        if (NOTES.size() > 4) NOTES.remove(0);
    }

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || NOTES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        MatrixStack ms = event.getMatrixStack();
        long now = System.currentTimeMillis();
        float y = mc.getWindow().getGuiScaledHeight() - 42;
        for (Iterator<Note> it = NOTES.iterator(); it.hasNext(); ) {
            Note n = it.next();
            long age = now - n.start;
            if (age > 2000) {
                it.remove();
                continue;
            }
            float w = Gfx.width(n.text, 9, false) + 18;
            float x = mc.getWindow().getGuiScaledWidth() - w * Math.min(1, Math.min(age / 200f, (2000 - age) / 200f)) - 4;
            Gfx.glass(ms, x, y, w, 20, 6, 0xD0101018);
            Gfx.rect(ms, x + 5, y + 16, (w - 10) * (1 - age / 2000f), 1.5f, 0.7f, n.on ? Gfx.a() : 0xFFFF5060);
            Gfx.text(ms, n.text, x + 9, y + 3, 9, 0xFFFFFFFF, false);
            y -= 23;
        }
    }
}
