package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.play.NetworkPlayerInfo;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.EffectInstance;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;

/** Всё, что рисуется поверх игры. */
public class Hud {
    private final Minecraft mc = Minecraft.getInstance();
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm");
    private int frames, fps;
    private long second, lineAt, targetAt;
    private int line = -1;
    private String previous = "";
    private LivingEntity target;
    private float health;

    private static void capsule(MatrixStack ms, float x, float y, float w) {
        Gfx.rect(ms, x, y, w, 18, 7, 0xE0140D22);
        Gfx.border(ms, x, y, w, 18, 7, Gfx.fade(Gfx.accent(), 0.45f), 0.6f);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.ALL || mc.player == null || mc.options.hideGui || mc.options.renderDebug) return;
        MatrixStack ms = e.getMatrixStack();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        long now = System.currentTimeMillis();
        frames++;
        if (now - second >= 1000) {
            fps = frames;
            frames = 0;
            second = now;
        }
        Extras.move("watermark");
        if (Module.WATERMARK.on()) watermark(ms, w);
        if (Module.LINE.on()) lyric(ms, w, now);
        Extras.back();
        if (Module.COORDS.on()) { Extras.move("coords"); coords(ms, h); Extras.back(); }
        if (Module.KEYS.on()) { Extras.move("keys"); keys(ms, h); Extras.back(); }
        if (Module.ARMOR.on()) { Extras.move("armor"); armor(ms, w, h); Extras.back(); }
        if (Module.POTIONS.on()) { Extras.move("potions"); potions(ms); Extras.back(); }
        if (Module.TARGET.on()) { Extras.move("target"); target(ms, w, h, now); Extras.back(); }
        if (Module.PLAYER.on()) { Extras.move("player"); player(ms, w); Extras.back(); }
        if (Module.GRAPH.on()) Extras.graph(ms, w, fps, now);
        Extras.drawNotes(ms, w, h, now);
        HudExtra.draw(ms, w, h, fps, now);
    }

    private void watermark(MatrixStack ms, int width) {
        NetworkPlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
        String ping = (info == null ? 0 : info.getLatency()) + " ms", rate = fps + " fps";
        String name = mc.getUser().getName(), time = clock.format(new Date());
        float pw = Gfx.width(ping, 8, true) + 16, fw = Gfx.width(rate, 8, true) + 16;
        float brand = Gfx.width("WATERCLIENT", 8.5f, true), nw = Gfx.width(name, 8, true), tw = Gfx.width(time, 8, true);
        float mw = 22 + brand + 12 + nw + 12 + tw + 8;
        float x = (width - (pw + mw + fw + 6)) / 2;
        int a = Gfx.accent();
        capsule(ms, x, 4, pw);
        Gfx.text(ms, ping, x + 8, 8, 8, 0xFFD8D2EA, true);
        x += pw + 3;
        capsule(ms, x, 4, mw);
        Gfx.gradient(ms, x + 5, 7, 12, 12, 4, a, Gfx.accent2());
        Gfx.text(ms, "W", x + 11 - Gfx.width("W", 8, true) / 2, 7.5f, 8, 0xFFFFFFFF, true);
        Gfx.text(ms, "WATERCLIENT", x + 21, 7.5f, 8.5f, a, true);
        float nx = x + 22 + brand + 12;
        Gfx.rect(ms, nx - 6, 8, 0.8f, 10, 0, 0x40FFFFFF);
        Gfx.text(ms, name, nx, 8, 8, 0xFFFFFFFF, true);
        Gfx.rect(ms, nx + nw + 6, 8, 0.8f, 10, 0, 0x40FFFFFF);
        Gfx.text(ms, time, nx + nw + 12, 8, 8, 0xFFD8D2EA, true);
        x += mw + 3;
        capsule(ms, x, 4, fw);
        Gfx.text(ms, rate, x + 8, 8, 8, 0xFFD8D2EA, true);
    }

    /** Вторая капсула: песня и бегущая строка текста. */
    private void lyric(MatrixStack ms, int width, long now) {
        File song = Music.current();
        if (song == null || Music.paused()) return;
        long at = Music.position();
        int i = Lyrics.index(at);
        if (i != line) {
            previous = Lyrics.line(line);
            line = i;
            lineAt = now;
        }
        String[] n = Music.names(song);
        String head = "♪ " + Gfx.cut(n[0].isEmpty() ? n[1] : n[0] + " - " + n[1], 8, true, 110), text = Lyrics.line(i);
        float hw = Gfx.width(head, 8, true), tw = Gfx.width(text, 8.5f, false);
        float max = Math.max(60, Math.min(width - hw - 60, 190)), shown = Math.min(max, Math.max(tw, Gfx.width(previous, 8.5f, false)));
        float w = hw + 16 + (shown > 0 ? shown + 12 : 0), x = (width - w) / 2, y = Module.WATERMARK.on() ? 26 : 4;
        capsule(ms, x, y, w);
        Gfx.text(ms, head, x + 8, y + 4, 8, Gfx.accent(), true);
        if (shown <= 0) return;
        float tx = x + hw + 22;
        Gfx.rect(ms, tx - 6, y + 4, 0.8f, 10, 0, 0x40FFFFFF);
        float k = Math.min(1, (now - lineAt) / 250f);
        // длинная строка прокручивается по мере того, как её поют
        float slide = tw > max ? (tw - max) * Math.max(0, Math.min(1, (Lyrics.progress(i, at) - 0.15f) / 0.7f)) : 0;
        Gfx.scissor(tx, y, shown, 18);
        Gfx.alpha = 1 - k;
        Gfx.text(ms, previous, tx, y + 3.5f - k * 8, 8.5f, 0xFFFFFFFF, false);
        Gfx.alpha = k;
        Gfx.text(ms, text, tx - slide, y + 3.5f + (1 - k) * 8, 8.5f, 0xFFFFFFFF, false);
        Gfx.alpha = 1;
        Gfx.noScissor();
    }

    private void coords(MatrixStack ms, int height) {
        String[] sides = {"юг", "запад", "север", "восток"};
        String s = (int) Math.floor(mc.player.getX()) + "  " + (int) Math.floor(mc.player.getY()) + "  " + (int) Math.floor(mc.player.getZ())
                + "  ·  " + sides[Math.floorMod(Math.round(mc.player.yRot / 90f), 4)];
        capsule(ms, 4, height - 22, Gfx.width(s, 8, true) + 16);
        Gfx.text(ms, s, 12, height - 18, 8, 0xFFFFFFFF, true);
    }

    private void keys(MatrixStack ms, int height) {
        float y = height - 96;
        key(ms, 26, y, 20, "W", mc.options.keyUp.isDown());
        key(ms, 4, y + 22, 20, "A", mc.options.keyLeft.isDown());
        key(ms, 26, y + 22, 20, "S", mc.options.keyDown.isDown());
        key(ms, 48, y + 22, 20, "D", mc.options.keyRight.isDown());
        key(ms, 4, y + 44, 31, "ЛКМ", mc.options.keyAttack.isDown());
        key(ms, 37, y + 44, 31, "ПКМ", mc.options.keyUse.isDown());
    }

    private void key(MatrixStack ms, float x, float y, float w, String s, boolean down) {
        Gfx.rect(ms, x, y, w, 20, 6, down ? Gfx.accent() : 0xC0140D22);
        Gfx.text(ms, s, x + w / 2 - Gfx.width(s, 8, true) / 2, y + 5, 8, 0xFFFFFFFF, true);
    }

    private void armor(MatrixStack ms, int width, int height) {
        int x = width / 2 + 96;
        for (int i = 3; i >= 0; i--) {
            ItemStack s = mc.player.inventory.armor.get(i);
            if (s.isEmpty()) continue;
            Gfx.rect(ms, x, height - 30, 20, 28, 6, 0xC0140D22);
            mc.getItemRenderer().renderAndDecorateItem(s, x + 2, height - 29);
            if (s.isDamageableItem()) {
                int left = (s.getMaxDamage() - s.getDamageValue()) * 100 / s.getMaxDamage();
                String p = left + "%";
                Gfx.text(ms, p, x + 10 - Gfx.width(p, 6, true) / 2, height - 12, 6, left < 20 ? 0xFFFF6070 : 0xFFD8D2EA, true);
            }
            x += 22;
        }
    }

    private void potions(MatrixStack ms) {
        float y = 28;
        for (EffectInstance e : mc.player.getActiveEffects()) {
            String name = e.getEffect().getDisplayName().getString() + (e.getAmplifier() > 0 ? " " + (e.getAmplifier() + 1) : "");
            String time = Music.time(e.getDuration() * 50L);
            float w = Gfx.width(name, 8, true) + Gfx.width(time, 8, false) + 24;
            capsule(ms, 4, y, w);
            Gfx.rect(ms, 9, y + 6, 6, 6, 3, 0xFF000000 | e.getEffect().getColor());
            Gfx.text(ms, name, 19, y + 4, 8, 0xFFFFFFFF, true);
            Gfx.text(ms, time, w - 4 - Gfx.width(time, 8, false), y + 4, 8, 0xFF9B93B4, false);
            y += 21;
        }
    }

    private void target(MatrixStack ms, int width, int height, long now) {
        if (mc.hitResult instanceof EntityRayTraceResult && ((EntityRayTraceResult) mc.hitResult).getEntity() instanceof LivingEntity) {
            LivingEntity found = (LivingEntity) ((EntityRayTraceResult) mc.hitResult).getEntity();
            if (found != target) health = found.getHealth();
            target = found;
            targetAt = now;
        }
        if (target == null || now - targetAt > 2000 || !target.isAlive() || target.isInvisible()) return;
        health += (target.getHealth() - health) * 0.12f;
        float x = width / 2f + 20, y = height / 2f + 14;
        Gfx.alpha = Math.min(1, (2000 - (now - targetAt)) / 400f);
        Gfx.rect(ms, x, y, 120, 34, 10, 0xE8140D22);
        Gfx.border(ms, x, y, 120, 34, 10, Gfx.fade(Gfx.accent(), 0.5f), 0.6f);
        Gfx.text(ms, Gfx.cut(target.getName().getString(), 9, true, 104), x + 8, y + 3, 9, 0xFFFFFFFF, true);
        Gfx.rect(ms, x + 8, y + 19, 104, 5, 2.5f, 0x30FFFFFF);
        Gfx.gradient(ms, x + 8, y + 19, Math.max(5, 104 * Math.min(1, health / target.getMaxHealth())), 5, 2.5f, Gfx.accent(), Gfx.accent2());
        Gfx.text(ms, String.format("%.1f HP", target.getHealth()), x + 8, y + 24, 6, 0xFF9B93B4, false);
        Gfx.alpha = 1;
    }

    private void player(MatrixStack ms, int width) {
        File song = Music.current();
        if (song == null) return;
        String[] n = Music.names(song);
        float x = width - 130, y = 28;
        Gfx.rect(ms, x, y, 126, 38, 10, 0xE0140D22);
        Gfx.border(ms, x, y, 126, 38, 10, Gfx.fade(Gfx.accent(), 0.45f), 0.6f);
        Gfx.gradient(ms, x + 5, y + 5, 24, 24, 7, Gfx.accent(), Gfx.accent2());
        String icon = Music.paused() ? "❚❚" : "♪";
        Gfx.text(ms, icon, x + 17 - Gfx.width(icon, 11, true) / 2, y + 10, 11, 0xFFFFFFFF, true);
        Gfx.text(ms, Gfx.cut(n[1], 8, true, 88), x + 34, y + 5, 8, 0xFFFFFFFF, true);
        Gfx.text(ms, Gfx.cut(n[0].isEmpty() ? Music.time(Music.position()) : n[0], 7, false, 88), x + 34, y + 17, 7, 0xFF9B93B4, false);
        Gfx.rect(ms, x + 5, y + 32, 116, 2.5f, 1.2f, 0x30FFFFFF);
        Gfx.rect(ms, x + 5, y + 32, 116 * Math.min(1, Music.position() / (float) Math.max(1, Music.duration())), 2.5f, 1.2f, Gfx.accent());
    }
}
