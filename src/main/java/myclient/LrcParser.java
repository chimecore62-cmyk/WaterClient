package myclient;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Разбор .lrc: [mm:ss.xx] Текст строки. */
public final class LrcParser {
    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:[.:,]\\d+)?)\\]");
    private static final Pattern OFFSET = Pattern.compile("\\[offset:\\s*([+-]?\\d+)\\]");

    public static final class Lyrics {
        public static final Lyrics EMPTY = new Lyrics(new long[0], new String[0]);
        final long[] times;
        final String[] lines;

        Lyrics(long[] times, String[] lines) {
            this.times = times;
            this.lines = lines;
        }

        public boolean isEmpty() {
            return times.length == 0;
        }

        public long lastTime() {
            return times.length == 0 ? 0 : times[times.length - 1];
        }

        public String line(int i) {
            return i >= 0 && i < lines.length ? lines[i] : "";
        }

        /** Номер строки, которая звучит в этот момент, или -1. */
        public int indexAt(long ms) {
            int low = 0, high = times.length - 1, found = -1;
            while (low <= high) {
                int mid = (low + high) >>> 1;
                if (times[mid] <= ms) {
                    found = mid;
                    low = mid + 1;
                } else {
                    high = mid - 1;
                }
            }
            return found;
        }
    }

    public static Lyrics load(File file) {
        if (file == null || !file.isFile()) return Lyrics.EMPTY;
        try {
            byte[] bytes = Files.readAllBytes(file.toPath());
            String text = new String(bytes, StandardCharsets.UTF_8);
            // старые файлы часто в кодировке Windows
            if (text.indexOf('\uFFFD') >= 0) text = new String(bytes, "windows-1251");
            return parse(text);
        } catch (IOException e) {
            e.printStackTrace();
            return Lyrics.EMPTY;
        }
    }

    public static Lyrics parse(String text) {
        TreeMap<Long, String> map = new TreeMap<>();
        long offset = 0;
        for (String line : text.split("\r?\n")) {
            Matcher o = OFFSET.matcher(line);
            if (o.find()) {
                offset = Long.parseLong(o.group(1));
                continue;
            }
            Matcher m = STAMP.matcher(line);
            List<Long> stamps = new ArrayList<>();
            int end = 0;
            while (m.find()) {
                double seconds = Double.parseDouble(m.group(2).replace(',', '.').replace(':', '.'));
                stamps.add(Long.parseLong(m.group(1)) * 60000 + Math.round(seconds * 1000));
                end = m.end();
            }
            if (stamps.isEmpty()) continue;
            String words = line.substring(end).replaceAll("<[^>]*>", "").trim();
            for (long t : stamps) map.put(t, words);
        }
        long[] times = new long[map.size()];
        String[] lines = new String[map.size()];
        int i = 0;
        for (Map.Entry<Long, String> e : map.entrySet()) {
            times[i] = Math.max(0, e.getKey() - offset);
            lines[i++] = e.getValue();
        }
        return new Lyrics(times, lines);
    }

    private LrcParser() {
    }
}
