package myclient;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;

/** Список песен и переключатели. Крупные кнопки для телефона. */
public class PlayerScreen extends Screen {
    private static final int PER_PAGE = 5;
    private final Screen parent;
    private int page;
    private String status = "";

    public PlayerScreen(Screen parent) {
        super(new StringTextComponent("Музыка"));
        this.parent = parent;
    }

    private void button(int x, int y, int w, String label, Runnable action) {
        addButton(new Button(x, y, w, 20, new StringTextComponent(label), b -> action.run()));
    }

    private void rebuild() {
        init(minecraft, width, height);
    }

    @Override
    protected void init() {
        MusicPlayerModule music = ModuleManager.MUSIC;
        music.refresh();
        List<File> tracks = music.tracks();
        int pages = Math.max(1, (tracks.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.min(page, pages - 1);
        int left = width / 2 - 150;
        for (int i = 0; i < PER_PAGE && page * PER_PAGE + i < tracks.size(); i++) {
            int n = page * PER_PAGE + i;
            String name = (n == music.trackIndex() ? "> " : "") + MusicPlayerModule.pretty(tracks.get(n));
            button(left, 28 + i * 22, 300, font.plainSubstrByWidth(name, 290), () -> {
                ModuleManager.MUSIC.setEnabled(true);
                music.play(n);
                rebuild();
            });
        }
        int y = 28 + PER_PAGE * 22 + 4;
        button(left, y, 56, "<", () -> { page = Math.max(0, page - 1); rebuild(); });
        button(left + 61, y, 56, "<<", music::previous);
        button(left + 122, y, 56, "Play/Пауза", music::toggle);
        button(left + 183, y, 56, ">>", music::next);
        button(left + 244, y, 56, ">", () -> { page++; rebuild(); });
        y += 24;
        toggle(left, y, "Ватермарка", ModuleManager.WATERMARK);
        toggle(left + 102, y, "3D текст", ModuleManager.LYRICS_3D);
        button(left + 204, y, 96, "Lite: " + onOff(ModuleManager.liteMode), () -> {
            ModuleManager.liteMode = !ModuleManager.liteMode;
            ModuleManager.save();
            rebuild();
        });
        button(left, y + 24, 96, "Вставить текст", this::paste);
        button(left + 102, y + 24, 96, "Тапы: тайминг", this::sync);
        button(left + 204, y + 24, 96, "Назад", this::onClose);
    }

    /** Берёт текст из буфера обмена и кладёт рядом с выбранной песней. */
    private void paste() {
        File song = ModuleManager.MUSIC.currentFile();
        String text = minecraft.keyboardHandler.getClipboard();
        if (song == null) {
            status = "Сначала выбери песню";
        } else if (text.trim().isEmpty()) {
            status = "Буфер пустой: скопируй текст";
        } else {
            try {
                Files.write(MusicPlayerModule.lyricsFile(song, ".txt").toPath(), text.getBytes(StandardCharsets.UTF_8));
                status = "Текст сохранён, теперь жми Тапы";
            } catch (IOException e) {
                status = "Не получилось сохранить";
            }
        }
    }

    private void sync() {
        File song = ModuleManager.MUSIC.currentFile();
        if (song == null) {
            status = "Сначала выбери песню";
            return;
        }
        File text = MusicPlayerModule.lyricsFile(song, ".txt");
        if (!text.isFile()) {
            status = "Сначала нажми Вставить текст";
            return;
        }
        minecraft.setScreen(new TapScreen(this, song, text));
    }

    private static String onOff(boolean value) {
        return value ? "вкл" : "выкл";
    }

    private void toggle(int x, int y, String label, Module module) {
        button(x, y, 96, label + ": " + onOff(module.isEnabled()), () -> {
            module.setEnabled(!module.isEnabled());
            ModuleManager.save();
            rebuild();
        });
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partial) {
        renderBackground(ms);
        drawCenteredString(ms, font, ModuleManager.MUSIC.tracks().isEmpty()
                ? "Положи песни в config/myclient/music или в Download"
                : status.isEmpty() ? "Музыка" : status, width / 2, 12, 0xFFFFFF);
        super.render(ms, mouseX, mouseY, partial);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
