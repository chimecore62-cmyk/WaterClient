package wc;

import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Гладкие скруглённые фигуры с градиентом и сглаженный шрифт с кириллицей. */
public class Gfx {
    private static class Face {
        final int[][] box = new int[1200][];
        DynamicTexture texture;

        Face(int style) {
            BufferedImage img = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setFont(new Font("SansSerif", style, 30));
            g.setColor(Color.WHITE);
            FontMetrics fm = g.getFontMetrics();
            int x = 1, y = 1;
            for (char c = 32; c < box.length; c++) {
                if (c > 126 && c != 183 && c != 1025 && c != 1105 && (c < 1040 || c > 1103)) continue;
                int w = fm.charWidth(c);
                if (x + w + 3 > 512) {
                    x = 1;
                    y += 42;
                }
                g.drawString(String.valueOf(c), x, y + 31);
                box[c] = new int[]{x, y, w};
                x += w + 3;
            }
            g.dispose();
            texture = new DynamicTexture(img);
            GlStateManager.bindTexture(texture.getGlTextureId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
    }

    private static Face plain, bold;

    private static Face face(boolean b) {
        if (plain == null) {
            plain = new Face(Font.PLAIN);
            bold = new Face(Font.BOLD);
        }
        return b ? bold : plain;
    }

    public static float width(String s, float size, boolean b) {
        Face f = face(b);
        float w = 0;
        for (char c : s.toCharArray()) if (c < f.box.length && f.box[c] != null) w += f.box[c][2];
        return w * size / 30;
    }

    /** size - высота шрифта; y - верх строки. */
    public static void text(String s, float x, float y, float size, int color, boolean b) {
        Face f = face(b);
        float k = size / 30;
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.01f);
        GlStateManager.enableTexture2D();
        GlStateManager.bindTexture(f.texture.getGlTextureId());
        GlStateManager.color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f);
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        for (char c : s.toCharArray()) {
            if (c >= f.box.length || f.box[c] == null) continue;
            int[] g = f.box[c];
            double u = g[0] / 512.0, v = g[1] / 512.0, u2 = (g[0] + g[2]) / 512.0, v2 = (g[1] + 40) / 512.0;
            w.pos(x, y + 40 * k, 0).tex(u, v2).endVertex();
            w.pos(x + g[2] * k, y + 40 * k, 0).tex(u2, v2).endVertex();
            w.pos(x + g[2] * k, y, 0).tex(u2, v).endVertex();
            w.pos(x, y, 0).tex(u, v).endVertex();
            x += g[2] * k;
        }
        t.draw();
        GlStateManager.alphaFunc(GL11.GL_GREATER, 0.1f);
        GlStateManager.color(1, 1, 1, 1);
    }

    private static void begin() {
        GlStateManager.disableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.disableAlpha();
        GlStateManager.disableCull();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.shadeModel(GL11.GL_SMOOTH);
    }

    private static void end() {
        GlStateManager.shadeModel(GL11.GL_FLAT);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    private static int mix(int a, int b, double k) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) out |= (int) ((a >>> s & 255) * (1 - k) + (b >>> s & 255) * k) << s;
        return out;
    }

    private static void vertex(WorldRenderer w, double x, double y, int c) {
        w.pos(x, y, 0).color(c >> 16 & 255, c >> 8 & 255, c & 255, c >>> 24).endVertex();
    }

    private static void shape(int mode, double x, double y, double w, double h, double r, int left, int right) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer b = t.getWorldRenderer();
        r = Math.min(r, Math.min(w, h) / 2);
        begin();
        b.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        double[][] centers = {{x + w - r, y + r, -90}, {x + w - r, y + h - r, 0}, {x + r, y + h - r, 90}, {x + r, y + r, 180}};
        for (double[] c : centers) {
            for (int i = 0; i <= 6; i++) {
                double a = Math.toRadians(c[2] + i * 15), px = c[0] + Math.cos(a) * r, py = c[1] + Math.sin(a) * r;
                vertex(b, px, py, mix(left, right, Math.max(0, Math.min(1, (px - x) / w))));
            }
        }
        t.draw();
        end();
    }

    public static void rect(double x, double y, double w, double h, double r, int color) {
        shape(GL11.GL_POLYGON, x, y, w, h, r, color, color);
    }

    public static void gradient(double x, double y, double w, double h, double r, int left, int right) {
        shape(GL11.GL_POLYGON, x, y, w, h, r, left, right);
    }

    public static void outline(double x, double y, double w, double h, double r, int left, int right, float thick, float scale) {
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(Math.max(1, thick * scale));
        shape(GL11.GL_LINE_LOOP, x, y, w, h, r, left, right);
        GL11.glLineWidth(1);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
    }

    /** Ломаная из пар x,y - для значков. */
    public static void lines(int color, float thick, double... v) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        begin();
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(Math.max(1, thick));
        w.begin(GL11.GL_LINE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < v.length; i += 2) vertex(w, v[i], v[i + 1], color);
        t.draw();
        GL11.glLineWidth(1);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
        end();
    }
}
