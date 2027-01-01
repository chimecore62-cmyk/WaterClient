package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.util.math.vector.Vector3f;
import org.lwjgl.opengl.GL11;

/** Цветные 3D-фигуры в координатах мира. Всё копится в один буфер и рисуется разом. */
final class Draw3D {
    private static final BufferBuilder BUF = new BufferBuilder(1 << 16);
    private static Matrix4f matrix;
    private static double camX, camY, camZ;
    private static float rx, ry, rz, ux, uy, uz;

    static void begin(MatrixStack ms) {
        ActiveRenderInfo camera = Minecraft.getInstance().gameRenderer.getMainCamera();
        Vector3d p = camera.getPosition();
        camX = p.x;
        camY = p.y;
        camZ = p.z;
        Vector3f look = camera.getLookVector(), up = camera.getUpVector();
        ux = up.x();
        uy = up.y();
        uz = up.z();
        rx = look.y() * uz - look.z() * uy;
        ry = look.z() * ux - look.x() * uz;
        rz = look.x() * uy - look.y() * ux;
        matrix = ms.last().pose();
        BUF.begin(GL11.GL_TRIANGLES, DefaultVertexFormats.POSITION_COLOR);
    }

    static void end() {
        BUF.end();
        RenderSystem.disableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableAlphaTest();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
        net.minecraft.client.renderer.WorldVertexBufferUploader.end(BUF);
        RenderSystem.shadeModel(GL11.GL_FLAT);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableAlphaTest();
        RenderSystem.disableBlend();
        RenderSystem.enableTexture();
    }

    static int argb(int color, float alpha) {
        int a = (int) (Math.max(0, Math.min(1, alpha)) * 255);
        return color & 0xFFFFFF | a << 24;
    }

    /** Затемнить или осветлить цвет. */
    static int shade(int c, float k) {
        int r = Math.min(255, (int) ((c >> 16 & 255) * k)), g = Math.min(255, (int) ((c >> 8 & 255) * k)), b = Math.min(255, (int) ((c & 255) * k));
        return c & 0xFF000000 | r << 16 | g << 8 | b;
    }

    static void v(double x, double y, double z, int c) {
        BUF.vertex(matrix, (float) (x - camX), (float) (y - camY), (float) (z - camZ)).color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex();
    }

    static void tri(double ax, double ay, double az, int ac, double bx, double by, double bz, int bc, double cx, double cy, double cz, int cc) {
        v(ax, ay, az, ac);
        v(bx, by, bz, bc);
        v(cx, cy, cz, cc);
    }

    static void quad(double[] a, double[] b, double[] c, double[] d, int ca, int cb, int cc, int cd) {
        tri(a[0], a[1], a[2], ca, b[0], b[1], b[2], cb, c[0], c[1], c[2], cc);
        tri(a[0], a[1], a[2], ca, c[0], c[1], c[2], cc, d[0], d[1], d[2], cd);
    }

    /** Кубик, повёрнутый вокруг вертикали; грани разной яркости, чтобы читался объём. */
    static void cube(double x, double y, double z, double half, double yaw, int c) {
        double co = Math.cos(yaw) * half, si = Math.sin(yaw) * half;
        double ax = x - co + si, az = z - si - co, bx = x + co + si, bz = z + si - co;
        double cx = x + co - si, cz = z + si + co, dx = x - co - si, dz = z - si + co;
        double lo = y - half, hi = y + half;
        face(ax, az, bx, bz, lo, hi, shade(c, 0.8f));
        face(bx, bz, cx, cz, lo, hi, shade(c, 0.65f));
        face(cx, cz, dx, dz, lo, hi, shade(c, 0.9f));
        face(dx, dz, ax, az, lo, hi, shade(c, 0.55f));
        int top = shade(c, 1.15f), bottom = shade(c, 0.45f);
        tri(ax, hi, az, top, bx, hi, bz, top, cx, hi, cz, top);
        tri(ax, hi, az, top, cx, hi, cz, top, dx, hi, dz, top);
        tri(ax, lo, az, bottom, bx, lo, bz, bottom, cx, lo, cz, bottom);
        tri(ax, lo, az, bottom, cx, lo, cz, bottom, dx, lo, dz, bottom);
    }

    private static void face(double ax, double az, double bx, double bz, double lo, double hi, int c) {
        tri(ax, lo, az, c, bx, lo, bz, c, bx, hi, bz, c);
        tri(ax, lo, az, c, bx, hi, bz, c, ax, hi, az, c);
    }

    /** Кристалл из двух пирамид. */
    static void gem(double x, double y, double z, double r, double h, double yaw, int c) {
        for (int i = 0; i < 4; i++) {
            double a = yaw + i * Math.PI / 2, b = a + Math.PI / 2;
            double ax = x + Math.cos(a) * r, az = z + Math.sin(a) * r, bx = x + Math.cos(b) * r, bz = z + Math.sin(b) * r;
            int side = shade(c, 0.6f + i * 0.17f);
            tri(x, y + h, z, shade(c, 1.4f), ax, y, az, side, bx, y, bz, side);
            tri(x, y - h, z, shade(c, 0.4f), ax, y, az, side, bx, y, bz, side);
        }
    }

    /** Горизонтальное кольцо; края могут быть разной прозрачности. */
    static void ring(double x, double y, double z, double inner, double outer, int innerColor, int outerColor, int steps) {
        for (int i = 0; i < steps; i++) {
            double a = i * Math.PI * 2 / steps, b = (i + 1) * Math.PI * 2 / steps;
            double ca = Math.cos(a), sa = Math.sin(a), cb = Math.cos(b), sb = Math.sin(b);
            tri(x + ca * inner, y, z + sa * inner, innerColor, x + ca * outer, y, z + sa * outer, outerColor, x + cb * outer, y, z + sb * outer, outerColor);
            tri(x + ca * inner, y, z + sa * inner, innerColor, x + cb * outer, y, z + sb * outer, outerColor, x + cb * inner, y, z + sb * inner, innerColor);
        }
    }

    /** Лента между двумя точками, всегда повёрнутая к камере. */
    static void line(double ax, double ay, double az, double bx, double by, double bz, double width, int ac, int bc) {
        double dx = bx - ax, dy = by - ay, dz = bz - az, tx = camX - ax, ty = camY - ay, tz = camZ - az;
        double px = dy * tz - dz * ty, py = dz * tx - dx * tz, pz = dx * ty - dy * tx;
        double len = Math.sqrt(px * px + py * py + pz * pz);
        if (len < 1e-6) return;
        double k = width / 2 / len;
        px *= k;
        py *= k;
        pz *= k;
        tri(ax - px, ay - py, az - pz, ac, ax + px, ay + py, az + pz, ac, bx + px, by + py, bz + pz, bc);
        tri(ax - px, ay - py, az - pz, ac, bx + px, by + py, bz + pz, bc, bx - px, by - py, bz - pz, bc);
    }

    static final int STAR = 0, HEART = 1, CUBE = 2, SPARK = 3, SNOW = 4, DIAMOND = 5, DOT = 6;

    /** Плоский значок лицом к камере. */
    static void sprite(int shape, double x, double y, double z, double size, double spin, int c) {
        if (shape == CUBE) {
            cube(x, y, z, size * 0.6, spin, c);
            return;
        }
        if (shape == SNOW) {
            for (int i = 0; i < 3; i++) {
                double a = spin + i * Math.PI / 3;
                arm(x, y, z, size, a, size * 0.18, c);
                arm(x, y, z, size, a + Math.PI, size * 0.18, c);
            }
            return;
        }
        int n = shape == STAR ? 10 : shape == HEART ? 16 : shape == DOT ? 10 : 4;
        double px = 0, py = 0;
        for (int i = 0; i <= n; i++) {
            double t = i * Math.PI * 2 / n, sx, sy;
            if (shape == HEART) {
                sx = Math.pow(Math.sin(t), 3) * size;
                sy = (13 * Math.cos(t) - 5 * Math.cos(2 * t) - 2 * Math.cos(3 * t) - Math.cos(4 * t)) / 16 * size;
            } else {
                double r = shape == STAR && i % 2 == 1 ? size * 0.42 : size;
                if (shape == SPARK && i % 2 == 1) r = size * 0.25;
                if (shape == DIAMOND && i % 2 == 1) r = size * 0.6;
                double a = t + (shape == HEART ? 0 : spin);
                sx = Math.sin(a) * r;
                sy = Math.cos(a) * r;
            }
            if (i > 0) {
                tri(x, y, z, shade(c, 1.3f), x + rx * px + ux * py, y + ry * px + uy * py, z + rz * px + uz * py, c,
                        x + rx * sx + ux * sy, y + ry * sx + uy * sy, z + rz * sx + uz * sy, c);
            }
            px = sx;
            py = sy;
        }
    }

    private static void arm(double x, double y, double z, double size, double angle, double width, int c) {
        double c1 = Math.cos(angle), s1 = Math.sin(angle);
        double ex = c1 * size, ey = s1 * size, px = -s1 * width / 2, py = c1 * width / 2;
        tri(x + rx * px + ux * py, y + ry * px + uy * py, z + rz * px + uz * py, c,
                x - rx * px - ux * py, y - ry * px - uy * py, z - rz * px - uz * py, c,
                x + rx * ex + ux * ey, y + ry * ex + uy * ey, z + rz * ex + uz * ey, c);
    }

    static int color(Module.Option option, float phase) {
        int[] fixed = {Gfx.accent(), 0xFFFFFFFF, 0xFFFF4055, 0xFFFFC83D, 0xFF4DE88A, 0xFF55CCFF};
        int i = option.get();
        if (i < fixed.length) return fixed[i];
        float hue = (System.currentTimeMillis() % 3000) / 3000f + phase;
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, 0.7f, 1f);
    }
}
