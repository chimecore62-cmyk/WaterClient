package com.example.watermark;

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
import org.lwjgl.opengl.GL20;

import java.awt.*;
import java.awt.image.BufferedImage;

/** Скруглённые фигуры, гладкий шрифт и стекло, как в версии 1.8.9. */
public class Gfx {
    // акцент слева, акцент справа
    public static final String[] THEMES = {"Тема: Water", "Тема: Ocean", "Тема: Sunset", "Тема: Dark", "Тема: TG Night", "Тема: Neon", "Тема: Rose", "Тема: Mint"};
    private static final int[][] COLORS = {{0xFF35D6F0, 0xFFA855F7}, {0xFF22D3EE, 0xFF2563EB}, {0xFFFFA14A, 0xFFF0478B}, {0xFF9CA3AF, 0xFF6B7280},
            {0xFF2AABEE, 0xFF5EC1F5}, {0xFF39FF14, 0xFF00E5FF}, {0xFFFF7AB8, 0xFFFF4D7D}, {0xFF3EE6A8, 0xFF2BB3A3}};
    public static final String[] GLASS = {"Стекло: капля", "Стекло: матовое", "Стекло: аква", "Стекло: полночь", "Стекло: закат", "Стекло: неон", "Стекло: обсидиан"};
    // цвет, плотность, радиус размытия
    private static final float[][] STYLES = {{0xFFFFFF, 0.06f, 1}, {0xDDE4EE, 0.22f, 5}, {0x20C8FF, 0.22f, 2.5f}, {0x0A0C24, 0.55f, 3.5f},
            {0xFF6A3D, 0.25f, 2.5f}, {0x8A3DFF, 0.30f, 2}, {0x000000, 0.68f, 4.5f}};

    public static int a() {
        return COLORS[WatermarkConfig.THEME.get()][0];
    }

    public static int b() {
        return COLORS[WatermarkConfig.THEME.get()][1];
    }

    private static class Face {
        final int[][] box = new int[1200][];
        final DynamicTexture texture;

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
            NativeImage image = new NativeImage(512, 512, true);
            for (int px = 0; px < 512; px++) {
                for (int py = 0; py < 512; py++) image.setPixelRGBA(px, py, img.getRGB(px, py) & 0xFF000000 | 0xFFFFFF);
            }
            texture = new DynamicTexture(image);
            RenderSystem.bindTexture(texture.getId());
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

    public static float width(String s, float size, boolean isBold) {
        Face f = face(isBold);
        float w = 0;
        for (char c : s.toCharArray()) if (c < f.box.length && f.box[c] != null) w += f.box[c][2];
        return w * size / 30;
    }

    public static void text(MatrixStack ms, String s, float x, float y, float size, int color, boolean isBold) {
        Face f = face(isBold);
        float k = size / 30;
        Matrix4f m = ms.last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.alphaFunc(GL11.GL_GREATER, 0.01f);
        RenderSystem.enableTexture();
        RenderSystem.bindTexture(f.texture.getId());
        RenderSystem.color4f((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f);
        Tessellator t = Tessellator.getInstance();
        BufferBuilder w = t.getBuilder();
        w.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        for (char c : s.toCharArray()) {
            if (c >= f.box.length || f.box[c] == null) continue;
            int[] g = f.box[c];
            float u = g[0] / 512f, v = g[1] / 512f, u2 = (g[0] + g[2]) / 512f, v2 = (g[1] + 40) / 512f;
            w.vertex(m, x, y + 40 * k, 0).uv(u, v2).endVertex();
            w.vertex(m, x + g[2] * k, y + 40 * k, 0).uv(u2, v2).endVertex();
            w.vertex(m, x + g[2] * k, y, 0).uv(u2, v).endVertex();
            w.vertex(m, x, y, 0).uv(u, v).endVertex();
            x += g[2] * k;
        }
        t.end();
        RenderSystem.defaultAlphaFunc();
        RenderSystem.color4f(1, 1, 1, 1);
    }

    private static int mix(int a, int b, double k) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) out |= (int) ((a >>> s & 255) * (1 - k) + (b >>> s & 255) * k) << s;
        return out;
    }

    private static void shape(MatrixStack ms, int mode, float x, float y, float w, float h, float r, int left, int right) {
        Matrix4f m = ms.last().pose();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuilder();
        r = Math.min(r, Math.min(w, h) / 2);
        RenderSystem.disableTexture();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableAlphaTest();
        RenderSystem.disableCull();
        RenderSystem.shadeModel(GL11.GL_SMOOTH);
        b.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        float[][] centers = {{x + w - r, y + r, -90}, {x + w - r, y + h - r, 0}, {x + r, y + h - r, 90}, {x + r, y + r, 180}};
        for (float[] c : centers) {
            for (int i = 0; i <= 6; i++) {
                double a = Math.toRadians(c[2] + i * 15);
                float px = (float) (c[0] + Math.cos(a) * r), py = (float) (c[1] + Math.sin(a) * r);
                int col = mix(left, right, Math.max(0, Math.min(1, (px - x) / w)));
                b.vertex(m, px, py, 0).color(col >> 16 & 255, col >> 8 & 255, col & 255, col >>> 24).endVertex();
            }
        }
        t.end();
        RenderSystem.shadeModel(GL11.GL_FLAT);
        RenderSystem.enableCull();
        RenderSystem.enableAlphaTest();
        RenderSystem.enableTexture();
    }

    public static void rect(MatrixStack ms, float x, float y, float w, float h, float r, int color) {
        shape(ms, GL11.GL_POLYGON, x, y, w, h, r, color, color);
    }

    public static void gradient(MatrixStack ms, float x, float y, float w, float h, float r, int left, int right) {
        shape(ms, GL11.GL_POLYGON, x, y, w, h, r, left, right);
    }

    public static void outline(MatrixStack ms, float x, float y, float w, float h, float r, int left, int right) {
        GL11.glEnable(GL11.GL_LINE_SMOOTH);
        GL11.glLineWidth(2);
        shape(ms, GL11.GL_LINE_LOOP, x, y, w, h, r, left, right);
        GL11.glLineWidth(1);
        GL11.glDisable(GL11.GL_LINE_SMOOTH);
    }

    private static int program = -1, texture, texW, texH;
    private static long grabbed;

    private static int compile(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        return id;
    }

    private static void init() {
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, compile(GL20.GL_VERTEX_SHADER, "#version 120\nvoid main(){ gl_FrontColor = gl_Color; gl_Position = ftransform(); }"));
        GL20.glAttachShader(p, compile(GL20.GL_FRAGMENT_SHADER, "#version 120\nuniform sampler2D tex; uniform vec2 screen; uniform vec3 tint; uniform float amount, radius;\n"
                + "void main(){ vec2 uv = gl_FragCoord.xy / screen; vec3 s = texture2D(tex, uv).rgb;\n"
                + "  for(int i=0;i<12;i++){ float a = float(i)*2.39996; float r = radius*sqrt(float(i+1));\n"
                + "    s += texture2D(tex, uv + vec2(cos(a),sin(a))*r/screen).rgb; }\n"
                + "  gl_FragColor = vec4(mix(mix(s/13.0, gl_Color.rgb, gl_Color.a*0.6), tint, amount), 1.0); }"));
        GL20.glLinkProgram(p);
        program = GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0 ? 0 : p;
        texture = GL11.glGenTextures();
    }

    // снимок экрана не чаще одного раза за кадр (примерно)
    private static void grab() {
        long now = System.nanoTime();
        if (now - grabbed < 4_000_000L) return;
        grabbed = now;
        net.minecraft.client.MainWindow win = Minecraft.getInstance().getWindow();
        RenderSystem.bindTexture(texture);
        if (texW != win.getWidth() || texH != win.getHeight()) {
            texW = win.getWidth();
            texH = win.getHeight();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, texW, texH, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, 0L);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, texW, texH);
    }

    /** Стеклянная плашка; если размытие выключено или не работает, обычная полупрозрачная. */
    public static void glass(MatrixStack ms, float x, float y, float w, float h, float r, int tint) {
        if (!WatermarkConfig.HUDBLUR.get()) {
            rect(ms, x, y, w, h, r, tint);
            return;
        }
        if (program == -1) init();
        if (program == 0) {
            rect(ms, x, y, w, h, r, tint);
            return;
        }
        grab();
        float[] s = STYLES[WatermarkConfig.GLASSHUD.get()];
        int c = (int) s[0];
        GL20.glUseProgram(program);
        RenderSystem.bindTexture(texture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "tex"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "screen"), texW, texH);
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "tint"), (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "amount"), s[1]);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "radius"), s[2]);
        rect(ms, x, y, w, h, r, tint);
        GL20.glUseProgram(0);
    }
}
