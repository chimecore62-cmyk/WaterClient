package wc;

import static wc.Mesh.*;

/** Ещё косметика. Перёд игрока в -Z, макушка на 1.88. */
public class Cosmetics2 {
    private static boolean on(String n) {
        return Cosmetics.on(n);
    }

    public static void hats(double time) {
        if (on("TopHat")) {
            tube(0x181820, p(0, 1.89, 0), p(0, 1.92, 0), 0.38, 0.38);
            tube(0x181820, p(0, 1.92, 0), p(0, 2.3, 0), 0.24, 0.25);
            tube(0xC02038, p(0, 1.93, 0), p(0, 2.0, 0), 0.252, 0.252);
        }
        if (on("WizardHat")) {
            tube(0x3828A0, p(0, 1.89, 0), p(0, 1.91, 0), 0.46, 0.46);
            tube(0x4830C0, p(0, 1.91, 0), p(0.03, 2.25, 0.04), 0.27, 0.13);
            tube(0x4830C0, p(0.03, 2.25, 0.04), p(0.2, 2.48, 0.16), 0.13, 0.005);
            ball(0xFFE040, 0, 2.05, -0.23, 0.045);
        }
        if (on("CowboyHat")) {
            tube(0x8A5A30, p(0, 1.89, 0), p(0, 1.92, 0), 0.47, 0.47);
            tube(0x9A6A38, p(0, 1.92, 0), p(0, 2.12, 0), 0.26, 0.2);
            torus(0x402818, 0, 1.95, 0, 0.255, 0.022);
        }
        if (on("MushroomHat")) {
            tube(0xD82828, p(0, 1.89, 0), p(0, 2.02, 0), 0.42, 0.34);
            tube(0xD82828, p(0, 2.02, 0), p(0, 2.16, 0), 0.34, 0.08);
            for (int i = 0; i < 6; i++) ball(0xFFFFFF, Math.cos(i * 1.05) * 0.29, 2.03, Math.sin(i * 1.05) * 0.29, 0.055);
        }
        if (on("Headphones")) {
            int c = Extra.accent() & 0xFFFFFF;
            for (int side = -1; side <= 1; side += 2) {
                tube(0x202028, p(side * 0.25, 1.64, 0), p(side * 0.33, 1.64, 0), 0.11, 0.1);
                tube(c, p(side * 0.33, 1.64, 0), p(side * 0.35, 1.64, 0), 0.07, 0.06);
            }
            for (int i = 0; i < 10; i++) {
                double a = i * Math.PI / 10, b = a + Math.PI / 10;
                tube(0x303038, p(Math.cos(a) * 0.29, 1.66 + Math.sin(a) * 0.29, 0), p(Math.cos(b) * 0.29, 1.66 + Math.sin(b) * 0.29, 0), 0.028, 0.028);
            }
        }
        if (on("Glasses")) {
            for (int side = -1; side <= 1; side += 2) {
                box(0x101014, side * 0.1 - 0.075, 1.6, -0.275, side * 0.1 + 0.075, 1.69, -0.255);
                box(0x101014, side * 0.255 - 0.012, 1.65, -0.27, side * 0.255 + 0.012, 1.68, 0);
            }
            box(0x101014, -0.03, 1.65, -0.27, 0.03, 1.675, -0.255);
        }
        if (on("Antennae")) {
            for (int side = -1; side <= 1; side += 2) {
                double sway = Math.sin(time / 7 + side) * 0.04;
                tube(0x303030, p(side * 0.1, 1.87, 0), p(side * 0.2 + sway, 2.2, -0.05), 0.015, 0.012);
                ball(0x50FF90, side * 0.2 + sway, 2.22, -0.05, 0.05);
            }
        }
        if (on("Unicorn")) {
            double y = 1.84, z = -0.22;
            for (int i = 0; i < 6; i++) {
                tube(i % 2 == 0 ? 0xFFF0C0 : 0xFFB0E0, p(0, y + i * 0.055, z - i * 0.035), p(0, y + (i + 1) * 0.055, z - (i + 1) * 0.035),
                        0.05 - i * 0.008, 0.042 - i * 0.008);
            }
        }
        if (on("ClownNose")) ball(0xF02020, 0, 1.6, -0.27, 0.055);
    }

    public static void back(double time) {
        if (on("Jetpack")) {
            for (int side = -1; side <= 1; side += 2) {
                double x = side * 0.12;
                tube(0x9098A8, p(x, 0.85, 0.25), p(x, 1.32, 0.25), 0.1, 0.1);
                ball(0xD02030, x, 1.32, 0.25, 0.1);
                tube(0x404048, p(x, 0.85, 0.25), p(x, 0.77, 0.25), 0.07, 0.09);
                double len = 0.2 + 0.08 * Math.sin(time * 1.7 + side);
                tube(0xFF8010, p(x, 0.77, 0.25), p(x, 0.77 - len, 0.27), 0.06, 0.003);
                tube(0xFFE040, p(x, 0.77, 0.25), p(x, 0.77 - len * 0.6, 0.26), 0.035, 0.002);
            }
        }
        if (on("Shield")) {
            slab(0x7A5028, 0.2, 0.05, -0.24, 1.32, 0.24, 1.32, 0.24, 0.95, 0, 0.7, -0.24, 0.95);
            box(0xC0C8D0, -0.03, 0.8, 0.22, 0.03, 1.3, 0.245);
            box(0xC0C8D0, -0.22, 1.07, 0.22, 0.22, 1.13, 0.245);
            ball(0xE0B030, 0, 1.1, 0.245, 0.06);
        }
        if (on("Swords")) {
            for (int side = -1; side <= 1; side += 2) {
                tube(0x60E8E0, p(side * -0.28, 0.72, 0.21), p(side * 0.16, 1.36, 0.21), 0.012, 0.045);
                tube(0x205858, p(side * 0.08, 1.4, 0.21), p(side * 0.24, 1.3, 0.21), 0.028, 0.028);
                tube(0x6A4020, p(side * 0.16, 1.36, 0.21), p(side * 0.28, 1.54, 0.21), 0.028, 0.028);
                ball(0x60E8E0, side * 0.29, 1.56, 0.21, 0.04);
            }
        }
        if (on("Quiver")) {
            tube(0x7A4A24, p(-0.14, 0.8, 0.24), p(0.14, 1.32, 0.24), 0.08, 0.095);
            for (int i = -1; i <= 1; i++) {
                double x = 0.14 + i * 0.045;
                tube(0xD0B080, p(x, 1.3, 0.24), p(x + 0.11, 1.56, 0.24), 0.012, 0.012);
                tube(0xE03030, p(x + 0.11, 1.52, 0.24), p(x + 0.14, 1.63, 0.24), 0.035, 0.002);
            }
        }
        if (on("Saturn")) {
            for (int i = 0; i < 40; i++) {
                double a = i * Math.PI / 20 + time / 40, b = a + Math.PI / 20;
                tube(i % 4 < 2 ? 0xE0C080 : 0xB08860, p(Math.cos(a) * 0.8, 1.05 + Math.sin(a) * 0.2, Math.sin(a) * 0.8),
                        p(Math.cos(b) * 0.8, 1.05 + Math.sin(b) * 0.2, Math.sin(b) * 0.8), 0.025, 0.025);
            }
        }
        if (on("Balloon")) {
            double x = 0.55 + Math.sin(time / 17) * 0.08, y = 2.45 + Math.sin(time / 11) * 0.06;
            tube(0xD0D0D0, p(0.35, 0.85, 0), p(x, y - 0.22, 0), 0.006, 0.006);
            ball(0xF03050, x, y, 0, 0.22);
            tube(0xC02040, p(x, y - 0.2, 0), p(x, y - 0.26, 0), 0.01, 0.045);
        }
        if (on("PetCube")) {
            double y = 1.75 + Math.sin(time / 8) * 0.08;
            box(0x60D060, -0.82, y - 0.13, -0.05, -0.56, y + 0.13, 0.21);
            box(0x102010, -0.78, y + 0.01, -0.062, -0.73, y + 0.06, -0.05);
            box(0x102010, -0.65, y + 0.01, -0.062, -0.6, y + 0.06, -0.05);
            box(0x102010, -0.73, y - 0.08, -0.062, -0.65, y - 0.04, -0.05);
        }
        if (on("PetGhost")) {
            double a = time / 20, x = Math.cos(a) * 1.0, z = Math.sin(a) * 1.0, y = 1.6 + Math.sin(time / 7) * 0.12;
            ball(0xF0F4FF, x, y, z, 0.16);
            tube(0xF0F4FF, p(x, y, z), p(x - Math.sin(a) * -0.05, y - 0.3, z - Math.cos(a) * 0.05), 0.16, 0.02);
            ball(0x202040, x - 0.06, y + 0.03, z - 0.14, 0.03);
            ball(0x202040, x + 0.06, y + 0.03, z - 0.14, 0.03);
        }
        if (on("OrbitSwords")) {
            for (int i = 0; i < 4; i++) {
                double a = time / 12 + i * Math.PI / 2, x = Math.cos(a) * 1.0, z = Math.sin(a) * 1.0;
                int c = Extra.accent() & 0xFFFFFF;
                tube(c, p(x, 0.65, z), p(x, 1.3, z), 0.004, 0.05);
                box(0x505060, x - 0.07, 1.3, z - 0.07, x + 0.07, 1.34, z + 0.07);
                tube(0x6A4020, p(x, 1.34, z), p(x, 1.52, z), 0.025, 0.025);
            }
        }
    }
}
