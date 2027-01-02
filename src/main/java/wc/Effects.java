package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SimpleSound;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.SoundEvents;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/** Удары и убийства: звуки, частицы, цифры урона и 3D-эффекты. */
public class Effects {
    static final Random RANDOM = new Random();

    private static class Watched {
        LivingEntity entity;
        float health;
        long hit;
    }

    static class Particle {
        double x, y, z, vx, vy, vz, gravity;
        float size, spin;
        long born, life;
        int shape, color;
    }

    static class Kill {
        double x, y, z, height;
        long born, life;
        int type, color;
        float scale;
        long seed;
    }

    static class Number {
        double x, y, z;
        String text;
        long born;
    }

    static final List<Particle> PARTICLES = new ArrayList<>();
    static final List<Kill> KILLS = new ArrayList<>();
    static final List<Number> NUMBERS = new ArrayList<>();
    private final List<Watched> watched = new ArrayList<>();

    static int combo, streak, totalKills;
    static long comboAt, hitAt, streakAt;
    static double distance;

    private static void sound(SoundEvent s, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSound.forUI(s, pitch, volume));
    }

    static void click() {
        if (Module.UI_SOUND.on()) sound(SoundEvents.UI_BUTTON_CLICK, 1.4f, 0.25f);
    }

    static void hitSound() {
        SoundEvent[] sounds = {SoundEvents.EXPERIENCE_ORB_PICKUP, SoundEvents.ARROW_HIT_PLAYER, SoundEvents.NOTE_BLOCK_BELL,
                SoundEvents.NOTE_BLOCK_PLING, SoundEvents.NOTE_BLOCK_HAT, SoundEvents.GLASS_BREAK, SoundEvents.NOTE_BLOCK_XYLOPHONE};
        int p = Module.HIT_PITCH.get();
        float pitch = p == 3 ? 0.7f + RANDOM.nextFloat() : new float[]{0.7f, 1f, 1.5f}[p];
        float volume = new float[]{0.25f, 0.6f, 1f}[Module.HIT_VOLUME.get()];
        if (!Sounds.play(Sounds.HIT, pitch, volume)) sound(sounds[Module.HIT_SOUND.get()], pitch, volume);
    }

    static void particle(int shape, double x, double y, double z, double vx, double vy, double vz, double gravity, float size, long life, int color) {
        if (PARTICLES.size() >= 300) PARTICLES.remove(0);
        Particle p = new Particle();
        p.shape = shape;
        p.x = x;
        p.y = y;
        p.z = z;
        p.vx = vx;
        p.vy = vy;
        p.vz = vz;
        p.gravity = gravity;
        p.size = size;
        p.spin = RANDOM.nextFloat() * 6;
        p.born = System.currentTimeMillis();
        p.life = life;
        p.color = color;
        PARTICLES.add(p);
    }

    static void kill(double x, double y, double z, double height) {
        if (KILLS.size() >= 6) KILLS.remove(0);
        Kill k = new Kill();
        k.x = x;
        k.y = y;
        k.z = z;
        k.height = height;
        k.born = System.currentTimeMillis();
        k.life = new long[]{1000, 2000, 3000, 5000}[Module.KILL_TIME.get()];
        int type = Module.KILL_TYPE.get();
        int kinds = Module.KILL_TYPE.values.length - 1;
        k.type = type == kinds ? RANDOM.nextInt(kinds) : type;
        k.color = Draw3D.color(Module.KILL_COLOR, RANDOM.nextFloat());
        k.scale = new float[]{0.7f, 1f, 1.4f, 2f}[Module.KILL_SIZE.get()];
        k.seed = RANDOM.nextLong();
        KILLS.add(k);
        if (k.type == 4 || k.type == 5) {
            for (int i = 0; i < 40; i++) {
                double a = RANDOM.nextDouble() * Math.PI * 2, up = RANDOM.nextDouble() * 2 - 0.6, s = 0.04 + RANDOM.nextDouble() * 0.06;
                boolean heart = k.type == 5;
                particle(heart ? Draw3D.HEART : Draw3D.SPARK, x, y + height * 0.6, z, Math.cos(a) * s * k.scale,
                        heart ? 0.03 + RANDOM.nextDouble() * 0.04 : up * s * 2, Math.sin(a) * s * k.scale, heart ? 0 : 0.004,
                        (heart ? 0.16f : 0.12f) * k.scale, k.life, heart ? 0xFFFF4F7A : Draw3D.color(Module.KILL_COLOR, RANDOM.nextFloat()));
            }
        }
    }

    private static void killSound() {
        if (!Module.KILL_SOUND.on() || Sounds.play(Sounds.KILL, 1f, 0.9f)) return;
        SoundEvent[] sounds = {SoundEvents.PLAYER_LEVELUP, SoundEvents.TOTEM_USE, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundEvents.ANVIL_LAND};
        sound(sounds[Module.KILL_SOUND.options.get(0).get()], 1f, 0.7f);
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        Minecraft mc = Minecraft.getInstance();
        Entity target = e.getTarget();
        // в одиночной игре событие приходит и от сервера: берём только своё
        if (e.getPlayer() != mc.player || !(target instanceof LivingEntity) || !target.isAlive()) return;
        long now = System.currentTimeMillis();
        combo = now - comboAt < 3000 ? combo + 1 : 1;
        comboAt = hitAt = now;
        distance = mc.player.distanceTo(target);
        Watched w = null;
        for (Watched old : watched) if (old.entity == target) w = old;
        if (w == null) {
            w = new Watched();
            w.entity = (LivingEntity) target;
            w.health = w.entity.getHealth();
            watched.add(w);
        }
        w.hit = now;
        if (Module.HIT_SOUNDS.on()) hitSound();
        if (Module.HIT_PARTS.on() && !Module.LITE.on()) {
            int shape = new int[]{Draw3D.STAR, Draw3D.HEART, Draw3D.CUBE, Draw3D.SPARK, Draw3D.SNOW, Draw3D.DIAMOND}[Module.PART_TYPE.get()];
            int count = new int[]{5, 12, 24}[Module.PART_COUNT.get()];
            double y = target.getY() + target.getBbHeight() * 0.6;
            for (int i = 0; i < count; i++) {
                double a = RANDOM.nextDouble() * Math.PI * 2, s = 0.03 + RANDOM.nextDouble() * 0.07;
                particle(shape, target.getX(), y, target.getZ(), Math.cos(a) * s, RANDOM.nextDouble() * 0.1, Math.sin(a) * s, 0.006,
                        0.09f, 900, Draw3D.color(Module.PART_COLOR, i / (float) count));
            }
        }
    }

    /** Раз в тик: урон, смерти целей и движение частиц. */
    void tick() {
        long now = System.currentTimeMillis();
        for (Iterator<Watched> it = watched.iterator(); it.hasNext(); ) {
            Watched w = it.next();
            LivingEntity en = w.entity;
            float health = en.getHealth(), lost = w.health - health;
            if (lost > 0.05f && Module.DAMAGE.on()) {
                Number n = new Number();
                n.x = en.getX() + RANDOM.nextDouble() - 0.5;
                n.y = en.getY() + en.getBbHeight() + 0.2;
                n.z = en.getZ() + RANDOM.nextDouble() - 0.5;
                n.text = "-" + Math.round(lost * 10) / 10f;
                n.born = now;
                if (NUMBERS.size() >= 12) NUMBERS.remove(0);
                NUMBERS.add(n);
            }
            w.health = health;
            boolean dead = health <= 0 || en.deathTime > 0;
            if (dead) {
                totalKills++;
                streak++;
                streakAt = now;
                if (Module.KILL_FX.on() && !Module.LITE.on()) kill(en.getX(), en.getY(), en.getZ(), en.getBbHeight());
                killSound();
            }
            if (dead || now - w.hit > 6000 || !en.isAlive()) it.remove();
        }
        for (Iterator<Particle> it = PARTICLES.iterator(); it.hasNext(); ) {
            Particle p = it.next();
            p.x += p.vx;
            p.y += p.vy;
            p.z += p.vz;
            p.vy -= p.gravity;
            p.vx *= 0.94;
            p.vz *= 0.94;
            p.spin += 0.15f;
            if (now - p.born > p.life) it.remove();
        }
        KILLS.removeIf(k -> now - k.born > k.life);
        NUMBERS.removeIf(n -> now - n.born > 1200);
    }

    void clear() {
        watched.clear();
        PARTICLES.clear();
        KILLS.clear();
        NUMBERS.clear();
        streak = 0;
    }

    static void drawParticles(long now) {
        for (Particle p : PARTICLES) {
            float left = 1 - (now - p.born) / (float) p.life;
            Draw3D.sprite(p.shape, p.x, p.y, p.z, p.size, p.spin, Draw3D.argb(p.color, Math.min(1, left * 2)));
        }
    }

    static void drawKills(long now) {
        for (Kill k : KILLS) {
            float t = Math.min(1, (now - k.born) / (float) k.life);
            float fade = Math.min(1, (1 - t) * 3), s = k.scale;
            int c = Draw3D.argb(k.color, fade), soft = Draw3D.argb(k.color, fade * 0.35f), none = Draw3D.argb(k.color, 0);
            double sec = (now - k.born) / 1000.0, mid = k.y + k.height * 0.5;
            Draw3D.ring(k.x, k.y + 0.03, k.z, t * 2.2 * s * 0.7, t * 2.2 * s, none, c, 40);
            switch (k.type) {
                case 0: { // душа: призрак с нимбом уходит в небо
                    double y = k.y + t * 4 * s, sway = Math.sin(sec * 3) * 0.15;
                    int body = Draw3D.argb(0xFFDDEEFF, fade * 0.7f);
                    Draw3D.cube(k.x + sway, y + 1.55 * s, k.z, 0.22 * s, sec, body);
                    Draw3D.cube(k.x + sway * 0.6, y + 1.05 * s, k.z, 0.2 * s, sec, body);
                    Draw3D.cube(k.x + sway * 0.3, y + 0.7 * s, k.z, 0.13 * s, sec * 1.5, Draw3D.argb(0xFFDDEEFF, fade * 0.45f));
                    for (int i = -1; i <= 1; i += 2) {
                        Draw3D.line(k.x + sway, y + 1.3 * s, k.z, k.x + i * 0.75 * s, y + (1.25 + Math.sin(sec * 6) * 0.3) * s, k.z, 0.14 * s, body, none);
                    }
                    Draw3D.ring(k.x + sway, y + 1.95 * s, k.z, 0.2 * s, 0.3 * s, c, c, 20);
                    for (int i = 0; i < 12; i++) {
                        double a = sec * 3 + i * 0.52, h = y + i * 0.12 * s;
                        Draw3D.sprite(Draw3D.DOT, k.x + Math.cos(a) * 0.6 * s, h, k.z + Math.sin(a) * 0.6 * s, 0.05 * s, 0, c);
                    }
                    break;
                }
                case 1: { // молния с неба
                    Random r = new Random(k.seed + (now - k.born) / 90);
                    float strike = Math.max(0, 1 - t * 1.6f);
                    for (int bolt = 0; bolt < 3; bolt++) {
                        double x = k.x + (r.nextDouble() - 0.5) * 3, y = k.y + 9, z = k.z + (r.nextDouble() - 0.5) * 3;
                        for (int i = 1; i <= 8; i++) {
                            double nx = k.x + (x - k.x) * 0.7 + (r.nextDouble() - 0.5) * 0.8 * s, ny = k.y + 9 * (1 - i / 8.0), nz = k.z + (z - k.z) * 0.7 + (r.nextDouble() - 0.5) * 0.8 * s;
                            if (i == 8) {
                                nx = k.x;
                                nz = k.z;
                            }
                            Draw3D.line(x, y, z, nx, ny, nz, 0.22 * s, Draw3D.argb(k.color, strike * 0.5f), Draw3D.argb(k.color, strike * 0.5f));
                            Draw3D.line(x, y, z, nx, ny, nz, 0.06 * s, Draw3D.argb(0xFFFFFFFF, strike), Draw3D.argb(0xFFFFFFFF, strike));
                            x = nx;
                            y = ny;
                            z = nz;
                        }
                    }
                    Draw3D.ring(k.x, k.y + 0.06, k.z, 0, 1.2 * s, Draw3D.argb(0xFFFFFFFF, strike), none, 24);
                    break;
                }
                case 2: { // взрыв: кольца и разлетающиеся кубики
                    for (int i = 0; i < 3; i++) {
                        double g = Math.max(0, t - i * 0.12) * 3 * s;
                        Draw3D.ring(k.x, mid + (i - 1) * 0.5, k.z, g * 0.85, g, none, c, 36);
                    }
                    Random r = new Random(k.seed);
                    for (int i = 0; i < 26; i++) {
                        double a = r.nextDouble() * Math.PI * 2, up = r.nextDouble() * 2.4 - 0.4, far = (1 + r.nextDouble() * 1.6) * s * (1 - (1 - t) * (1 - t));
                        Draw3D.cube(k.x + Math.cos(a) * far, mid + up * far - t * t * 2, k.z + Math.sin(a) * far, 0.09 * s * (1 - t * 0.5), sec * 5 + i, c);
                    }
                    break;
                }
                case 3: { // вихрь кубиков
                    for (int i = 0; i < 40; i++) {
                        double h = (i / 40.0 + t) % 1.0, a = sec * 5 + i * 0.7, radius = (0.35 + h * 0.9) * s;
                        Draw3D.cube(k.x + Math.cos(a) * radius, k.y + h * 3 * s, k.z + Math.sin(a) * radius, 0.07 * s, a,
                                Draw3D.argb(k.color, fade * (float) (1 - h * 0.6)));
                    }
                    break;
                }
                case 4: // салют: искры из частиц плюс вспышка
                    Draw3D.sprite(Draw3D.STAR, k.x, mid, k.z, (0.3 + t * 2) * s, sec * 2, Draw3D.argb(k.color, Math.max(0, 1 - t * 3)));
                    break;
                case 5: // сердца: большое над местом
                    Draw3D.sprite(Draw3D.HEART, k.x, k.y + k.height + t * 1.5, k.z, 0.45 * s * (1 + Math.sin(sec * 8) * 0.12), 0, c);
                    break;
                case 6: { // надгробие с крестом
                    double y = k.y - 1.2 * s + Math.min(1, t * 4) * 1.2 * s;
                    int stone = Draw3D.argb(0xFF9098A8, fade);
                    Draw3D.cube(k.x, y + 0.18 * s, k.z, 0.32 * s, 0, stone);
                    Draw3D.cube(k.x, y + 0.7 * s, k.z, 0.24 * s, 0, stone);
                    Draw3D.cube(k.x, y + 1.1 * s, k.z, 0.1 * s, 0, c);
                    Draw3D.cube(k.x, y + 1.3 * s, k.z, 0.1 * s, 0, c);
                    Draw3D.cube(k.x, y + 1.5 * s, k.z, 0.1 * s, 0, c);
                    Draw3D.cube(k.x - 0.2 * s, y + 1.3 * s, k.z, 0.1 * s, 0, c);
                    Draw3D.cube(k.x + 0.2 * s, y + 1.3 * s, k.z, 0.1 * s, 0, c);
                    break;
                }
                case 7: { // кристаллы из земли
                    Random r = new Random(k.seed);
                    for (int i = 0; i < 9; i++) {
                        double a = i * 0.7 + r.nextDouble(), far = (i == 0 ? 0 : 0.4 + r.nextDouble() * 0.9) * s;
                        double grow = Math.min(1, Math.max(0, t * 5 - r.nextDouble())), h = (0.5 + r.nextDouble() * 0.9) * s * grow;
                        Draw3D.gem(k.x + Math.cos(a) * far, k.y + h * 0.6, k.z + Math.sin(a) * far, 0.16 * s, h, a, Draw3D.argb(k.color, fade * 0.85f));
                    }
                    break;
                }
                case 9: { // чёрная дыра: всё затягивает внутрь
                    Draw3D.sprite(Draw3D.DOT, k.x, mid, k.z, 0.35 * s * Math.sin(Math.PI * t), 0, Draw3D.argb(0xFF05000A, fade));
                    for (int i = 0; i < 48; i++) {
                        double q = (i / 48.0 + sec * 0.7) % 1.0, a = i * 2.4 + sec * 6 + q * 5, far = (1 - q) * 2.2 * s;
                        Draw3D.sprite(Draw3D.DOT, k.x + Math.cos(a) * far, mid + Math.sin(i * 1.7) * far * 0.35, k.z + Math.sin(a) * far, 0.05 * s, 0, c);
                    }
                    Draw3D.ring(k.x, mid, k.z, 0.4 * s, 0.9 * s, c, none, 32);
                    break;
                }
                case 10: { // столб света
                    double r = 0.55 * s * Math.min(1, t * 4);
                    for (int i = 0; i < 16; i++) {
                        double a = i * Math.PI / 8 + sec, b = a + Math.PI / 8;
                        Draw3D.quad(new double[]{k.x + Math.cos(a) * r, k.y, k.z + Math.sin(a) * r}, new double[]{k.x + Math.cos(b) * r, k.y, k.z + Math.sin(b) * r},
                                new double[]{k.x + Math.cos(b) * r, k.y + 12, k.z + Math.sin(b) * r}, new double[]{k.x + Math.cos(a) * r, k.y + 12, k.z + Math.sin(a) * r},
                                soft, soft, none, none);
                    }
                    for (int i = 0; i < 10; i++) {
                        double h = (sec * 2 + i * 0.6) % 6;
                        Draw3D.sprite(Draw3D.STAR, k.x + Math.cos(i * 2.1) * r * 1.4, k.y + h, k.z + Math.sin(i * 2.1) * r * 1.4, 0.1 * s, sec * 3, c);
                    }
                    break;
                }
                case 11: { // пузыри
                    Random r = new Random(k.seed);
                    for (int i = 0; i < 22; i++) {
                        double x = k.x + (r.nextDouble() - 0.5) * 1.8 * s, z = k.z + (r.nextDouble() - 0.5) * 1.8 * s;
                        double h = t * (1.5 + r.nextDouble() * 2.5) * s, size = (0.05 + r.nextDouble() * 0.1) * s;
                        Draw3D.sprite(Draw3D.DOT, x + Math.sin(sec * 4 + i) * 0.1, k.y + h, z, size, 0, Draw3D.argb(k.color, fade * 0.55f));
                        Draw3D.sprite(Draw3D.DOT, x + Math.sin(sec * 4 + i) * 0.1 - size * 0.3, k.y + h + size * 0.3, z, size * 0.25, 0, Draw3D.argb(0xFFFFFFFF, fade));
                    }
                    break;
                }
                case 12: { // конфетти
                    Random r = new Random(k.seed);
                    int[] colors = {0xFFFF4055, 0xFFFFC83D, 0xFF4DE88A, 0xFF55CCFF, 0xFFC45CFF};
                    for (int i = 0; i < 60; i++) {
                        double a = r.nextDouble() * Math.PI * 2, far = r.nextDouble() * 2 * s * Math.sqrt(t), up = 2 + r.nextDouble() * 3;
                        double h = mid + up * t - 4 * t * t;
                        Draw3D.sprite(Draw3D.DIAMOND, k.x + Math.cos(a) * far, h, k.z + Math.sin(a) * far, 0.07 * s, sec * 8 + i, Draw3D.argb(colors[i % 5], fade));
                    }
                    break;
                }
                case 13: { // портал: вертикальное вращающееся кольцо
                    double r = 1.1 * s * Math.min(1, t * 3), cy = k.y + 1.2 * s;
                    for (int ring = 0; ring < 3; ring++) {
                        double px = 0, py = 0, rr = r * (1 - ring * 0.25);
                        for (int i = 0; i <= 32; i++) {
                            double a = i * Math.PI / 16 + sec * (ring % 2 == 0 ? 4 : -4);
                            double x = Math.cos(a) * rr, y = Math.sin(a) * rr * 1.25;
                            if (i > 0 && (i + ring) % 5 != 0) Draw3D.line(k.x + px, cy + py, k.z, k.x + x, cy + y, k.z, 0.08 * s, c, c);
                            px = x;
                            py = y;
                        }
                    }
                    Draw3D.sprite(Draw3D.DOT, k.x, cy, k.z, r * 0.7, 0, soft);
                    break;
                }
                default: { // двойная спираль
                    for (int strand = 0; strand < 2; strand++) {
                        double px = 0, py = 0, pz = 0;
                        for (int i = 0; i <= 40; i++) {
                            double h = i / 40.0 * Math.min(1, t * 2.5), a = i * 0.35 + sec * 4 + strand * Math.PI;
                            double x = k.x + Math.cos(a) * 0.7 * s, y = k.y + h * 3.5 * s, z = k.z + Math.sin(a) * 0.7 * s;
                            if (i > 0) Draw3D.line(px, py, pz, x, y, z, 0.09 * s, c, c);
                            if (i % 5 == 0) Draw3D.line(x, y, z, k.x, y, k.z, 0.03 * s, soft, none);
                            px = x;
                            py = y;
                            pz = z;
                        }
                    }
                }
            }
        }
    }
}
