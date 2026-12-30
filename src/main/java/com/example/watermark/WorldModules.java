package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.gen.Heightmap;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Мокрый мир, туман, цвет мира и своё время суток. Всё только на клиенте. */
@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class WorldModules {
    public static final String[] TINTS = {"Без цвета", "Розовый", "Синий", "Фиолет", "Тёплый", "Изумруд"};
    private static final int[] TINT_COLORS = {0, 0x20FF60B0, 0x203060FF, 0x208A3DFF, 0x20FF9A30, 0x2020E090};
    public static final String[] TIMES = {"Своё время: нет", "Утро", "Полдень", "Закат", "Ночь", "Полночь"};
    private static final long[] TICKS = {0, 0, 6000, 12500, 14000, 18000};

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        int time = WatermarkConfig.TIME.get();
        if (event.phase == TickEvent.Phase.END && mc.level != null && time > 0) mc.level.setDayTime(TICKS[time]);
    }

    @SubscribeEvent
    public static void onFog(EntityViewRenderEvent.FogDensity event) {
        if (!WatermarkConfig.on("MistFog") || !event.getInfo().getFluidInCamera().isEmpty()) return;
        event.setDensity(0.035f);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onTint(RenderGameOverlayEvent.Pre event) {
        int tint = WatermarkConfig.TINT.get();
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL || tint == 0) return;
        Minecraft mc = Minecraft.getInstance();
        AbstractGui.fill(event.getMatrixStack(), 0, 0, mc.getWindow().getGuiScaledWidth(),
                mc.getWindow().getGuiScaledHeight(), TINT_COLORS[tint]);
    }

    @SubscribeEvent
    public static void onWorld(RenderWorldLastEvent event) {
        Minecraft mc = Minecraft.getInstance();
        boolean wet = WatermarkConfig.on("WetWorld"), mist = WatermarkConfig.on("MistFog");
        if (mc.level == null || mc.player == null || (!wet && !mist)) return;
        Vector3d cam = mc.gameRenderer.getMainCamera().getPosition();
        double t = (System.currentTimeMillis() % 1000000L) / 1000.0;
        MatrixStack ms = event.getMatrixStack();
        ms.pushPose();
        ms.translate(-cam.x, -cam.y, -cam.z);
        Matrix4f m = ms.last().pose();
        IRenderTypeBuffer.Impl buffers = mc.renderBuffers().bufferSource();
        IVertexBuilder vb = buffers.getBuffer(RenderType.lightning());
        BlockPos p = mc.player.blockPosition();

        if (wet) {
            // блики-лужи на открытых блоках вокруг игрока
            for (int dx = -12; dx <= 12; dx++) {
                for (int dz = -12; dz <= 12; dz++) {
                    int x = p.getX() + dx, z = p.getZ() + dz;
                    int y = mc.level.getHeight(Heightmap.Type.MOTION_BLOCKING, x, z);
                    if (Math.abs(y - p.getY()) > 8) continue;
                    int hash = (x * 73428767 ^ z * 912931) >>> 4 & 255;
                    int alpha = (int) (14 + (hash % 3) * 8 + 10 * Math.sin(t * 1.5 + x * 0.7 + z * 0.4));
                    float h = y + 0.012f;
                    flat(vb, m, x, h, z, 1, 0x70A8FF, Math.max(4, alpha));
                    if (hash < 60) {
                        float s = (float) ((t * 0.8 + hash / 30.0) % 1.0);
                        flat(vb, m, x + 0.5f - s * 0.3f, h + 0.002f, z + 0.5f - s * 0.3f, s * 0.6f, 0xFFFFFF, (int) (45 * (1 - s)));
                    }
                }
            }
        }
        if (mist) {
            for (int i = 0; i < 5; i++) {
                float y = p.getY() + 0.3f + i * 0.35f;
                float shift = (float) Math.sin(t * 0.2 + i) * 3;
                flat(vb, m, (float) mc.player.getX() - 20 + shift, y, (float) mc.player.getZ() - 20, 40, 0xC0D0E8, 7);
            }
        }
        buffers.endBatch(RenderType.lightning());
        ms.popPose();
    }

    private static void flat(IVertexBuilder vb, Matrix4f m, float x, float y, float z, float s, int c, int a) {
        float[][] v = {{x, z}, {x, z + s}, {x + s, z + s}, {x + s, z}};
        for (int i = 0; i < 4; i++) vb.vertex(m, v[i][0], y, v[i][1]).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
        for (int i = 3; i >= 0; i--) vb.vertex(m, v[i][0], y, v[i][1]).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
    }
}
