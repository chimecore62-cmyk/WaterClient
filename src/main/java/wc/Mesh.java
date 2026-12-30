package wc;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Объёмные фигуры с тенями. Все грани копятся и рисуются одним вызовом. */
public class Mesh {
    private static boolean open;
    public static int tint;
    public static double scale = 1, speed = 1, px, py, pz;

    private static WorldRenderer buffer() {
        WorldRenderer w = Tessellator.getInstance().getWorldRenderer();
        if (!open) {
            w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR);
            open = true;
        }
        return w;
    }

    public static void flush() {
        if (open) Tessellator.getInstance().draw();
        open = false;
    }

    // матрицу можно менять только после отрисовки накопленного
    public static void push() {
        flush();
        GlStateManager.pushMatrix();
    }

    public static void pop() {
        flush();
        GlStateManager.popMatrix();
    }

    public static void face(int color, double[] a, double[] b, double[] c, double[] d) {
        double ux = c[0] - a[0], uy = c[1] - a[1], uz = c[2] - a[2];
        double vx = d[0] - b[0], vy = d[1] - b[1], vz = d[2] - b[2];
        double nx = uy * vz - uz * vy, ny = uz * vx - ux * vz, nz = ux * vy - uy * vx;
        double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len < 1e-9) return;
        double k = 0.5 + 0.5 * Math.abs(nx * 0.3 + ny * 0.85 + nz * 0.43) / len;
        k = Math.min(1, k);
        if (tint != 0) {
            int v = Math.max(color >> 16 & 255, Math.max(color >> 8 & 255, color & 255));
            color = (tint >> 16 & 255) * v / 255 << 16 | (tint >> 8 & 255) * v / 255 << 8 | (tint & 255) * v / 255;
        }
        int r = (int) ((color >> 16 & 255) * k), g = (int) ((color >> 8 & 255) * k), bl = (int) ((color & 255) * k);
        WorldRenderer w = buffer();
        for (double[] p : new double[][]{a, b, c, d}) w.pos(px + (p[0] - px) * scale, py + (p[1] - py) * scale, pz + (p[2] - pz) * scale).color(r, g, bl, 255).endVertex();
    }

    public static double[] p(double x, double y, double z) {
        return new double[]{x, y, z};
    }

    public static void box(int c, double x1, double y1, double z1, double x2, double y2, double z2) {
        double[][] low = {p(x1, y1, z1), p(x2, y1, z1), p(x2, y1, z2), p(x1, y1, z2)};
        double[][] high = {p(x1, y2, z1), p(x2, y2, z1), p(x2, y2, z2), p(x1, y2, z2)};
        solid(c, low, high);
    }

    /** Тело между двумя многоугольниками с одинаковым числом углов, с крышками. */
    public static void solid(int c, double[][] a, double[][] b) {
        int n = a.length;
        for (int i = 0; i < n; i++) face(c, a[i], a[(i + 1) % n], b[(i + 1) % n], b[i]);
        for (int i = 1; i + 1 < n; i += 2) {
            face(c, a[0], a[i], a[i + 1], a[Math.min(i + 2, n - 1)]);
            face(c, b[0], b[i], b[i + 1], b[Math.min(i + 2, n - 1)]);
        }
    }

    /** Плоский контур в плоскости XY, выдавленный на толщину t. */
    public static void slab(int c, double z, double t, double... xy) {
        double[][] a = new double[xy.length / 2][], b = new double[xy.length / 2][];
        for (int i = 0; i < a.length; i++) {
            a[i] = p(xy[i * 2], xy[i * 2 + 1], z - t / 2);
            b[i] = p(xy[i * 2], xy[i * 2 + 1], z + t / 2);
        }
        solid(c, a, b);
    }

    /** Круглая труба переменной толщины. */
    public static void tube(int c, double[] a, double[] b, double ra, double rb) {
        double dx = b[0] - a[0], dy = b[1] - a[1], dz = b[2] - a[2];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) return;
        dx /= len;
        dy /= len;
        dz /= len;
        double ux = Math.abs(dy) < 0.9 ? -dz : 1, uy = 0, uz = Math.abs(dy) < 0.9 ? dx : 0;
        double ul = Math.sqrt(ux * ux + uz * uz);
        ux /= ul;
        uz /= ul;
        double vx = dy * uz - dz * uy, vy = dz * ux - dx * uz, vz = dx * uy - dy * ux;
        double[][] s = new double[6][], e = new double[6][];
        for (int i = 0; i < 6; i++) {
            double cos = Math.cos(i * Math.PI / 3), sin = Math.sin(i * Math.PI / 3);
            double ox = ux * cos + vx * sin, oy = uy * cos + vy * sin, oz = uz * cos + vz * sin;
            s[i] = p(a[0] + ox * ra, a[1] + oy * ra, a[2] + oz * ra);
            e[i] = p(b[0] + ox * rb, b[1] + oy * rb, b[2] + oz * rb);
        }
        solid(c, s, e);
    }

    public static void torus(int c, double cx, double cy, double cz, double radius, double thick) {
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12, b = a + Math.PI / 12;
            tube(c, p(cx + Math.cos(a) * radius, cy, cz + Math.sin(a) * radius),
                    p(cx + Math.cos(b) * radius, cy, cz + Math.sin(b) * radius), thick, thick);
        }
    }

    public static void ball(int c, double x, double y, double z, double r) {
        for (int i = 0; i < 6; i++) {
            double a = -Math.PI / 2 + i * Math.PI / 6, b = a + Math.PI / 6;
            for (int j = 0; j < 10; j++) {
                double m = j * Math.PI / 5, n = m + Math.PI / 5;
                face(c, at(x, y, z, r, a, m), at(x, y, z, r, a, n), at(x, y, z, r, b, n), at(x, y, z, r, b, m));
            }
        }
    }

    private static double[] at(double x, double y, double z, double r, double lat, double lon) {
        return p(x + Math.cos(lat) * Math.cos(lon) * r, y + Math.sin(lat) * r, z + Math.cos(lat) * Math.sin(lon) * r);
    }
}
