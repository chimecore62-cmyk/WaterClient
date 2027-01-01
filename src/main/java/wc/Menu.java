package wc;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;

/** ClickGUI: колонки можно таскать, ПКМ по заголовку сворачивает, колесо прокручивает. */
public class Menu extends GuiScreen {
    private static final int COUNT = Client.TABS.length + 1, W = 92, ROW = 13;
    private static final int[] X = new int[COUNT], Y = new int[COUNT], SCROLL = new int[COUNT];
    private static final boolean[] CLOSED = new boolean[COUNT];
    private static boolean placed;
    private int drag = -1, dx, dy;

    private float scale() {
        return Math.max(0.55f, Math.min(1f, width / (float) (6 * (W + 4) + 4)));
    }

    @Override
    public void initGui() {
        int perRow = Math.max(1, (int) (width / scale()) / (W + 4));
        int rows = (COUNT + perRow - 1) / perRow;
        int rowHeight = (int) (height / scale()) / rows;
        if (placed) return;
        for (int i = 0; i < COUNT; i++) {
            X[i] = 4 + i % perRow * (W + 4);
            Y[i] = 4 + i / perRow * rowHeight;
        }
        placed = true;
    }

    private String title(int i) {
        return i < Client.TABS.length ? Client.TABS[i] : "Style";
    }

    private String[] entries(int c) {
        if (c < Client.TABS.length) return Client.MODULES[c];
        int n = 0;
        for (String[] g : Client.CHOICES) n += g.length;
        String[] all = new String[n];
        int i = 0;
        for (String[] g : Client.CHOICES) for (String s : g) all[i++] = s;
        return all;
    }

    private boolean active(int c, int i) {
        if (c < Client.TABS.length) return Client.on(Client.MODULES[c][i]);
        int g = 0;
        while (i >= Client.CHOICES[g].length) i -= Client.CHOICES[g++].length;
        return Client.choice(g) == i;
    }

    // сколько строк колонки помещается на экране
    private int visible(int c) {
        int perRow = Math.max(1, (int) (width / scale()) / (W + 4));
        int rows = (COUNT + perRow - 1) / perRow;
        int room = ((int) (height / scale()) / rows - 22) / ROW;
        return Math.max(3, Math.min(entries(c).length, room));
    }

    private static int tab = 0, page = 0;
    private String editing;
    private boolean binding;
    private String slider;

    private boolean columns() {
        return Client.choice(6) == 2;
    }

    private boolean side() {
        return Client.choice(6) == 1;
    }

    private int winW() {
        return side() ? 344 : 420;
    }

    private float winScale() {
        return Math.min(1f, Math.min((width - 8) / (float) winW(), (height - 8) / 250f));
    }

    private int perLine() {
        return side() ? 2 : 3;
    }

    private int lines() {
        return side() ? 12 : 10;
    }

    // прямоугольники вкладок и модулей: одни и те же для отрисовки и кликов
    private int[] tabBox(int i, int x, int y) {
        if (side()) return new int[]{x + 6, y + 24 + i * 20, 70, 18};
        return new int[]{x + 8 + i % 6 * 68, y + 22 + i / 6 * 18, 66, 16};
    }

    private int[] itemBox(int n, int x, int y) {
        int left = side() ? x + 82 : x + 8, top = side() ? y + 24 : y + 62, w = side() ? 126 : 133;
        return new int[]{left + n % perLine() * (w + 2), top + n / perLine() * 18, w, 16};
    }

    private static boolean in(int[] b, int mx, int my) {
        return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
    }

    private void clampPage() {
        int rows = (entries(tab).length + perLine() - 1) / perLine();
        page = Math.max(0, Math.min(page, rows - lines()));
    }

    private void drawWindow(int mouseX, int mouseY) {
        float k = winScale();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        int x = (int) (width / k - winW()) / 2, y = (int) (height / k - 250) / 2;
        clampPage();
        GlStateManager.pushMatrix();
        GlStateManager.scale(k, k, 1);
        Extra.round(x - 1, y - 1, winW() + 2, 252, 11, Extra.accent() & 0x80FFFFFF);
        Extra.round(x, y, winW(), 250, 10, 0xF0101018);
        fontRendererObj.drawStringWithShadow("WaterClient", x + 10, y + 8, Extra.accent());
        for (int i = 0; i < COUNT; i++) {
            int[] b = tabBox(i, x, y);
            Extra.round(b[0], b[1], b[2], b[3], 5, i == tab ? Extra.accent() & 0xC0FFFFFF : in(b, mx, my) ? 0x50FFFFFF : 0x28FFFFFF);
            drawCenteredString(fontRendererObj, title(i), b[0] + b[2] / 2, b[1] + (b[3] - 8) / 2, 0xFFFFFF);
        }
        String[] list = entries(tab);
        for (int n = 0; n < lines() * perLine() && n + page * perLine() < list.length; n++) {
            int i = n + page * perLine();
            int[] b = itemBox(n, x, y);
            boolean on = active(tab, i);
            Extra.round(b[0], b[1], b[2], b[3], 4, in(b, mx, my) ? 0x40FFFFFF : 0x22FFFFFF);
            fontRendererObj.drawStringWithShadow(fontRendererObj.trimStringToWidth(list[i], b[2] - 16), b[0] + 5, b[1] + 4, on ? 0xFFFFFF : 0x9090A0);
            Extra.round(b[0] + b[2] - 10, b[1] + 5, 6, 6, 3, on ? Extra.accent() : 0x60FFFFFF);
        }
        GlStateManager.popMatrix();
    }

    private void clickWindow(int mouseX, int mouseY) {
        float k = winScale();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        int x = (int) (width / k - winW()) / 2, y = (int) (height / k - 250) / 2;
        for (int i = 0; i < COUNT; i++) {
            if (in(tabBox(i, x, y), mx, my)) {
                tab = i;
                page = 0;
                click();
                return;
            }
        }
        clampPage();
        int length = entries(tab).length;
        for (int n = 0; n < lines() * perLine() && n + page * perLine() < length; n++) {
            if (in(itemBox(n, x, y), mx, my)) {
                press(tab, n + page * perLine());
                return;
            }
        }
    }

    private void rightWindow(int mouseX, int mouseY) {
        float k = winScale();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        int x = (int) (width / k - winW()) / 2, y = (int) (height / k - 250) / 2;
        if (tab >= Client.TABS.length) return;
        clampPage();
        for (int n = 0; n < lines() * perLine() && n + page * perLine() < entries(tab).length; n++) {
            if (in(itemBox(n, x, y), mx, my)) editing = Client.MODULES[tab][n + page * perLine()];
        }
    }

    private void click() {
        mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.4f));
    }

    private static int[] range(String s) {
        if (s.equals("x") || s.equals("y")) return new int[]{-600, 600};
        if (s.equals("distance")) return new int[]{8, 96};
        return new int[]{25, 300};
    }

    private static String label(String s) {
        return s.equals("bind") ? "Клавиша" : s.equals("color") ? "Цвет" : s.equals("size") ? "Размер" : s.equals("speed") ? "Скорость"
                : s.equals("count") ? "Количество" : s.equals("alpha") ? "Яркость" : s.equals("distance") ? "Дальность"
                : s.equals("zoom") ? "Масштаб" : s.equals("x") ? "Сдвиг X" : "Сдвиг Y";
    }

    private int[] panel() {
        int h = 46 + Client.settings(editing).size() * 20;
        return new int[]{width / 2 - 100, (height - h) / 2, 200, h};
    }

    private int[] row(int i) {
        int[] p = panel();
        return new int[]{p[0] + 8, p[1] + 22 + i * 20, p[2] - 16, 17};
    }

    private void drawSettings(int mx, int my) {
        if (slider != null) slide(mx);
        int[] p = panel();
        drawRect(0, 0, width, height, 0x80000000);
        Extra.round(p[0] - 1, p[1] - 1, p[2] + 2, p[3] + 2, 9, Extra.accent() & 0x90FFFFFF);
        Extra.round(p[0], p[1], p[2], p[3], 8, 0xF8101018);
        drawCenteredString(fontRendererObj, editing, width / 2, p[1] + 7, Extra.accent());
        java.util.List<String> list = Client.settings(editing);
        // что делает функция: под окном настроек
        java.util.List<String> about = fontRendererObj.listFormattedStringToWidth(Desc.of(editing), p[2] - 12);
        int ay = p[1] + p[3] + 5;
        if (ay + about.size() * 10 + 6 > height) ay = Math.max(2, p[1] - about.size() * 10 - 9);
        Extra.round(p[0], ay, p[2], about.size() * 10 + 6, 6, 0xF8101018);
        for (int i = 0; i < about.size(); i++) fontRendererObj.drawStringWithShadow(about.get(i), p[0] + 6, ay + 4 + i * 10, 0xC0C0D0);
        for (int i = 0; i <= list.size(); i++) {
            int[] b = row(i);
            Extra.round(b[0], b[1], b[2], b[3], 4, in(b, mx, my) ? 0x40FFFFFF : 0x22FFFFFF);
            if (i == list.size()) {
                drawCenteredString(fontRendererObj, "Сбросить", width / 2, b[1] + 5, 0xFF8080);
                continue;
            }
            String s = list.get(i);
            int v = Client.get(editing, s);
            String value;
            if (s.equals("bind")) {
                value = binding ? "нажми клавишу..." : v == 0 ? "нет" : String.valueOf(Keyboard.getKeyName(v));
            } else if (s.equals("color")) {
                value = Client.COLOR_NAMES[Math.max(0, Math.min(9, v))];
                drawRect(b[0] + b[2] - 12, b[1] + 4, b[0] + b[2] - 4, b[1] + 13, 0xFF000000 | Client.color(editing, 0x808080));
            } else {
                int[] r = range(s);
                drawRect(b[0] + 2, b[1] + 14, b[0] + 2 + (b[2] - 4) * (v - r[0]) / (r[1] - r[0]), b[1] + 16, Extra.accent());
                value = String.valueOf(v);
            }
            fontRendererObj.drawStringWithShadow(label(s), b[0] + 5, b[1] + 4, 0xFFFFFF);
            fontRendererObj.drawStringWithShadow(value, b[0] + b[2] - fontRendererObj.getStringWidth(value) - (s.equals("color") ? 18 : 5), b[1] + 4, 0xB0B0C0);
        }
    }

    private void slide(int mx) {
        int[] b = row(Client.settings(editing).indexOf(slider)), r = range(slider);
        int v = r[0] + Math.round((r[1] - r[0]) * Math.max(0, Math.min(1, (mx - b[0]) / (float) b[2])));
        Client.set(editing, slider, slider.equals("x") || slider.equals("y") ? v / 5 * 5 : v);
    }

    private void close() {
        Client.save();
        editing = null;
        slider = null;
        binding = false;
    }

    private void clickSettings(int mx, int my, int button) {
        if (!in(panel(), mx, my)) {
            close();
            return;
        }
        java.util.List<String> list = Client.settings(editing);
        for (int i = 0; i <= list.size(); i++) {
            if (!in(row(i), mx, my)) continue;
            if (i == list.size()) {
                for (String s : list) Client.set(editing, s, Client.def(s));
            } else if (list.get(i).equals("bind")) {
                binding = true;
            } else if (list.get(i).equals("color")) {
                Client.set(editing, "color", (Client.get(editing, "color") + (button == 1 ? 9 : 1)) % 10);
            } else {
                slider = list.get(i);
                slide(mx);
            }
            Client.save();
            click();
        }
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (binding) {
            boolean clear = key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_DELETE || key == Keyboard.KEY_BACK;
            Client.set(editing, "bind", clear ? 0 : key);
            Client.save();
            binding = false;
        } else if (editing != null && key == Keyboard.KEY_ESCAPE) {
            close();
        } else {
            super.keyTyped(c, key);
        }
    }

    @Override
    public void onGuiClosed() {
        Client.save();
    }

    private void press(int c, int i) {
        if (c < Client.TABS.length) {
            Client.toggle(Client.MODULES[c][i]);
        } else {
            int g = 0;
            while (i >= Client.CHOICES[g].length) i -= Client.CHOICES[g++].length;
            Client.choose(g, i);
        }
        click();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float pt) {
        drawMain(editing == null ? mouseX : -1, editing == null ? mouseY : -1, pt);
        if (editing != null) drawSettings(mouseX, mouseY);
    }

    private void drawMain(int mouseX, int mouseY, float pt) {
        if (Client.choice(2) > 0) wallpaper();
        else drawRect(0, 0, width, height, 0x70000000);
        Hud.girl(width - 4, height - 4, Math.min(192, height / 2));
        if (!columns()) {
            drawWindow(mouseX, mouseY);
            return;
        }
        float k = scale();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        if (drag >= 0) {
            X[drag] = mx - dx;
            Y[drag] = my - dy;
        }
        GlStateManager.pushMatrix();
        GlStateManager.scale(k, k, 1);
        for (int c = 0; c < COUNT; c++) {
            String[] list = entries(c);
            int rows = CLOSED[c] ? 0 : visible(c);
            SCROLL[c] = Math.max(0, Math.min(SCROLL[c], list.length - visible(c)));
            Extra.round(X[c], Y[c], W, 18 + rows * ROW, 6, 0xE8101018);
            drawRect(X[c] + 6, Y[c] + 15, X[c] + W - 6, Y[c] + 16, Extra.accent());
            drawCenteredString(fontRendererObj, title(c), X[c] + W / 2, Y[c] + 4, 0xFFFFFF);
            for (int r = 0; r < rows; r++) {
                int i = r + SCROLL[c], y = Y[c] + 17 + r * ROW;
                boolean on = active(c, i), hover = mx >= X[c] && mx < X[c] + W && my >= y && my < y + ROW;
                if (on) drawRect(X[c] + 2, y, X[c] + W - 2, y + ROW - 1, Extra.accent() & 0x70FFFFFF);
                if (hover) drawRect(X[c] + 2, y, X[c] + W - 2, y + ROW - 1, 0x30FFFFFF);
                fontRendererObj.drawStringWithShadow(fontRendererObj.trimStringToWidth(list[i], W - 8), X[c] + 5, y + 2, on ? 0xFFFFFF : 0x9090A0);
            }
            if (rows > 0 && rows < list.length) {
                int h = rows * ROW, bar = Math.max(8, h * rows / list.length);
                int y = Y[c] + 17 + (h - bar) * SCROLL[c] / (list.length - rows);
                drawRect(X[c] + W - 2, y, X[c] + W, y + bar, Extra.accent());
            }
        }
        GlStateManager.popMatrix();
    }

    private int pressX, pressY, lastY;
    private long pressed;
    private boolean waiting, moved;

    private boolean onHeader(int mouseX, int mouseY) {
        float k = scale();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        for (int c = 0; c < COUNT; c++) if (mx >= X[c] && mx < X[c] + W && my >= Y[c] && my < Y[c] + 17) return true;
        return false;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        pressX = mouseX;
        pressY = lastY = mouseY;
        pressed = System.currentTimeMillis();
        moved = false;
        waiting = !(editing != null || columns() && onHeader(mouseX, mouseY));
        if (!waiting) tap(mouseX, mouseY, button);
    }

    // свайп пальцем листает
    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (!waiting) return;
        if (Math.abs(mouseY - pressY) > 6 || Math.abs(mouseX - pressX) > 6) moved = true;
        if (!moved) return;
        float k = columns() ? scale() : winScale();
        int step = (int) ((lastY - mouseY) / (ROW * k));
        if (step == 0) return;
        lastY = mouseY;
        if (!columns()) {
            page += step;
            return;
        }
        int mx = (int) (pressX / k), my = (int) (pressY / k);
        for (int c = 0; c < COUNT; c++) {
            if (mx >= X[c] && mx < X[c] + W && my >= Y[c] && my < Y[c] + 18 + visible(c) * ROW) {
                SCROLL[c] += step;
                return;
            }
        }
    }

    private void tap(int mouseX, int mouseY, int button) {
        if (editing != null) {
            clickSettings(mouseX, mouseY, button);
            return;
        }
        if (!columns()) {
            if (button == 1) rightWindow(mouseX, mouseY);
            if (button == 0) clickWindow(mouseX, mouseY);
            return;
        }
        float k = scale();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        for (int c = COUNT - 1; c >= 0; c--) {
            if (mx < X[c] || mx >= X[c] + W || my < Y[c]) continue;
            if (my < Y[c] + 17) {
                if (button == 1) CLOSED[c] = !CLOSED[c];
                if (button == 0) {
                    drag = c;
                    dx = mx - X[c];
                    dy = my - Y[c];
                }
                return;
            }
            int r = (my - Y[c] - 17) / ROW;
            if (CLOSED[c] || r >= visible(c)) continue;
            if (button == 1 && c < Client.TABS.length) {
                editing = Client.MODULES[c][r + SCROLL[c]];
                return;
            }
            if (button != 0) continue;
            press(c, r + SCROLL[c]);
            return;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        // долгое нажатие открывает настройки, как правая кнопка
        if (waiting && !moved) tap(mouseX, mouseY, System.currentTimeMillis() - pressed > 450 ? 1 : state);
        waiting = false;
        drag = -1;
        slider = null;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0 || editing != null) return;
        if (!columns()) {
            page += wheel > 0 ? -1 : 1;
            return;
        }
        float k = scale();
        int mx = (int) (Mouse.getEventX() * width / mc.displayWidth / k);
        int my = (int) ((height - Mouse.getEventY() * height / mc.displayHeight - 1) / k);
        for (int c = 0; c < COUNT; c++) {
            if (mx >= X[c] && mx < X[c] + W && my >= Y[c] && my < Y[c] + 18 + visible(c) * ROW) {
                SCROLL[c] += wheel > 0 ? -2 : 2;
                return;
            }
        }
    }

    private void wallpaper() {
        int n = Client.choice(2);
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
