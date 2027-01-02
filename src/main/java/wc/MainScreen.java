package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.MultiplayerScreen;
import net.minecraft.client.gui.screen.OptionsScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.WorldSelectionScreen;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.fml.client.gui.screen.ModListScreen;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Random;

/** Своё главное меню: лёгкое, без картинок и шейдеров. */
public class MainScreen extends Screen {
    private static final int DOTS = 45;
    private static final float W = 180;
    private final float[][] dots = new float[DOTS][4];
    private final String[] labels = {"Одиночная игра", "Сетевая игра", "WaterClient", "Музыка", "Настройки", "Моды", "Выход"};
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm");
    private final long born = System.currentTimeMillis();
    private float k = 1;

    /** Середина левой колонки с кнопками. */
    private float column() {
        return 18 + W * k / 2;
    }

    public MainScreen() {
        super(new StringTextComponent("WaterClient"));
        Random r = new Random();
        for (float[] d : dots) {
            d[0] = r.nextFloat();
            d[1] = r.nextFloat();
            d[2] = 0.01f + r.nextFloat() * 0.03f;
            d[3] = 1 + r.nextFloat() * 2.5f;
        }
    }

    @Override
    protected void init() {
        Background.refresh();
    }

    @Override
    public void render(MatrixStack ms, int mx, int my, float pt) {
        float time = (System.currentTimeMillis() - born) / 1000f;
        int a = Gfx.accent(), a2 = Gfx.accent2();
        boolean picture = Background.draw(ms, width, height);
        if (picture) {
            // темнее только слева, под кнопками: правая часть картинки остаётся чистой
            Gfx.gradient(ms, 0, 0, width * 0.55f, height, 0, 0xC0120A1E, 0x00120A1E);
        } else {
            fillGradient(ms, 0, 0, width, height, 0xFF1A0F2E, 0xFF07040D);
            Gfx.gradient(ms, -40, height - 30 + (float) Math.sin(time) * 6, width + 80, 80, 40, Gfx.fade(a, 0.22f), Gfx.fade(a2, 0.22f));
        }
        for (float[] d : dots) {
            if (picture) break;
            float y = (d[1] - time * d[2]) % 1;
            if (y < 0) y += 1;
            float x = d[0] * width + (float) Math.sin(time + d[1] * 10) * 8;
            Gfx.rect(ms, x, y * height, d[3], d[3], d[3] / 2, Gfx.fade(a, 0.25f + d[3] * 0.15f));
        }

        k = Math.min(Math.min(1.2f, height * 0.95f / 300f), width * 0.42f / W);
        ms.pushPose();
        ms.translate(column(), height / 2f, 0);
        ms.scale(k, k, 1);
        float x = (mx - column()) / k, y = (my - height / 2f) / k;
        Gfx.alpha = Math.min(1, time * 3);
        String title = "WATERCLIENT", sub = "1.16.5  ·  " + clock.format(new Date());
        Gfx.text(ms, title, -W / 2, -144, 24, a, true);
        Gfx.text(ms, sub, -W / 2, -112, 9, 0xFFE4DEF4, false);
        for (int i = 0; i < labels.length; i++) {
            float by = -90 + i * 31;
            boolean hover = x > -W / 2 && x < W / 2 && y > by && y < by + 27;
            Gfx.rect(ms, -W / 2, by, W, 27, 10, hover ? Gfx.fade(a, 0.55f) : 0x90140D22);
            Gfx.border(ms, -W / 2, by, W, 27, 10, Gfx.fade(a, hover ? 0.9f : 0.35f), 0.8f);
            Gfx.text(ms, labels[i], -W / 2 + 14, by + 6, 11, 0xFFFFFFFF, true);
        }
        Gfx.alpha = 1;
        ms.popPose();
        Gfx.rect(ms, width - 66, height - 24, 60, 18, 7, 0xC0140D22);
        Extras.drawNotes(ms, width, height, System.currentTimeMillis());
        Gfx.text(ms, "Сменить фон", width - 36 - Gfx.width("Сменить фон", 7.5f, true) / 2, height - 20, 7.5f, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (mx > width - 66 && my > height - 24) {
            Effects.click();
            if (Background.files().isEmpty()) Extras.note("Нет картинок", false);
            else Background.next();
            Config.save();
            return true;
        }
        float x = (float) (mx - column()) / k, y = (float) (my - height / 2f) / k;
        for (int i = 0; i < labels.length; i++) {
            float by = -90 + i * 31;
            if (x > -W / 2 && x < W / 2 && y > by && y < by + 27) {
                Effects.click();
                press(i);
                return true;
            }
        }
        return false;
    }

    private void press(int i) {
        switch (i) {
            case 0: minecraft.setScreen(new WorldSelectionScreen(this)); break;
            case 1: minecraft.setScreen(new MultiplayerScreen(this)); break;
            case 2: minecraft.setScreen(new Menu(this)); break;
            case 3: minecraft.setScreen(new PlayerScreen(this)); break;
            case 4: minecraft.setScreen(new OptionsScreen(this, minecraft.options)); break;
            case 5: minecraft.setScreen(new ModListScreen(this)); break;
            default: minecraft.stop();
        }
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
