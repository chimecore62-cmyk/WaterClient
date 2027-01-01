package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;

/** Перетаскивание элементов HUD пальцем. */
public class HudEditor extends Screen {
    private static final String[] IDS = {"watermark", "coords", "keys", "armor", "potions", "target", "player", "info"};
    private static final String[] NAMES = {"Ватермарка", "Координаты", "Клавиши", "Броня", "Эффекты", "TargetHUD", "Плеер", "Инфо"};
    private final Screen parent;
    private int dragging = -1;
    private double moveX, moveY;

    public HudEditor(Screen parent) {
        super(new StringTextComponent("HUD"));
        this.parent = parent;
    }

    /** Место элемента без сдвига: x, y, ширина, высота. */
    private float[] box(int i) {
        switch (i) {
            case 0: return new float[]{width / 2f - 110, 3, 220, 42};
            case 1: return new float[]{4, height - 22, 120, 18};
            case 2: return new float[]{4, height - 96, 64, 64};
            case 3: return new float[]{width / 2f + 96, height - 30, 88, 28};
            case 4: return new float[]{4, 28, 100, 40};
            case 5: return new float[]{width / 2f + 20, height / 2f + 14, 120, 34};
            case 6: return new float[]{width - 130, 28, 126, 38};
            default: return new float[]{4, height - 180, 130, 70};
        }
    }

    @Override
    public void render(MatrixStack ms, int mx, int my, float pt) {
        Gfx.rect(ms, 0, 0, width, height, 0, 0x70000000);
        for (int i = 0; i < IDS.length; i++) {
            float[] b = box(i);
            float x = b[0] + Extras.offsetX(IDS[i]), y = b[1] + Extras.offsetY(IDS[i]);
            Gfx.rect(ms, x, y, b[2], b[3], 6, i == dragging ? 0x608B3DFF : 0x30FFFFFF);
            Gfx.border(ms, x, y, b[2], b[3], 6, Gfx.accent(), 0.8f);
            Gfx.text(ms, NAMES[i], x + 5, y + 3, 8, 0xFFFFFFFF, true);
        }
        button(ms, width / 2f - 86, "Сбросить");
        button(ms, width / 2f + 6, "Готово");
    }

    private void button(MatrixStack ms, float x, String text) {
        Gfx.rect(ms, x, height / 2f - 30, 80, 20, 8, 0xF0171026);
        Gfx.border(ms, x, height / 2f - 30, 80, 20, 8, Gfx.accent(), 0.8f);
        Gfx.text(ms, text, x + 40 - Gfx.width(text, 9, true) / 2, height / 2f - 26, 9, 0xFFFFFFFF, true);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (my > height / 2.0 - 30 && my < height / 2.0 - 10) {
            if (mx > width / 2.0 - 86 && mx < width / 2.0 - 6) {
                for (String id : IDS) {
                    Config.set("pos." + id + ".x", 0);
                    Config.set("pos." + id + ".y", 0);
                }
                return true;
            }
            if (mx > width / 2.0 + 6 && mx < width / 2.0 + 86) {
                onClose();
                return true;
            }
        }
        for (int i = IDS.length - 1; i >= 0; i--) {
            float[] b = box(i);
            float x = b[0] + Extras.offsetX(IDS[i]), y = b[1] + Extras.offsetY(IDS[i]);
            if (mx >= x && mx <= x + b[2] && my >= y && my <= y + b[3]) {
                dragging = i;
                moveX = Extras.offsetX(IDS[i]);
                moveY = Extras.offsetY(IDS[i]);
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (dragging < 0) return false;
        moveX += dx;
        moveY += dy;
        Config.set("pos." + IDS[dragging] + ".x", (int) Math.round(moveX));
        Config.set("pos." + IDS[dragging] + ".y", (int) Math.round(moveY));
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        dragging = -1;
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
