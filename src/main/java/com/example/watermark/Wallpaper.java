package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.AbstractGui;

/** Анимированные обои за меню. */
public class Wallpaper {
    public static final String[] NAMES = {"Без обоев", "Снегопад", "Звёзды", "Волны", "Сияние обои"};

    public static void draw(MatrixStack ms, int w, int h) {
        int n = WatermarkConfig.WALL.get();
        if (n == 0 || WatermarkConfig.LITEMENU.get()) return;
        double t = (System.currentTimeMillis() % 1000000L) / 1000.0;
        AbstractGui.fill(ms, 0, 0, w, h, n == 1 ? 0xE0182840 : n == 2 ? 0xF0080818 : n == 3 ? 0xE0081830 : 0xF0040C18);
        if (n == 1 || n == 2) {
            for (int i = 0; i < 70; i++) {
                int x = (int) ((i * 97 + (n == 1 ? Math.sin(t + i) * 8 : 0)) % w);
                int y = (int) ((i * 53 + (n == 1 ? t * (20 + i % 4 * 8) : 0)) % h);
                int s = i % 5 == 0 ? 2 : 1;
                int a = n == 2 ? (int) (130 + 120 * Math.sin(t * 2 + i)) : 200;
                AbstractGui.fill(ms, x, y, x + s, y + s, a << 24 | 0xFFFFFF);
            }
            return;
        }
        for (int layer = 0; layer < 3; layer++) {
            int color = n == 3 ? new int[]{0x601060C0, 0x602090D0, 0x6040C0E0}[layer]
                    : new int[]{0x3020FFA0, 0x3040C0FF, 0x30A060FF}[layer];
            for (int x = 0; x < w; x += 8) {
                double wave = Math.sin(x / 40.0 + t * (1 + layer * 0.4) + layer * 2) * 18;
                if (n == 3) {
                    AbstractGui.fill(ms, x, (int) (h * (0.55 + layer * 0.12) + wave), x + 8, h, color);
                } else {
                    int top = (int) (h * (0.12 + layer * 0.14) + wave);
                    AbstractGui.fill(ms, x, top, x + 8, top + 30 + (int) (15 * Math.sin(x / 9.0 + t)), color);
                }
            }
        }
    }
}
