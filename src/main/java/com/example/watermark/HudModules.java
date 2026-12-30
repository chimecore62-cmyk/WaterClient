package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class HudModules {
    private static final long START = System.currentTimeMillis();

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.options.renderDebug) return;
        BlockPos pos = mc.player.blockPosition();
        List<String> lines = new ArrayList<>();

        if (on("Biome")) mc.level.getBiomeName(pos).ifPresent(k -> lines.add("Biome: " + k.location().getPath()));
        if (on("Day")) lines.add("Day: " + mc.level.getDayTime() / 24000);
        if (on("Memory")) {
            Runtime r = Runtime.getRuntime();
            lines.add("RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
        }
        if (on("Server")) lines.add(mc.getCurrentServer() == null ? "Singleplayer" : mc.getCurrentServer().ip);
        ItemStack held = mc.player.getMainHandItem();
        if (on("Durability") && held.isDamageableItem()) {
            lines.add("Durability: " + (held.getMaxDamage() - held.getDamageValue()));
        }
        RayTraceResult hit = mc.hitResult;
        if (on("LookingAt") && hit instanceof BlockRayTraceResult && hit.getType() == RayTraceResult.Type.BLOCK) {
            BlockPos look = ((BlockRayTraceResult) hit).getBlockPos();
            lines.add(mc.level.getBlockState(look).getBlock().getName().getString());
        }
        if (on("Light")) lines.add("Light: " + mc.level.getMaxLocalRawBrightness(pos));
        if (on("Arrows")) lines.add("Arrows: " + count(mc, Items.ARROW));
        if (on("Totems")) lines.add("Totems: " + count(mc, Items.TOTEM_OF_UNDYING));
        if (on("Saturation")) lines.add(String.format("Saturation: %.1f", mc.player.getFoodData().getSaturationLevel()));
        if (on("Session")) {
            long s = (System.currentTimeMillis() - START) / 1000;
            lines.add(String.format("Session: %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        }

        if (on("GameTime")) {
            long t = (mc.level.getDayTime() + 6000) % 24000;
            lines.add(String.format("Time: %02d:%02d", t / 1000, t % 1000 * 60 / 1000));
        }
        if (on("Facing")) lines.add(String.format("Yaw: %.0f  Pitch: %.0f",
                net.minecraft.util.math.MathHelper.wrapDegrees(mc.player.yRot), mc.player.xRot));
        if (on("NetherCoords")) {
            boolean nether = mc.level.dimension() == net.minecraft.world.World.NETHER;
            double k = nether ? 8 : 0.125;
            lines.add(String.format("%s: %.0f %.0f", nether ? "Overworld" : "Nether",
                    mc.player.getX() * k, mc.player.getZ() * k));
        }
        if (on("Entities")) {
            int total = 0;
            for (net.minecraft.entity.Entity ignored : mc.level.entitiesForRendering()) total++;
            lines.add("Entities: " + total);
        }

        MatrixStack ms = event.getMatrixStack();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();
        int x = 5, y = 118;
        for (String line : lines) {
            if (y > height - 24) { y = 118; x += 120; }
            mc.font.drawShadow(ms, line, x, y, 0xC9A8FF);
            y += 10;
        }

        String warn = null;
        if (on("ToolWarn") && held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() < 20) {
            warn = "Инструмент почти сломан!";
        }
        if (on("LowHealth") && mc.player.getHealth() <= 6) warn = "Мало здоровья!";
        if (warn != null) mc.font.drawShadow(ms, warn, (width - mc.font.width(warn)) / 2f, height / 2f - 30, 0xFF4040);

        if (on("ModList")) {
            List<String> active = new ArrayList<>();
            for (java.util.Map.Entry<String, net.minecraftforge.common.ForgeConfigSpec.BooleanValue> e
                    : WatermarkConfig.EXTRA.entrySet()) {
                if (e.getValue().get()) active.add(e.getKey());
            }
            active.sort((a, b) -> mc.font.width(b) - mc.font.width(a));
            int ly = height - 12;
            for (String name : active) {
                if (ly < height / 2 + 45) break;
                mc.font.drawShadow(ms, name, width - mc.font.width(name) - 5, ly, 0x7CFFDA);
                ly -= 10;
            }
        }
    }

    private static boolean on(String name) {
        return WatermarkConfig.on(name);
    }

    private static int count(Minecraft mc, net.minecraft.item.Item item) {
        int total = 0;
        for (ItemStack s : mc.player.inventory.items) if (s.getItem() == item) total += s.getCount();
        for (ItemStack s : mc.player.inventory.offhand) if (s.getItem() == item) total += s.getCount();
        return total;
    }
}
