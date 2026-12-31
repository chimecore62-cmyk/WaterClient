package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderNameplateEvent;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Список включённых функций с плавным выездом и HP в табличках игроков. */
@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class ArrayListHud {
    private static final Map<String, Float> SHOWN = new HashMap<>();
    private static final List<String> NAMES = new ArrayList<>();
    private static long last = System.currentTimeMillis();

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        float step = Math.min(1, (now - last) / 120f);
        last = now;
        if (mc.player == null || mc.options.renderDebug || !WatermarkConfig.on("ModList")) return;

        if (NAMES.isEmpty()) {
            NAMES.addAll(WatermarkConfig.EXTRA.keySet());
            NAMES.sort((a, b) -> mc.font.width(b) - mc.font.width(a));
        }
        MatrixStack ms = event.getMatrixStack();
        int width = mc.getWindow().getGuiScaledWidth(), height = mc.getWindow().getGuiScaledHeight();
        int y = height - 12;
        for (String name : NAMES) {
            ForgeConfigSpec.BooleanValue value = WatermarkConfig.EXTRA.get(name);
            float shown = SHOWN.getOrDefault(name, 0f);
            shown += ((value.get() ? 1 : 0) - shown) * step;
            SHOWN.put(name, shown);
            if (shown < 0.02f || y < height / 2 + 45) continue;
            int w = mc.font.width(name);
            int x = width - (int) ((w + 6) * shown);
            int color = java.awt.Color.HSBtoRGB(0.5f + 0.25f * (float) Math.sin(now / 700.0 + y / 40.0), 0.65f, 1f);
            AbstractGui.fill(ms, x - 2, y - 1, width, y + 9, 0x60000000);
            AbstractGui.fill(ms, x + w + 3, y - 1, x + w + 5, y + 9, color);
            mc.font.drawShadow(ms, name, x, y, color);
            y -= 10;
        }
    }

    @SubscribeEvent
    public static void onName(RenderNameplateEvent event) {
        if (!WatermarkConfig.on("Nametags") || !(event.getEntity() instanceof PlayerEntity)) return;
        PlayerEntity player = (PlayerEntity) event.getEntity();
        if (player.isInvisible() || player.isCrouching()) return;
        event.setContent(new StringTextComponent("").append(event.getContent())
                .append(String.format(" \u00a7a%.0f HP", player.getHealth())));
    }
}
