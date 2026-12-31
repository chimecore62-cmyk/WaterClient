package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.AbstractClientPlayerEntity;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class TargetModules {
    private static LivingEntity target;
    private static long seen;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            target = null;
            return;
        }
        if (mc.isPaused()) return;

        Entity pick = mc.crosshairPickEntity;
        if (pick instanceof LivingEntity && !(pick instanceof ArmorStandEntity) && !pick.isInvisible()) {
            target = (LivingEntity) pick;
            seen = System.currentTimeMillis();
        }
        // цель держится 2 секунды после того, как отвёл прицел
        if (target != null && (target.level != mc.level || System.currentTimeMillis() - seen > 2000)) target = null;

        if (!WatermarkConfig.on("DeathEffect")) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity) || e == mc.player || ((LivingEntity) e).deathTime != 1) continue;
            double x = e.getX(), y = e.getY(), z = e.getZ();
            for (int i = 0; i < 40; i++) {
                double a = Math.PI * 2 * i / 40;
                mc.level.addParticle(ParticleTypes.END_ROD, x, y + 0.2, z, Math.cos(a) * 0.25, 0, Math.sin(a) * 0.25);
                mc.level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x, y + i * 0.1, z, 0, 0.03, 0);
            }
            mc.level.addParticle(ParticleTypes.FLASH, x, y + 1, z, 0, 0, 0);
        }
    }

    @SubscribeEvent
    public static void onHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        if (!WatermarkConfig.TARGET.get() || target == null || mc.options.renderDebug) return;

        MatrixStack ms = event.getMatrixStack();
        int x = mc.getWindow().getGuiScaledWidth() / 2 + 14;
        int y = mc.getWindow().getGuiScaledHeight() / 2 + 12;
        Gfx.glass(ms, x, y, 140, 44, 8, 0xA0101018);
        Gfx.outline(ms, x, y, 140, 44, 8, Gfx.a(), Gfx.b());

        RenderSystem.color4f(1, 1, 1, 1);
        if (target instanceof AbstractClientPlayerEntity) {
            mc.getTextureManager().bind(((AbstractClientPlayerEntity) target).getSkinTextureLocation());
            AbstractGui.blit(ms, x + 6, y + 6, 32, 32, 8, 8, 8, 8, 64, 64);
            AbstractGui.blit(ms, x + 6, y + 6, 32, 32, 40, 8, 8, 8, 64, 64); // слой шапки
        } else {
            float size = Math.max(target.getBbHeight(), target.getBbWidth() * 1.3f);
            InventoryScreen.renderEntityInInventory(x + 22, y + 39, Math.max(1, (int) (32 / size)), -20, 10, target);
        }

        String name = mc.font.plainSubstrByWidth(target.getName().getString(), 90);
        Gfx.text(ms, name, x + 44, y + 3, 10, 0xFFFFFFFF, true);
        float hp = target.getHealth(), max = Math.max(1, target.getMaxHealth());
        Gfx.text(ms, String.format("%.1f HP", hp), x + 44, y + 16, 9, 0xFFDDDDDD, false);
        float part = MathHelper.clamp(hp / max, 0, 1);
        int color = 0xFF000000 | java.awt.Color.HSBtoRGB(part * 0.33f, 0.8f, 1f);
        AbstractGui.fill(ms, x + 44, y + 32, x + 132, y + 37, 0x80000000);
        AbstractGui.fill(ms, x + 44, y + 32, x + 44 + (int) (88 * part), y + 37, color);
    }

    // вращающееся кольцо с шлейфом вокруг цели
    @SubscribeEvent
    public static void onWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!WatermarkConfig.on("TargetEffect") || target == null || !target.isAlive()) return;

        float pt = event.getPartialTicks();
        Vector3d cam = mc.gameRenderer.getMainCamera().getPosition();
        double time = (System.currentTimeMillis() % 100000L) / 400.0;
        MatrixStack ms = event.getMatrixStack();
        ms.pushPose();
        ms.translate(MathHelper.lerp(pt, target.xOld, target.getX()) - cam.x,
                MathHelper.lerp(pt, target.yOld, target.getY()) - cam.y,
                MathHelper.lerp(pt, target.zOld, target.getZ()) - cam.z);
        Matrix4f m = ms.last().pose();
        IRenderTypeBuffer.Impl buffers = mc.renderBuffers().bufferSource();
        IVertexBuilder vb = buffers.getBuffer(RenderType.lightning());

        float r = target.getBbWidth() * 0.9f;
        float y = target.getBbHeight() * (float) (Math.sin(time) + 1) / 2;
        float trail = (float) -Math.cos(time) * 0.35f;
        for (int i = 0; i < 40; i++) {
            float a = (float) (Math.PI * 2 * i / 40), b = (float) (Math.PI * 2 * (i + 1) / 40);
            int c = java.awt.Color.HSBtoRGB(i / 40f + (float) time / 10, 0.6f, 1f);
            float ax = MathHelper.cos(a) * r, az = MathHelper.sin(a) * r;
            float bx = MathHelper.cos(b) * r, bz = MathHelper.sin(b) * r;
            float[][] v = {{ax, y, az, 200}, {bx, y, bz, 200}, {bx, y + trail, bz, 0}, {ax, y + trail, az, 0}};
            for (int j = 0; j < 4; j++) vertex(vb, m, v[j], c);
            for (int j = 3; j >= 0; j--) vertex(vb, m, v[j], c);
        }
        buffers.endBatch(RenderType.lightning());
        ms.popPose();
    }

    private static void vertex(IVertexBuilder vb, Matrix4f m, float[] v, int c) {
        vb.vertex(m, v[0], v[1], v[2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, (int) v[3]).endVertex();
    }
}
