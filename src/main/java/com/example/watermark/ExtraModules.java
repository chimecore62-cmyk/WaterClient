package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.network.play.NetworkPlayerInfo;
import net.minecraft.entity.LivingEntity;
import net.minecraft.potion.EffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class ExtraModules {
    private static boolean sprinting = false;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        while (ClientSetup.MENU.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new MenuScreen());
        }

        if (WatermarkConfig.SPRINT.get()) {
            mc.options.keySprint.setDown(true);
            sprinting = true;
        } else if (sprinting) {
            mc.options.keySprint.setDown(false);
            sprinting = false;
        }

        if (WatermarkConfig.NORAIN.get()) mc.level.setRainLevel(0);
    }

    @SubscribeEvent
    public static void onCrosshair(RenderGameOverlayEvent.Pre event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.CROSSHAIRS
                || !WatermarkConfig.CROSSHAIR.get()) return;
        event.setCanceled(true);
        Minecraft mc = Minecraft.getInstance();
        int x = mc.getWindow().getGuiScaledWidth() / 2;
        int y = mc.getWindow().getGuiScaledHeight() / 2;
        MatrixStack ms = event.getMatrixStack();
        AbstractGui.fill(ms, x - 5, y, x - 1, y + 1, 0xFF00FFFF);
        AbstractGui.fill(ms, x + 2, y, x + 6, y + 1, 0xFF00FFFF);
        AbstractGui.fill(ms, x, y - 5, x + 1, y - 1, 0xFF00FFFF);
        AbstractGui.fill(ms, x, y + 2, x + 1, y + 6, 0xFF00FFFF);
    }

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.renderDebug) return;

        MatrixStack ms = event.getMatrixStack();
        int width = mc.getWindow().getGuiScaledWidth();
        List<String> lines = new ArrayList<>();

        if (WatermarkConfig.PING.get() && mc.getConnection() != null) {
            NetworkPlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) lines.add("Ping: " + info.getLatency() + " ms");
        }
        if (WatermarkConfig.CLOCK.get()) {
            lines.add(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm")));
        }
        if (WatermarkConfig.SPEED.get()) {
            double dx = mc.player.getX() - mc.player.xo;
            double dz = mc.player.getZ() - mc.player.zo;
            lines.add(String.format("%.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20));
        }
        if (WatermarkConfig.POTIONS.get()) {
            for (EffectInstance effect : mc.player.getActiveEffects()) {
                int seconds = effect.getDuration() / 20;
                lines.add(String.format("%s %d  %d:%02d", effect.getEffect().getDisplayName().getString(),
                        effect.getAmplifier() + 1, seconds / 60, seconds % 60));
            }
        }

        int y = 5;
        for (String line : lines) {
            mc.font.drawShadow(ms, line, width - mc.font.width(line) - 5, y, 0xFFFFFF);
            y += 10;
        }

        if (WatermarkConfig.TARGET.get() && mc.crosshairPickEntity instanceof LivingEntity) {
            LivingEntity target = (LivingEntity) mc.crosshairPickEntity;
            String text = String.format("%s  %.1f HP", target.getName().getString(), target.getHealth());
            mc.font.drawShadow(ms, text, (width - mc.font.width(text)) / 2f,
                    mc.getWindow().getGuiScaledHeight() / 2f + 15, 0xFF5555);
        }
    }
}
