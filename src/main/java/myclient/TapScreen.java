package myclient;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

/** Тайминг тапами: песня играет, на начале каждой строки жмёшь кнопку. */
public class TapScreen extends Screen {
    private final Screen parent;
    private final File song;
    private final List<String> lines = new ArrayList<>();
    private final StringBuilder result = new StringBuilder();
    private int next;
    private boolean started;
    private String status = "";

    TapScreen(Screen parent, File song, File text) {
        super(new StringTextComponent("Тайминг"));
        this.parent = parent;
        this.song = song;
        try {
            byte[] bytes = Files.readAllBytes(text.toPath());
            for (String s : new String(bytes, StandardCharsets.UTF_8).split("\r?\n")) {
                if (!s.trim().isEmpty()) lines.add(s.trim());
            }
        } catch (IOException e) {
            status = "Не открылся файл с текстом";
        }
    }

    @Override
    protected void init() {
        MusicPlayerModule music = ModuleManager.MUSIC;
        // песню запускаем с начала, один раз
        if (!started) {
            started = true;
            music.play(music.trackIndex());
        }
        addButton(new Button(width / 2 - 100, height / 2 + 10, 200, 20, new StringTextComponent("СЕЙЧАС!"), b -> tap()));
        addButton(new Button(width / 2 - 100, height / 2 + 40, 200, 20, new StringTextComponent("Сохранить и выйти"), b -> {
            save();
            onClose();
        }));
    }

    private void tap() {
        MusicPlayerModule music = ModuleManager.MUSIC;
        long at = music.livePosition();
        if (next >= lines.size() || at <= 0 || !song.equals(music.currentFile())) return;
        long cs = at / 10 % 100, s = at / 1000 % 60, min = at / 60000;
        result.append('[').append(min < 10 ? "0" : "").append(min).append(':')
                .append(s < 10 ? "0" : "").append(s).append('.')
                .append(cs < 10 ? "0" : "").append(cs).append(']')
                .append(lines.get(next++)).append('\n');
        if (next == lines.size()) {
            save();
            status = "Готово, тайминг сохранён";
        }
    }

    private void save() {
        if (next == 0) return;
        try {
            Files.write(MusicPlayerModule.lyricsFile(song, ".lrc").toPath(), result.toString().getBytes(StandardCharsets.UTF_8));
            MusicPlayerModule music = ModuleManager.MUSIC;
            if (song.equals(music.currentFile())) music.reloadLyrics();
        } catch (IOException e) {
            status = "Не получилось сохранить";
        }
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partial) {
        renderBackground(ms);
        String line = next < lines.size() ? lines.get(next) : "";
        drawCenteredString(ms, font, next + " / " + lines.size(), width / 2, height / 2 - 44, 0xA0A0A0);
        drawCenteredString(ms, font, font.plainSubstrByWidth(line, width - 20), width / 2, height / 2 - 24, 0xFFFFFF);
        drawCenteredString(ms, font, status, width / 2, height / 2 - 6, 0x9FD4FF);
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
