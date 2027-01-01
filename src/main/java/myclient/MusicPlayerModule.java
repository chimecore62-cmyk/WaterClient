package myclient;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Плеер и мини-виджет. Трек: звуковой файл или только .lrc (тогда идёт тихий таймер). */
public class MusicPlayerModule extends Module {
    private static final int WIDGET_W = 150, WIDGET_H = 40;

    private final AudioPlayer audio = new AudioPlayer();
    private List<File> tracks = new ArrayList<>();
    private int index = -1;
    private LrcParser.Lyrics lyrics = LrcParser.Lyrics.EMPTY;

    private String title = "", artist = "", header = "", timeText = "0:00 / 0:00";
    private boolean paused, silent, headerDirty;
    private long durationMs, positionMs, timerStart, timerBase, shownSecond = -1;
    private String line = "";
    private int lineIndex = -1, lineSerial, tick;

    // где сейчас виджет, чтобы ловить нажатия
    private int widgetX, widgetY;

    public MusicPlayerModule() {
        super("MusicPlayer", "UTILS");
    }

    public String title() {
        return title;
    }

    public String artist() {
        return artist;
    }

    public long duration() {
        return durationMs;
    }

    public long position() {
        return positionMs;
    }

    public boolean hasTrack() {
        return index >= 0;
    }

    public boolean isPlaying() {
        return isEnabled() && index >= 0 && !paused && !audio.loading();
    }

    /** Текущая строка; пустая, если петь нечего. */
    public String currentLine() {
        return line;
    }

    /** Растёт при каждой смене строки. */
    public int lineSerial() {
        return lineSerial;
    }

    public List<File> tracks() {
        return tracks;
    }

    public int trackIndex() {
        return index;
    }

    private static String base(File f) {
        String n = f.getName();
        int dot = n.lastIndexOf('.');
        return dot < 0 ? n : n.substring(0, dot);
    }

    private static boolean isAudio(String n) {
        return n.endsWith(".mp3") || n.endsWith(".ogg") || n.endsWith(".wav");
    }

    /** Название без приписки сайта вида _hitmo.net. */
    public static String pretty(File f) {
        return base(f).replace('_', ' ').replaceAll("\\s*\\S+\\.(net|com|ru|org|me|kz)\\b", "").trim();
    }

    public File currentFile() {
        return index >= 0 ? tracks.get(index) : null;
    }

    /** Файл с текстом этой песни в config/myclient/lyrics. */
    public static File lyricsFile(File song, String ext) {
        return new File(ModuleManager.dir("lyrics"), base(song) + ext);
    }

    /** Точная позиция прямо сейчас, для тапов. */
    public long livePosition() {
        if (index < 0 || audio.loading()) return 0;
        if (!silent) return audio.position();
        return timerBase + (paused ? 0 : System.currentTimeMillis() - timerStart);
    }

    public void refresh() {
        File playing = index >= 0 ? tracks.get(index) : null;
        List<File> found = new ArrayList<>();
        List<String> withAudio = new ArrayList<>();
        File[] dirs = {ModuleManager.dir("music"), new File("/storage/emulated/0/Download"), new File("/storage/emulated/0/Music")};
        for (File dir : dirs) {
            File[] all = dir.listFiles();
            if (all == null) continue;
            Arrays.sort(all);
            for (File f : all) {
                if (f.isFile() && isAudio(f.getName().toLowerCase())) {
                    found.add(f);
                    withAudio.add(base(f));
                }
            }
        }
        File[] texts = ModuleManager.dir("lyrics").listFiles();
        if (texts != null) {
            Arrays.sort(texts);
            for (File f : texts) {
                if (f.getName().toLowerCase().endsWith(".lrc") && !withAudio.contains(base(f))) found.add(f);
            }
        }
        tracks = found;
        index = playing == null ? -1 : found.indexOf(playing);
        if (playing != null && index < 0) stop();
    }

    public void play(int i) {
        if (tracks.isEmpty()) return;
        index = Math.floorMod(i, tracks.size());
        File f = tracks.get(index);

        lyrics = load(f);

        String name = pretty(f);
        int dash = name.indexOf(" - ");
        artist = dash < 0 ? "" : name.substring(0, dash).trim();
        title = dash < 0 ? name : name.substring(dash + 3).trim();
        headerDirty = true;

        paused = false;
        positionMs = 0;
        shownSecond = -1;
        setLine(-1);
        silent = !isAudio(f.getName().toLowerCase());
        if (silent) {
            audio.stop();
            durationMs = lyrics.lastTime() + 5000;
            timerBase = 0;
            timerStart = System.currentTimeMillis();
        } else {
            durationMs = 0;
            audio.open(f);
        }
        refreshTexts();
    }

    private static LrcParser.Lyrics load(File song) {
        File lrc = lyricsFile(song, ".lrc");
        if (!lrc.isFile()) lrc = new File(song.getParentFile(), base(song) + ".lrc");
        return LrcParser.load(lrc);
    }

    public void reloadLyrics() {
        if (index < 0) return;
        lyrics = load(tracks.get(index));
        setLine(lyrics.indexAt(positionMs));
    }

    public void next() {
        if (index < 0) refresh();
        play(index + 1);
    }

    public void previous() {
        if (index < 0) refresh();
        play(index < 0 ? 0 : index - 1);
    }

    public void toggle() {
        if (index < 0) {
            next();
            return;
        }
        long now = System.currentTimeMillis();
        if (silent) {
            if (paused) timerStart = now;
            else timerBase += now - timerStart;
        }
        paused = !paused;
        audio.pause(paused);
    }

    public void stop() {
        audio.stop();
        index = -1;
        lyrics = LrcParser.Lyrics.EMPTY;
        setLine(-1);
    }

    @Override
    public void onDisable() {
        stop();
    }

    private float volume() {
        return Minecraft.getInstance().options.getSoundSourceVolume(net.minecraft.util.SoundCategory.MASTER);
    }

    @Override
    public void onTick() {
        if (index < 0) return;
        if (!silent) {
            if (audio.poll(paused, volume())) {
                durationMs = audio.duration();
                shownSecond = -1;
            }
            if (audio.failed) {
                header = "Не открылся файл";
                return;
            }
            if (audio.loading()) return;
            if (audio.lost()) {
                stop();
                return;
            }
        }
        // 20 тиков в секунду, а текст пересчитываем раз в 250 мс
        if (++tick % 5 != 0) return;
        positionMs = silent
                ? timerBase + (paused ? 0 : System.currentTimeMillis() - timerStart)
                : audio.position();
        if (!paused && (silent ? positionMs >= durationMs : audio.finished())) {
            next();
            return;
        }
        if (!silent) audio.volume(volume());
        refreshTexts();
    }

    private void refreshTexts() {
        int i = lyrics.indexAt(positionMs);
        if (i != lineIndex) setLine(i);
        long second = positionMs / 1000;
        if (second != shownSecond) {
            shownSecond = second;
            timeText = time(positionMs) + " / " + time(durationMs);
        }
    }

    private void setLine(int i) {
        lineIndex = i;
        line = lyrics.line(i);
        lineSerial++;
    }

    private static String time(long ms) {
        long s = ms / 1000;
        return (s / 60) + (s % 60 < 10 ? ":0" : ":") + (s % 60);
    }

    @Override
    public void onRenderHud(MatrixStack ms, int width, int height) {
        if (index < 0) return;
        FontRenderer font = Minecraft.getInstance().font;
        if (headerDirty) {
            headerDirty = false;
            String full = artist.isEmpty() ? title : artist + " - " + title;
            header = font.width(full) <= WIDGET_W - 12 ? full
                    : font.plainSubstrByWidth(full, WIDGET_W - 12 - font.width("...")) + "...";
        }
        int x = widgetX = 4, y = widgetY = height / 2 - WIDGET_H / 2;
        AbstractGui.fill(ms, x, y, x + WIDGET_W, y + WIDGET_H, 0xA0101016);
        border(ms, x, y, WIDGET_W, WIDGET_H, 0x60FFFFFF);
        float done = durationMs <= 0 ? 0 : Math.min(1f, positionMs / (float) durationMs);
        AbstractGui.fill(ms, x + 6, y + 16, x + WIDGET_W - 6, y + 18, 0x40FFFFFF);
        AbstractGui.fill(ms, x + 6, y + 16, x + 6 + (int) ((WIDGET_W - 12) * done), y + 18, 0xFF6CB8FF);
        RenderSystem.enableBlend();
        font.draw(ms, header, x + 6, y + 5, 0xFFFFFFFF);
        font.draw(ms, "<<", x + 10, y + 27, 0xFFFFFFFF);
        font.draw(ms, paused ? ">" : "||", x + 34, y + 27, 0xFFFFFFFF);
        font.draw(ms, ">>", x + 56, y + 27, 0xFFFFFFFF);
        font.draw(ms, timeText, x + WIDGET_W - 6 - font.width(timeText), y + 27, 0xFFB0B0B8);
    }

    static void border(MatrixStack ms, int x, int y, int w, int h, int color) {
        AbstractGui.fill(ms, x, y, x + w, y + 1, color);
        AbstractGui.fill(ms, x, y + h - 1, x + w, y + h, color);
        AbstractGui.fill(ms, x, y + 1, x + 1, y + h - 1, color);
        AbstractGui.fill(ms, x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    /** Нажатие по виджету (работает, когда открыт чат). */
    public boolean click(double mx, double my) {
        if (index < 0 || mx < widgetX || mx > widgetX + WIDGET_W || my < widgetY + 22 || my > widgetY + WIDGET_H) return false;
        double dx = mx - widgetX;
        if (dx < 28) previous();
        else if (dx < 50) toggle();
        else if (dx < 76) next();
        else return false;
        return true;
    }
}
