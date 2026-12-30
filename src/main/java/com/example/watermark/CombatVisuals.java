package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.BowItem;
import net.minecraft.item.CrossbowItem;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.RayTraceContext;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/** Траектория (только картинка, не целится), волна при ударе и эффект убийства. */
@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class CombatVisuals {
    private static class Wave {
        final Vector3d pos;
        final float width, height;
        final long start = System.currentTimeMillis();
        final boolean kill;
        Wave(Entity e, boolean kill) {
            this.pos = e.position();
            this.width = e.getBbWidth();
            this.height = e.getBbHeight();
            this.kill = kill;
        }
    }

    private static final List<Wave> WAVES = new ArrayList<>();

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        if (event.getPlayer() == Minecraft.getInstance().player && WatermarkConfig.on("HitWave")
                && event.getTarget() instanceof LivingEntity) {
            WAVES.add(new Wave(event.getTarget(), false));
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.level == null || mc.isPaused()
                || !WatermarkConfig.on("KillWave")) return;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof LivingEntity && e != mc.player && ((LivingEntity) e).deathTime == 1) {
                WAVES.add(new Wave(e, true));
            }
        }
    }

    @SubscribeEvent
    public static void onWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Vector3d cam = mc.gameRenderer.getMainCamera().getPosition();
        MatrixStack ms = event.getMatrixStack();
        ms.pushPose();
        ms.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ms.last().pose();
        IRenderTypeBuffer.Impl buffers = mc.renderBuffers().bufferSource();

        IVertexBuilder vb = buffers.getBuffer(RenderType.lightning());
        long now = System.currentTimeMillis();
        WAVES.removeIf(w -> now - w.start > (w.kill ? 1200 : 450));
        for (Wave w : WAVES) {
            float p = (now - w.start) / (w.kill ? 1200f : 450f);
            int alpha = (int) (220 * (1 - p));
            if (w.kill) {
                for (int i = 0; i < 3; i++) {
                    ring(vb, m, w.pos.x, w.pos.y + 0.05 + i * p, w.pos.z, w.width + p * (3 - i), 0.15f, 0xA050FF, alpha);
                }
                ring(vb, m, w.pos.x, w.pos.y + p * 4, w.pos.z, w.width * (1 - p), 0.1f, 0xFFFFFF, alpha);
            } else {
                ring(vb, m, w.pos.x, w.pos.y + w.height * p, w.pos.z, w.width * (0.8f + p * 0.5f), 0.08f, 0x40E0FF, alpha);
            }
        }
        buffers.endBatch(RenderType.lightning());

        if (WatermarkConfig.on("Prediction")) trajectory(mc, buffers, m, event.getPartialTicks());
        ms.popPose();
    }

    private static void ring(IVertexBuilder vb, Matrix4f m, double x, double y, double z, float r, float thick, int c, int a) {
        for (int i = 0; i < 32; i++) {
            double p = i * Math.PI / 16, q = (i + 1) * Math.PI / 16;
            double[][] v = {{Math.cos(p) * r, Math.sin(p) * r}, {Math.cos(q) * r, Math.sin(q) * r},
                    {Math.cos(q) * (r + thick), Math.sin(q) * (r + thick)}, {Math.cos(p) * (r + thick), Math.sin(p) * (r + thick)}};
            for (int j = 0; j < 4; j++) point(vb, m, x + v[j][0], y, z + v[j][1], c, a);
            for (int j = 3; j >= 0; j--) point(vb, m, x + v[j][0], y, z + v[j][1], c, a);
        }
    }

    private static void point(IVertexBuilder vb, Matrix4f m, double x, double y, double z, int c, int a) {
        vb.vertex(m, (float) x, (float) y, (float) z).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
    }

    private static void line(IVertexBuilder vb, Matrix4f m, Vector3d a, Vector3d b, int c) {
        point(vb, m, a.x, a.y, a.z, c, 255);
        point(vb, m, b.x, b.y, b.z, c, 255);
    }

    private static void trajectory(Minecraft mc, IRenderTypeBuffer.Impl buffers, Matrix4f m, float pt) {
        PlayerEntity player = mc.player;
        ItemStack stack = player.getMainHandItem();
        double speed, gravity;
        if (stack.getItem() == Items.ENDER_PEARL) {
            speed = 1.5;
            gravity = 0.03;
        } else if (stack.getItem() instanceof BowItem && player.isUsingItem()) {
            speed = BowItem.getPowerForTime(player.getTicksUsingItem()) * 3.0;
            gravity = 0.05;
        } else if (stack.getItem() instanceof CrossbowItem && CrossbowItem.isCharged(stack)) {
            speed = 3.15;
            gravity = 0.05;
        } else {
            return;
        }
        Vector3d pos = player.getEyePosition(pt).add(0, -0.1, 0);
        Vector3d motion = player.getViewVector(pt).scale(speed);
        IVertexBuilder vb = buffers.getBuffer(RenderType.lines());
        for (int i = 0; i < 120; i++) {
            Vector3d next = pos.add(motion);
            RayTraceResult hit = mc.level.clip(new RayTraceContext(pos, next, RayTraceContext.BlockMode.COLLIDER,
                    RayTraceContext.FluidMode.NONE, player));
            boolean stop = hit.getType() != RayTraceResult.Type.MISS;
            if (stop) next = hit.getLocation();
            int color = 0x40FFD0;
            for (Entity e : mc.level.getEntities(player, new AxisAlignedBB(pos, next).inflate(1))) {
                if (e instanceof LivingEntity && e.getBoundingBox().inflate(0.3).clip(pos, next).isPresent()) {
                    next = e.getBoundingBox().inflate(0.3).clip(pos, next).get();
                    color = 0xFF4040;
                    stop = true;
                    break;
                }
            }
            if (i > 0) line(vb, m, pos, next, color); // первый отрезок не рисуем, он перед глазами
            if (stop) {
                line(vb, m, next.add(-0.3, 0, 0), next.add(0.3, 0, 0), color);
                line(vb, m, next.add(0, -0.3, 0), next.add(0, 0.3, 0), color);
                line(vb, m, next.add(0, 0, -0.3), next.add(0, 0, 0.3), color);
                break;
            }
            pos = next;
            motion = motion.scale(0.99).add(0, -gravity, 0);
        }
        buffers.endBatch(RenderType.lines());
    }
}
