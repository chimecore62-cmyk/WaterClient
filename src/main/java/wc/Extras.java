package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

/** Сдвиги HUD, уведомления, метки и график FPS. */
final class Extras {
    // ---------- перемещение HUD ----------
    static int offsetX(String id) {
        return Config.get("pos." + id + ".x", 0);
    }

    static int offsetY(String id) {
        return Config.get("pos." + id + ".y", 0);
    }

    /** Всё нарисованное до back() сдвигается, включая предметы и обрезку. */
    static void move(String id) {
        Gfx.shiftX = offsetX(id);
        Gfx.shiftY = offsetY(id);
        RenderSystem.pushMatrix();
        RenderSystem.translatef(Gfx.shiftX, Gfx.shiftY, 0);
    }

    static void back() {
        RenderSystem.popMatrix();
        Gfx.shiftX = 0;
        Gfx.shiftY = 0;
    }

    // ---------- уведомления ----------
    private static class Note {
        String text;
        boolean good;
        long born;
    }

    private static final List<Note> NOTES = new ArrayList<>();

    static void note(String text, boolean good) {
        if (NOTES.size() >= 4) NOTES.remove(0);
        Note n = new Note();
        n.text = text;
        n.good = good;
        n.born = System.currentTimeMillis();
        NOTES.add(n);
    }

    static void drawNotes(MatrixStack ms, int width, int height, long now) {
        NOTES.removeIf(n -> now - n.born > 2200);
        if (!Module.NOTIFY.on()) return;
        float y = height - 50;
        for (Note n : NOTES) {
            long age = now - n.born;
            float slide = Math.min(1, Math.min(age / 200f, (2200 - age) / 200f));
            float w = Gfx.width(n.text, 8, true) + 24, x = width - (w + 4) * slide;
            Gfx.rect(ms, x, y, w, 18, 7, 0xE0140D22);
            Gfx.rect(ms, x + 6, y + 6, 6, 6, 3, n.good ? 0xFF4DE88A : 0xFFFF5060);
            Gfx.text(ms, n.text, x + 17, y + 4, 8, 0xFFFFFFFF, true);
            y -= 21;
        }
    }

    // ---------- метки ----------
    static boolean hasPoint(int i) {
        return Config.get("wp." + i + ".on", 0) == 1;
    }

    static int point(int i, String axis) {
        return Config.get("wp." + i + "." + axis, 0);
    }

    static int dimension() {
        return Minecraft.getInstance().level.dimension().location().getPath().hashCode();
    }

    static void togglePoint(int i) {
        Minecraft mc = Minecraft.getInstance();
        if (hasPoint(i)) {
            Config.set("wp." + i + ".on", 0);
        } else if (mc.player != null) {
            Config.set("wp." + i + ".on", 1);
            Config.set("wp." + i + ".x", (int) Math.floor(mc.player.getX()));
            Config.set("wp." + i + ".y", (int) Math.floor(mc.player.getY()));
            Config.set("wp." + i + ".z", (int) Math.floor(mc.player.getZ()));
            Config.set("wp." + i + ".dim", dimension());
        }
    }

    // ---------- график FPS ----------
    private static final int[] FRAMES = new int[60];
    private static int cursor;
    private static long sampled;

    static void graph(MatrixStack ms, int width, int fps, long now) {
        if (now - sampled >= 250) {
            sampled = now;
            FRAMES[cursor++ % FRAMES.length] = fps;
        }
        int best = 1;
        for (int f : FRAMES) best = Math.max(best, f);
        float x = width / 2f + 120, y = 4;
        Gfx.rect(ms, x, y, 68, 28, 6, 0xB0140D22);
        for (int i = 0; i < FRAMES.length; i++) {
            float h = 20f * FRAMES[(cursor + i) % FRAMES.length] / best;
            Gfx.rect(ms, x + 4 + i, y + 25 - h, 1, h, 0, Gfx.accent());
        }
        Gfx.text(ms, fps + " fps", x + 5, y + 1, 6, 0xFFFFFFFF, true);
    }
}
