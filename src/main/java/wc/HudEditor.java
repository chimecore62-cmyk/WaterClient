package wc;

import net.minecraft.client.gui.GuiScreen;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Перетаскивание элементов HUD пальцем или мышью. */
public class HudEditor extends GuiScreen {
    private String selected;
    private boolean dragging;
    private int startX, startY, baseX, baseY;

    private List<String> elements() {
        List<String> out = new ArrayList<String>();
        for (String m : Client.MOVABLE) if (m.endsWith("List") && !m.equals("ModList") || Client.on(m)) out.add(m);
        return out;
    }

    // где элемент сейчас на экране
    private float[] bounds(String m) {
        float[] b = Client.box(m, width, height);
        float z = Client.pct(m, "zoom");
        return new float[]{b[0] + Client.get(m, "x"), b[1] + Client.get(m, "y"), b[2] * z, b[3] * z};
    }

    private static String title(String m) {
        if (m.equals("RightList")) return "Пинг / эффекты";
        if (m.equals("LeftList")) return "Статистика";
        return WaterGui.label(m);
    }

    private float[] button(int i) {
        return new float[]{width / 2f - 150 + i * 61, height / 2f + 60, 57, 20};
    }

    private static boolean in(float[] b, int mx, int my) {
        return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        int[] t = WaterGui.THEMES[Client.choice(7)];
        drawRect(0, 0, width, height, 0x50000000);
        drawRect(width / 2, 0, width / 2 + 1, height, 0x30FFFFFF);
        drawRect(0, height / 2, width, height / 2 + 1, 0x30FFFFFF);
        for (String m : elements()) {
            float[] b = bounds(m);
            boolean sel = m.equals(selected);
            Gfx.rect(b[0], b[1], b[2], b[3], 3, sel ? t[0] & 0x00FFFFFF | 0x60000000 : 0x30FFFFFF);
            Gfx.outline(b[0], b[1], b[2], b[3], 3, sel ? t[0] : 0x90FFFFFF, sel ? t[1] : 0x90FFFFFF, 1, 2);
            Gfx.text(title(m), b[0] + 3, b[1], 7, 0xFFFFFFFF, false);
        }
        String hint = selected == null ? "Тяни элементы, чтобы переместить" : title(selected) + ": " + Client.get(selected, "zoom") + "%";
        Gfx.text(hint, width / 2f - Gfx.width(hint, 9, true) / 2, height / 2f + 45, 9, 0xFFFFFFFF, true);
        String[] names = {"Меньше", "Больше", "Сброс", "Всё сброс", "Готово"};
        for (int i = 0; i < names.length; i++) {
            float[] b = button(i);
            Gfx.rect(b[0], b[1], b[2], b[3], 6, i == 4 ? t[0] : 0xC0202838);
            Gfx.text(names[i], b[0] + b[2] / 2 - Gfx.width(names[i], 8, true) / 2, b[1] + 5, 8, 0xFFFFFFFF, true);
        }
    }

    private void reset(String m) {
        Client.set(m, "x", 0);
        Client.set(m, "y", 0);
        Client.set(m, "zoom", 100);
    }

    @Override
    protected void mouseClicked(int mx, int my, int button) throws IOException {
        for (int i = 0; i < 5; i++) {
            if (!in(button(i), mx, my)) continue;
            if (i < 2 && selected != null) {
                Client.set(selected, "zoom", Math.max(50, Math.min(250, Client.get(selected, "zoom") + (i == 0 ? -10 : 10))));
            } else if (i == 2 && selected != null) {
                reset(selected);
            } else if (i == 3) {
                for (String m : Client.MOVABLE) reset(m);
            } else if (i == 4) {
                mc.displayGuiScreen(null);
            }
            Client.save();
            return;
        }
        List<String> list = elements();
        for (int i = list.size() - 1; i >= 0; i--) {
            float[] b = bounds(list.get(i));
            // мелкие элементы берутся с запасом под палец
            if (!in(new float[]{b[0] - 4, b[1] - 4, b[2] + 8, b[3] + 8}, mx, my)) continue;
            selected = list.get(i);
            dragging = true;
            startX = mx;
            startY = my;
            baseX = Client.get(selected, "x");
            baseY = Client.get(selected, "y");
            return;
        }
        selected = null;
    }

    @Override
    protected void mouseClickMove(int mx, int my, int button, long time) {
        if (!dragging) return;
        float[] b = Client.box(selected, width, height);
        float z = Client.pct(selected, "zoom");
        float x = b[0] + baseX + mx - startX, y = b[1] + baseY + my - startY;
        x = Math.max(0, Math.min(width - b[2] * z, x));
        y = Math.max(0, Math.min(height - b[3] * z, y));
        // прилипание к центру
        if (Math.abs(x + b[2] * z / 2 - width / 2f) < 5) x = width / 2f - b[2] * z / 2;
        if (Math.abs(y + b[3] * z / 2 - height / 2f) < 5) y = height / 2f - b[3] * z / 2;
        Client.set(selected, "x", Math.round(x - b[0]));
        Client.set(selected, "y", Math.round(y - b[1]));
    }

    @Override
    protected void mouseReleased(int mx, int my, int state) {
        dragging = false;
        Client.save();
    }

    @Override
    public void onGuiClosed() {
        Client.save();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
