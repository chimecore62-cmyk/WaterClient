package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;

/** Полупрозрачные светящиеся фигуры в мире. */
public class Draw {
    public static void start() {
        Minecraft.getMinecraft().entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 1, 1, 0);
        GlStateManager.disableAlpha();
        GlStateManager.depthMask(false);
    }

    public static void stop() {
        GlStateManager.depthMask(true);
        GlStateManager.enableAlpha();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableBlend();
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
    }

    public static void quad(int c, int a, double... v) {
        shape(GL11.GL_QUADS, c, a, v);
    }

    public static void line(int c, double... v) {
        shape(GL11.GL_LINES, c, 255, v);
    }

    private static void shape(int mode, int c, int a, double[] v) {
        Tessellator t = Tessellator.getInstance();
        WorldRenderer w = t.getWorldRenderer();
        w.begin(mode, DefaultVertexFormats.POSITION_COLOR);
        for (int i = 0; i < v.length; i += 3) {
            w.pos(v[i], v[i + 1], v[i + 2]).color(c >> 16 & 255, c >> 8 & 255, c & 255, a).endVertex();
        }
        t.draw();
    }

    public static void ring(double x, double y, double z, double in, double out, int c, int a) {
        for (int i = 0; i < 24; i++) {
            double p = i * Math.PI / 12, q = (i + 1) * Math.PI / 12;
            quad(c, a, x + Math.cos(p) * in, y, z + Math.sin(p) * in, x + Math.cos(p) * out, y, z + Math.sin(p) * out,
                    x + Math.cos(q) * out, y, z + Math.sin(q) * out, x + Math.cos(q) * in, y, z + Math.sin(q) * in);
        }
    }
}
