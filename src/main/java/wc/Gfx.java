package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.vector.Matrix4f;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.Map;

/** Гладкие скруглённые фигуры и шрифт. Без шейдеров и размытия, чтобы не лагало. */
public class Gfx {
    public static final String[] THEME_NAMES = {"Аметист", "Океан", "Закат", "Мята", "Роза", "Лёд", "Кровь", "Золото", "Киберпанк", "Лаванда", "Лайм", "Графит"};
    private static final int[][] THEMES = {{0xFF8B3DFF, 0xFF5B1FD6}, {0xFF22A7F0, 0xFF1D5FE0}, {0xFFFF8A3D, 0xFFE0345F},
            {0xFF2FD18F, 0xFF12957F}, {0xFFFF5FA8, 0xFFC4307A}, {0xFF7FD8FF, 0xFF4A8BD0},
            {0xFFE8303F, 0xFF8A0F25}, {0xFFFFC53D, 0xFFD07A12}, {0xFFFF2E97, 0xFF00D5E8}, {0xFFB9A6FF, 0xFF7C6BD6}, {0xFFA8E63D, 0xFF4FA81F}, {0xFF9AA4B8, 0xFF4C5468}};
    /** Множитель прозрачности всего, что рисуется: для плавных появлений. */
    public static float alpha = 1;
    static int shiftX, shiftY;

    public static int accent() {
        return THEMES[Math.floorMod(Config.get("theme", 0), THEMES.length)][0];
    }

    public static int accent2() {
        return THEMES[Math.floorMod(Config.get("theme", 0), THEMES.length)][1];
    }

    public static int fade(int color, float k) {
        return color & 0xFFFFFF | (int) ((color >>> 24) * Math.max(0, Math.min(1, k))) << 24;
    }

    // ---------- шрифт ----------
    private static final int CELL = 52, SIDE = 1024;
    private static final String EXTRA = "·—–…«»♪♫✦◎▣♜♦♥×⚙☰►❚■◄ЁёÇçÉéÈèÀàÂâÎîÔôÛûÙù’";

    private static class Face {
        final Map<Character, int[]> glyphs = new HashMap<>();
        final DynamicTexture texture;

        Face(int style) {
            BufferedImage img = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g.setFont(new Font("SansSerif", style, 40));
            g.setColor(Color.WHITE);
            FontMetrics fm = g.getFontMetrics();
            StringBuilder all = new StringBuilder(EXTRA);
            for (char c = 32; c < 127; c++) all.append(c);
            for (char c = 'А'; c <= 'я'; c++) all.append(c);
            int x = 2, y = 2;
            for (char c : all.toString().toCharArray()) {
                int w = fm.charWidth(c);
                if (x + w + 4 > SIDE) {
                    x = 2;
                    y += CELL + 2;
                }
                g.drawString(String.valueOf(c), x, y + 40);
                glyphs.put(c, new int[]{x, y, w});
                x += w + 4;
            }
            g.dispose();
            NativeImage image = new NativeImage(SIDE, SIDE, true);
            for (int px = 0; px < SIDE; px++) {
                for (int py = 0; py < SIDE; py++) image.setPixelRGBA(px, py, img.getRGB(px, py) & 0xFF000000 | 0xFFFFFF);
            }
            texture = new DynamicTexture(image);
            RenderSystem.bindTexture(texture.getId());
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
    }

    private static Face plain, heavy;

    private static Face face(boolean bold) {
        if (plain == null) {
            plain = new Face(Font.PLAIN);
            heavy = new Face(Font.BOLD);
        }
        return bold ? heavy : plain;
    }

    public static float width(String s, float size, boolean bold) {
        Face f = face(bold);
        float w = 0;
        for (int i = 0; i < s.length(); i++) {
            int[] g = f.glyphs.get(s.charAt(i));
            if (g != null) w += g[2];
        }
        return w * size / 40;
    }

    /** Обрезает строку с многоточием, если не влезает. */
    public static String cut(String s, float size, boolean bold, float max) {
        if (width(s, size, bold) <= max) return s;
        int n = s.length();
        while (n > 0 && width(s.substring(0, n) + "...", size, bold) > max) n--;
        return s.substring(0, n) + "...";
    }

    public static void text(MatrixStack ms, String s, float x, float y, float size, int color, boolean bold) {
        color = fade(color, alpha);
        if (color >>> 24 < 3) return;
        Face f = face(bold);
        float k = size / 40;
        Matrix4f m = ms.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.alphaFunc(GL11.GL_GREATER, 0.004f);
        RenderSystem.enableTexture();
        RenderSystem.bindTexture(f.texture.getId());
        RenderSystem.color4f(1, 1, 1, 1);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder w = t.getBuilder();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR_TEX);
        int r = color >> 16 & 255, gr = color >> 8 & 255, b = color & 255, a = color >>> 24;
        for (int i = 0; i < s.length(); i++) {
            int[] g = f.glyphs.get(s.charAt(i));
            if (g == null) continue;
            float u = g[0] / (float) SIDE, v = g[1] / (float) SIDE, u2 = (g[0] + g[2]) / (float) SIDE, v2 = (g[1] + CELL) / (float) SIDE;
            w.vertex(m, x, y + CELL * k, 0).color(r, gr, b, a).uv(u, v2).endVertex();
            w.vertex(m, x + g[2] * k, y + CELL * k, 0).color(r, gr, b, a).uv(u2, v2).endVertex();
            w.vertex(m, x + g[2] * k, y, 0).color(r, gr, b, a).uv(u2, v).endVertex();
            w.vertex(m, x, y, 0).color(r, gr, b, a).uv(u, v).endVertex();
            x += g[2] * k;
        }
        t.end();
        RenderSystem.defaultAlphaFunc();
    }

    // ---------- фигуры ----------
    private static final int STEPS = 6;
    private static final float[] PX = new float[28], PY = new float[28], NX = new float[28], NY = new float[28];

    private static void outlinePoints(float x, float y, float w, float h, float r) {
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        int n = 0;
        for (int corner = 0; corner < 4; corner++) {
            float cx = corner == 0 || corner == 1 ? x + w - r : x + r, cy = corner == 0 || corner == 3 ? y + r : y + h - r;
            for (int i = 0; i <= STEPS; i++, n++) {
                double a = Math.toRadians(-90 + corner * 90 + i * 90.0 / STEPS);
                NX[n] = (float) Math.cos(a);
                NY[n] = (float) Math.sin(a);
                PX[n] = cx + NX[n] * r;
                PY[n] = cy + NY[n] * r;
            }
        }
    }

    private static void vertex(BufferBuilder b, Matrix4f m, float x, float y, int left, int right, float k, float a) {
        k = Math.max(0, Math.min(1, k));
        int r = (int) ((left >> 16 & 255) * (1 - k) + (right >> 16 & 255) * k), g = (int) ((left >> 8 & 255) * (1 - k) + (right >> 8 & 255) * k);
        int bl = (int) ((left & 255) * (1 - k) + (right & 255) * k), al = (int) (((left >>> 24) * (1 - k) + (right >>> 24) * k) * a * alpha);
        b.vertex(m, x, y, 0).color(r, g, bl, al).endVertex();
    }

    private static void begin() {
        RenderSystem.disableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableAlphaTest();
        RenderSystem.disableCull();
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
    }

    private static void end() {
        RenderSystem.shadeModel(GL11.GL_FLAT);
        RenderSystem.enableCull();
        RenderSystem.enableAlphaTest();
        RenderSystem.enableTexture();
    }

    /** Кольцо между отступами in и out от контура с разной прозрачностью краёв. */
    private static void band(Matrix4f m, float x, float w, int left, int right, float in, float inA, float out, float outA) {
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuilder();
        b.begin(GL11.GL_TRIANGLE_STRIP, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i <= 28; i++) {
            int n = i % 28;
            float ax = PX[n] + NX[n] * in, bx = PX[n] + NX[n] * out;
            vertex(b, m, ax, PY[n] + NY[n] * in, left, right, (ax - x) / w, inA);
            vertex(b, m, bx, PY[n] + NY[n] * out, left, right, (bx - x) / w, outA);
        }
        t.end();
    }

    public static void gradient(MatrixStack ms, float x, float y, float w, float h, float r, int left, int right) {
        Matrix4f m = ms.last().pose();
        outlinePoints(x, y, w, h, r);
        begin();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuilder();
        b.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormats.POSITION_COLOR);
        vertex(b, m, x + w / 2, y + h / 2, left, right, 0.5f, 1);
        for (int i = 0; i <= 28; i++) vertex(b, m, PX[i % 28], PY[i % 28], left, right, (PX[i % 28] - x) / w, 1);
        t.end();
        // мягкий край вместо лесенки
        band(m, x, w, left, right, 0, 1, 0.5f, 0);
        end();
    }

    public static void rect(MatrixStack ms, float x, float y, float w, float h, float r, int color) {
        gradient(ms, x, y, w, h, r, color, color);
    }

    public static void border(MatrixStack ms, float x, float y, float w, float h, float r, int color, float thick) {
        Matrix4f m = ms.last().pose();
        outlinePoints(x, y, w, h, r);
        begin();
        band(m, x, w, color, color, -thick, 1, 0, 1);
        band(m, x, w, color, color, 0, 1, 0.5f, 0);
        band(m, x, w, color, color, -thick - 0.5f, 0, -thick, 1);
        end();
    }

    public static void glow(MatrixStack ms, float x, float y, float w, float h, float r, int color, float size) {
        Matrix4f m = ms.last().pose();
        outlinePoints(x, y, w, h, r);
        begin();
        band(m, x, w, color, color, 0, 0.45f, size, 0);
        end();
    }

    /** Обрезка по прямоугольнику в координатах интерфейса. */
    public static void scissor(float x, float y, float w, float h) {
        double k = Minecraft.getInstance().getWindow().getGuiScale();
        x += shiftX;
        y += shiftY;
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (x * k), (int) (Minecraft.getInstance().getWindow().getHeight() - (y + h) * k),
                Math.max(0, (int) (w * k)), Math.max(0, (int) (h * k)));
    }

    public static void noScissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
