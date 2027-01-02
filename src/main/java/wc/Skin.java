package wc;

import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.play.NetworkPlayerInfo;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.NativeImage;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.lang.reflect.Field;
import java.util.Map;

/** Свой скин из файла skin.png. Виден только на этом устройстве. */
final class Skin {
    private static ResourceLocation texture;
    private static boolean tried;
    // что было до подмены, чтобы вернуть
    private static NetworkPlayerInfo changed;
    private static ResourceLocation oldSkin;
    private static String oldModel;

    private static File find() {
        File[] dirs = {Config.dir(""), new File("/storage/emulated/0/Download"), new File("/storage/emulated/0/Pictures")};
        for (File dir : dirs) {
            File f = new File(dir, "skin.png");
            if (f.isFile()) return f;
        }
        return null;
    }

    /** Читает файл заново; null в ответе значит успех, иначе причина. */
    static String reload() {
        tried = true;
        texture = null;
        File file = find();
        if (file == null) return "Нет файла skin.png";
        try {
            BufferedImage source = ImageIO.read(file);
            if (source == null) return "Файл не открывается";
            int w = source.getWidth(), h = source.getHeight();
            if (w % 64 != 0 || w > 512 || h != w && h * 2 != w) return "Это не скин: нужен 64x64";
            int k = w / 64;
            BufferedImage skin = new BufferedImage(w, w, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = skin.createGraphics();
            g.drawImage(source, 0, 0, null);
            if (h != w) {
                // старый скин 64x32: левые рука и нога берутся с правых
                g.drawImage(source.getSubimage(0, 16 * k, 16 * k, 16 * k), 16 * k, 48 * k, null);
                g.drawImage(source.getSubimage(40 * k, 16 * k, 16 * k, 16 * k), 32 * k, 48 * k, null);
            }
            g.dispose();
            NativeImage image = new NativeImage(w, w, false);
            for (int x = 0; x < w; x++) {
                for (int y = 0; y < w; y++) {
                    int c = skin.getRGB(x, y);
                    image.setPixelRGBA(x, y, c & 0xFF00FF00 | (c & 0xFF) << 16 | c >> 16 & 0xFF);
                }
            }
            texture = Minecraft.getInstance().getTextureManager().register("waterclient_skin", new DynamicTexture(image));
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return "Файл не открывается";
        }
    }

    private static Field field(Class<?> type) {
        for (Field f : NetworkPlayerInfo.class.getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f;
            }
        }
        throw new IllegalStateException("no field " + type);
    }

    /** Раз в тик: игра может сама перезаписать скин, поэтому ставим заново. */
    @SuppressWarnings("unchecked")
    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        boolean on = Module.SKIN.on() && mc.player != null && mc.getConnection() != null;
        if (!on && changed == null) return;
        try {
            if (on) {
                if (!tried) reload();
                if (texture == null) return;
                NetworkPlayerInfo info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
                if (info == null) return;
                Map<MinecraftProfileTexture.Type, ResourceLocation> map = (Map<MinecraftProfileTexture.Type, ResourceLocation>) field(Map.class).get(info);
                if (changed != info) {
                    // заодно просим игру загрузить настоящий скин сейчас, а не поверх нашего
                    info.getSkinLocation();
                    changed = info;
                    oldSkin = map.get(MinecraftProfileTexture.Type.SKIN);
                    oldModel = (String) field(String.class).get(info);
                }
                map.put(MinecraftProfileTexture.Type.SKIN, texture);
                field(String.class).set(info, Module.SKIN_ARMS.get() == 0 ? "slim" : "default");
            } else {
                Map<MinecraftProfileTexture.Type, ResourceLocation> map = (Map<MinecraftProfileTexture.Type, ResourceLocation>) field(Map.class).get(changed);
                if (oldSkin == null) map.remove(MinecraftProfileTexture.Type.SKIN);
                else map.put(MinecraftProfileTexture.Type.SKIN, oldSkin);
                field(String.class).set(changed, oldModel);
                changed = null;
            }
        } catch (Exception e) {
            e.printStackTrace();
            changed = null;
        }
    }
}
