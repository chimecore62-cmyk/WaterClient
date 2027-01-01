package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Строки песни, парящие в мире и повёрнутые к камере. */
public class WorldLyrics {
    private Vector3d anchor, follow;
    private Object world;
    private int line = -1;
    private long born;

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (!Module.WORLD.on() || mc.player == null || Music.current() == null) return;
        long at = Music.position(), now = System.currentTimeMillis();
        int i = Lyrics.index(at);
        if (Lyrics.line(i).isEmpty()) return;
        int mode = Module.ANCHOR.get();
        Vector3d eyes = mc.player.getEyePosition(e.getPartialTicks());
        double yaw = Math.toRadians(mc.player.yRot);
        Vector3d ahead = eyes.add(-Math.sin(yaw) * 5, 0.9, Math.cos(yaw) * 5);
        // точка в мире: остаётся на месте, пока не отойдёшь далеко
        if (anchor == null || world != mc.level || anchor.distanceToSqr(eyes) > 400) {
            anchor = follow = ahead;
            world = mc.level;
        }
        if (i != line) {
            line = i;
            born = now;
        }
        follow = follow.add(ahead.subtract(follow).scale(0.03));
        Vector3d pos = mode == 1 ? follow : anchor;
        if (mode == 2) pos = anchor.add(Math.cos(now / 3000.0) * 1.6, 0, Math.sin(now / 3000.0) * 1.6);
        double bob = Module.BOB.get() == 0 ? 0 : Math.sin(now / (1200.0 / Module.BOB.get())) * 0.12;
        Vector3d cam = mc.gameRenderer.getMainCamera().getPosition();

        // с расстоянием чуть увеличиваем, но в пределах
        float distance = (float) Math.max(3, Math.min(10, pos.distanceTo(cam)));
        float size = new float[]{0.6f, 0.8f, 1f, 1.35f, 1.8f}[Module.SCALE.get()] * 0.0055f * distance;
        float appear = Math.min(1, (now - born) / 300f), leave = i + 1 < Lyrics.times.length
                ? Math.min(1, Math.max(0, (Lyrics.times[i + 1] - at) / 300f)) : 1;

        MatrixStack ms = e.getMatrixStack();
        ms.pushPose();
        ms.translate(pos.x - cam.x, pos.y - cam.y + bob, pos.z - cam.z);
        ms.mulPose(mc.gameRenderer.getMainCamera().rotation());
        ms.scale(-size, -size, size);
        IRenderTypeBuffer.Impl buffer = IRenderTypeBuffer.immediate(Tessellator.getInstance().getBuilder());
        Matrix4f m = ms.last().pose();
        boolean through = Module.WALLS.get() == 1;
        int count = Module.LINES.get() + 1;
        // при двух строках показываем следующую, при трёх ещё и прошлую
        for (int offset = count == 3 ? -1 : 0; offset <= (count > 1 ? 1 : 0); offset++) {
            String s = Lyrics.line(i + offset);
            if (s.isEmpty()) continue;
            float alpha = offset == 0 ? appear * leave : 0.4f * appear;
            int a = Math.max(8, (int) (alpha * 255)) << 24;
            FontRenderer font = mc.font;
            float x = -font.width(s) / 2f, y = offset * 14 + (1 - appear) * 6;
            font.drawInBatch(s, x + 1, y + 1, a | Gfx.accent() & 0xFFFFFF, false, m, buffer, through, 0, 0xF000F0);
            font.drawInBatch(s, x, y, a | 0xFFFFFF, false, m, buffer, through, 0, 0xF000F0);
        }
        buffer.endBatch();
        ms.popPose();
    }
}
