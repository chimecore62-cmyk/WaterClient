package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class Winter {
    private static final float[][] FLAKES = new float[700][3];

    static {
        Random r = new Random(1);
        for (float[] f : FLAKES) for (int i = 0; i < 3; i++) f[i] = r.nextFloat() * 32;
    }

    private static float wrap(double v) {
        return (float) (((v % 32) + 32) % 32) - 16;
    }

    @SubscribeEvent
    public static void onWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !WatermarkConfig.on("Snowfall")) return;
        Vector3d cam = mc.gameRenderer.getMainCamera().getPosition();
        double t = (System.currentTimeMillis() % 3200000L) / 1000.0;
        MatrixStack ms = event.getMatrixStack();
        Matrix4f m = ms.last().pose();
        IRenderTypeBuffer.Impl buffers = mc.renderBuffers().bufferSource();
        IVertexBuilder vb = buffers.getBuffer(RenderType.lightning());
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int i = 0; i < FLAKES.length; i++) {
            float[] f = FLAKES[i];
            float x = wrap(f[0] - cam.x + Math.sin(t * 0.7 + i) * 0.4);
            float y = wrap(f[1] - cam.y - t * (1.2 + i % 5 * 0.2));
            float z = wrap(f[2] - cam.z + Math.cos(t * 0.5 + i) * 0.4);
            pos.set(cam.x + x, cam.y + y, cam.z + z);
            if (!mc.level.canSeeSky(pos)) continue; // под крышей снега нет
            float s = 0.025f + i % 3 * 0.01f;
            quad(vb, m, x - s, y, z, x, y - s, z, x + s, y, z, x, y + s, z);
            quad(vb, m, x, y, z - s, x, y - s, z, x, y, z + s, x, y + s, z);
        }
        buffers.endBatch(RenderType.lightning());
    }

    private static void quad(IVertexBuilder vb, Matrix4f m, float... v) {
        for (int i = 0; i < 4; i++) vb.vertex(m, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).color(230, 240, 255, 200).endVertex();
        for (int i = 3; i >= 0; i--) vb.vertex(m, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).color(230, 240, 255, 200).endVertex();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.level == null || mc.isPaused()) return;
        if (WatermarkConfig.on("SnowTrail") && (mc.player.getX() != mc.player.xo || mc.player.getZ() != mc.player.zo)) {
            mc.level.addParticle(ParticleTypes.ITEM_SNOWBALL, mc.player.getX(), mc.player.getY() + 0.1, mc.player.getZ(), 0, 0, 0);
        }
    }

    @SubscribeEvent
    public static void onHud(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || !WatermarkConfig.on("FrostScreen")) return;
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        MatrixStack ms = event.getMatrixStack();
        for (int i = 1; i <= 10; i++) {
            int d = i * 3;
            AbstractGui.fill(ms, 0, 0, w, d, 0x0CCFEFFF);
            AbstractGui.fill(ms, 0, h - d, w, h, 0x0CCFEFFF);
            AbstractGui.fill(ms, 0, d, d, h - d, 0x0CCFEFFF);
            AbstractGui.fill(ms, w - d, d, w, h - d, 0x0CCFEFFF);
        }
    }
}
