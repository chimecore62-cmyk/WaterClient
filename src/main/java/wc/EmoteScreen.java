package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;

/** Выбор эмоции крупными кнопками. */
public class EmoteScreen extends Screen {
    private static final int BW = 96, BH = 26, GAP = 6;

    public EmoteScreen() {
        super(new StringTextComponent("Эмоции"));
    }

    private float bx(int i) {
        return width / 2f - BW - GAP / 2f + i % 2 * (BW + GAP);
    }

    private float by(int i) {
        int rows = (Emotes.NAMES.length + 2) / 2;
        return height / 2f - rows * (BH + GAP) / 2f + i / 2 * (BH + GAP) + 8;
    }

    private String label(int i) {
        return i < Emotes.NAMES.length ? Emotes.NAMES[i] : "Стоп";
    }

    @Override
    public void render(MatrixStack ms, int mx, int my, float pt) {
        Gfx.rect(ms, 0, 0, width, height, 0, 0x80080410);
        String title = "Эмоции и танцы";
        Gfx.text(ms, title, width / 2f - Gfx.width(title, 14, true) / 2, by(0) - 24, 14, Gfx.accent(), true);
        for (int i = 0; i <= Emotes.NAMES.length; i++) {
            float x = bx(i), y = by(i);
            boolean on = i == Emotes.current(), hover = mx > x && mx < x + BW && my > y && my < y + BH;
            Gfx.rect(ms, x, y, BW, BH, 9, on ? Gfx.fade(Gfx.accent(), 0.7f) : hover ? 0xF0352450 : 0xE0171026);
            Gfx.border(ms, x, y, BW, BH, 9, Gfx.fade(Gfx.accent(), 0.6f), 0.8f);
            Gfx.text(ms, label(i), x + BW / 2f - Gfx.width(label(i), 10, true) / 2, y + 6, 10, 0xFFFFFFFF, true);
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        for (int i = 0; i <= Emotes.NAMES.length; i++) {
            if (mx > bx(i) && mx < bx(i) + BW && my > by(i) && my < by(i) + BH) {
                Effects.click();
                if (i < Emotes.NAMES.length) Emotes.start(i);
                else Emotes.stop();
                minecraft.setScreen(null);
                return true;
            }
        }
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
