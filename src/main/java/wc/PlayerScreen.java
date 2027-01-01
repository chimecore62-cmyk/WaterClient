package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Список песен, управление и синхронизация текста тапами. */
public class PlayerScreen extends Screen {
    private final Screen parent;
    private List<File> songs;
    private float scroll, pressY, lastY;
    private boolean dragged;
    private String status = "";
    // синхронизация: строки и их время
    private List<String> sync;
    private final List<Long> stamps = new ArrayList<>();

    public PlayerScreen(Screen parent) {
        super(new StringTextComponent("Music"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        songs = Music.songs();
    }

    private float left() {
        return width / 2f - Math.min(190, width / 2f - 6);
    }

    private float panel() {
        return width - left() * 2;
    }

    private static final String[] BUTTONS = {"◄◄", "Пауза", "►►", "Стоп", "Повтор", "Микс", "-", "+"};
    private static final String[] TEXT = {"Вставить текст", "Тапы: тайминг", "Назад"};

    @Override
    public void render(MatrixStack ms, int mx, int my, float pt) {
        int a = Gfx.accent();
        float x = left(), w = panel();
        Gfx.rect(ms, -2, -2, width + 4, height + 4, 0, 0xA0050208);
        Gfx.rect(ms, x, 4, w, height - 8, 12, 0xF2171026);
        Gfx.border(ms, x, 4, w, height - 8, 12, Gfx.fade(a, 0.6f), 1);

        if (sync != null) {
            int i = stamps.size();
            center(ms, "Тапай, когда начинается строка", 14, 9, 0xFF9B93B4, false);
            center(ms, i > 0 ? sync.get(i - 1) : "...", height / 2f - 34, 9, 0xFF8A82A0, false);
            center(ms, i < sync.size() ? sync.get(i) : "Готово", height / 2f - 10, 14, 0xFFFFFFFF, true);
            center(ms, i + 1 < sync.size() ? sync.get(i + 1) : "", height / 2f + 16, 9, a, false);
            center(ms, Music.time(Music.position()) + "   " + i + " / " + sync.size(), height - 44, 10, 0xFFFFFFFF, false);
            center(ms, "[ Отмена ]", height - 24, 9, 0xFFFF7080, false);
            return;
        }

        File cur = Music.current();
        String title = Music.loading() ? "Загружаю..." : cur == null ? "Выбери песню" : Music.names(cur)[1];
        Gfx.text(ms, Gfx.cut(title, 11, true, w - 20), x + 10, 8, 11, 0xFFFFFFFF, true);
        Gfx.text(ms, Gfx.cut(!Music.error.isEmpty() ? Music.error : !status.isEmpty() ? status : cur == null ? "MP3, OGG, WAV из «Загрузок»"
                : Music.names(cur)[0], 8, false, w - 20), x + 10, 23, 8, 0xFF9B93B4, false);

        float top = 38, bottom = height - 78;
        scroll = Math.max(0, Math.min(scroll, songs.size() * 18 - (bottom - top)));
        Gfx.scissor(x, top, w, bottom - top);
        for (int i = 0; i < songs.size(); i++) {
            float y = top + i * 18 - scroll;
            if (y < top - 18 || y > bottom) continue;
            File f = songs.get(i);
            String[] n = Music.names(f);
            Gfx.rect(ms, x + 8, y, w - 16, 16, 6, f.equals(cur) ? Gfx.fade(a, 0.5f) : 0x14FFFFFF);
            Gfx.text(ms, Gfx.cut(n[0].isEmpty() ? n[1] : n[0] + " - " + n[1], 9, false, w - 32), x + 14, y + 2, 9, 0xFFFFFFFF, false);
        }
        Gfx.noScissor();
        if (songs.isEmpty()) {
            center(ms, "Песен не видно. Положи файл сюда:", 50, 8, 0xFFFFD060, false);
            center(ms, Gfx.cut(Config.dir("music").getAbsolutePath(), 7, false, w - 10), 64, 7, 0xFFFFFFFF, false);
        }

        // прогресс, по нему можно перематывать
        long d = Music.duration(), at = Music.position();
        Gfx.text(ms, Music.time(at), x + 8, height - 74, 8, 0xFF9B93B4, false);
        Gfx.text(ms, Music.time(d), x + w - 8 - Gfx.width(Music.time(d), 8, false), height - 74, 8, 0xFF9B93B4, false);
        Gfx.rect(ms, x + 40, height - 69, w - 80, 4, 2, 0x30FFFFFF);
        if (cur != null && d > 0) Gfx.rect(ms, x + 40, height - 69, Math.max(4, (w - 80) * at / d), 4, 2, a);

        float bw = (w - 16) / BUTTONS.length;
        for (int i = 0; i < BUTTONS.length; i++) {
            boolean lit = i == 4 && Config.get("repeat", 0) == 1 || i == 5 && Config.get("shuffle", 0) == 1;
            button(ms, i == 1 && Music.paused() ? "Играть" : BUTTONS[i], x + 8 + i * bw, height - 58, bw - 3, lit ? a : 0x22FFFFFF);
        }
        float tw = (w - 16) / 3;
        for (int i = 0; i < 3; i++) button(ms, TEXT[i], x + 8 + i * tw, height - 36, tw - 3, 0x22FFFFFF);
        center(ms, "Громкость " + Music.volume() * 10 + "%   ·   строк текста: " + Lyrics.lines.length, height - 16, 7, 0xFF8A82A0, false);
    }

    private void center(MatrixStack ms, String s, float y, float size, int color, boolean bold) {
        s = Gfx.cut(s, size, bold, panel() - 12);
        Gfx.text(ms, s, width / 2f - Gfx.width(s, size, bold) / 2, y, size, color, bold);
    }

    private void button(MatrixStack ms, String s, float x, float y, float w, int color) {
        Gfx.rect(ms, x, y, w, 18, 7, color);
        s = Gfx.cut(s, 8, true, w - 2);
        Gfx.text(ms, s, x + w / 2 - Gfx.width(s, 8, true) / 2, y + 4, 8, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        pressY = lastY = (float) my;
        dragged = false;
        if (sync != null) {
            if (my > height - 30) {
                sync = null;
            } else if (stamps.size() < sync.size() && Music.current() != null) {
                stamps.add(Music.position());
                if (stamps.size() == sync.size()) finishSync();
            }
            dragged = true;
        }
        return true;
    }

    private void finishSync() {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < sync.size(); i++) {
            long t = stamps.get(i);
            out.append(String.format("[%02d:%02d.%02d]", t / 60000, t / 1000 % 60, t / 10 % 100)).append(sync.get(i)).append('\n');
        }
        File song = Music.current();
        write(Lyrics.save(Music.base(song), ".lrc"), out.toString());
        Lyrics.load(song, Music.duration());
        status = "Тайминг сохранён";
        sync = null;
    }

    private void write(File f, String text) {
        try {
            Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            status = "Не удалось сохранить";
        }
    }

    private void text(int i) {
        File song = Music.current();
        if (i == 2) {
            onClose();
        } else if (song == null) {
            status = "Сначала включи песню";
        } else if (i == 0) {
            String clip = minecraft.keyboardHandler.getClipboard();
            if (Lyrics.plain(clip).isEmpty()) {
                status = "Сначала скопируй текст песни";
                return;
            }
            // новый текст заменяет старый тайминг
            Lyrics.save(Music.base(song), ".lrc").delete();
            write(Lyrics.save(Music.base(song), clip.trim().startsWith("[") ? ".lrc" : ".txt"), clip);
            Lyrics.load(song, Music.duration());
            status = "Текст вставлен, строк: " + Lyrics.lines.length;
        } else {
            List<String> lines = new ArrayList<>();
            for (String s : Lyrics.lines) if (!s.isEmpty()) lines.add(s);
            if (lines.isEmpty()) {
                status = "Сначала вставь текст";
                return;
            }
            sync = lines;
            stamps.clear();
            Music.seek(0);
            if (Music.paused()) Music.toggle();
        }
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (Math.abs(my - pressY) > 5) dragged = true;
        if (dragged && sync == null) scroll -= (float) (my - lastY);
        lastY = (float) my;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragged || sync != null) return true;
        float x = left(), w = panel();
        status = "";
        if (my > 38 && my < height - 78) {
            int i = (int) ((my - 38 + scroll) / 18);
            if (i >= 0 && i < songs.size() && mx > x && mx < x + w) Music.play(songs.get(i));
        } else if (my >= height - 76 && my < height - 60) {
            Music.seek((long) (Music.duration() * Math.max(0, Math.min(1, (mx - x - 40) / (w - 80)))));
        } else if (my >= height - 58 && my < height - 40 && mx > x + 8 && mx < x + w - 8) {
            int i = (int) ((mx - x - 8) / ((w - 16) / BUTTONS.length));
            if (i == 0) Music.step(-1);
            else if (i == 1) Music.toggle();
            else if (i == 2) Music.step(1);
            else if (i == 3) Music.stop();
            else if (i == 4) Config.set("repeat", 1 - Config.get("repeat", 0));
            else if (i == 5) Config.set("shuffle", 1 - Config.get("shuffle", 0));
            else Music.volume(Music.volume() + (i == 6 ? -1 : 1));
        } else if (my >= height - 36 && my < height - 18 && mx > x + 8 && mx < x + w - 8) {
            text(Math.min(2, (int) ((mx - x - 8) / ((w - 16) / 3))));
        }
        Config.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (float) delta * 30;
        return true;
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
