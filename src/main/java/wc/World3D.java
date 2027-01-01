package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.ActiveRenderInfo;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraftforge.client.event.DrawHighlightEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;

/** Всё 3D в мире: эффекты, косметика, шлейф, круги прыжка, подсветка блока. */
public class World3D {
    private static final List<double[]> TRAIL = new ArrayList<>();
    private static final List<double[]> JUMPS = new ArrayList<>();
    private static boolean grounded = true;
    private static BlockPos aimed;

    static void tick() {
        ClientPlayerEntity p = Minecraft.getInstance().player;
        if (p == null) return;
        long now = System.currentTimeMillis();
        boolean ground = p.isOnGround();
        if (Module.JUMP.on() && grounded && !ground && p.getDeltaMovement().y > 0.2) JUMPS.add(new double[]{p.getX(), p.yo, p.getZ(), now});
        grounded = ground;
        JUMPS.removeIf(j -> now - j[3] > 900);
        if (Module.TRAIL.on()) TRAIL.add(new double[]{p.getX(), p.getY(), p.getZ(), now});
        TRAIL.removeIf(t -> now - t[3] > 700);
        if (Module.AMBIENT.on() && !Module.LITE.on() && Effects.RANDOM.nextInt(2) == 0) {
            int type = Module.AMBIENT_TYPE.get();
            int shape = new int[]{Draw3D.DOT, Draw3D.SNOW, Draw3D.STAR, Draw3D.HEART, Draw3D.CUBE}[type];
            double x = p.getX() + (Effects.RANDOM.nextDouble() - 0.5) * 16, z = p.getZ() + (Effects.RANDOM.nextDouble() - 0.5) * 16;
            Effects.particle(shape, x, p.getY() + Effects.RANDOM.nextDouble() * 5, z, (Effects.RANDOM.nextDouble() - 0.5) * 0.03,
                    type == 1 ? -0.05 : 0.012, (Effects.RANDOM.nextDouble() - 0.5) * 0.03, 0, type == 0 ? 0.04f : 0.1f, 3000,
                    type == 1 ? 0xFFFFFFFF : Draw3D.color(Module.AMBIENT_COLOR, Effects.RANDOM.nextFloat()));
        }
    }

    static void clear() {
        TRAIL.clear();
        JUMPS.clear();
    }

    @SubscribeEvent
    public void onHighlight(DrawHighlightEvent.HighlightBlock e) {
        if (!Module.BLOCK_BOX.on()) {
            aimed = null;
            return;
        }
        aimed = e.getTarget().getBlockPos();
        e.setCanceled(true);
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        MatrixStack ms = e.getMatrixStack();
        float pt = e.getPartialTicks();
        long now = System.currentTimeMillis();
        Draw3D.begin(ms);
        if (Module.BLOCK_BOX.on() && aimed != null && mc.screen == null && mc.hitResult != null
                && mc.hitResult.getType() == net.minecraft.util.math.RayTraceResult.Type.BLOCK) block(mc);
        if (!Module.LITE.on()) {
            Effects.drawKills(now);
            Effects.drawParticles(now);
            for (double[] j : JUMPS) {
                float t = (float) (now - j[3]) / 900f;
                int c = Draw3D.color(Module.JUMP_COLOR, t);
                Draw3D.ring(j[0], j[1] + 0.03, j[2], t * 1.2, t * 1.6, Draw3D.argb(c, 0), Draw3D.argb(c, 1 - t), 40);
            }
            for (int i = 1; i < TRAIL.size() && Module.TRAIL.on(); i++) {
                double[] a = TRAIL.get(i - 1), b = TRAIL.get(i);
                int ca = Draw3D.argb(Draw3D.color(Module.TRAIL_COLOR, i * 0.02f), (float) (1 - (now - a[3]) / 700f));
                int cb = Draw3D.argb(Draw3D.color(Module.TRAIL_COLOR, i * 0.02f), (float) (1 - (now - b[3]) / 700f));
                Draw3D.quad(new double[]{a[0], a[1] + 0.1, a[2]}, new double[]{b[0], b[1] + 0.1, b[2]},
                        new double[]{b[0], b[1] + 0.9, b[2]}, new double[]{a[0], a[1] + 0.9, a[2]},
                        ca, cb, Draw3D.argb(cb, 0), Draw3D.argb(ca, 0));
            }
            ring(mc, pt, now);
            if (!mc.options.getCameraType().isFirstPerson() && mc.player.isAlive() && !mc.player.isInvisible()) Cosmetics.draw(mc.player, pt, now);
        }
        Draw3D.end();
        numbers(mc, ms, now);
    }

    private static void ring(Minecraft mc, float pt, long now) {
        if (!Module.RING.on() || !(mc.hitResult instanceof EntityRayTraceResult)) return;
        Entity en = ((EntityRayTraceResult) mc.hitResult).getEntity();
        if (!(en instanceof LivingEntity) || en.isInvisible()) return;
        double x = MathHelper.lerp(pt, en.xo, en.getX()), y = MathHelper.lerp(pt, en.yo, en.getY()), z = MathHelper.lerp(pt, en.zo, en.getZ());
        double h = (Math.sin(now / 400.0) + 1) / 2 * en.getBbHeight(), r = en.getBbWidth() * 0.9;
        int c = Draw3D.color(Module.RING_COLOR, 0);
        Draw3D.ring(x, y + h, z, r, r + 0.08, c, c, 40);
        Draw3D.ring(x, y + h, z, r * 0.6, r, Draw3D.argb(c, 0), Draw3D.argb(c, 0.4f), 40);
    }

    private static void block(Minecraft mc) {
        net.minecraft.util.math.shapes.VoxelShape shape = mc.level.getBlockState(aimed).getShape(mc.level, aimed);
        if (shape.isEmpty()) return;
        net.minecraft.util.math.AxisAlignedBB b = shape.bounds().move(aimed).inflate(0.003);
        int c = Draw3D.color(Module.BOX_COLOR, 0), fill = Draw3D.argb(c, 0.18f);
        double[][] v = {{b.minX, b.minY, b.minZ}, {b.maxX, b.minY, b.minZ}, {b.maxX, b.minY, b.maxZ}, {b.minX, b.minY, b.maxZ},
                {b.minX, b.maxY, b.minZ}, {b.maxX, b.maxY, b.minZ}, {b.maxX, b.maxY, b.maxZ}, {b.minX, b.maxY, b.maxZ}};
        int[][] faces = {{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {1, 2, 6, 5}, {2, 3, 7, 6}, {3, 0, 4, 7}};
        for (int[] f : faces) Draw3D.quad(v[f[0]], v[f[1]], v[f[2]], v[f[3]], fill, fill, fill, fill);
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] g : edges) {
            double[] p = v[g[0]], q = v[g[1]];
            Draw3D.line(p[0], p[1], p[2], q[0], q[1], q[2], 0.018, c, c);
        }
    }

    private static void numbers(Minecraft mc, MatrixStack ms, long now) {
        if (Effects.NUMBERS.isEmpty()) return;
        ActiveRenderInfo camera = mc.gameRenderer.getMainCamera();
        Vector3d cam = camera.getPosition();
        IRenderTypeBuffer.Impl buffer = mc.renderBuffers().bufferSource();
        for (Effects.Number n : Effects.NUMBERS) {
            float age = (now - n.born) / 1200f;
            if (age >= 1) continue;
            int a = Math.max(8, (int) (Math.min(1, (1 - age) * 2) * 255));
            ms.pushPose();
            ms.translate(n.x - cam.x, n.y + age * 0.8 - cam.y, n.z - cam.z);
            ms.mulPose(camera.rotation());
            ms.scale(-0.03f, -0.03f, 0.03f);
            mc.font.drawInBatch(n.text, -mc.font.width(n.text) / 2f, 0, a << 24 | 0xFF5560, false, ms.last().pose(), buffer, true, 0, 0xF000F0);
            ms.popPose();
        }
        buffer.endBatch();
    }
}
