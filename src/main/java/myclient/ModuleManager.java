package myclient;

import net.minecraft.client.Minecraft;

import java.io.*;
import java.util.Properties;

/** Список модулей и настройки (config/myclient/settings.properties). */
public final class ModuleManager {
    public static final MusicPlayerModule MUSIC = new MusicPlayerModule();
    public static final WatermarkLyricsModule WATERMARK = new WatermarkLyricsModule(MUSIC);
    public static final Lyrics3DModule LYRICS_3D = new Lyrics3DModule(MUSIC);
    public static final Module[] ALL = {MUSIC, WATERMARK, LYRICS_3D};

    /** Режим слабого телефона: выключает 3D-текст. */
    public static boolean liteMode;

    private static final Properties SETTINGS = new Properties();

    public static File dir(String sub) {
        File d = new File(Minecraft.getInstance().gameDirectory, "config/myclient/" + sub);
        d.mkdirs();
        return d;
    }

    public static void load() {
        File f = new File(dir(""), "settings.properties");
        if (f.isFile()) {
            try (InputStream in = new FileInputStream(f)) {
                SETTINGS.load(in);
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
        for (Module m : ALL) m.setEnabled(!"false".equals(SETTINGS.getProperty(m.name)));
        liteMode = "true".equals(SETTINGS.getProperty("liteMode"));
        dir("music");
        dir("lyrics");
    }

    public static void save() {
        for (Module m : ALL) SETTINGS.setProperty(m.name, Boolean.toString(m.isEnabled()));
        SETTINGS.setProperty("liteMode", Boolean.toString(liteMode));
        try (OutputStream out = new FileOutputStream(new File(dir(""), "settings.properties"))) {
            SETTINGS.store(out, null);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private ModuleManager() {
    }
}
