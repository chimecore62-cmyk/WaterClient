package wc;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** Все настройки в одном JSON. */
public class Config {
    private static JsonObject data = new JsonObject();
    private static boolean dirty;

    public static File dir(String sub) {
        File f = new File(Minecraft.getInstance().gameDirectory, "config/waterclient/" + sub);
        f.mkdirs();
        return f;
    }

    private static File file() {
        return new File(dir(""), "config.json");
    }

    public static void load() {
        try {
            if (file().isFile()) data = new JsonParser().parse(new String(Files.readAllBytes(file().toPath()), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            data = new JsonObject();
        }
    }

    public static void save() {
        if (!dirty) return;
        try {
            Files.write(file().toPath(), data.toString().getBytes(StandardCharsets.UTF_8));
            dirty = false;
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static int get(String key, int standard) {
        return data.has(key) ? data.get(key).getAsInt() : standard;
    }

    public static void set(String key, int value) {
        data.addProperty(key, value);
        dirty = true;
    }

    public static void reset() {
        data = new JsonObject();
        dirty = true;
        save();
    }
}
