package wc;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Текст текущей песни: .lrc, .json или простой .txt. */
public class Lyrics {
    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:[.,]\\d+)?)\\]");
    static volatile long[] times = new long[0];
    static volatile String[] lines = new String[0];

    static File save(String base, String ext) {
        return new File(Config.dir("lyrics"), base + ext);
    }

    /** Свой файл из config/waterclient/lyrics важнее того, что лежит рядом с песней. */
    private static File find(File song, String ext) {
        String base = Music.base(song);
        File mine = save(base, ext);
        return mine.isFile() ? mine : new File(song.getParentFile(), base + ext);
    }

    static String read(File f) throws IOException {
        byte[] b = Files.readAllBytes(f.toPath());
        String s = new String(b, StandardCharsets.UTF_8);
        // старые файлы часто в кодировке Windows
        if (s.indexOf('\uFFFD') >= 0) s = new String(b, "windows-1251");
        return s.startsWith("\uFEFF") ? s.substring(1) : s;
    }

    static List<String> plain(String text) {
        List<String> out = new ArrayList<>();
        for (String s : text.split("\r?\n")) if (!s.trim().isEmpty()) out.add(s.trim());
        return out;
    }

    static void load(File song, long duration) {
        TreeMap<Long, String> map = new TreeMap<>();
        try {
            File lrc = find(song, ".lrc"), json = find(song, ".json"), txt = find(song, ".txt");
            if (lrc.isFile()) {
                for (String line : read(lrc).split("\r?\n")) {
                    Matcher m = STAMP.matcher(line);
                    List<Long> stamps = new ArrayList<>();
                    int end = 0;
                    while (m.find()) {
                        stamps.add(Long.parseLong(m.group(1)) * 60000 + (long) (Double.parseDouble(m.group(2).replace(',', '.')) * 1000));
                        end = m.end();
                    }
                    for (long t : stamps) map.put(t, line.substring(end).replaceAll("<[^>]*>", "").trim());
                }
            } else if (json.isFile()) {
                for (JsonElement e : new JsonParser().parse(read(json)).getAsJsonArray()) {
                    JsonObject o = e.getAsJsonObject();
                    map.put(o.get("timeMs").getAsLong(), o.get("text").getAsString());
                }
            } else if (txt.isFile()) {
                // без таймингов строки делят песню поровну
                List<String> all = plain(read(txt));
                for (int i = 0; i < all.size(); i++) map.put(duration * i / all.size(), all.get(i));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        long[] t = new long[map.size()];
        int i = 0;
        for (long v : map.keySet()) t[i++] = v;
        lines = map.values().toArray(new String[0]);
        times = t;
    }

    static int index(long at) {
        long[] t = times;
        int low = 0, high = t.length - 1, found = -1;
        while (low <= high) {
            int mid = (low + high) >>> 1;
            if (t[mid] <= at) {
                found = mid;
                low = mid + 1;
            } else {
                high = mid - 1;
            }
        }
        return found;
    }

    static String line(int i) {
        String[] l = lines;
        return i >= 0 && i < l.length ? l[i] : "";
    }

    static float progress(int i, long at) {
        long[] t = times;
        if (i < 0 || i >= t.length) return 0;
        long to = i + 1 < t.length ? t[i + 1] : t[i] + 4000;
        return Math.max(0, Math.min(1, (at - t[i]) / (float) Math.max(1, to - t[i])));
    }
}
