package wc;

import net.minecraft.client.gui.*;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.client.GuiModList;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.io.IOException;

/** Главное меню клиента: анимированный фон в цветах выбранной темы. */
public class MainMenu extends GuiScreen {
    private static final String[] BUTTONS = {"Одиночная игра", "Сетевая игра", "Аккаунты", "Настройки", "Подарки", "Моды", "Выход"};
    private final float[] glow = new float[BUTTONS.length];

    public static class Opener {
        @SubscribeEvent
        public void onOpen(GuiOpenEvent e) {
            if (e.gui != null && e.gui.getClass() == GuiMainMenu.class && Client.on("CustomMenu")) e.gui = new MainMenu();
        }
    }

    private int top() {
        return Math.max(78, height / 2 - 52);
    }

    private int step() {
        return Math.min(28, (height - top() - 18) / BUTTONS.length);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        int[] t = WaterGui.THEMES[Client.choice(7)];
        double time = System.currentTimeMillis() % 1000000L / 1000.0;
        drawGradientRect(0, 0, width, height, 0xFF0B1020, mix(t[0], 0xFF0B1020, 0.75f));
        // светящиеся пузырьки и волны
        for (int i = 0; i < 40; i++) {
            double x = (i * 97 + Math.sin(time * 0.5 + i) * 20 + width) % width;
            double y = height - (i * 53 + time * (8 + i % 5 * 4)) % (height + 20);
            double r = 1 + i % 4;
            Gfx.rect(x, y, r * 2, r * 2, r, (i % 2 == 0 ? t[0] : t[1]) & 0x00FFFFFF | 0x70000000);
        }
        for (int layer = 0; layer < 3; layer++) {
            int color = (layer % 2 == 0 ? t[0] : t[1]) & 0x00FFFFFF | 0x28000000;
            for (int x = 0; x < width; x += 4) {
                int y = (int) (height * (0.74 + layer * 0.07) + Math.sin(x / 45.0 + time * (0.8 + layer * 0.3) + layer * 2) * 10);
                drawRect(x, y, x + 4, height, color);
            }
        }

        // капля и название
        float cx = width / 2f, logoY = Math.max(8, top() - 70);
        float bob = (float) Math.sin(time * 2) * 1.5f;
        for (int i = 0; i < 12; i++) {
            float w = i < 8 ? i * 1.1f + 1 : (float) Math.sqrt(Math.max(0, 64 - (i - 6) * (i - 6) * 2.2)) * 1.4f;
            Gfx.gradient(cx - w, logoY + bob + i * 2.2, w * 2, 2.4, 1.2, 0xFFD5F9FF, t[0]);
        }
        float a = Gfx.width("WATER ", 24, true), b = Gfx.width("CLIENT", 24, true);
        Gfx.text("WATER", cx - (a + b) / 2, logoY + 28, 24, t[0], true);
        Gfx.text("CLIENT", cx - (a + b) / 2 + a, logoY + 28, 24, t[1], true);
        Gfx.text("С Новым 2027 годом!", cx - Gfx.width("С Новым 2027 годом!", 9, true) / 2, logoY + 55, 9, 0xFFFFE080, true);
        for (int i = 0; i < 90; i++) {
            int sx = (int) ((i * 89 + Math.sin(time + i) * 9 + width) % width), sy = (int) ((i * 47 + time * (16 + i % 4 * 7)) % height);
            drawRect(sx, sy, sx + 1 + i % 2, sy + 1 + i % 2, 0xB0FFFFFF);
        }
        Gifts.garland(width, 0);

        int step = step(), h = step - 5;
        for (int i = 0; i < BUTTONS.length; i++) {
            int y = top() + i * step;
            boolean over = mx >= cx - 90 && mx < cx + 90 && my >= y && my < y + h;
            glow[i] += ((over ? 1 : 0) - glow[i]) * 0.2f;
            float grow = glow[i] * 6;
            Gfx.rect(cx - 90 - grow, y, 180 + grow * 2, h, h / 2f, 0x60202838);
            if (glow[i] > 0.05f) {
                int alpha = (int) (glow[i] * 190) << 24;
                Gfx.gradient(cx - 90 - grow, y, 180 + grow * 2, h, h / 2f, t[0] & 0x00FFFFFF | alpha, t[1] & 0x00FFFFFF | alpha);
            }
            Gfx.outline(cx - 90 - grow, y, 180 + grow * 2, h, h / 2f, t[0] & 0x00FFFFFF | 0x90000000, t[1] & 0x00FFFFFF | 0x90000000, 1, 2);
            Gfx.text(BUTTONS[i], cx - Gfx.width(BUTTONS[i], 10, true) / 2, y + h / 2f - 7, 10, 0xFFFFFFFF, true);
        }
        Gfx.text("WaterClient", 4, height - 12, 8, 0x90FFFFFF, false);
        String classic = "Классическое меню";
        Gfx.text(classic, width - Gfx.width(classic, 8, false) - 4, height - 12, 8, 0x90FFFFFF, false);
    }

    private static int mix(int a, int b, float k) {
        int out = 0xFF000000;
        for (int s = 0; s < 24; s += 8) out |= (int) ((a >> s & 255) * (1 - k) + (b >> s & 255) * k) << s;
        return out;
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        if (button != 0) return;
        if (my >= height - 14 && mx > width - 100) {
            Client.toggle("CustomMenu");
            mc.displayGuiScreen(new GuiMainMenu());
            return;
        }
        int step = step();
        for (int i = 0; i < BUTTONS.length; i++) {
            int y = top() + i * step;
            if (mx < width / 2 - 90 || mx >= width / 2 + 90 || my < y || my >= y + step - 5) continue;
            if (i == 0) mc.displayGuiScreen(new GuiSelectWorld(this));
            else if (i == 1) mc.displayGuiScreen(new GuiMultiplayer(this));
            else if (i == 2) mc.displayGuiScreen(new Accounts(this));
            else if (i == 3) mc.displayGuiScreen(new GuiOptions(this, mc.gameSettings));
            else if (i == 4) mc.displayGuiScreen(new Gifts.Screen(this));
            else if (i == 5) mc.displayGuiScreen(new GuiModList(this));
            else mc.shutdown();
        }
    }

    // ESC в главном меню ничего не закрывает
    @Override
    protected void keyTyped(char c, int key) {
    }
}
