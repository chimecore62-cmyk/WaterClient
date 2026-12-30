package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** Косметика видна только тебе, на своём персонаже (F5). */
public class Cosmetics {
    @SubscribeEvent
    public void onPlayer(RenderPlayerEvent.Post e) {
        EntityPlayer p = e.entityPlayer;
        if (p != Minecraft.getMinecraft().thePlayer || p.isInvisible() || p.isPlayerSleeping()) return;
        float pt = e.partialRenderTick;
        double time = p.ticksExisted + pt;
        float d = p.renderYawOffset - p.prevRenderYawOffset;
        while (d < -180) d += 360;
        while (d >= 180) d -= 360;

        GlStateManager.pushMatrix();
        GlStateManager.translate(e.x, e.y, e.z);
        GlStateManager.rotate(180 - (p.prevRenderYawOffset + d * pt), 0, 1, 0);
        if (p.isSneaking()) GlStateManager.translate(0, -0.2, 0);
        Draw.start();

        if (on("AngelWings")) wings(time, 0xDDEEFF, false);
        if (on("DemonWings")) wings(time, 0xFF2030, true);
        if (on("AuroraWings")) wings(time, hsb(0.45 + 0.3 * Math.sin(time / 30), 0.7), false);
        if (on("ButterflyWings")) wings(time * 1.6, 0xFF9A30, false);
        if (on("FlameWings")) wings(time * 1.3, hsb(0.05 + 0.04 * Math.sin(time / 3), 1), true);
        if (on("CrystalWings")) wings(time * 0.5, 0x60F0FF, true);
        if (on("FairyWings")) wings(time * 2.5, 0xFF9AE0, false);
        if (on("NeonWings")) wings(time, hsb(time / 60, 1), true);

        if (on("Halo")) Draw.ring(0, 2.12, 0, 0.22, 0.3, 0xFFD94A, 200);
        if (on("DoubleHalo")) {
            Draw.ring(0, 2.15 + 0.04 * Math.sin(time / 8), 0, 0.2, 0.26, 0x60E0FF, 210);
            Draw.ring(0, 2.3 - 0.04 * Math.sin(time / 8), 0, 0.3, 0.34, 0xFF60C0, 190);
        }
        if (on("Aura")) Draw.ring(0, 0.15 + 0.1 * Math.sin(time / 8), 0, 0.7, 0.85, 0xA06BFF, 150);
        if (on("ChinaHat")) cone(2.25, 1.95, 0.55, -1, time);
        if (on("SantaHat")) {
            Draw.ring(0, 2.02, 0, 0.24, 0.36, 0xFFFFFF, 230);
            cone(2.45, 2.02, 0.3, 0xE01020, time);
        }
        if (on("Crown")) {
            Draw.ring(0, 2.02, 0, 0.22, 0.27, 0xFFC020, 230);
            spikes(8, 0.28, 2.02, 2.2, 0xFFD030);
        }
        if (on("IceCrown")) spikes(10, 0.3, 2.05, 2.32, 0x80E0FF);

        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.17;
            if (on("Horns")) Draw.quad(0xFF3040, 220, x - 0.06, 1.88, 0, x + 0.06, 1.88, 0, x + side * 0.14, 2.18, 0, x + side * 0.14, 2.18, 0);
            if (on("CatEars")) Draw.quad(0xFF80C0, 220, x - 0.09, 1.9, 0, x + 0.09, 1.9, 0, x + side * 0.05, 2.13, 0, x + side * 0.05, 2.13, 0);
            if (on("BunnyEars")) Draw.quad(0xFFFFFF, 210, x - 0.06, 1.9, 0, x + 0.06, 1.9, 0, x + side * 0.09, 2.42, 0, x - side * 0.01, 2.42, 0);
        }
        if (on("Tail")) {
            double px = 0, py = 0.75, pz = 0.15;
            for (int i = 1; i <= 8; i++) {
                double x = Math.sin(time / 6 + i * 0.5) * 0.04 * i, y = 0.75 - i * 0.05, z = 0.15 + i * 0.09;
                Draw.quad(0xC060FF, 210, px, py, pz, x, y, z, x, y + 0.07, z, px, py + 0.07, pz);
                px = x;
                py = y;
                pz = z;
            }
        }
        if (on("RainbowCape")) cape(time, -1);
        else if (on("FireCape")) cape(time, 0);
        else if (on("GalaxyCape")) cape(time, 1);
        else if (on("IceCape")) cape(time, 2);
        else if (on("Cape")) cape(time, 3);

        if (on("Scarf")) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8, b = a + Math.PI / 8;
                double ax = Math.cos(a) * 0.3, az = Math.sin(a) * 0.22, bx = Math.cos(b) * 0.3, bz = Math.sin(b) * 0.22;
                Draw.quad(i % 2 == 0 ? 0xE01020 : 0xFFFFFF, 200, ax, 1.36, az, bx, 1.36, bz, bx, 1.48, bz, ax, 1.48, az);
            }
        }
        if (on("Garland")) {
            int[] lamps = {0xFF3030, 0x30FF60, 0x3080FF, 0xFFD030};
            for (int i = 0; i < 24; i++) {
                double a = i * 0.2618 + time / 30, x = Math.cos(a) * 0.75, z = Math.sin(a) * 0.75, y = 1 + 0.25 * Math.sin(i * 1.57);
                Draw.quad(lamps[(i + (int) (time / 8)) % 4], 230, x - 0.04, y, z, x, y - 0.05, z, x + 0.04, y, z, x, y + 0.05, z);
            }
        }
        if (on("Orbit")) {
            for (int i = 0; i < 6; i++) {
                double a = i * 1.0472 + time / 10, x = Math.cos(a) * 0.9, z = Math.sin(a) * 0.9;
                Draw.quad(hsb(i / 6.0, 0.6), 230, x - 0.07, 1.1, z, x, 1.0, z, x + 0.07, 1.1, z, x, 1.2, z);
            }
        }
        if (on("Katana")) {
            Draw.quad(0xD0E8FF, 220, -0.3, 0.65, 0.24, -0.25, 0.62, 0.24, 0.24, 1.45, 0.24, 0.19, 1.48, 0.24);
            Draw.quad(0xD02040, 240, 0.19, 1.48, 0.25, 0.24, 1.45, 0.25, 0.38, 1.69, 0.25, 0.33, 1.72, 0.25);
        }
        if (on("Backpack")) {
            Draw.quad(0x30A060, 220, -0.2, 0.85, 0.3, 0.2, 0.85, 0.3, 0.2, 1.35, 0.3, -0.2, 1.35, 0.3);
            Draw.quad(0x207040, 220, -0.2, 1.35, 0.14, 0.2, 1.35, 0.14, 0.2, 1.35, 0.3, -0.2, 1.35, 0.3);
        }

        Draw.stop();
        GlStateManager.popMatrix();
    }

    private static boolean on(String n) {
        return Client.on(n);
    }

    private static int hsb(double h, double s) {
        return java.awt.Color.HSBtoRGB((float) h, (float) s, 1f);
    }

    private static void cone(double top, double base, double r, int color, double time) {
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12, b = a + Math.PI / 12;
            int c = color == -1 ? hsb(i / 24.0 + time / 100, 0.7) : color;
            Draw.quad(c, 170, 0, top, 0, Math.cos(a) * r, base, Math.sin(a) * r, Math.cos(b) * r, base, Math.sin(b) * r, 0, top, 0);
        }
    }

    private static void spikes(int n, double r, double base, double top, int color) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n, b = a + 0.4, c = a + 0.2;
            Draw.quad(color, 220, Math.cos(a) * r, base, Math.sin(a) * r, Math.cos(b) * r, base, Math.sin(b) * r,
                    Math.cos(c) * r, top, Math.sin(c) * r, Math.cos(c) * r, top, Math.sin(c) * r);
        }
    }

    private static void wings(double time, int color, boolean sharp) {
        double[][] tips = {{0.55, 0.55}, {1.15, 0.75}, {1.3, 0.35}, {1.05, 0}, {0.75, -0.3}, {0.4, -0.5}};
        float flap = (float) (25 + 18 * Math.sin(time / 6));
        for (int side = -1; side <= 1; side += 2) {
            GlStateManager.pushMatrix();
            GlStateManager.translate(side * 0.08, 1.25, 0.18);
            GlStateManager.rotate(-side * flap, 0, 1, 0);
            for (int i = 0; i + 1 < tips.length; i++) {
                double[] a = tips[i], b = tips[i + 1];
                double k = sharp ? 0.55 : 1.05;
                Draw.quad(color, 170 - i * 15, 0, 0, 0, side * a[0], a[1], 0,
                        side * (a[0] + b[0]) / 2 * k, (a[1] + b[1]) / 2 * k, 0, side * b[0], b[1], 0);
            }
            GlStateManager.popMatrix();
        }
    }

    // -1 радуга, 0 огонь, 1 галактика, 2 лёд, 3 обычный синий
    private static void cape(double time, int kind) {
        for (int i = 0; i < 9; i++) {
            double a = i / 9.0, b = (i + 1) / 9.0, wave = Math.sin(time / 6 + i * 0.6);
            double hue = kind == -1 ? a + time / 80 : kind == 0 ? 0.02 + a * 0.12 : kind == 1 ? 0.68 + 0.18 * a + 0.05 * wave
                    : kind == 2 ? 0.52 + 0.06 * a : 0.62;
            double za = 0.18 + a * (0.25 + 0.06 * wave), zb = 0.18 + b * (0.25 + 0.06 * Math.sin(time / 6 + (i + 1) * 0.6));
            double wa = 0.25 + a * 0.06, wb = 0.25 + b * 0.06;
            Draw.quad(hsb(hue, kind == 2 ? 0.35 : 0.9), 180, -wa, 1.42 - a, za, wa, 1.42 - a, za, wb, 1.42 - b, zb, -wb, 1.42 - b, zb);
        }
    }
}
