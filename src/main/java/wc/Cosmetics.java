package wc;

import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

/** 3D-косметика на своём персонаже: крутится и машет сама. */
final class Cosmetics {
    private static double x, y, z, sin, cos;

    // точка относительно тела: вбок (вправо), вверх, вперёд
    private static double[] at(double side, double up, double front) {
        return new double[]{x - cos * side - sin * front, y + up, z - sin * side + cos * front};
    }

    private static void tri(double[] a, int ac, double[] b, int bc, double[] c, int cc) {
        Draw3D.tri(a[0], a[1], a[2], ac, b[0], b[1], b[2], bc, c[0], c[1], c[2], cc);
    }

    private static void line(double[] a, double[] b, double w, int ac, int bc) {
        Draw3D.line(a[0], a[1], a[2], b[0], b[1], b[2], w, ac, bc);
    }

    /** Усечённый конус вокруг головы: шляпы. */
    private static void cone(double y0, double y1, double r0, double r1, int c) {
        for (int i = 0; i < 20; i++) {
            double a = i * Math.PI / 10, b = a + Math.PI / 10;
            int shade = Draw3D.shade(c, (float) (0.8 + Math.sin(a) * 0.2));
            Draw3D.quad(new double[]{x + Math.cos(a) * r0, y0, z + Math.sin(a) * r0}, new double[]{x + Math.cos(b) * r0, y0, z + Math.sin(b) * r0},
                    new double[]{x + Math.cos(b) * r1, y1, z + Math.sin(b) * r1}, new double[]{x + Math.cos(a) * r1, y1, z + Math.sin(a) * r1},
                    shade, shade, shade, shade);
        }
    }

    private static void sword(double[] base, double[] tip, int c) {
        double gx = base[0] + (tip[0] - base[0]) * 0.28, gy = base[1] + (tip[1] - base[1]) * 0.28, gz = base[2] + (tip[2] - base[2]) * 0.28;
        Draw3D.line(base[0], base[1], base[2], gx, gy, gz, 0.05, 0xFF5A3A20, 0xFF8A5A30);
        Draw3D.line(gx, gy, gz, tip[0], tip[1], tip[2], 0.09, c, Draw3D.argb(c, 0.6f));
        Draw3D.line(gx, gy, gz, tip[0], tip[1], tip[2], 0.025, 0xFFFFFFFF, 0xFFFFFFFF);
        Draw3D.gem(gx, gy, gz, 0.05, 0.05, 0, 0xFFFFC83D);
    }

    static void draw(ClientPlayerEntity p, float pt, long now) {
        x = MathHelper.lerp(pt, p.xo, p.getX());
        y = MathHelper.lerp(pt, p.yo, p.getY());
        z = MathHelper.lerp(pt, p.zo, p.getZ());
        double yaw = Math.toRadians(MathHelper.rotLerp(pt, p.yBodyRotO, p.yBodyRot));
        sin = Math.sin(yaw);
        cos = Math.cos(yaw);
        double time = now / 1000.0;
        double duck = p.isCrouching() ? -0.25 : 0;
        double head = p.isCrouching() ? 1.62 : 1.95;
        double speed = Math.min(1, Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 4);

        if (Module.WINGS.on()) wings(time, duck, p.isOnGround());
        if (Module.CAPE.on() && Module.CAPE_ART.get() == 0) cape(time, duck, speed);
        if (Module.HAT.on()) hat(head, time);
        if (Module.HALO.on()) {
            int c = Draw3D.color(Module.HALO_COLOR, 0);
            double h = head + (Module.HAT.on() ? 0.45 : 0.18) + Math.sin(time * 2) * 0.04;
            Draw3D.ring(x, y + h, z, 0.24, 0.34, c, c, 28);
            Draw3D.ring(x, y + h, z, 0.34, 0.46, Draw3D.argb(c, 0.5f), Draw3D.argb(c, 0), 28);
            for (int i = 0; i < 4; i++) {
                double a = time * 2.5 + i * Math.PI / 2;
                Draw3D.sprite(Draw3D.STAR, x + Math.cos(a) * 0.3, y + h + 0.02, z + Math.sin(a) * 0.3, 0.05, time * 3, 0xFFFFFFFF);
            }
        }
        if (Module.CROWN.on()) {
            int c = Draw3D.color(Module.CROWN_COLOR, 0);
            for (int i = 0; i < 10; i++) {
                double a = time * 0.6 + i * Math.PI / 5, b = a + Math.PI / 5, m = (a + b) / 2, r = 0.29, h = y + head;
                Draw3D.quad(new double[]{x + Math.cos(a) * r, h, z + Math.sin(a) * r}, new double[]{x + Math.cos(b) * r, h, z + Math.sin(b) * r},
                        new double[]{x + Math.cos(b) * r, h + 0.1, z + Math.sin(b) * r}, new double[]{x + Math.cos(a) * r, h + 0.1, z + Math.sin(a) * r},
                        Draw3D.shade(c, 0.7f), Draw3D.shade(c, 0.7f), c, c);
                Draw3D.tri(x + Math.cos(a) * r, h + 0.1, z + Math.sin(a) * r, c, x + Math.cos(b) * r, h + 0.1, z + Math.sin(b) * r, c,
                        x + Math.cos(m) * r, h + 0.25, z + Math.sin(m) * r, Draw3D.shade(c, 1.4f));
                if (i % 2 == 0) Draw3D.gem(x + Math.cos(m) * (r + 0.01), h + 0.05, z + Math.sin(m) * (r + 0.01), 0.03, 0.04, time, 0xFFFF3355);
            }
        }
        // дальше то, что поворачивается вместе с головой
        double bodySin = sin, bodyCos = cos;
        double look = Math.toRadians(MathHelper.rotLerp(pt, p.yHeadRotO, p.yHeadRot));
        sin = Math.sin(look);
        cos = Math.cos(look);
        if (Module.PHONES.on()) {
            int c = Draw3D.color(Module.PHONES_COLOR, 0);
            for (int side = -1; side <= 1; side += 2) {
                double[] ear = at(side * 0.29, head - 0.24, 0);
                Draw3D.cube(ear[0], ear[1], ear[2], 0.08, look, c);
                line(ear, at(side * 0.24, head + 0.02, 0), 0.05, c, c);
                line(at(side * 0.24, head + 0.02, 0), at(0, head + 0.07, 0), 0.05, c, c);
            }
        }
        if (Module.GLASSES.on()) {
            int c = Draw3D.color(Module.GLASS_COLOR, 0), lens = Draw3D.argb(c, 0.6f);
            for (int side = -1; side <= 1; side += 2) {
                double[] a = at(side * 0.03, head - 0.17, 0.27), b = at(side * 0.19, head - 0.17, 0.27);
                double[] d = at(side * 0.03, head - 0.27, 0.27), e = at(side * 0.19, head - 0.27, 0.27);
                Draw3D.quad(a, b, e, d, lens, lens, lens, lens);
                line(a, b, 0.018, c, c);
                line(b, e, 0.018, c, c);
                line(e, d, 0.018, c, c);
                line(d, a, 0.018, c, c);
                line(b, at(side * 0.26, head - 0.18, 0), 0.018, c, c);
            }
            line(at(-0.03, head - 0.2, 0.27), at(0.03, head - 0.2, 0.27), 0.018, c, c);
        }
        if (Module.HORNS.on()) {
            int c = Draw3D.color(Module.HORN_COLOR, 0);
            for (int side = -1; side <= 1; side += 2) {
                double[] a = at(side * 0.2, head - 0.08, 0.05), b = at(side * 0.33, head + 0.12, 0.08), tip = at(side * 0.28, head + 0.34, 0.12);
                line(a, b, 0.12, Draw3D.shade(c, 0.5f), c);
                line(b, tip, 0.07, c, Draw3D.shade(c, 1.4f));
            }
        }
        if (Module.SANTA.on()) {
            double h = y + head - 0.05;
            cone(h, h + 0.09, 0.32, 0.31, 0xFFF4F4FA);
            cone(h + 0.09, h + 0.34, 0.28, 0.13, 0xFFD8202F);
            double[] bend = at(0.1, head + 0.43, -0.16), tip = at(0.24, head + 0.22 + Math.sin(time * 3) * 0.03, -0.36);
            line(at(0, head + 0.27, 0), bend, 0.22, 0xFFD8202F, 0xFFC01828);
            line(bend, tip, 0.12, 0xFFC01828, 0xFFD8202F);
            Draw3D.sprite(Draw3D.DOT, tip[0], tip[1], tip[2], 0.09, 0, 0xFFFFFFFF);
        }
        if (Module.TOPHAT.on()) {
            int c = Draw3D.color(Module.TOPHAT_COLOR, 0);
            double h = y + head - 0.02;
            Draw3D.ring(x, h, z, 0.2, 0.44, Draw3D.shade(c, 0.5f), Draw3D.shade(c, 0.7f), 24);
            cone(h, h + 0.42, 0.25, 0.27, Draw3D.shade(c, 0.6f));
            cone(h + 0.06, h + 0.13, 0.262, 0.265, 0xFFFFFFFF);
            Draw3D.ring(x, h + 0.42, z, 0, 0.27, c, Draw3D.shade(c, 0.8f), 24);
        }
        if (Module.WIZARD.on()) {
            int c = Draw3D.color(Module.WIZARD_COLOR, 0);
            double h = y + head - 0.03;
            Draw3D.ring(x, h, z, 0.2, 0.55, Draw3D.shade(c, 0.6f), Draw3D.shade(c, 0.45f), 24);
            cone(h, h + 0.4, 0.3, 0.14, Draw3D.shade(c, 0.75f));
            cone(h + 0.4, h + 0.7, 0.14, 0.01, c);
            for (int i = 0; i < 5; i++) {
                double a = time * 1.2 + i * 1.257;
                Draw3D.sprite(Draw3D.STAR, x + Math.cos(a) * 0.42, h + 0.2 + i * 0.1, z + Math.sin(a) * 0.42, 0.055, time * 2 + i, 0xFFFFE27A);
            }
        }
        if (Module.EARS.on()) {
            int c = Draw3D.color(Module.EARS_COLOR, 0);
            boolean bunny = Module.EARS_TYPE.get() == 1;
            for (int side = -1; side <= 1; side += 2) {
                double twitch = (now + (side > 0 ? 900 : 0)) % 4000 < 200 ? 0.06 : 0;
                double height = bunny ? 0.5 : 0.22, width = bunny ? 0.07 : 0.09;
                double[] a = at(side * (0.18 - width), head - 0.06, 0), b = at(side * (0.18 + width), head - 0.1, 0);
                double[] tip = at(side * (0.2 + twitch + (bunny ? 0.06 : 0.04)), head + height - twitch, bunny ? -0.08 : 0);
                tri(a, c, b, Draw3D.shade(c, 0.7f), tip, c);
                double[] ia = at(side * (0.18 - width * 0.5), head - 0.04, 0.012), ib = at(side * (0.18 + width * 0.5), head - 0.06, 0.012);
                double[] it = at(side * (0.2 + twitch + (bunny ? 0.05 : 0.03)), head + height * 0.75 - twitch, bunny ? -0.06 : 0.012);
                tri(ia, 0xFFFF9BB8, ib, 0xFFFF9BB8, it, 0xFFFFC4D6);
            }
        }
        sin = bodySin;
        cos = bodyCos;
        if (Module.TAIL.on()) {
            int c = Draw3D.color(Module.TAIL_COLOR, 0);
            double[] last = at(0, 0.72 + duck, -0.18);
            for (int i = 1; i <= 8; i++) {
                double t = i / 8.0;
                double[] next = at(Math.sin(time * 3 - t * 2.5) * 0.25 * t, 0.72 + duck - 0.3 * Math.sin(t * Math.PI) + t * t * (0.35 + speed * 0.3), -0.18 - t * 0.75);
                double thick = 0.08 + Math.sin(t * Math.PI * 0.85) * 0.16;
                int color = i > 6 ? 0xFFFFFFFF : Draw3D.shade(c, i % 2 == 0 ? 0.85f : 1f);
                line(last, next, thick, color, color);
                Draw3D.sprite(Draw3D.DOT, next[0], next[1], next[2], thick / 2, 0, color);
                last = next;
            }
        }
        if (Module.SWORDS.on()) {
            int c = Draw3D.color(Module.SWORDS_COLOR, 0);
            for (int i = 0; i < 6; i++) {
                double side = (i < 3 ? -1 : 1), n = i % 3, bob = Math.sin(time * 2 + i) * 0.05;
                sword(at(side * (0.35 + n * 0.16), 1.25 + duck + n * 0.22 + bob, -0.4),
                        at(side * (0.8 + n * 0.3), 1.65 + duck + n * 0.12 + bob, -0.48), c);
            }
        }
        if (Module.BALLOON.on()) {
            int c = Draw3D.color(Module.BALLOON_COLOR, 0);
            double[] hand = at(0.38, 0.75 + duck, 0.05), top = at(0.75 + Math.sin(time * 0.9) * 0.12, 2.5 + Math.sin(time * 1.4) * 0.1, -0.35 - speed * 0.6);
            line(hand, top, 0.012, 0xFFE0E0E8, 0xFFE0E0E8);
            for (int i = 0; i < 6; i++) {
                double v0 = -Math.PI / 2 + i * Math.PI / 6, v1 = v0 + Math.PI / 6, cy = top[1] + 0.3;
                double r0 = Math.cos(v0) * 0.24, r1 = Math.cos(v1) * 0.24, h0 = cy + Math.sin(v0) * 0.3, h1 = cy + Math.sin(v1) * 0.3;
                for (int j = 0; j < 14; j++) {
                    double a = j * Math.PI / 7, b = a + Math.PI / 7;
                    int color = Draw3D.shade(c, (float) (0.55 + i * 0.12 + Math.sin(a) * 0.12));
                    Draw3D.quad(new double[]{top[0] + Math.cos(a) * r0, h0, top[2] + Math.sin(a) * r0}, new double[]{top[0] + Math.cos(b) * r0, h0, top[2] + Math.sin(b) * r0},
                            new double[]{top[0] + Math.cos(b) * r1, h1, top[2] + Math.sin(b) * r1}, new double[]{top[0] + Math.cos(a) * r1, h1, top[2] + Math.sin(a) * r1},
                            color, color, color, color);
                }
            }
        }
        if (Module.DRAGON.on()) {
            int c = Draw3D.color(Module.DRAGON_COLOR, 0);
            double a = time * 1.1, flap = Math.sin(time * 10) * 0.18;
            double[] last = null;
            for (int i = 0; i < 9; i++) {
                double t = a - i * 0.13;
                double[] seg = {x + Math.cos(t) * 1.35, y + 1.7 + Math.sin(t * 2.5) * 0.25, z + Math.sin(t) * 1.35};
                Draw3D.cube(seg[0], seg[1], seg[2], 0.11 - i * 0.01, t, Draw3D.shade(c, i % 2 == 0 ? 1f : 0.75f));
                if (i == 0) {
                    double fx = -Math.sin(t), fz = Math.cos(t);
                    Draw3D.cube(seg[0] + fx * 0.14, seg[1] + 0.05, seg[2] + fz * 0.14, 0.09, t, c);
                    for (int side = -1; side <= 1; side += 2) {
                        double ex = Math.cos(t) * side * 0.06, ez = Math.sin(t) * side * 0.06;
                        Draw3D.cube(seg[0] + fx * 0.23 + ex, seg[1] + 0.09, seg[2] + fz * 0.23 + ez, 0.022, t, 0xFFFFE030);
                    }
                }
                if (i == 2 && last != null) {
                    for (int side = -1; side <= 1; side += 2) {
                        double ox = Math.cos(t) * side, oz = Math.sin(t) * side;
                        Draw3D.tri(seg[0], seg[1], seg[2], c, seg[0] + ox * 0.55, seg[1] + flap + 0.12, seg[2] + oz * 0.55, Draw3D.argb(c, 0.75f),
                                last[0], last[1], last[2], c);
                        Draw3D.tri(seg[0], seg[1], seg[2], c, seg[0] + ox * 0.55, seg[1] + flap + 0.12, seg[2] + oz * 0.55, Draw3D.argb(c, 0.75f),
                                seg[0] + ox * 0.3 + Math.sin(t) * 0.25, seg[1] + flap * 0.5 - 0.05, seg[2] + oz * 0.3 - Math.cos(t) * 0.25, Draw3D.argb(c, 0.5f));
                    }
                }
                last = seg;
            }
        }
        if (Module.SNOWMAN.on()) {
            double hop = Math.abs(Math.sin(time * 4)) * (0.06 + speed * 0.25);
            double[] s = at(-0.9, hop, -0.1);
            Draw3D.cube(s[0], s[1] + 0.18, s[2], 0.18, yaw, 0xFFF4F6FF);
            Draw3D.cube(s[0], s[1] + 0.48, s[2], 0.13, yaw, 0xFFF4F6FF);
            Draw3D.cube(s[0], s[1] + 0.69, s[2], 0.09, yaw, 0xFFF4F6FF);
            Draw3D.cube(s[0], s[1] + 0.81, s[2], 0.07, yaw, 0xFF20202A);
            double fx = -Math.sin(yaw), fz = Math.cos(yaw), sx = Math.cos(yaw), sz = Math.sin(yaw);
            Draw3D.line(s[0] + fx * 0.09, s[1] + 0.68, s[2] + fz * 0.09, s[0] + fx * 0.24, s[1] + 0.66, s[2] + fz * 0.24, 0.04, 0xFFFF8A20, 0xFFFF8A20);
            for (int side = -1; side <= 1; side += 2) {
                Draw3D.cube(s[0] + fx * 0.095 + sx * side * 0.035, s[1] + 0.72, s[2] + fz * 0.095 + sz * side * 0.035, 0.014, yaw, 0xFF101018);
                Draw3D.line(s[0] + sx * side * 0.12, s[1] + 0.5, s[2] + sz * side * 0.12, s[0] + sx * side * 0.34, s[1] + 0.62 + Math.sin(time * 5) * 0.05,
                        s[2] + sz * side * 0.34, 0.025, 0xFF6A4020, 0xFF6A4020);
            }
        }
        if (Module.KATANA.on()) {
            int c = Draw3D.color(Module.KATANA_COLOR, 0);
            double[] end = at(-0.42, 0.65 + duck, -0.24), guard = at(0.2, 1.4 + duck, -0.24), grip = at(0.4, 1.66 + duck, -0.24);
            line(end, guard, 0.09, Draw3D.shade(c, 0.6f), c);
            line(end, guard, 0.03, 0xFFFFFFFF, 0xFFFFFFFF);
            line(at(0.13, 1.46 + duck, -0.24), at(0.27, 1.34 + duck, -0.24), 0.05, 0xFFFFC83D, 0xFFFFC83D);
            line(guard, grip, 0.07, 0xFF1A1420, 0xFF3A2A44);
        }
        if (Module.SCARF.on()) {
            int c = Draw3D.color(Module.SCARF_COLOR, 0);
            Draw3D.ring(x, y + 1.42 + duck, z, 0.2, 0.33, c, Draw3D.shade(c, 0.7f), 20);
            double[] last = at(0.14, 1.42 + duck, -0.24);
            for (int i = 1; i <= 7; i++) {
                double t = i / 7.0;
                double[] next = at(0.14 + Math.sin(time * 5 - i * 0.8) * 0.08 * t, 1.42 + duck - t * (0.5 - speed * 0.4), -0.24 - t * (0.15 + speed * 0.7));
                line(last, next, 0.16, Draw3D.shade(c, i % 2 == 0 ? 0.7f : 1f), Draw3D.shade(c, i % 2 == 0 ? 1f : 0.7f));
                last = next;
            }
        }
        if (Module.JETPACK.on()) {
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 2; i++) {
                    double[] tank = at(side * 0.14, 0.95 + duck + i * 0.2, -0.27);
                    Draw3D.cube(tank[0], tank[1], tank[2], 0.1, yaw, 0xFF6A7280);
                }
                if (!p.isOnGround()) {
                    for (int i = 0; i < 7; i++) {
                        double t = (time * 4 + i / 7.0) % 1.0;
                        double[] f = at(side * 0.14, 0.82 + duck - t * 0.6, -0.27);
                        Draw3D.sprite(Draw3D.DOT, f[0], f[1], f[2], 0.09 * (1 - t), 0, Draw3D.argb(t < 0.4 ? 0xFFFFE070 : 0xFFFF6A20, (float) (1 - t)));
                    }
                }
            }
        }
        if (Module.BUTTERFLIES.on()) {
            for (int i = 0; i < 4; i++) {
                int c = Draw3D.color(Module.FLY_COLOR, i / 4f);
                double a = time * (0.9 + i * 0.15) + i * 1.57;
                double bx = x + Math.cos(a) * (0.9 + i * 0.12), bz = z + Math.sin(a) * (0.9 + i * 0.12);
                double by = y + 0.9 + i * 0.3 + Math.sin(time * 2 + i) * 0.25, flap = Math.abs(Math.sin(time * 14 + i));
                double fx = -Math.sin(a), fz = Math.cos(a), sx = Math.cos(a), sz = Math.sin(a);
                for (int side = -1; side <= 1; side += 2) {
                    double wx = bx + sx * side * 0.16 * (1 - flap * 0.7), wz = bz + sz * side * 0.16 * (1 - flap * 0.7), wy = by + flap * 0.12;
                    Draw3D.tri(bx, by, bz, Draw3D.shade(c, 0.6f), wx + fx * 0.12, wy + 0.03, wz + fz * 0.12, c, wx - fx * 0.02, wy, wz - fz * 0.02, c);
                    Draw3D.tri(bx, by, bz, Draw3D.shade(c, 0.6f), wx - fx * 0.03, wy, wz - fz * 0.03, c, wx - fx * 0.11, wy - 0.02, wz - fz * 0.11, Draw3D.shade(c, 1.3f));
                }
            }
        }
        if (Module.ORBIT.on()) {
            for (int i = 0; i < 6; i++) {
                double a = time * 1.8 + i * Math.PI / 3;
                Draw3D.cube(x + Math.cos(a) * 1.0, y + 1.0 + Math.sin(a * 2) * 0.35, z + Math.sin(a) * 1.0, 0.07, a * 3,
                        Draw3D.color(Module.ORBIT_COLOR, i / 6f));
            }
        }
        if (Module.AURA.on()) {
            for (int i = 0; i < 3; i++) {
                double t = (time * 0.5 + i / 3.0) % 1.0;
                int c = Draw3D.color(Module.AURA_COLOR, i / 3f);
                float a = (float) Math.sin(t * Math.PI);
                Draw3D.ring(x, y + t * 2.1, z, 0.62, 0.68, Draw3D.argb(c, a), Draw3D.argb(c, a), 36);
                Draw3D.ring(x, y + t * 2.1, z, 0.68, 0.85, Draw3D.argb(c, a * 0.4f), Draw3D.argb(c, 0), 36);
            }
        }
        if (Module.GHOSTS.on()) {
            for (int g = 0; g < 3; g++) {
                int c = Draw3D.color(Module.GHOST_COLOR, g / 3f);
                for (int i = 0; i < 16; i++) {
                    double t = time * 2.4 - i * 0.09 + g * Math.PI * 2 / 3;
                    float fade = 1 - i / 16f;
                    Draw3D.sprite(Draw3D.DOT, x + Math.cos(t) * 0.75, y + 1.0 + Math.sin(t * 1.3 + g) * 0.65, z + Math.sin(t) * 0.75,
                            0.11 * fade, 0, Draw3D.argb(c, fade * 0.8f));
                }
            }
        }
        if (Module.PET.on()) {
            double[] pos = at(0.85, 1.55 + Math.sin(time * 2.2) * 0.12, -0.25);
            int c = Draw3D.color(Module.PET_COLOR, 0);
            Draw3D.cube(pos[0], pos[1], pos[2], 0.16, yaw, c);
            boolean blink = now % 3500 < 150;
            for (int side = -1; side <= 1; side += 2) {
                double ex = pos[0] - cos * side * 0.065 - sin * 0.165, ez = pos[2] - sin * side * 0.065 + cos * 0.165;
                Draw3D.cube(ex, pos[1] + 0.03, ez, blink ? 0.008 : 0.028, yaw, 0xFF101018);
            }
            Draw3D.ring(pos[0], pos[1] + 0.27, pos[2], 0.07, 0.11, 0xFFFFE27A, 0xFFFFE27A, 16);
        }
    }

    private static void wings(double time, double duck, boolean ground) {
        int type = Module.WING_TYPE.get(), c = Draw3D.color(Module.WING_COLOR, 0);
        double flap = Math.sin(time * (ground ? 2.6 : 9)) * (ground ? 0.28 : 0.55) + 0.55;
        // контур крыла: (от спины, вверх)
        double[][][] shapes = {
                {{0, 0}, {0.35, 0.45}, {0.85, 0.75}, {1.35, 0.7}, {1.25, 0.35}, {1.05, 0.15}, {0.95, -0.15}, {0.65, -0.2}, {0.55, -0.5}, {0.2, -0.35}},
                {{0, 0}, {0.45, 0.55}, {1.45, 0.85}, {1.2, 0.25}, {1.3, -0.35}, {0.8, -0.05}, {0.75, -0.55}, {0.4, -0.15}, {0.2, -0.4}},
                {{0, 0}, {0.35, 0.6}, {0.9, 0.9}, {1.2, 0.6}, {0.95, 0.15}, {0.5, 0}, {0.9, -0.25}, {0.8, -0.65}, {0.4, -0.6}},
                {{0, 0}, {0.5, 0.35}, {1.5, 0.6}, {0.8, 0.15}, {1.35, 0}, {0.6, -0.1}, {1.0, -0.45}, {0.35, -0.25}}};
        double[][] shape = shapes[type];
        for (int side = -1; side <= 1; side += 2) {
            double[][] p = new double[shape.length][];
            for (int i = 0; i < shape.length; i++) {
                double out = shape[i][0], bend = flap * (0.5 + out * 0.5);
                p[i] = at(side * (0.08 + out * Math.cos(bend)), 1.25 + duck + shape[i][1], -0.22 - out * Math.sin(bend) * 0.8);
            }
            int inner = Draw3D.argb(type == 1 ? Draw3D.shade(c, 0.4f) : c, type == 3 ? 0.9f : 0.95f);
            int outer = Draw3D.argb(type == 0 ? 0xFFFFFFFF : c, type == 3 ? 0.15f : type == 2 ? 0.55f : 0.8f);
            for (int i = 1; i + 1 < p.length; i++) tri(p[0], inner, p[i], outer, p[i + 1], outer);
            int edge = type == 1 ? c : type == 2 ? 0xFF18101C : 0xFFFFFFFF;
            for (int i = 0; i < p.length; i++) line(p[i], p[(i + 1) % p.length], type == 2 ? 0.05 : 0.03, edge, edge);
            if (type == 1 || type == 2) for (int i = 2; i < p.length - 1; i += 2) line(p[0], p[i], 0.025, edge, Draw3D.argb(edge, 0.4f));
        }
    }

    private static void cape(double time, double duck, double speed) {
        int c = Draw3D.color(Module.CAPE_COLOR, 0);
        int rows = 8;
        double[] left = null, right = null;
        int old = c;
        for (int i = 0; i <= rows; i++) {
            double t = i / (double) rows;
            double wave = Math.sin(time * (3 + speed * 6) - t * 4) * 0.06 * t;
            double back = -0.18 - t * (0.1 + speed * 0.6) + wave - (duck < 0 ? 0.15 : 0);
            double up = 1.4 + duck - t * (1.0 - speed * 0.35);
            double[] l = at(-0.28 - t * 0.06, up, back), r = at(0.28 + t * 0.06, up, back);
            int color = Draw3D.shade(c, (float) (1.0 - t * 0.45 + wave * 2));
            if (left != null) {
                Draw3D.quad(left, right, r, l, old, old, color, color);
                line(left, l, 0.025, 0xFFFFFFFF, 0xFFFFFFFF);
                line(right, r, 0.025, 0xFFFFFFFF, 0xFFFFFFFF);
            }
            left = l;
            right = r;
            old = color;
        }
        line(left, right, 0.035, 0xFFFFFFFF, 0xFFFFFFFF);
    }

    private static void hat(double head, double time) {
        int steps = 32;
        double r = 0.58, base = y + head - 0.02, top = base + 0.3;
        for (int i = 0; i < steps; i++) {
            double a = i * Math.PI * 2 / steps, b = (i + 1) * Math.PI * 2 / steps;
            int ca = Draw3D.color(Module.HAT_COLOR, i / (float) steps), cb = Draw3D.color(Module.HAT_COLOR, (i + 1) / (float) steps);
            double light = 0.8 + Math.sin(a + time * 2) * 0.2;
            Draw3D.tri(x, top, z, Draw3D.argb(0xFFFFFFFF, 0.9f), x + Math.cos(a) * r, base, z + Math.sin(a) * r,
                    Draw3D.argb(Draw3D.shade(ca, (float) light), 0.65f), x + Math.cos(b) * r, base, z + Math.sin(b) * r,
                    Draw3D.argb(Draw3D.shade(cb, (float) light), 0.65f));
            Draw3D.line(x + Math.cos(a) * r, base, z + Math.sin(a) * r, x + Math.cos(b) * r, base, z + Math.sin(b) * r, 0.025, ca, cb);
        }
    }
}
