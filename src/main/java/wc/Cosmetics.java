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
        if (Module.CAPE.on()) cape(time, duck, speed);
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
        sin = bodySin;
        cos = bodyCos;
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
