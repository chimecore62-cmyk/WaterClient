package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.*;

/** Звуки ударов, партиклы при ударе и эффекты смерти. */
public class HitFx {
    static final List<String> SOUNDS = Arrays.asList("SoundOrb", "SoundPling", "SoundAnvil", "SoundPop", "SoundGlass",
            "SoundDrum", "SoundBell", "SoundCat", "SoundFirework", "SoundGolem");
    private static final String[] FILES = {"random.orb", "note.pling", "random.anvil_land", "random.pop", "dig.glass",
            "note.snare", "note.harp", "mob.cat.meow", "fireworks.blast", "mob.irongolem.hit"};

    private static final String[] PARTS = {"PartHearts", "PartNotes", "PartFlames", "PartStars", "PartMagic",
            "PartEmerald", "PartSnow", "PartLava", "PartRainbow", "PartPortal"};
    private static final EnumParticleTypes[] TYPES = {EnumParticleTypes.HEART, EnumParticleTypes.NOTE, EnumParticleTypes.FLAME,
            EnumParticleTypes.FIREWORKS_SPARK, EnumParticleTypes.CRIT_MAGIC, EnumParticleTypes.VILLAGER_HAPPY,
            EnumParticleTypes.SNOW_SHOVEL, EnumParticleTypes.LAVA, EnumParticleTypes.REDSTONE, EnumParticleTypes.PORTAL};

    private final Minecraft mc = Minecraft.getMinecraft();
    private final Random random = new Random();
    private final Map<EntityLivingBase, Long> attacked = new HashMap<EntityLivingBase, Long>();
    private final List<double[]> deaths = new ArrayList<double[]>();

    static void play(String file, float pitch) {
        Minecraft.getMinecraft().getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation(file), pitch));
    }

    /** Проиграть пример, когда звук включают в меню. */
    static void preview(String name) {
        int i = SOUNDS.indexOf(name);
        if (i >= 0) play(FILES[i], 1f);
    }

    private double spread(double s) {
        return (random.nextDouble() - 0.5) * s;
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != mc.thePlayer || !(e.target instanceof EntityLivingBase)) return;
        EntityLivingBase t = (EntityLivingBase) e.target;
        if (!t.isEntityAlive()) return;
        attacked.put(t, System.currentTimeMillis());
        for (int i = 0; i < SOUNDS.size(); i++) {
            if (Client.on(SOUNDS.get(i))) play(FILES[i], 0.9f + random.nextFloat() * 0.25f);
        }
        for (int i = 0; i < PARTS.length; i++) {
            if (!Client.on(PARTS[i])) continue;
            for (int n = 0; n < 12; n++) {
                boolean colored = TYPES[i] == EnumParticleTypes.REDSTONE || TYPES[i] == EnumParticleTypes.NOTE;
                double vx = colored ? random.nextDouble() : spread(0.3);
                double vy = colored ? random.nextDouble() : random.nextDouble() * 0.2;
                double vz = colored ? random.nextDouble() : spread(0.3);
                mc.theWorld.spawnParticle(TYPES[i], t.posX + spread(t.width + 0.4), t.posY + random.nextDouble() * t.height,
                        t.posZ + spread(t.width + 0.4), vx, vy, vz);
            }
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.theWorld == null) {
            attacked.clear();
            deaths.clear();
            return;
        }
        long now = System.currentTimeMillis();
        for (Iterator<Map.Entry<EntityLivingBase, Long>> it = attacked.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<EntityLivingBase, Long> a = it.next();
            EntityLivingBase t = a.getKey();
            if (t.deathTime > 0) {
                die(t, now);
                it.remove();
            } else if (now - a.getValue() > 5000) {
                it.remove();
            }
        }
    }

    private void burst(EnumParticleTypes type, double x, double y, double z, int count, double speed) {
        for (int i = 0; i < count; i++) {
            mc.theWorld.spawnParticle(type, x + spread(0.5), y + spread(0.8), z + spread(0.5), spread(speed), spread(speed), spread(speed));
        }
    }

    private void die(EntityLivingBase t, long now) {
        double x = t.posX, y = t.posY, z = t.posZ;
        deaths.add(new double[]{x, y, z, now});
        if (deaths.size() > 8) deaths.remove(0);
        if (Client.on("DeathExplosion")) {
            mc.theWorld.spawnParticle(EnumParticleTypes.EXPLOSION_HUGE, x, y + 1, z, 0, 0, 0);
            burst(EnumParticleTypes.FLAME, x, y + 1, z, 50, 0.5);
            play("random.explode", 1.1f);
        }
        if (Client.on("DeathHearts")) burst(EnumParticleTypes.HEART, x, y + 1, z, 30, 1);
        if (Client.on("DeathSnowburst")) {
            burst(EnumParticleTypes.SNOWBALL, x, y + 1, z, 60, 0.6);
            burst(EnumParticleTypes.SNOW_SHOVEL, x, y + 1, z, 40, 0.3);
        }
        if (Client.on("DeathFirework")) {
            for (int i = 0; i < 3; i++) Gifts.salute();
            burst(EnumParticleTypes.FIREWORKS_SPARK, x, y + 1, z, 60, 0.6);
        }
        if (Client.on("DeathJingle")) {
            play("random.levelup", 1.4f);
            play("fireworks.twinkle", 1f);
        }
    }

    private static void diamond(double x, double y, double z, double r, int color, int alpha) {
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2, b = a + Math.PI / 2;
            for (int s = -1; s <= 1; s += 2) {
                Draw.quad(color, i % 2 == 0 ? alpha : alpha * 2 / 3, x, y + s * r * 1.8, z, x + Math.cos(a) * r, y, z + Math.sin(a) * r,
                        x + Math.cos(b) * r, y, z + Math.sin(b) * r, x, y + s * r * 1.8, z);
            }
        }
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (deaths.isEmpty() || mc.thePlayer == null) return;
        long now = System.currentTimeMillis();
        int accent = Extra.accent();
        GlStateManager.pushMatrix();
        GlStateManager.translate(-mc.getRenderManager().viewerPosX, -mc.getRenderManager().viewerPosY, -mc.getRenderManager().viewerPosZ);
        Draw.start();
        for (Iterator<double[]> it = deaths.iterator(); it.hasNext(); ) {
            double[] d = it.next();
            double k = (now - d[3]) / 2500.0;
            if (k >= 1) {
                it.remove();
                continue;
            }
            double x = d[0], y = d[1], z = d[2], fade = 1 - k;
            int alpha = (int) (230 * fade);
            if (Client.on("DeathTornado")) {
                for (int i = 0; i < 60; i++) {
                    double a = i * 0.45 + k * 18, r = 0.2 + i * 0.022, h = y + i * 0.055 + k;
                    diamond(x + Math.cos(a) * r, h, z + Math.sin(a) * r, 0.06, i % 2 == 0 ? accent : 0xFFFFFF, alpha);
                }
            }
            if (Client.on("DeathSoul")) {
                double h = y + 1 + k * 4;
                diamond(x, h, z, 0.3 * fade + 0.05, 0xB0F0FF, alpha);
                Draw.ring(x, h + 0.75, z, 0.22, 0.3, 0xFFE060, alpha);
                for (int s = -1; s <= 1; s += 2) {
                    double flap = Math.sin(k * 30) * 0.35;
                    for (int i = 0; i < 4; i++) {
                        Draw.quad(0xFFFFFF, alpha / 2, x, h, z, x + s * (0.5 + i * 0.2), h + 0.6 - i * 0.22 + flap, z,
                                x + s * (0.55 + i * 0.2), h + 0.42 - i * 0.22 + flap, z, x, h - 0.15, z);
                    }
                }
            }
            if (Client.on("DeathConfetti")) {
                int[] colors = {0xFF3050, 0x30FF70, 0xFFD040, 0x40C0FF, 0xFF70E0};
                for (int i = 0; i < 70; i++) {
                    double a = i * 2.39, speed = 0.6 + i % 7 * 0.28, spin = k * 20 + i;
                    double px = x + Math.cos(a) * speed * k * 2, pz = z + Math.sin(a) * speed * k * 2;
                    double py = y + 1 + k * (3 + i % 5) - k * k * 6;
                    Draw.quad(colors[i % 5], alpha, px, py, pz, px + Math.cos(spin) * 0.1, py, pz + Math.sin(spin) * 0.1,
                            px + Math.cos(spin) * 0.1, py + 0.06, pz + Math.sin(spin) * 0.1, px, py + 0.06, pz);
                }
            }
            if (Client.on("DeathCross")) {
                double top = y + Math.min(1, k * 4) * 2.2, w = 0.12;
                Draw.quad(0xFFE080, alpha, x - w, y, z, x + w, y, z, x + w, top, z, x - w, top, z);
                Draw.quad(0xFFE080, alpha, x - 0.6, top - 0.75, z, x + 0.6, top - 0.75, z, x + 0.6, top - 0.5, z, x - 0.6, top - 0.5, z);
                Draw.quad(0xFFE080, alpha, x, y, z - w, x, y, z + w, x, top, z + w, x, top, z - w);
            }
            if (Client.on("DeathCrystals")) {
                for (int i = 0; i < 10; i++) {
                    double a = i * Math.PI / 5 + k * 2, r = 0.4 + k * 2.5;
                    diamond(x + Math.cos(a) * r, y + 1 + Math.sin(k * Math.PI + i) * 0.8, z + Math.sin(a) * r, 0.14, accent, alpha);
                }
            }
            if (Client.on("DeathBlackHole")) {
                double cy = y + 1;
                for (int ring = 0; ring < 5; ring++) {
                    double r = ((ring / 5.0 + 1 - k * 3) % 1 + 1) % 1 * 2;
                    Draw.ring(x, cy - 0.2 + ring * 0.08, z, r, r + 0.07, 0x9040FF, alpha);
                }
                diamond(x, cy, z, 0.25 * fade, 0x6020C0, alpha);
            }
            if (Client.on("DeathRings")) {
                for (int i = 0; i < 5; i++) {
                    double p = Math.max(0, k * 2 - i * 0.15);
                    if (p > 0 && p < 1) Draw.ring(x, y + i * 0.5, z, 0.3 + p * 2, 0.4 + p * 2, i % 2 == 0 ? accent : 0xFFFFFF, (int) (230 * (1 - p)));
                }
            }
        }
        Draw.stop();
        GlStateManager.popMatrix();
    }
}
