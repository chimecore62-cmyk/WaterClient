package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;

/** Плащ с картинкой: встроенной или своей из папки. Изгибается и имеет толщину. */
final class Cape {
    private static final ResourceLocation DEMON = new ResourceLocation("waterclient", "textures/cape/demon.png");
    private static final int ROWS = 10, TW = 320, TH = 512;
    private static DynamicTexture custom;
    private static boolean tried;

    /** Где искать свою картинку: cape.png или cape.jpg. */
    private static File find() {
        File[] dirs = {Config.dir(""), new File("/storage/emulated/0/Download"), new File("/storage/emulated/0/Pictures")};
        for (File dir : dirs) {
            for (String name : new String[]{"cape.png", "cape.jpg", "cape.jpeg"}) {
                File f = new File(dir, name);
                if (f.isFile()) return f;
            }
        }
        return null;
    }

    static boolean reload() {
        tried = true;
        if (custom != null) {
            custom.close();
            custom = null;
        }
        File file = find();
        if (file == null) return false;
        try {
            BufferedImage source = ImageIO.read(file);
            if (source == null) return false;
            int w = source.getWidth(), h = source.getHeight();
            if (w == h * 2 && w % 64 == 0) {
                // обычный плащ Minecraft: берём только лицевую часть развёртки
                int k = w / 64;
                source = source.getSubimage(k, k, 10 * k, 16 * k);
            } else if (w * TH > h * TW) {
                // широкую картинку обрезаем по бокам, чтобы не сплющивать
                int cut = Math.max(1, h * TW / TH);
                source = source.getSubimage((w - cut) / 2, 0, cut, h);
            } else {
                int cut = Math.max(1, w * TH / TW);
                source = source.getSubimage(0, Math.max(0, (h - cut) / 3), w, Math.min(h, cut));
            }
            BufferedImage fit = new BufferedImage(TW, TH, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = fit.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, TW, TH, null);
            g.dispose();
            NativeImage image = new NativeImage(TW, TH, false);
            for (int x = 0; x < TW; x++) {
                for (int y = 0; y < TH; y++) {
                    int c = fit.getRGB(x, y);
                    // порядок цветов в игре обратный: ABGR
                    image.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
                }
            }
            custom = new DynamicTexture(image);
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    static void draw(MatrixStack ms, ClientPlayerEntity p, float pt, long now) {
        int kind = Module.CAPE_ART.get();
        if (kind == 0) return;
        Minecraft mc = Minecraft.getInstance();
        if (kind == 2 && !tried) reload();

        double px = MathHelper.lerp(pt, p.xo, p.getX()), py = MathHelper.lerp(pt, p.yo, p.getY()), pz = MathHelper.lerp(pt, p.zo, p.getZ());
        double yaw = Math.toRadians(MathHelper.rotLerp(pt, p.yBodyRotO, p.yBodyRot)), sin = Math.sin(yaw), cos = Math.cos(yaw);
        double time = now / 1000.0, duck = p.isCrouching() ? -0.25 : 0;
        double speed = Math.min(1, Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 4);
        ActiveRenderInfo camera = mc.gameRenderer.getMainCamera();
        Vector3d cam = camera.getPosition();

        // строки плаща: левый и правый край снаружи
        double[][] left = new double[ROWS + 1][], right = new double[ROWS + 1][];
        for (int i = 0; i <= ROWS; i++) {
            double t = i / (double) ROWS;
            double back = -0.18 - t * (0.1 + speed * 0.6) + Math.sin(time * (3 + speed * 6) - t * 4) * 0.05 * t - (duck < 0 ? 0.15 : 0);
            double up = py + 1.42 + duck - t * (1.05 - speed * 0.35);
            double half = 0.32 + t * 0.03;
            left[i] = new double[]{px + cos * half - sin * back - cam.x, up - cam.y, pz + sin * half + cos * back - cam.z};
            right[i] = new double[]{px - cos * half - sin * back - cam.x, up - cam.y, pz - sin * half + cos * back - cam.z};
        }

        RenderSystem.enableTexture();
        if (kind == 2 && custom != null) RenderSystem.bindTexture(custom.getId());
        else mc.getTextureManager().bind(DEMON);
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.color4f(1, 1, 1, 1);
        Matrix4f m = ms.last().pose();
        double tx = sin * 0.05, tz = -cos * 0.05;
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder b = tess.getBuilder();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_COLOR_TEX);
        for (int i = 0; i < ROWS; i++) {
            float v0 = i / (float) ROWS, v1 = (i + 1) / (float) ROWS;
            double[] a = left[i], c = right[i], d = right[i + 1], e = left[i + 1];
            // картинка смотрит назад от игрока
            vertex(b, m, a, tx, tz, 255, 0, v0);
            vertex(b, m, c, tx, tz, 255, 1, v0);
            vertex(b, m, d, tx, tz, 255, 1, v1);
            vertex(b, m, e, tx, tz, 255, 0, v1);
            // изнанка темнее
            vertex(b, m, a, 0, 0, 90, 0, v0);
            vertex(b, m, c, 0, 0, 90, 1, v0);
            vertex(b, m, d, 0, 0, 90, 1, v1);
            vertex(b, m, e, 0, 0, 90, 0, v1);
            // боковые грани
            vertex(b, m, a, 0, 0, 120, 0, v0);
            vertex(b, m, a, tx, tz, 120, 0.02f, v0);
            vertex(b, m, e, tx, tz, 120, 0.02f, v1);
            vertex(b, m, e, 0, 0, 120, 0, v1);
            vertex(b, m, c, 0, 0, 120, 1, v0);
            vertex(b, m, c, tx, tz, 120, 0.98f, v0);
            vertex(b, m, d, tx, tz, 120, 0.98f, v1);
            vertex(b, m, d, 0, 0, 120, 1, v1);
        }
        tess.end();
        RenderSystem.enableCull();
    }

    private static void vertex(BufferBuilder b, Matrix4f m, double[] p, double dx, double dz, int light, float u, float v) {
        b.vertex(m, (float) (p[0] + dx), (float) p[1], (float) (p[2] + dz)).color(light, light, light, 255).uv(u, v).endVertex();
    }
}
