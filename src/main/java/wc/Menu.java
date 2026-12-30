package wc;

import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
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

    private void click() {
        mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("gui.button.press"), 1.4f));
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

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        super.mouseClicked(mouseX, mouseY, button);
        if (!columns()) {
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
            if (button != 0 || CLOSED[c] || r >= visible(c)) continue;
            press(c, r + SCROLL[c]);
            return;
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        drag = -1;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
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
