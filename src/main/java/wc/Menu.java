package wc;

import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;

public class Menu extends GuiScreen {
    private static int tab = 0;
    private static final int CHOICES_TAB = Client.TABS.length;

    private int left() {
        return width / 2 - 200;
    }

    private String[] entries() {
        if (tab < CHOICES_TAB) return Client.MODULES[tab];
        int n = 0;
        for (String[] c : Client.CHOICES) n += c.length;
        String[] all = new String[n];
        int i = 0;
        for (String[] c : Client.CHOICES) for (String s : c) all[i++] = s;
        return all;
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        wallpaper();
        Hud.girl(width - 4, height - 4, Math.min(192, height / 2));
        int l = left();
        drawRect(l - 6, 4, l + 406, height - 4, 0xC0101020);
        drawString(fontRendererObj, "WaterClient", l, 10, 0x55FFFF);
        for (int i = 0; i <= CHOICES_TAB; i++) {
            drawRect(l, 24 + i * 16, l + 66, 38 + i * 16, tab == i ? 0xFF3060A0 : 0x60FFFFFF);
            drawString(fontRendererObj, i < CHOICES_TAB ? Client.TABS[i] : "Стиль", l + 5, 27 + i * 16, 0xFFFFFF);
        }
        String[] list = entries();
        int i = 0, group = 0, inGroup = 0;
        for (String name : list) {
            int x = l + 72 + i % 3 * 111, y = 24 + i / 3 * 16;
            boolean on;
            if (tab < CHOICES_TAB) {
                on = Client.on(name);
            } else {
                on = Client.choice(group) == inGroup;
                if (++inGroup == Client.CHOICES[group].length) {
                    group++;
                    inGroup = 0;
                }
            }
            drawRect(x, y, x + 108, y + 14, on ? 0xA020A070 : 0x50FFFFFF);
            drawString(fontRendererObj, name, x + 4, y + 3, on ? 0xFFFFFF : 0xB8B8C8);
            i++;
        }
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        super.mouseClicked(mx, my, button);
        if (button != 0) return;
        int l = left();
        for (int i = 0; i <= CHOICES_TAB; i++) {
            if (mx >= l && mx < l + 66 && my >= 24 + i * 16 && my < 38 + i * 16) {
                tab = i;
                return;
            }
        }
        String[] list = entries();
        for (int i = 0; i < list.length; i++) {
            int x = l + 72 + i % 3 * 111, y = 24 + i / 3 * 16;
            if (mx < x || mx >= x + 108 || my < y || my >= y + 14) continue;
            if (tab < CHOICES_TAB) {
                Client.toggle(list[i]);
            } else {
                int n = i, g = 0;
                while (n >= Client.CHOICES[g].length) n -= Client.CHOICES[g++].length;
                Client.choose(g, n);
            }
            return;
        }
    }

    private void wallpaper() {
        int n = Client.choice(2);
        if (n == 0) return;
        double t = System.currentTimeMillis() % 1000000L / 1000.0;
        drawRect(0, 0, width, height, n == 1 ? 0xE0182840 : n == 2 ? 0xF0080818 : n == 3 ? 0xE0081830 : 0xF0040C18);
        if (n < 3) {
            for (int i = 0; i < 70; i++) {
                int x = (int) ((i * 97 + (n == 1 ? Math.sin(t + i) * 8 : 0)) % width);
                int y = (int) ((i * 53 + (n == 1 ? t * (20 + i % 4 * 8) : 0)) % height);
                drawRect(x, y, x + 2, y + 2, 0xC0FFFFFF);
            }
            return;
        }
        for (int layer = 0; layer < 3; layer++) {
            for (int x = 0; x < width; x += 8) {
                int wave = (int) (Math.sin(x / 40.0 + t * (1 + layer * 0.4) + layer * 2) * 18);
                int top = (int) (height * (n == 3 ? 0.55 + layer * 0.12 : 0.12 + layer * 0.14)) + wave;
                drawRect(x, top, x + 8, n == 3 ? height : top + 36, n == 3 ? 0x602090D0 : 0x3040C0FF);
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
