package myclient;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.FontRenderer;
import org.lwjgl.opengl.GL11;

/** Ватермарка слева сверху и строка песни под ней. */
public class WatermarkLyricsModule extends Module {
    private static final int MAX_LINE = 170, FADE_OUT = 140, FADE_IN = 220;

    /** false, если своя ватермарка уже есть: тогда вызывай drawLyricLine из неё. */
    public boolean drawOwnPlate = true;

    private final MusicPlayerModule music;
    private String brand = "WaterLyrics";
    private int brandWidth;
    private long brandAt;

    private String shown = "", incoming = "";
    private int shownWidth, serial = -1;
    private long changedAt, shownAt;

    public WatermarkLyricsModule(MusicPlayerModule music) {
        super("WatermarkLyrics", "HUD");
        this.music = music;
    }

    @Override
    public void onRenderHud(MatrixStack ms, int width, int height) {
        if (!drawOwnPlate) return;
        FontRenderer font = Minecraft.getInstance().font;
        long now = System.currentTimeMillis();
        if (now - brandAt >= 500) {
            brandAt = now;
            String fps = Minecraft.getInstance().fpsString;
            int space = fps.indexOf(' ');
            brand = "WaterLyrics | " + (space > 0 ? fps.substring(0, space) : "0") + " fps";
            brandWidth = font.width(brand);
        }
        plate(ms, 4, 4, brandWidth + 10);
        font.draw(ms, brand, 9, 8, 0xFFFFFFFF);
        if (music.isPlaying() && (!shown.isEmpty() || !music.currentLine().isEmpty())) {
            int w = Math.max(24, Math.min(shownWidth, MAX_LINE));
            plate(ms, 4, 22, w + 10);
            drawLyricLine(ms, 9, 26, MAX_LINE);
        }
    }

    private static void plate(MatrixStack ms, int x, int y, int w) {
        AbstractGui.fill(ms, x, y, x + w, y + 16, 0x90101016);
        MusicPlayerModule.border(ms, x, y, w, 16, 0x50FFFFFF);
        RenderSystem.enableBlend();
    }

    /** Только строка песни, без плашки: можно звать из своей ватермарки. */
    public void drawLyricLine(MatrixStack ms, int x, int y, int maxWidth) {
        if (!isEnabled() || !music.isPlaying()) return;
        Minecraft mc = Minecraft.getInstance();
        FontRenderer font = mc.font;
        long now = System.currentTimeMillis();
        if (serial != music.lineSerial()) {
            serial = music.lineSerial();
            incoming = music.currentLine();
            changedAt = now;
        }
        long since = now - changedAt;
        float alpha;
        if (incoming != null && since < FADE_OUT && !shown.isEmpty()) {
            alpha = 1f - since / (float) FADE_OUT;
        } else {
            if (incoming != null) {
                shown = incoming;
                incoming = null;
                shownWidth = font.width(shown);
                shownAt = now;
            }
            alpha = Math.min(1f, (now - shownAt) / (float) FADE_IN);
        }
        int a = (int) (alpha * 255);
        // почти прозрачный цвет игра рисует как непрозрачный
        if (shown.isEmpty() || a < 8) return;
        int color = a << 24 | 0x9FD4FF;
        if (shownWidth <= maxWidth) {
            font.draw(ms, shown, x, y, color);
            return;
        }
        // длинную строку сдвигаем по X: пауза, прокрутка, пауза
        float extra = shownWidth - maxWidth;
        float shift = Math.max(0, Math.min(extra, (now - shownAt - 700) * 0.035f));
        double scale = mc.getWindow().getGuiScale();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor((int) (x * scale), (int) (mc.getWindow().getHeight() - (y + 10) * scale),
                (int) (maxWidth * scale), (int) (12 * scale));
        font.draw(ms, shown, x - shift, y, color);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }
}
