package myclient;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.util.math.vector.Vector3d;

import java.util.Random;

/** Строки песни в воздухе, всегда лицом к камере. */
public class Lyrics3DModule extends Module {
    private static final int MAX = 3;
    private static final long LIFE = 4000, FADE_IN = 250, FADE_OUT = 700;
    private static final float SCALE = 0.025f;

    private final MusicPlayerModule music;
    private final ActiveLyric3D[] pool = new ActiveLyric3D[MAX];
    private final Random random = new Random();
    private int serial = -1;
    private Object world;

    public Lyrics3DModule(MusicPlayerModule music) {
        super("Lyrics3D", "VISUALS");
        this.music = music;
        for (int i = 0; i < MAX; i++) pool[i] = new ActiveLyric3D();
    }

    private void clear() {
        for (ActiveLyric3D l : pool) l.alive = false;
    }

    @Override
    public void onDisable() {
        clear();
    }

    @Override
    public void onTick() {
        Minecraft mc = Minecraft.getInstance();
        ClientPlayerEntity player = mc.player;
        if (ModuleManager.liteMode || player == null) {
            clear();
            return;
        }
        if (world != mc.level) {
            world = mc.level;
            clear();
        }
        if (serial == music.lineSerial()) return;
        serial = music.lineSerial();
        String text = music.currentLine();
        if (!music.isPlaying() || text.isEmpty()) return;
        // свободное место или самая старая строка
        ActiveLyric3D slot = pool[0];
        for (ActiveLyric3D l : pool) {
            if (!l.alive) {
                slot = l;
                break;
            }
            if (l.born < slot.born) slot = l;
        }
        double yaw = Math.toRadians(player.yRot);
        double side = (random.nextDouble() - 0.5) * 3.0, ahead = 4.0 + random.nextDouble() * 1.5;
        double x = player.getX() - Math.sin(yaw) * ahead + Math.cos(yaw) * side;
        double z = player.getZ() + Math.cos(yaw) * ahead + Math.sin(yaw) * side;
        double y = player.getY() + player.getEyeHeight() + random.nextDouble() * 1.4 - 0.4;
        slot.spawn(text, mc.font.width(text), x, y, z, System.currentTimeMillis());
    }

    @Override
    public void onRenderWorld(MatrixStack ms) {
        if (ModuleManager.liteMode) return;
        Minecraft mc = Minecraft.getInstance();
        ActiveRenderInfo camera = mc.gameRenderer.getMainCamera();
        Vector3d cam = camera.getPosition();
        IRenderTypeBuffer.Impl buffer = null;
        long now = System.currentTimeMillis();
        for (ActiveLyric3D l : pool) {
            if (!l.alive) continue;
            long age = now - l.born;
            if (age >= LIFE) {
                l.alive = false;
                continue;
            }
            float alpha = age < FADE_IN ? age / (float) FADE_IN
                    : age > LIFE - FADE_OUT ? (LIFE - age) / (float) FADE_OUT : 1f;
            int a = (int) (alpha * 255);
            if (a < 8) continue;
            if (buffer == null) buffer = mc.renderBuffers().bufferSource();
            ms.pushPose();
            ms.translate(l.x - cam.x, l.y - cam.y + age * 0.0001, l.z - cam.z);
            ms.mulPose(camera.rotation());
            ms.scale(-SCALE, -SCALE, SCALE);
            mc.font.drawInBatch(l.text, -l.halfWidth, 0, a << 24 | 0xFFFFFF, false,
                    ms.last().pose(), buffer, false, 0, 0xF000F0);
            ms.popPose();
        }
        if (buffer != null) buffer.endBatch();
    }
}
