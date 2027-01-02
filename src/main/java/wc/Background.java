package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.math.vector.Matrix4f;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Своя картинка фоном главного меню. */
final class Background {
    private static DynamicTexture texture;
    private static int width, height;
    private static String loaded;

    /** Все картинки: из папки backgrounds и menu.png или menu.jpg из Download. */
    static List<File> files() {
        List<File> out = new ArrayList<>();
        File[] all = Config.dir("backgrounds").listFiles();
        if (all != null) {
            Arrays.sort(all);
            for (File f : all) {
                String n = f.getName().toLowerCase();
                if (f.isFile() && (n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg"))) out.add(f);
            }
        }
        for (String name : new String[]{"menu.png", "menu.jpg", "menu.jpeg"}) {
            File f = new File("/storage/emulated/0/Download", name);
            if (f.isFile()) out.add(f);
        }
        return out;
    }

    /** 0 — обычный фон, дальше картинки по порядку. */
    static void next() {
        Config.set("background", (Config.get("background", 1) + 1) % (files().size() + 1));
        loaded = null;
    }

    static void refresh() {
        loaded = null;
    }

    private static void load() {
        if (loaded != null) return;
        List<File> all = files();
        int i = Math.min(Config.get("background", 1), all.size());
        String key = i == 0 ? "" : all.get(i - 1).getPath();
        loaded = key;
        if (texture != null) {
            texture.close();
            texture = null;
        }
        if (key.isEmpty()) return;
        try {
            BufferedImage source = ImageIO.read(new File(key));
            if (source == null) return;
            // большие фото уменьшаем, чтобы не занимать память телефона
            double k = Math.min(1.0, 1280.0 / Math.max(source.getWidth(), source.getHeight()));
            width = Math.max(1, (int) (source.getWidth() * k));
            height = Math.max(1, (int) (source.getHeight() * k));
            BufferedImage fit = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = fit.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, width, height, null);
            g.dispose();
            NativeImage image = new NativeImage(width, height, false);
            for (int x = 0; x < width; x++) {
                for (int y = 0; y < height; y++) {
                    int c = fit.getRGB(x, y);
                    image.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
                }
            }
            texture = new DynamicTexture(image);
        } catch (Throwable e) {
            e.printStackTrace();
        }
    }

    /** Рисует картинку на весь экран с обрезкой краёв; false, если её нет. */
    static boolean draw(MatrixStack ms, int screenWidth, int screenHeight) {
        load();
        if (texture == null) return false;
        float screen = screenWidth / (float) screenHeight, picture = width / (float) height;
        float cutX = picture > screen ? (1 - screen / picture) / 2 : 0, cutY = picture < screen ? 1 - picture / screen : 0;
        float top = cutY * 0.15f, bottom = 1 - cutY * 0.85f;
        RenderSystem.enableTexture();
        RenderSystem.bindTexture(texture.getId());
        RenderSystem.color4f(1, 1, 1, 1);
        Matrix4f m = ms.last().pose();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuilder();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        b.vertex(m, 0, screenHeight, 0).uv(cutX, bottom).endVertex();
        b.vertex(m, screenWidth, screenHeight, 0).uv(1 - cutX, bottom).endVertex();
        b.vertex(m, screenWidth, 0, 0).uv(1 - cutX, top).endVertex();
        b.vertex(m, 0, 0, 0).uv(cutX, top).endVertex();
        t.end();
        return true;
    }
}
