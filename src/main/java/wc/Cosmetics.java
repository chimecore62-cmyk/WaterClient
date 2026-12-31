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

        float head = p.rotationYawHead - p.prevRotationYawHead;
        while (head < -180) head += 360;
        while (head >= 180) head -= 360;
        float body = p.prevRenderYawOffset + d * pt;
        float look = p.prevRotationYawHead + head * pt - body;
        float pitch = p.prevRotationPitch + (p.rotationPitch - p.prevRotationPitch) * pt;

        GlStateManager.pushMatrix();
        GlStateManager.translate(e.x, e.y, e.z);
        GlStateManager.rotate(180 - body, 0, 1, 0);
        if (p.isSneaking()) GlStateManager.translate(0, -0.2, 0);

        // объёмные предметы
        start(false);
        Mesh.px = 0;
        Mesh.py = 1.1;
        Mesh.pz = 0.18;
        back(time);
        Cosmetics2.back(time);
        NewYear.back(time);
        Mesh.push();
        GlStateManager.translate(0, 1.41, 0);
        GlStateManager.rotate(-look, 0, 1, 0);
        GlStateManager.rotate(-pitch, 1, 0, 0);
        GlStateManager.translate(0, -1.41, 0);
        Mesh.py = 1.88;
        Mesh.pz = 0;
        hats(time);
        Cosmetics2.hats(time);
        NewYear.hats(time);
        Mesh.pop();
        Mesh.flush();

        // свечение
        start(true);
        if (on("Aura")) Draw.ring(0, 0.15 + 0.1 * Math.sin(time / 8), 0, 0.7 * Mesh.scale, 0.85 * Mesh.scale, Client.color("Aura", 0xA06BFF), 150);
        if (on("Halo")) Draw.ring(0, 2.12, 0, 0.19, 0.34, Client.color("Halo", 0xFFD94A), 90);
        Draw.stop();
        GlStateManager.popMatrix();
    }

    private static void start(boolean glow) {
        Draw.start();
        if (!glow) {
            GlStateManager.depthMask(true);
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        }
    }

    static boolean on(String n) {
        if (!Client.on(n)) return false;
        Mesh.tint = Client.get(n, "color") == 0 ? 0 : Client.color(n, 0xFFFFFF);
        Mesh.scale = Client.pct(n, "size");
        Mesh.speed = Client.pct(n, "speed");
        return true;
    }

    private static int hsb(double h, double s) {
        return java.awt.Color.HSBtoRGB((float) h, (float) s, 1f);
    }

    private static void back(double time) {
        if (on("AngelWings")) feathers(time, 0xFFFFFF, 0xC8D8F0);
        if (on("AuroraWings")) feathers(time, hsb(0.45 + 0.3 * Math.sin(time / 30), 0.6), hsb(0.6 + 0.3 * Math.sin(time / 30), 0.8));
        if (on("DemonWings")) bat(time, 0x8A1020, 0x2A0A10);
        if (on("FlameWings")) feathers(time * 1.3, 0xFFD030, hsb(0.03 + 0.03 * Math.sin(time / 3), 1));
        if (on("CrystalWings")) crystal(time * 0.5);
        if (on("NeonWings")) bat(time, hsb(time / 60, 1), hsb(time / 60 + 0.5, 1));
        if (on("ButterflyWings")) insect(time * 1.6, 0xFF9A30, 0x301808);
        if (on("FairyWings")) insect(time * 2.5, 0xFFB0F0, 0xA060D0);

        if (on("RainbowCape")) cape(time, -1);
        else if (on("FireCape")) cape(time, 0);
        else if (on("GalaxyCape")) cape(time, 1);
        else if (on("IceCape")) cape(time, 2);
        else if (on("Cape")) cape(time, 3);

        if (on("Tail")) {
            double[] last = Mesh.p(0, 0.75, 0.13);
            for (int i = 1; i <= 10; i++) {
                double[] next = Mesh.p(Math.sin(time / 6 + i * 0.45) * 0.03 * i, 0.75 - 0.075 * i + 0.006 * i * i, 0.13 + i * 0.075);
                Mesh.tube(i > 8 ? 0xFFFFFF : 0xC060FF, last, next, 0.04 + 0.04 * Math.sin((i - 1) * 0.3), 0.04 + 0.04 * Math.sin(i * 0.3));
                last = next;
            }
        }
        if (on("Scarf")) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8, b = a + Math.PI / 8;
                Mesh.tube(i % 2 == 0 ? 0xE01020 : 0xF4F4F4, Mesh.p(Math.cos(a) * 0.26, 1.4, Math.sin(a) * 0.17),
                        Mesh.p(Math.cos(b) * 0.26, 1.4, Math.sin(b) * 0.17), 0.065, 0.065);
            }
            double sway = 0.25 + 0.05 * Math.sin(time / 6);
            for (int i = 0; i < 5; i++) {
                Mesh.tube(i % 2 == 0 ? 0xE01020 : 0xF4F4F4, Mesh.p(0.12, 1.38 - i * 0.12, 0.18 + (sway - 0.18) * i / 5),
                        Mesh.p(0.12 + 0.008, 1.38 - (i + 1) * 0.12, 0.18 + (sway - 0.18) * (i + 1) / 5), 0.055, 0.055);
            }
        }
        if (on("Katana")) {
            Mesh.tube(0x202028, Mesh.p(-0.34, 0.6, 0.23), Mesh.p(0.17, 1.4, 0.23), 0.03, 0.035);
            Mesh.tube(0xE0B030, Mesh.p(0.15, 1.37, 0.23), Mesh.p(0.19, 1.43, 0.23), 0.075, 0.075);
            for (int i = 0; i < 6; i++) {
                double a = 0.19 + i * 0.033, b = a + 0.033, ya = 1.43 + i * 0.052, yb = ya + 0.052;
                Mesh.tube(i % 2 == 0 ? 0xD02040 : 0x401018, Mesh.p(a, ya, 0.23), Mesh.p(b, yb, 0.23), 0.03, 0.03);
            }
        }
        if (on("Backpack")) {
            Mesh.box(0x30A060, -0.2, 0.82, 0.13, 0.2, 1.32, 0.34);
            Mesh.box(0x207848, -0.21, 1.22, 0.12, 0.21, 1.37, 0.36);
            Mesh.box(0x3CC070, -0.13, 0.87, 0.34, 0.13, 1.08, 0.4);
            Mesh.box(0xE0B030, -0.03, 1.2, 0.36, 0.03, 1.26, 0.38);
            for (int side = -1; side <= 1; side += 2) Mesh.box(0x185030, side * 0.16 - 0.03, 0.9, -0.15, side * 0.16 + 0.03, 1.4, -0.13);
        }
        if (on("Garland")) {
            int[] lamps = {0xFF3030, 0x30FF60, 0x3080FF, 0xFFD030};
            double[] last = null;
            for (int i = 0; i <= 24; i++) {
                double a = i * Math.PI / 12 + time / 30;
                double[] next = Mesh.p(Math.cos(a) * 0.7, 1 + 0.2 * Math.sin(i * Math.PI / 4), Math.sin(a) * 0.7);
                if (last != null) Mesh.tube(0x204020, last, next, 0.008, 0.008);
                if (i < 24) Mesh.ball(lamps[(i + (int) (time / 8)) % 4], next[0], next[1] - 0.04, next[2], 0.035);
                last = next;
            }
        }
        if (on("Orbit")) {
            for (int i = 0; i < 6; i++) {
                double a = i * Math.PI / 3 + time / 10;
                Mesh.ball(hsb(i / 6.0, 0.6), Math.cos(a) * 0.9, 1.1 + 0.1 * Math.sin(a * 2), Math.sin(a) * 0.9, 0.07);
            }
        }
    }

    // голова: ширина 0.47, макушка на 1.88
    private static void hats(double time) {
        if (on("Halo")) Mesh.torus(0xFFE060, 0, 2.12, 0, 0.26, 0.03);
        if (on("DoubleHalo")) {
            Mesh.torus(0x60E0FF, 0, 2.14 + 0.03 * Math.sin(time / 8), 0, 0.22, 0.022);
            Mesh.torus(0xFF60C0, 0, 2.28 - 0.03 * Math.sin(time / 8), 0, 0.31, 0.022);
        }
        if (on("ChinaHat")) {
            for (int i = 0; i < 24; i++) {
                double a = i * Math.PI / 12, b = a + Math.PI / 12;
                double[] top = Mesh.p(0, 2.2, 0);
                double[] l = Mesh.p(Math.cos(a) * 0.55, 1.9, Math.sin(a) * 0.55), r = Mesh.p(Math.cos(b) * 0.55, 1.9, Math.sin(b) * 0.55);
                int c = hsb(i / 24.0 + time / 100, 0.7);
                Mesh.face(c, top, l, r, top);
                Mesh.tube(c, l, r, 0.015, 0.015);
            }
        }
        if (on("SantaHat")) {
            Mesh.torus(0xF8F8F8, 0, 1.91, 0, 0.27, 0.05);
            double[] a = Mesh.p(0, 1.92, 0), b = Mesh.p(0.02, 2.13, 0.03), c = Mesh.p(0.14, 2.27, 0.1), d = Mesh.p(0.34, 2.19, 0.14);
            Mesh.tube(0xD81828, a, b, 0.27, 0.16);
            Mesh.tube(0xD81828, b, c, 0.16, 0.09);
            Mesh.tube(0xD81828, c, d, 0.09, 0.04);
            Mesh.ball(0xFFFFFF, 0.36, 2.17, 0.14, 0.08);
        }
        if (on("Crown")) {
            for (int i = 0; i < 16; i++) {
                double a = i * Math.PI / 8, b = a + Math.PI / 8;
                Mesh.solid(0xFFC828, ringPart(a, b, 1.89, 0.23, 0.28), ringPart(a, b, 1.99, 0.23, 0.28));
                if (i % 2 == 0) {
                    Mesh.tube(0xFFD840, Mesh.p(Math.cos(a) * 0.255, 1.99, Math.sin(a) * 0.255),
                            Mesh.p(Math.cos(a) * 0.29, 2.14, Math.sin(a) * 0.29), 0.04, 0.006);
                    Mesh.ball(i % 4 == 0 ? 0xE02040 : 0x2070E0, Math.cos(a) * 0.285, 1.94, Math.sin(a) * 0.285, 0.025);
                }
            }
        }
        if (on("IceCrown")) {
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 5, h = i % 2 == 0 ? 2.24 : 2.1;
                Mesh.tube(i % 2 == 0 ? 0xC0F4FF : 0x70C8F0, Mesh.p(Math.cos(a) * 0.25, 1.88, Math.sin(a) * 0.25),
                        Mesh.p(Math.cos(a) * 0.31, h, Math.sin(a) * 0.31), 0.055, 0.003);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            double x = side * 0.15;
            if (on("Horns")) {
                double[] a = Mesh.p(x, 1.86, -0.1), b = Mesh.p(x + side * 0.1, 1.98, -0.12), c = Mesh.p(x + side * 0.11, 2.12, -0.17);
                Mesh.tube(0x801018, a, b, 0.06, 0.04);
                Mesh.tube(0xE03040, b, c, 0.04, 0.004);
            }
            if (on("CatEars")) {
                Mesh.tube(0x403038, Mesh.p(x, 1.88, 0), Mesh.p(x + side * 0.05, 2.09, 0), 0.1, 0.004);
                Mesh.tube(0xFF90C0, Mesh.p(x, 1.89, -0.05), Mesh.p(x + side * 0.04, 2.03, -0.03), 0.055, 0.004);
            }
            if (on("BunnyEars")) {
                double[] a = Mesh.p(x * 0.8, 1.86, 0), b = Mesh.p(x * 1.1, 2.12, 0.01), c = Mesh.p(x * 1.3, 2.38, 0.04);
                Mesh.tube(0xF4F4F4, a, b, 0.045, 0.085);
                Mesh.tube(0xF4F4F4, b, c, 0.085, 0.015);
                Mesh.tube(0xFFA0B8, Mesh.p(x * 0.85, 1.93, -0.05), Mesh.p(x * 1.2, 2.3, -0.04), 0.035, 0.02);
            }
        }
    }

    private static double[][] ringPart(double a, double b, double y, double in, double out) {
        return new double[][]{Mesh.p(Math.cos(a) * in, y, Math.sin(a) * in), Mesh.p(Math.cos(a) * out, y, Math.sin(a) * out),
                Mesh.p(Math.cos(b) * out, y, Math.sin(b) * out), Mesh.p(Math.cos(b) * in, y, Math.sin(b) * in)};
    }

    // пара машущих крыльев: рисуем правое, левое - зеркально
    private static void flap(int side, double time) {
        Mesh.push();
        time *= Mesh.speed;
        Mesh.px = 0;
        Mesh.py = 0;
        Mesh.pz = 0;
        GlStateManager.translate(side * 0.09, 1.25, 0.2);
        GlStateManager.rotate((float) (-side * (28 + 20 * Math.sin(time / 6))), 0, 1, 0);
        GlStateManager.scale(side, 1, 1);
    }

    private static void feathers(double time, int light, int dark) {
        for (int side = -1; side <= 1; side += 2) {
            flap(side, time);
            double[] a = Mesh.p(0, 0, 0), b = Mesh.p(0.45, 0.45, 0), c = Mesh.p(1.1, 0.4, 0);
            Mesh.tube(light, a, b, 0.07, 0.055);
            Mesh.tube(light, b, c, 0.055, 0.02);
            for (int row = 0; row < 2; row++) {
                for (int i = 0; i < 10; i++) {
                    double k = i / 9.0;
                    double x = k < 0.4 ? k / 0.4 * 0.45 : 0.45 + (k - 0.4) / 0.6 * 0.65;
                    double y = k < 0.4 ? k / 0.4 * 0.45 : 0.45 - (k - 0.4) / 0.6 * 0.05;
                    double len = (row == 0 ? 0.35 + 0.5 * k : 0.2 + 0.2 * k), ang = -1.55 + 1.15 * k;
                    double ex = x + Math.cos(ang) * len, ey = y + Math.sin(ang) * len, w = 0.065;
                    double nx = -Math.sin(ang) * w, ny = Math.cos(ang) * w;
                    Mesh.slab(row == 0 ? (i % 2 == 0 ? dark : light) : light, row * 0.035 + i * 0.002, 0.02,
                            x + nx, y + ny, x + (ex - x) * 0.75 + nx, y + (ey - y) * 0.75 + ny, ex, ey,
                            x + (ex - x) * 0.75 - nx, y + (ey - y) * 0.75 - ny, x - nx, y - ny);
                }
            }
            Mesh.pop();
            Mesh.py = 1.1;
            Mesh.pz = 0.18;
        }
    }

    private static void bat(double time, int skin, int bone) {
        double[][] tips = {{1.2, 0.75}, {1.25, 0.15}, {0.9, -0.3}, {0.5, -0.5}, {0.05, -0.3}};
        for (int side = -1; side <= 1; side += 2) {
            flap(side, time);
            double[] root = Mesh.p(0, 0, 0), elbow = Mesh.p(0.45, 0.5, 0);
            Mesh.tube(bone, root, elbow, 0.06, 0.045);
            Mesh.tube(bone, elbow, Mesh.p(0.52, 0.68, 0), 0.04, 0.003);
            for (int i = 0; i < tips.length - 1; i++) {
                double[] a = tips[i], b = tips[i + 1];
                Mesh.tube(bone, elbow, Mesh.p(a[0], a[1], 0), 0.035, 0.008);
                Mesh.slab(skin, 0, 0.012, 0.45, 0.5, a[0], a[1], (a[0] + b[0]) / 2 * 0.82, (a[1] + b[1]) / 2 * 0.82 + 0.05, b[0], b[1]);
            }
            Mesh.slab(skin, 0, 0.012, 0, 0, 0.45, 0.5, 0.05, -0.3, 0, -0.1);
            Mesh.pop();
            Mesh.py = 1.1;
            Mesh.pz = 0.18;
        }
    }

    private static void crystal(double time) {
        for (int side = -1; side <= 1; side += 2) {
            flap(side, time);
            for (int i = 0; i < 6; i++) {
                double ang = 0.9 - i * 0.38, len = 1.15 - Math.abs(i - 1.5) * 0.13;
                double[] a = Mesh.p(Math.cos(ang) * 0.18, Math.sin(ang) * 0.18, 0);
                double[] m = Mesh.p(Math.cos(ang) * len * 0.7, Math.sin(ang) * len * 0.7, 0);
                double[] b = Mesh.p(Math.cos(ang) * len, Math.sin(ang) * len, 0);
                int c = i % 2 == 0 ? 0x70F0FF : 0xB090FF;
                Mesh.tube(c, a, m, 0.01, 0.07);
                Mesh.tube(c, m, b, 0.07, 0.003);
            }
            Mesh.pop();
            Mesh.py = 1.1;
            Mesh.pz = 0.18;
        }
    }

    private static void insect(double time, int color, int edge) {
        double[][] shapes = {{0, 0.02, 0.25, 0.5, 0.7, 0.75, 1.1, 0.65, 1.05, 0.3, 0.6, 0.05},
                {0, -0.02, 0.55, -0.05, 0.8, -0.3, 0.65, -0.6, 0.35, -0.6, 0.1, -0.3}};
        for (int side = -1; side <= 1; side += 2) {
            flap(side, time);
            for (double[] s : shapes) {
                double[] inner = new double[s.length];
                double cx = 0, cy = 0;
                for (int i = 0; i < s.length; i += 2) {
                    cx += s[i] / 6;
                    cy += s[i + 1] / 6;
                }
                for (int i = 0; i < s.length; i += 2) {
                    inner[i] = cx + (s[i] - cx) * 0.7;
                    inner[i + 1] = cy + (s[i + 1] - cy) * 0.7;
                }
                Mesh.slab(color, 0, 0.026, inner);
                for (int i = 0; i < s.length; i += 2) {
                    int j = (i + 2) % s.length;
                    Mesh.slab(edge, 0, 0.022, s[i], s[i + 1], s[j], s[j + 1], inner[j], inner[j + 1], inner[i], inner[i + 1]);
                }
                Mesh.ball(0xFFFFFF, cx, cy, 0.02, 0.04);
            }
            Mesh.pop();
            Mesh.py = 1.1;
            Mesh.pz = 0.18;
        }
    }

    // -1 радуга, 0 огонь, 1 галактика, 2 лёд, 3 обычный синий
    private static void cape(double time, int kind) {
        for (int i = 0; i < 10; i++) {
            double a = i / 10.0, b = (i + 1) / 10.0;
            double wave = Math.sin(time / 6 + i * 0.6);
            double hue = kind == -1 ? a + time / 80 : kind == 0 ? 0.02 + a * 0.12 : kind == 1 ? 0.68 + 0.18 * a + 0.05 * wave
                    : kind == 2 ? 0.52 + 0.06 * a : 0.62;
            double za = 0.17 + a * (0.24 + 0.05 * wave), zb = 0.17 + b * (0.24 + 0.05 * Math.sin(time / 6 + (i + 1) * 0.6));
            double wa = 0.25 + a * 0.07, wb = 0.25 + b * 0.07;
            Mesh.solid(hsb(hue, kind == 2 ? 0.35 : 0.9),
                    new double[][]{Mesh.p(-wa, 1.42 - a, za), Mesh.p(wa, 1.42 - a, za), Mesh.p(wa, 1.42 - a, za + 0.035), Mesh.p(-wa, 1.42 - a, za + 0.035)},
                    new double[][]{Mesh.p(-wb, 1.42 - b, zb), Mesh.p(wb, 1.42 - b, zb), Mesh.p(wb, 1.42 - b, zb + 0.035), Mesh.p(-wb, 1.42 - b, zb + 0.035)});
        }
    }
}
