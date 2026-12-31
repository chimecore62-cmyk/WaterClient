package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;

import java.util.ArrayList;
import java.util.List;

public class MenuScreen extends Screen {
    private static final String[] TITLES = {"HUD", "Visual", "Move", "FPS", "Cosmetic", "Winter", "Glass", "Wings+", "World"};
    private static final String[] LAYOUTS = {"Окно", "Боковая", "Колонки"};
    private static int tab = 0, scroll = 0;
    private double dragged;

    private static class Item {
        final float x, y, w, h;
        final String label;
        final boolean on, toggle;
        final Runnable click;
        Item(float x, float y, float w, float h, String label, boolean on, boolean toggle, Runnable click) {
            this.x = x; this.y = y; this.w = w; this.h = h;
            this.label = label; this.on = on; this.toggle = toggle; this.click = click;
        }
        boolean over(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    private static class Entry {
        final String name;
        final boolean on, toggle;
        final Runnable click;
        Entry(String name, boolean on, boolean toggle, Runnable click) {
            this.name = name; this.on = on; this.toggle = toggle; this.click = click;
        }
    }

    public MenuScreen() {
        super(new StringTextComponent("WaterClient"));
    }

    private static void add(List<Entry> list, String name, BooleanValue v) {
        list.add(new Entry(name, v.get(), true, () -> { v.set(!v.get()); v.save(); Notify.push(name, v.get()); }));
    }

    private static void extras(List<Entry> list, String... names) {
        for (String n : names) add(list, n, WatermarkConfig.EXTRA.get(n));
    }

    private static void choices(List<Entry> list, String[] names, net.minecraftforge.common.ForgeConfigSpec.IntValue v) {
        for (int i = 0; i < names.length; i++) {
            int n = i;
            list.add(new Entry(names[i], v.get() == i, false, () -> { v.set(n); v.save(); }));
        }
    }

    private static List<Entry> entries(int t) {
        List<Entry> l = new ArrayList<>();
        if (t == 0) {
            add(l, "Info", WatermarkConfig.INFO);
            add(l, "Keystrokes", WatermarkConfig.KEYSTROKES);
            add(l, "ArmorHUD", WatermarkConfig.ARMOR);
            add(l, "Ping", WatermarkConfig.PING);
            add(l, "Clock", WatermarkConfig.CLOCK);
            add(l, "Speed", WatermarkConfig.SPEED);
            add(l, "Potions", WatermarkConfig.POTIONS);
            add(l, "TargetHUD", WatermarkConfig.TARGET);
            extras(l, WatermarkConfig.HUD2);
            add(l, "MainMenu", WatermarkConfig.MAINMENU);
            add(l, "HudBlur", WatermarkConfig.HUDBLUR);
            choices(l, Gfx.THEMES, WatermarkConfig.THEME);
            choices(l, WatermarkRenderer.STYLES, WatermarkConfig.MARK);
            choices(l, Gfx.GLASS, WatermarkConfig.GLASSHUD);
        } else if (t == 1) {
            add(l, "Rainbow", WatermarkConfig.RAINBOW);
            add(l, "FullBright", WatermarkConfig.FULLBRIGHT);
            add(l, "Crosshair", WatermarkConfig.CROSSHAIR);
            add(l, "NoRain", WatermarkConfig.NORAIN);
            add(l, "Trail", WatermarkConfig.TRAIL);
            add(l, "JumpCircle", WatermarkConfig.JUMPCIRCLE);
            add(l, "NightSky", WatermarkConfig.NIGHT);
            add(l, "NoFog", WatermarkConfig.NOFOG);
            add(l, "NoFire", WatermarkConfig.LOWFIRE);
            extras(l, "NoBob");
        } else if (t == 2) {
            add(l, "ToggleSprint", WatermarkConfig.SPRINT);
            add(l, "ToggleSneak", WatermarkConfig.SNEAK);
            add(l, "AutoWalk", WatermarkConfig.AUTOWALK);
            add(l, "AutoJump", WatermarkConfig.AUTOJUMP);
            add(l, "AutoSwim", WatermarkConfig.AUTOSWIM);
        } else if (t == 3) {
            add(l, "MaxFPS", WatermarkConfig.MAXFPS);
            add(l, "LiteMenu", WatermarkConfig.LITEMENU);
            extras(l, WatermarkConfig.FPS);
        } else if (t == 4) {
            extras(l, WatermarkConfig.COSMETIC);
        } else if (t == 5) {
            extras(l, WatermarkConfig.WINTER);
            for (int i = 0; i < AnimeSky.NAMES.length; i++) {
                int n = i;
                l.add(new Entry(AnimeSky.NAMES[i], WatermarkConfig.SKY.get() == i, false,
                        () -> { WatermarkConfig.SKY.set(n); WatermarkConfig.SKY.save(); }));
            }
        } else if (t == 7) {
            extras(l, WatermarkConfig.COSMETIC2);
        } else if (t == 8) {
            extras(l, WatermarkConfig.WORLD);
            choices(l, WorldModules.TINTS, WatermarkConfig.TINT);
            choices(l, WorldModules.TIMES, WatermarkConfig.TIME);
            choices(l, Wallpaper.NAMES, WatermarkConfig.WALL);
        } else {
            extras(l, "HudGirl");
            for (int i = 0; i < Girls.NAMES.length; i++) {
                int n = i;
                l.add(new Entry(Girls.NAMES[i], WatermarkConfig.GIRL.get() == i, false,
                        () -> { WatermarkConfig.GIRL.set(n); WatermarkConfig.GIRL.save(); }));
            }
            for (int i = 0; i < Glass.STYLES.length; i++) {
                int n = i;
                l.add(new Entry(Glass.STYLES[i].name, WatermarkConfig.STYLE.get() == i, false,
                        () -> { WatermarkConfig.STYLE.set(n); WatermarkConfig.STYLE.save(); }));
            }
            for (int i = 0; i < LAYOUTS.length; i++) {
                int n = i;
                l.add(new Entry(LAYOUTS[i], WatermarkConfig.LAYOUT.get() == i, false,
                        () -> { WatermarkConfig.LAYOUT.set(n); WatermarkConfig.LAYOUT.save(); }));
            }
        }
        return l;
    }

    private static int[] size() {
        int mode = WatermarkConfig.LAYOUT.get();
        return mode == 0 ? new int[]{484, 260} : mode == 1 ? new int[]{350, 282} : new int[]{728, 346};
    }

    private float scale() {
        int[] s = size();
        return Math.min(1f, Math.min((width - 8f) / s[0], (height - 8f) / s[1]));
    }

    // одна разметка и для отрисовки, и для кликов
    private void layout(List<Item> panels, List<Item> items) {
        int mode = WatermarkConfig.LAYOUT.get();
        int[] s = size();
        float l = (width / scale() - s[0]) / 2, t = (height / scale() - s[1]) / 2;
        if (mode == 2) {
            for (int c = 0; c < TITLES.length; c++) {
                List<Entry> list = entries(c);
                float x = l + c * 82;
                panels.add(new Item(x, t, 79, 22 + list.size() * 12, TITLES[c], false, false, null));
                for (int i = 0; i < list.size(); i++) {
                    Entry e = list.get(i);
                    items.add(new Item(x + 3, t + 18 + i * 12, 73, 11, e.name, e.on, false, e.click));
                }
            }
            return;
        }
        panels.add(new Item(l, t, s[0], s[1], "WaterClient", false, false, null));
        for (int c = 0; c < TITLES.length; c++) {
            int n = c;
            float x = mode == 0 ? l + 8 + c * 52 : l + 8;
            float y = mode == 0 ? t + 24 : t + 26 + c * 20;
            items.add(new Item(x, y, mode == 0 ? 50 : 66, 16, TITLES[c], tab == c, false, () -> { tab = n; scroll = 0; }));
        }
        List<Entry> list = entries(tab);
        int cols = mode == 0 ? 3 : 2;
        int rows = mode == 0 ? 9 : 14;
        scroll = Math.max(0, Math.min(scroll, (list.size() + cols - 1) / cols - rows));
        for (int i = 0; i < rows * cols && i + scroll * cols < list.size(); i++) {
            Entry e = list.get(i + scroll * cols);
            float x = mode == 0 ? l + 8 + (i % cols) * 157 : l + 80 + (i % cols) * 133;
            float y = mode == 0 ? t + 46 + (i / cols) * 21 : t + 26 + (i / cols) * 18;
            items.add(new Item(x, y, mode == 0 ? 153 : 129, mode == 0 ? 18 : 16, e.name, e.on, e.toggle, e.click));
        }
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        float k = scale();
        List<Item> panels = new ArrayList<>(), items = new ArrayList<>();
        layout(panels, items);
        Wallpaper.draw(ms, width, height);
        Girls.draw(ms, width - 4, height - 4, Math.min(192, height * 2 / 3));
        Glass.grab();
        RenderSystem.pushMatrix();
        RenderSystem.scalef(k, k, 1);
        for (Item p : panels) {
            Glass.panel(ms, p.x, p.y, p.w, p.h, 14, k, 0);
            font.drawShadow(ms, p.label, p.x + 8, p.y + 7, 0xFFFFFF);
        }
        for (Item i : items) {
            boolean hover = i.over(mouseX / k, mouseY / k);
            boolean lit = i.on && !i.toggle;
            Glass.panel(ms, i.x, i.y, i.w, i.h, 8, k, (hover ? 0.12f : 0) + (lit ? 0.3f : 0));
            int color = i.on ? 0xFFFFFF : 0xB8B8C8;
            if (WatermarkConfig.LAYOUT.get() == 2 && i.on) color = 0x7CFFDA;
            font.drawShadow(ms, i.label, i.x + 4, i.y + (i.h - 8) / 2, color);
            if (i.toggle) {
                int x = (int) (i.x + i.w) - 9, y = (int) (i.y + i.h / 2) - 2;
                fill(ms, x, y, x + 5, y + 5, i.on ? 0xFF5CFFC0 : 0x60FFFFFF);
            }
        }
        RenderSystem.popMatrix();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            float k = scale();
            List<Item> panels = new ArrayList<>(), items = new ArrayList<>();
            layout(panels, items);
            for (Item i : items) {
                if (i.over(mouseX / k, mouseY / k)) {
                    i.click.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll -= (int) Math.signum(delta);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        dragged += dragY;
        while (dragged > 18) {
            scroll--;
            dragged -= 18;
        }
        while (dragged < -18) {
            scroll++;
            dragged += 18;
        }
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
