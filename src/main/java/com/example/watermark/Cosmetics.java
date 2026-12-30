package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.vertex.IVertexBuilder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particles.IParticleData;
import net.minecraft.particles.ParticleTypes;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// косметика видна только тебе, на своём персонаже (F5)
@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class Cosmetics {
    private static int ticks;

    @SubscribeEvent
    public static void onPlayer(RenderPlayerEvent.Post event) {
        PlayerEntity p = event.getPlayer();
        if (p != Minecraft.getInstance().player || p.isInvisible() || p.isSleeping()
                || p.isFallFlying() || p.isSwimming()) return;
        float pt = event.getPartialRenderTick();
        float time = p.tickCount + pt;
        MatrixStack ms = event.getMatrixStack();
        IVertexBuilder vb = event.getBuffers().getBuffer(RenderType.lightning());

        ms.pushPose();
        // после поворота спина игрока смотрит в +Z
        ms.mulPose(Vector3f.YP.rotationDegrees(180 - MathHelper.rotLerp(pt, p.yBodyRotO, p.yBodyRot)));
        if (p.isCrouching()) ms.translate(0, -0.2, 0);

        if (on("AngelWings")) wings(ms, vb, time, 0xDDEEFF, false);
        if (on("DemonWings")) wings(ms, vb, time, 0xFF2030, true);
        if (on("AuroraWings")) wings(ms, vb, time, java.awt.Color.HSBtoRGB(0.45f + 0.3f * MathHelper.sin(time / 30), 0.7f, 1f), false);

        Matrix4f m = ms.last().pose();
        if (on("Halo")) ring(m, vb, 2.12f, 0.22f, 0.30f, 0xFFD94A, 200);
        if (on("Aura")) ring(m, vb, 0.05f + 0.1f * (1 + MathHelper.sin(time / 8)), 0.7f, 0.85f, 0xA06BFF, 150);
        if (on("ChinaHat")) {
            for (int i = 0; i < 32; i++) {
                float a = i * 0.19635f, b = a + 0.19635f;
                int c = java.awt.Color.HSBtoRGB(i / 32f + time / 100, 0.7f, 1f);
                quad(m, vb, c, 130, 0, 2.25f, 0, MathHelper.cos(a) * 0.55f, 1.95f, MathHelper.sin(a) * 0.55f,
                        MathHelper.cos(b) * 0.55f, 1.95f, MathHelper.sin(b) * 0.55f, 0, 2.25f, 0);
            }
        }
        if (on("Horns")) {
            for (int side = -1; side <= 1; side += 2) {
                float x = side * 0.16f;
                quad(m, vb, 0xFF3040, 220, x - 0.06f, 1.88f, 0, x + 0.06f, 1.88f, 0, x + side * 0.14f, 2.18f, 0, x + side * 0.14f, 2.18f, 0);
            }
        }
        if (on("Tail")) {
            float px = 0, py = 0.75f, pz = 0.15f;
            for (int i = 1; i <= 8; i++) {
                float x = MathHelper.sin(time / 6 + i * 0.5f) * 0.04f * i;
                float y = 0.75f - i * 0.05f, z = 0.15f + i * 0.09f;
                quad(m, vb, 0xC060FF, 210, px, py, pz, x, y, z, x, y + 0.07f, z, px, py + 0.07f, pz);
                px = x;
                py = y;
                pz = z;
            }
        }
        if (on("Cape")) {
            float sway = 0.3f + 0.05f * MathHelper.sin(time / 7);
            quad(m, vb, 0x3060FF, 160, -0.25f, 1.4f, 0.17f, 0.25f, 1.4f, 0.17f, 0.3f, 0.5f, sway, -0.3f, 0.5f, sway);
        }
        if (on("SantaHat")) {
            ring(m, vb, 2.02f, 0.24f, 0.36f, 0xFFFFFF, 230);
            for (int i = 0; i < 16; i++) {
                float a = i * 0.3927f, b = a + 0.3927f;
                quad(m, vb, 0xE01020, 230, MathHelper.cos(a) * 0.3f, 2.02f, MathHelper.sin(a) * 0.3f,
                        MathHelper.cos(b) * 0.3f, 2.02f, MathHelper.sin(b) * 0.3f, 0.22f, 2.48f, 0.1f, 0.22f, 2.48f, 0.1f);
            }
            quad(m, vb, 0xFFFFFF, 240, 0.16f, 2.48f, 0.1f, 0.22f, 2.42f, 0.1f, 0.28f, 2.48f, 0.1f, 0.22f, 2.54f, 0.1f);
        }
        if (on("Scarf")) {
            for (int i = 0; i < 16; i++) {
                float a = i * 0.3927f, b = a + 0.3927f;
                int c = i % 2 == 0 ? 0xE01020 : 0xFFFFFF;
                float ax = MathHelper.cos(a) * 0.3f, az = MathHelper.sin(a) * 0.22f;
                float bx = MathHelper.cos(b) * 0.3f, bz = MathHelper.sin(b) * 0.22f;
                quad(m, vb, c, 200, ax, 1.36f, az, bx, 1.36f, bz, bx, 1.48f, bz, ax, 1.48f, az);
            }
            float sway = 0.3f + 0.07f * MathHelper.sin(time / 6);
            quad(m, vb, 0xE01020, 200, 0.05f, 1.4f, 0.22f, 0.2f, 1.4f, 0.22f, 0.24f, 0.8f, sway, 0.08f, 0.8f, sway);
        }
        if (on("Garland")) {
            int[] lamps = {0xFF3030, 0x30FF60, 0x3080FF, 0xFFD030};
            for (int i = 0; i < 24; i++) {
                float a = i * 0.2618f + time / 30;
                float x = MathHelper.cos(a) * 0.75f, z = MathHelper.sin(a) * 0.75f;
                float y = 1.0f + 0.25f * MathHelper.sin(i * 1.57f);
                quad(m, vb, lamps[(i + (int) (time / 8)) % 4], 230, x - 0.04f, y, z, x, y - 0.05f, z, x + 0.04f, y, z, x, y + 0.05f, z);
            }
        }
        if (on("IceCrown")) {
            for (int i = 0; i < 10; i++) {
                float a = i * 0.6283f, b = a + 0.4f, c = a + 0.2f;
                float h = i % 2 == 0 ? 2.36f : 2.22f;
                quad(m, vb, 0x80E0FF, 200, MathHelper.cos(a) * 0.3f, 2.05f, MathHelper.sin(a) * 0.3f,
                        MathHelper.cos(b) * 0.3f, 2.05f, MathHelper.sin(b) * 0.3f,
                        MathHelper.cos(c) * 0.33f, h, MathHelper.sin(c) * 0.33f, MathHelper.cos(c) * 0.33f, h, MathHelper.sin(c) * 0.33f);
            }
        }
        extra(ms, m, vb, time);
        ms.popPose();
    }

    private static void extra(MatrixStack ms, Matrix4f m, IVertexBuilder vb, float time) {
        if (on("ButterflyWings")) wings(ms, vb, time * 1.6f, 0xFF9A30, false);
        if (on("FlameWings")) wings(ms, vb, time * 1.3f, java.awt.Color.HSBtoRGB(0.05f + 0.04f * MathHelper.sin(time / 3), 1f, 1f), true);
        if (on("CrystalWings")) wings(ms, vb, time * 0.5f, 0x60F0FF, true);
        if (on("FairyWings")) wings(ms, vb, time * 2.5f, 0xFF9AE0, false);
        if (on("NeonWings")) wings(ms, vb, time, java.awt.Color.HSBtoRGB(time / 60, 1f, 1f), true);
        if (on("RainbowCape")) cape(m, vb, time, -1);
        else if (on("FireCape")) cape(m, vb, time, 0);
        else if (on("GalaxyCape")) cape(m, vb, time, 1);
        else if (on("IceCape")) cape(m, vb, time, 2);
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 0.17f;
            if (on("CatEars")) quad(m, vb, 0xFF80C0, 220, x - 0.09f, 1.9f, 0, x + 0.09f, 1.9f, 0, x + side * 0.05f, 2.13f, 0, x + side * 0.05f, 2.13f, 0);
            if (on("BunnyEars")) quad(m, vb, 0xFFFFFF, 210, x - 0.06f, 1.9f, 0, x + 0.06f, 1.9f, 0, x + side * 0.09f, 2.42f, 0, x - side * 0.01f, 2.42f, 0);
        }
        if (on("Crown")) {
            ring(m, vb, 2.02f, 0.22f, 0.27f, 0xFFC020, 230);
            for (int i = 0; i < 8; i++) {
                float a = i * 0.7854f, b = a + 0.5f, c = a + 0.25f;
                quad(m, vb, 0xFFD030, 230, MathHelper.cos(a) * 0.27f, 2.02f, MathHelper.sin(a) * 0.27f,
                        MathHelper.cos(b) * 0.27f, 2.02f, MathHelper.sin(b) * 0.27f,
                        MathHelper.cos(c) * 0.3f, 2.2f, MathHelper.sin(c) * 0.3f, MathHelper.cos(c) * 0.3f, 2.2f, MathHelper.sin(c) * 0.3f);
            }
        }
        if (on("Orbit")) {
            for (int i = 0; i < 6; i++) {
                float a = i * 1.0472f + time / 10;
                float x = MathHelper.cos(a) * 0.9f, z = MathHelper.sin(a) * 0.9f;
                int c = java.awt.Color.HSBtoRGB(i / 6f, 0.6f, 1f);
                quad(m, vb, c, 230, x - 0.07f, 1.1f, z, x, 1.0f, z, x + 0.07f, 1.1f, z, x, 1.2f, z);
                quad(m, vb, c, 230, x, 1.1f, z - 0.07f, x, 1.0f, z, x, 1.1f, z + 0.07f, x, 1.2f, z);
            }
        }
        if (on("Katana")) {
            quad(m, vb, 0xD0E8FF, 220, -0.3f, 0.65f, 0.24f, -0.25f, 0.62f, 0.24f, 0.24f, 1.45f, 0.24f, 0.19f, 1.48f, 0.24f);
            quad(m, vb, 0xD02040, 240, 0.19f, 1.48f, 0.25f, 0.24f, 1.45f, 0.25f, 0.38f, 1.69f, 0.25f, 0.33f, 1.72f, 0.25f);
        }
        if (on("Backpack")) {
            quad(m, vb, 0x30A060, 220, -0.2f, 0.85f, 0.3f, 0.2f, 0.85f, 0.3f, 0.2f, 1.35f, 0.3f, -0.2f, 1.35f, 0.3f);
            quad(m, vb, 0x207040, 220, -0.2f, 1.35f, 0.14f, 0.2f, 1.35f, 0.14f, 0.2f, 1.35f, 0.3f, -0.2f, 1.35f, 0.3f);
            for (int side = -1; side <= 1; side += 2) {
                quad(m, vb, 0x207040, 220, side * 0.2f, 0.85f, 0.14f, side * 0.2f, 0.85f, 0.3f, side * 0.2f, 1.35f, 0.3f, side * 0.2f, 1.35f, 0.14f);
            }
        }
        if (on("DoubleHalo")) {
            ring(m, vb, 2.15f + 0.04f * MathHelper.sin(time / 8), 0.2f, 0.26f, 0x60E0FF, 210);
            ring(m, vb, 2.3f - 0.04f * MathHelper.sin(time / 8), 0.3f, 0.34f, 0xFF60C0, 190);
        }
    }

    // плащ из полосок: -1 радуга, 0 огонь, 1 галактика, 2 лёд
    private static void cape(Matrix4f m, IVertexBuilder vb, float time, int kind) {
        for (int i = 0; i < 9; i++) {
            float a = i / 9f, b = (i + 1) / 9f;
            float wave = MathHelper.sin(time / 6 + i * 0.6f);
            float hue = kind == -1 ? a + time / 80 : kind == 0 ? 0.02f + a * 0.12f + 0.02f * wave
                    : kind == 1 ? 0.68f + 0.18f * a + 0.05f * wave : 0.52f + 0.06f * a;
            int c = java.awt.Color.HSBtoRGB(hue, kind == 2 ? 0.35f : 0.9f, 1f);
            float za = 0.18f + a * (0.25f + 0.06f * wave), zb = 0.18f + b * (0.25f + 0.06f * MathHelper.sin(time / 6 + (i + 1) * 0.6f));
            float wa = 0.25f + a * 0.06f, wb = 0.25f + b * 0.06f;
            quad(m, vb, c, 180, -wa, 1.42f - a, za, wa, 1.42f - a, za, wb, 1.42f - b, zb, -wb, 1.42f - b, zb);
        }
    }

    private static boolean on(String name) {
        return WatermarkConfig.on(name);
    }

    private static void wings(MatrixStack ms, IVertexBuilder vb, float time, int color, boolean sharp) {
        float[][] tips = {{0.55f, 0.55f}, {1.15f, 0.75f}, {1.3f, 0.35f}, {1.05f, 0.0f}, {0.75f, -0.3f}, {0.4f, -0.5f}};
        float flap = 25 + 18 * MathHelper.sin(time / 6);
        for (int side = -1; side <= 1; side += 2) {
            ms.pushPose();
            ms.translate(side * 0.08, 1.25, 0.18);
            ms.mulPose(Vector3f.YP.rotationDegrees(-side * flap));
            Matrix4f m = ms.last().pose();
            for (int i = 0; i + 1 < tips.length; i++) {
                float[] a = tips[i], b = tips[i + 1];
                // у демонических крыльев выемки между пальцами
                float k = sharp ? 0.55f : 1.05f;
                float mx = side * (a[0] + b[0]) / 2 * k, my = (a[1] + b[1]) / 2 * k;
                quad(m, vb, color, 170 - i * 15, 0, 0, 0, side * a[0], a[1], 0, mx, my, 0, side * b[0], b[1], 0);
            }
            ms.popPose();
        }
    }

    private static void ring(Matrix4f m, IVertexBuilder vb, float y, float in, float out, int color, int alpha) {
        for (int i = 0; i < 32; i++) {
            float a = i * 0.19635f, b = a + 0.19635f;
            quad(m, vb, color, alpha,
                    MathHelper.cos(a) * in, y, MathHelper.sin(a) * in, MathHelper.cos(a) * out, y, MathHelper.sin(a) * out,
                    MathHelper.cos(b) * out, y, MathHelper.sin(b) * out, MathHelper.cos(b) * in, y, MathHelper.sin(b) * in);
        }
    }

    // четырёхугольник с двух сторон
    private static void quad(Matrix4f m, IVertexBuilder vb, int color, int alpha, float... v) {
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255;
        for (int i = 0; i < 4; i++) vb.vertex(m, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).color(r, g, b, alpha).endVertex();
        for (int i = 3; i >= 0; i--) vb.vertex(m, v[i * 3], v[i * 3 + 1], v[i * 3 + 2]).color(r, g, b, alpha).endVertex();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.isPaused() || ++ticks % 5 != 0) return;
        if (on("Hearts")) spawn(mc, ParticleTypes.HEART);
        if (on("Notes")) spawn(mc, ParticleTypes.NOTE);
        if (on("Flames")) spawn(mc, ParticleTypes.FLAME);
        if (on("Souls")) spawn(mc, ParticleTypes.SOUL_FIRE_FLAME);
        if (on("Portal")) spawn(mc, ParticleTypes.PORTAL);
        if (on("Enchant")) spawn(mc, ParticleTypes.ENCHANT);
        if (on("Snow")) spawn(mc, ParticleTypes.ITEM_SNOWBALL);
    }

    private static void spawn(Minecraft mc, IParticleData type) {
        double a = ticks * 0.3;
        mc.level.addParticle(type, mc.player.getX() + Math.cos(a) * 0.8, mc.player.getY() + 1,
                mc.player.getZ() + Math.sin(a) * 0.8, 0, 0, 0);
    }
}
