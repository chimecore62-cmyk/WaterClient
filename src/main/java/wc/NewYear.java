package wc;

import static wc.Mesh.*;

/** Косметика из подарков. */
public class NewYear {
    private static boolean on(String n) {
        return Cosmetics.on(n);
    }

    public static void hats(double time) {
        if (on("DeerAntlers")) {
            for (int s = -1; s <= 1; s += 2) {
                tube(0x8A5A30, p(s * 0.12, 1.86, 0), p(s * 0.24, 2.12, 0), 0.035, 0.025);
                tube(0x8A5A30, p(s * 0.24, 2.12, 0), p(s * 0.3, 2.36, 0), 0.025, 0.008);
                tube(0x9A6A38, p(s * 0.19, 2.0, 0), p(s * 0.35, 2.1, 0), 0.022, 0.006);
                tube(0x9A6A38, p(s * 0.25, 2.18, 0), p(s * 0.16, 2.34, 0), 0.018, 0.005);
            }
        }
        if (on("RedNose")) ball(0xFF2020, 0, 1.6, -0.28, 0.07);
        if (on("ElfHat")) {
            torus(0xD82838, 0, 1.9, 0, 0.26, 0.045);
            tube(0x20A048, p(0, 1.91, 0), p(0, 2.2, 0.04), 0.26, 0.11);
            tube(0x20A048, p(0, 2.2, 0.04), p(-0.22, 2.4, 0.12), 0.11, 0.01);
            ball(0xFFD040, -0.24, 2.4, 0.12, 0.06);
        }
        if (on("StarCrown")) {
            for (int i = 0; i < 5; i++) {
                double a = i * Math.PI * 2 / 5 + time / 20;
                tube(0xFFE040, p(0, 2.3, 0), p(Math.sin(a) * 0.2, 2.3 + Math.cos(a) * 0.2, 0), 0.05, 0.003);
            }
            ball(0xFFF8A0, 0, 2.3, 0, 0.06);
        }
    }

    public static void back(double time) {
        if (on("SnowmanPet")) {
            double y = 0.25 + Math.abs(Math.sin(time / 6)) * 0.08;
            ball(0xF8FAFF, -0.75, y, 0, 0.2);
            ball(0xF8FAFF, -0.75, y + 0.29, 0, 0.14);
            ball(0xF8FAFF, -0.75, y + 0.5, 0, 0.1);
            tube(0xFF8020, p(-0.75, y + 0.5, -0.09), p(-0.75, y + 0.49, -0.22), 0.025, 0.002);
            tube(0x202028, p(-0.75, y + 0.57, 0), p(-0.75, y + 0.72, 0), 0.07, 0.07);
            torus(0xD82838, -0.75, y + 0.42, 0, 0.09, 0.025);
        }
        if (on("TreeBack")) {
            tube(0x6A4020, p(0, 0.75, 0.3), p(0, 0.92, 0.3), 0.05, 0.05);
            for (int i = 0; i < 3; i++) tube(0x1E8A40, p(0, 0.9 + i * 0.18, 0.3), p(0, 1.18 + i * 0.18, 0.3), 0.22 - i * 0.05, 0.02);
            int[] c = {0xFF3040, 0xFFD040, 0x40C0FF};
            for (int i = 0; i < 7; i++) ball(c[(i + (int) (time / 8)) % 3], Math.sin(i * 2.4) * (0.17 - i * 0.02), 0.96 + i * 0.08, 0.43 - i * 0.012, 0.028);
            ball(0xFFE040, 0, 1.56, 0.3, 0.05);
        }
        if (on("GiftBag")) {
            box(0xD82838, -0.19, 0.86, 0.13, 0.19, 1.24, 0.42);
            box(0xFFD040, -0.035, 0.855, 0.125, 0.035, 1.245, 0.425);
            box(0xFFD040, -0.195, 1.02, 0.125, 0.195, 1.09, 0.425);
            torus(0xFFD040, -0.07, 1.27, 0.27, 0.06, 0.018);
            torus(0xFFD040, 0.07, 1.27, 0.27, 0.06, 0.018);
        }
        if (on("CandyCanes")) {
            for (int s = -1; s <= 1; s += 2) {
                double[] last = p(s * -0.26, 0.7, 0.22);
                for (int i = 1; i <= 12; i++) {
                    double[] next = i <= 8 ? p(s * (-0.26 + i * 0.055), 0.7 + i * 0.095, 0.22)
                            : p(s * (0.18 + Math.sin((i - 8) * 0.75) * 0.1), 1.46 - (1 - Math.cos((i - 8) * 0.75)) * 0.09, 0.22);
                    tube(i % 2 == 0 ? 0xE01830 : 0xFFFFFF, last, next, 0.03, 0.03);
                    last = next;
                }
            }
        }
        if (on("SnowflakeWings")) {
            double flap = Math.sin(time / 7) * 0.12;
            for (int s = -1; s <= 1; s += 2) {
                double cx = s * 0.65, cy = 1.3, cz = 0.3 + flap;
                for (int i = 0; i < 6; i++) {
                    double a = i * Math.PI / 3 + s * time / 60;
                    double ex = cx + Math.cos(a) * 0.48, ey = cy + Math.sin(a) * 0.48;
                    tube(0xD8F4FF, p(cx, cy, cz), p(ex, ey, cz), 0.035, 0.012);
                    for (int b = -1; b <= 1; b += 2) {
                        tube(0x80D0FF, p(cx + Math.cos(a) * 0.27, cy + Math.sin(a) * 0.27, cz),
                                p(cx + Math.cos(a) * 0.27 + Math.cos(a + b) * 0.16, cy + Math.sin(a) * 0.27 + Math.sin(a + b) * 0.16, cz), 0.022, 0.004);
                    }
                }
            }
        }
        if (on("TinselAura")) {
            for (int i = 0; i < 48; i++) {
                double a = i * Math.PI / 12 + time / 14, b = a + Math.PI / 12;
                tube(i % 2 == 0 ? 0xFFD040 : 0xE03048, p(Math.cos(a) * 0.62, 0.2 + i * 0.032, Math.sin(a) * 0.62),
                        p(Math.cos(b) * 0.62, 0.2 + (i + 1) * 0.032, Math.sin(b) * 0.62), 0.028, 0.028);
            }
        }
        if (on("NumbersOrbit")) {
            // цифры 2027 кружат над головой; сегменты как на электронных часах
            String[] digits = {"abged", "abcdef", "abged", "abc"};
            for (int d = 0; d < 4; d++) {
                double a = time / 25 + d * 0.42, x = Math.cos(a) * 0.85, z = Math.sin(a) * 0.85, y = 2.2;
                double tx = -Math.sin(a) * 0.09, tz = Math.cos(a) * 0.09;
                for (char c : digits[d].toCharArray()) {
                    double[] from = segment(c, 0), to = segment(c, 1);
                    tube(0xFFD040, p(x + tx * from[0], y + from[1], z + tz * from[0]), p(x + tx * to[0], y + to[1], z + tz * to[0]), 0.02, 0.02);
                }
            }
        }
    }

    private static double[] segment(char c, int end) {
        double[][][] all = {{{0, .24}, {1, .24}}, {{1, .24}, {1, .12}}, {{1, .12}, {1, 0}}, {{0, 0}, {1, 0}},
                {{0, 0}, {0, .12}}, {{0, .12}, {0, .24}}, {{0, .12}, {1, .12}}};
        return all[c - 'a'][end];
    }
}
