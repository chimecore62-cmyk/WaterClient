package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Random;

/** Вторая порция функций: небо, эффекты действий и подписи на экране. */
public class More {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Random RANDOM = Effects.RANDOM;
    private static final List<double[]> RINGS = new ArrayList<>();
    private static float lastHealth = -1;
    private static int lastLevel = -1;
    private static long hurtAt, shakeAt, reminded = System.currentTimeMillis();

    /** Салют в заданной точке. */
    static void firework(double x, double y, double z) {
        int c = java.awt.Color.HSBtoRGB(RANDOM.nextFloat(), 0.75f, 1f);
        for (int i = 0; i < 60; i++) {
            double a = RANDOM.nextDouble() * Math.PI * 2, b = Math.acos(RANDOM.nextDouble() * 2 - 1), s = 0.14 + RANDOM.nextDouble() * 0.06;
            Effects.particle(Draw3D.SPARK, x, y, z, Math.sin(b) * Math.cos(a) * s, Math.cos(b) * s, Math.sin(b) * Math.sin(a) * s, 0.003, 0.16f, 1500, c);
        }
    }

    static void salute() {
        if (mc.player == null) return;
        double yaw = Math.toRadians(mc.player.yRot);
        for (int i = -1; i <= 1; i++) {
            firework(mc.player.getX() - Math.sin(yaw) * 10 + Math.cos(yaw) * i * 5, mc.player.getY() + 6 + RANDOM.nextInt(3),
                    mc.player.getZ() + Math.cos(yaw) * 10 + Math.sin(yaw) * i * 5);
        }
    }

    static void tick() {
        ClientPlayerEntity p = mc.player;
        long now = System.currentTimeMillis();
        float health = p.getHealth();
        if (lastHealth >= 0 && health < lastHealth - 0.01f) hurtAt = now;
        if (Module.HEAL_FX.on() && !Module.LITE.on() && lastHealth > 0 && health > lastHealth + 0.5f) {
            for (int i = 0; i < 8; i++) {
                Effects.particle(Draw3D.HEART, p.getX() + RANDOM.nextDouble() - 0.5, p.getY() + RANDOM.nextDouble() * 1.5, p.getZ() + RANDOM.nextDouble() - 0.5,
                        0, 0.04, 0, 0, 0.09f, 900, 0xFF4DE88A);
            }
        }
        lastHealth = health;
        if (Module.LEVEL_FX.on() && !Module.LITE.on() && lastLevel >= 0 && p.experienceLevel > lastLevel) firework(p.getX(), p.getY() + 3, p.getZ());
        lastLevel = p.experienceLevel;
        RINGS.removeIf(r -> now - r[3] > 500);
        if (Module.LANTERNS.on() && !Module.LITE.on() && RANDOM.nextInt(12) == 0) {
            Effects.particle(Draw3D.CUBE, p.getX() + (RANDOM.nextDouble() - 0.5) * 40, p.getY() + RANDOM.nextDouble() * 6,
                    p.getZ() + (RANDOM.nextDouble() - 0.5) * 40, 0, 0.06, 0, 0, 0.45f, 9000, 0xFFFFA040);
        }
        if (Module.BREAK_TIME.on() && now - reminded > 3600_000L) {
            reminded = now;
            Extras.note("Уже час игры, отдохни", true);
        } else if (!Module.BREAK_TIME.on()) {
            reminded = now;
        }
    }

    // ---------- 3D ----------
    static void draw(float pt, long now) {
        ClientPlayerEntity p = mc.player;
        double x = MathHelper.lerp(pt, p.xo, p.getX()), y = MathHelper.lerp(pt, p.yo, p.getY()), z = MathHelper.lerp(pt, p.zo, p.getZ());
        double time = now / 1000.0;
        for (double[] r : RINGS) {
            float t = (float) (now - r[3]) / 500f;
            int c = Draw3D.color(Module.CLICK_COLOR, t);
            Draw3D.ring(r[0], r[1], r[2], t * 0.5, t * 0.8, Draw3D.argb(c, 0), Draw3D.argb(c, 1 - t), 24);
        }
        if (Module.AURORA.on() && mc.level.dimension() == net.minecraft.world.World.OVERWORLD) {
            for (int band = 0; band < 3; band++) {
                int c = Draw3D.color(Module.AURORA_COLOR, band * 0.2f);
                double[] low = null, high = null;
                for (int i = 0; i <= 24; i++) {
                    double a = -1.4 + i * 0.12 + band * 2.1, wave = Math.sin(time * 0.5 + i * 0.45 + band) * 5;
                    double[] l = {x + Math.cos(a) * (60 + wave), y + 28 + band * 5 + wave * 0.5, z + Math.sin(a) * (60 + wave)};
                    double[] h = {l[0], l[1] + 12 + Math.sin(time + i) * 2, l[2]};
                    float fade = (float) Math.sin(i / 24.0 * Math.PI) * 0.4f;
                    if (low != null) Draw3D.quad(low, l, h, high, Draw3D.argb(c, fade), Draw3D.argb(c, fade), Draw3D.argb(c, 0), Draw3D.argb(c, 0));
                    low = l;
                    high = h;
                }
            }
        }
        if (Module.METEORS.on()) {
            for (int i = 0; i < 4; i++) {
                double cycle = time * 0.45 + i * 0.77;
                double t = cycle % 1.0;
                Random r = new Random((long) cycle * 31 + i);
                double a = r.nextDouble() * Math.PI * 2, mx = x + Math.cos(a) * 55, mz = z + Math.sin(a) * 55, my = y + 35 + r.nextDouble() * 20;
                double dx = -Math.sin(a) * 30, dz = Math.cos(a) * 30, dy = -14;
                float fade = (float) Math.sin(t * Math.PI);
                Draw3D.line(mx + dx * t, my + dy * t, mz + dz * t, mx + dx * (t - 0.18), my + dy * (t - 0.18), mz + dz * (t - 0.18),
                        0.35, Draw3D.argb(0xFFFFFFFF, fade), Draw3D.argb(0xFF80B0FF, 0));
            }
        }
        if (Module.BLADE.on()) {
            float swing = p.getAttackAnim(pt);
            if (swing > 0) {
                int c = Draw3D.color(Module.BLADE_COLOR, 0);
                double yaw = Math.toRadians(p.yRot), height = y + p.getEyeHeight() - 0.35;
                double[] in = null, out = null;
                for (int i = 0; i <= 14; i++) {
                    double part = i / 14.0, a = yaw + 1.2 - Math.min(1, swing * 1.6) * part * 2.4;
                    double tilt = (0.5 - part * swing) * 0.6;
                    double[] q = {x - Math.sin(a) * 1.0, height + tilt * 0.6, z + Math.cos(a) * 1.0};
                    double[] r = {x - Math.sin(a) * 1.7, height + tilt, z + Math.cos(a) * 1.7};
                    float fade = (float) (part * (1 - swing));
                    if (in != null) Draw3D.quad(in, q, r, out, Draw3D.argb(c, 0), Draw3D.argb(c, 0), Draw3D.argb(c, fade), Draw3D.argb(c, fade));
                    in = q;
                    out = r;
                }
            }
        }
    }

    // ---------- события ----------
    @SubscribeEvent
    public void onUse(PlayerInteractEvent.RightClickBlock e) {
        if (!Module.CLICK_RING.on() || e.getPlayer() != mc.player || e.getFace() == null) return;
        BlockPos at = e.getPos().relative(e.getFace());
        RINGS.add(new double[]{at.getX() + 0.5, at.getY() + 0.03, at.getZ() + 0.5, System.currentTimeMillis()});
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.getPlayer() != mc.player) return;
        long now = System.currentTimeMillis();
        shakeAt = now;
        Entity t = e.getTarget();
        boolean crit = mc.player.fallDistance > 0 && !mc.player.isOnGround() && mc.player.getAttackStrengthScale(0.5f) > 0.9f;
        if (Module.CRIT_FX.on() && !Module.LITE.on() && crit) {
            for (int i = 0; i < 14; i++) {
                double a = i * Math.PI / 7;
                Effects.particle(Draw3D.STAR, t.getX(), t.getY() + t.getBbHeight() * 0.7, t.getZ(), Math.cos(a) * 0.12, 0.05, Math.sin(a) * 0.12,
                        0.006, 0.14f, 700, 0xFFFFD040);
            }
        }
        if (Module.COMBO_SOUND.on()) {
            mc.getSoundManager().play(net.minecraft.client.audio.SimpleSound.forUI(net.minecraft.util.SoundEvents.NOTE_BLOCK_PLING,
                    Math.min(2f, 0.7f + Effects.combo * 0.08f), 0.4f));
        }
    }

    @SubscribeEvent
    public void onShake(EntityViewRenderEvent.CameraSetup e) {
        long since = System.currentTimeMillis() - shakeAt;
        if (Module.SHAKE.on() && since < 150) e.setRoll(e.getRoll() + (float) Math.sin(since / 12.0) * (1 - since / 150f) * 2.5f);
    }

    // ---------- экран ----------
    static void hud(MatrixStack ms, int width, int height, long now) {
        ClientPlayerEntity p = mc.player;
        if (Module.HURT_FLASH.on() && now - hurtAt < 350) {
            Gfx.rect(ms, 0, 0, width, height, 0, (int) ((1 - (now - hurtAt) / 350f) * 70) << 24 | 0xFF1830);
        }
        if (Module.SCREEN_SNOW.on()) {
            for (int i = 0; i < 40; i++) {
                float speed = 20 + i % 7 * 6, size = 1 + i % 3;
                float x = (i * 97.3f) % width + (float) Math.sin(now / 900.0 + i) * 6;
                float y = (now % 100000 / 1000f * speed + i * 53.7f) % height;
                Gfx.rect(ms, x, y, size, size, size / 2, 0x90FFFFFF);
            }
        }
        if (Module.VISUALIZER.on() && Music.current() != null && !Music.paused()) {
            int bars = 24;
            float x = width / 2f - bars * 3, base = height - 44;
            for (int i = 0; i < bars; i++) {
                float h = 3 + (float) (Math.abs(Math.sin(now / 130.0 + i * 0.7) * Math.sin(now / 370.0 + i * 1.9))) * 18;
                Gfx.rect(ms, x + i * 6, base - h, 4, h, 2, i % 2 == 0 ? Gfx.accent() : Gfx.accent2());
            }
        }
        List<String> lines = new ArrayList<>();
        if (Module.DATE.on()) lines.add(new SimpleDateFormat("dd.MM.yyyy  HH:mm:ss").format(new Date()));
        ItemStack held = p.getMainHandItem();
        if (Module.HELD.on() && !held.isEmpty()) {
            String s = held.getHoverName().getString() + " ×" + held.getCount();
            if (held.isDamageableItem()) s += "  (" + (held.getMaxDamage() - held.getDamageValue()) + ")";
            lines.add(s);
        }
        if (Module.XP_INFO.on()) lines.add("Уровень " + p.experienceLevel + " · до следующего " + Math.round((1 - p.experienceProgress) * 100) + "%");
        if (Module.SUN.on()) {
            long t = mc.level.getDayTime() % 24000;
            long left = (t < 12500 ? 12500 - t : 24000 - t) / 20;
            lines.add((t < 12500 ? "До ночи " : "До утра ") + left / 60 + " мин " + left % 60 + " с");
        }
        if (Module.ELYTRA.on() && p.inventory.armor.get(2).getItem() == Items.ELYTRA) {
            int ground = mc.level.getHeight(net.minecraft.world.gen.Heightmap.Type.MOTION_BLOCKING, (int) Math.floor(p.getX()), (int) Math.floor(p.getZ()));
            double speed = p.getDeltaMovement().length() * 20;
            lines.add("Элитры: высота " + (int) (p.getY() - ground) + " · " + Math.round(speed * 10) / 10.0 + " бл/с");
        }
        if (Module.LOOK_POS.on() && mc.hitResult instanceof BlockRayTraceResult && mc.hitResult.getType() == RayTraceResult.Type.BLOCK) {
            BlockPos at = ((BlockRayTraceResult) mc.hitResult).getBlockPos();
            lines.add("Блок: " + at.getX() + " " + at.getY() + " " + at.getZ());
        }
        float y = height * 0.35f;
        for (String s : lines) {
            float w = Gfx.width(s, 7.5f, true);
            Gfx.rect(ms, width - w - 14, y, w + 10, 12, 4, 0xB0140D22);
            Gfx.text(ms, s, width - w - 9, y + 1, 7.5f, 0xFFFFFFFF, true);
            y += 13;
        }
    }
}
