package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.GameSettings;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.client.settings.AmbientOcclusionStatus;
import net.minecraft.client.settings.CloudOption;
import net.minecraft.client.settings.GraphicsFanciness;
import net.minecraft.client.settings.ParticleStatus;
import net.minecraft.util.Hand;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.lwjgl.glfw.GLFW;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** Настройки игры, камера, мир и мелкие удобства. */
public class Features {
    private final Minecraft mc = Minecraft.getInstance();
    private final Effects effects;
    private Object world;
    private boolean wasDead;
    static int deaths;
    static int[] deathPoint;
    static long stopwatch;
    static final long STARTED = System.currentTimeMillis();
    static final List<Long> LEFT = new ArrayList<>(), RIGHT = new ArrayList<>();

    Features(Effects effects) {
        this.effects = effects;
    }

    /** Запоминает значение игры при включении и возвращает при выключении. */
    private static abstract class Tweak {
        final Module module;
        private Object saved;

        Tweak(Module module) {
            this.module = module;
        }

        abstract Object read(GameSettings o);

        abstract Object wanted();

        abstract void write(GameSettings o, Object value);

        void tick(GameSettings o) {
            // пока функция включена, держим своё значение; прежнее помним до выключения
            if (module.on()) {
                if (saved == null) saved = read(o);
                write(o, wanted());
            } else if (saved != null) {
                write(o, saved);
                saved = null;
            }
        }
    }

    private final Tweak[] overrides = {
            new Tweak(Module.FULLBRIGHT) {
                Object read(GameSettings o) { return Math.min(1.0, o.gamma); }
                Object wanted() { return 12.0; }
                void write(GameSettings o, Object v) { o.gamma = (Double) v; }
            },
            new Tweak(Module.NO_CLOUDS) {
                Object read(GameSettings o) { return o.renderClouds; }
                Object wanted() { return CloudOption.OFF; }
                void write(GameSettings o, Object v) { o.renderClouds = (CloudOption) v; }
            },
            new Tweak(Module.NO_SHADOWS) {
                Object read(GameSettings o) { return o.entityShadows; }
                Object wanted() { return false; }
                void write(GameSettings o, Object v) { o.entityShadows = (Boolean) v; }
            },
            new Tweak(Module.MIN_PARTS) {
                Object read(GameSettings o) { return o.particles; }
                Object wanted() { return ParticleStatus.MINIMAL; }
                void write(GameSettings o, Object v) { o.particles = (ParticleStatus) v; }
            },
            new Tweak(Module.FAST_GFX) {
                Object read(GameSettings o) { return o.graphicsMode; }
                Object wanted() { return GraphicsFanciness.FAST; }
                void write(GameSettings o, Object v) {
                    if (o.graphicsMode != v) {
                        o.graphicsMode = (GraphicsFanciness) v;
                        Minecraft.getInstance().levelRenderer.allChanged();
                    }
                }
            },
            new Tweak(Module.NO_SMOOTH) {
                Object read(GameSettings o) { return o.ambientOcclusion; }
                Object wanted() { return AmbientOcclusionStatus.OFF; }
                void write(GameSettings o, Object v) {
                    if (o.ambientOcclusion != v) {
                        o.ambientOcclusion = (AmbientOcclusionStatus) v;
                        Minecraft.getInstance().levelRenderer.allChanged();
                    }
                }
            },
            new Tweak(Module.LOW_DISTANCE) {
                Object read(GameSettings o) { return o.renderDistance; }
                Object wanted() { return 6; }
                void write(GameSettings o, Object v) { o.renderDistance = (Integer) v; }
            },
            new Tweak(Module.NO_BOB) {
                Object read(GameSettings o) { return o.bobView; }
                Object wanted() { return false; }
                void write(GameSettings o, Object v) { o.bobView = (Boolean) v; }
            }};

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        for (Tweak o : overrides) o.tick(mc.options);
        if (world != mc.level) {
            world = mc.level;
            effects.clear();
            World3D.clear();
        }
        if (!Module.TIMER.on()) stopwatch = System.currentTimeMillis();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.level == null) return;
        effects.tick();
        World3D.tick();
        Sky.tick();
        Skin.tick();
        More.tick();

        if (Module.TIME_CHANGER.on()) mc.level.setDayTime(new long[]{23500, 6000, 12500, 15000, 18000}[Module.TIME.get()]);
        if (Module.WEATHER_CHANGER.on()) mc.level.setRainLevel(Module.WEATHER.get());
        if (Module.SPRINT.on() && mc.options.keyUp.isDown() && mc.screen == null) mc.options.keySprint.setDown(true);

        boolean dead = p.getHealth() <= 0;
        if (dead && !wasDead) {
            deaths++;
            Effects.streak = 0;
            deathPoint = new int[]{(int) Math.floor(p.getX()), (int) Math.floor(p.getY()), (int) Math.floor(p.getZ())};
        }
        wasDead = dead;
        if (dead && Module.RESPAWN.on() && mc.screen instanceof DeathScreen) {
            p.respawn();
            mc.setScreen(null);
        }
    }

    @SubscribeEvent
    public void onMouse(InputEvent.RawMouseEvent e) {
        if (e.getAction() != GLFW.GLFW_PRESS || mc.screen != null) return;
        if (e.getButton() == 0) LEFT.add(System.currentTimeMillis());
        if (e.getButton() == 1) RIGHT.add(System.currentTimeMillis());
    }

    static int cps(List<Long> clicks) {
        long old = System.currentTimeMillis() - 1000;
        clicks.removeIf(t -> t < old);
        return clicks.size();
    }

    static boolean zooming() {
        if (!Module.ZOOM.on()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (Module.ZOOM_MODE.get() == 1) return true;
        return mc.screen == null && GLFW.glfwGetKey(mc.getWindow().getWindow(), GLFW.GLFW_KEY_C) == GLFW.GLFW_PRESS;
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (zooming()) e.setFOV(e.getFOV() / new int[]{2, 3, 5, 8}[Module.ZOOM_POWER.get()]);
    }

    @SubscribeEvent
    public void onFovChange(FOVUpdateEvent e) {
        if (Module.STATIC_FOV.on()) e.setNewfov(1f);
    }

    @SubscribeEvent
    public void onCamera(EntityViewRenderEvent.CameraSetup e) {
        if (!Module.TILT.on() || mc.player == null) return;
        float roll = (mc.options.keyRight.isDown() ? 2.5f : 0) - (mc.options.keyLeft.isDown() ? 2.5f : 0);
        tilt += (roll - tilt) * 0.08f;
        e.setRoll(e.getRoll() + tilt);
    }

    private float tilt;

    @SubscribeEvent
    public void onFogColor(EntityViewRenderEvent.FogColors e) {
        if (!Module.FOG.on() && !Sky.active()) return;
        int c = Module.FOG.on() ? Draw3D.color(Module.FOG_COLOR, 0) : Sky.horizon();
        e.setRed((c >> 16 & 255) / 255f);
        e.setGreen((c >> 8 & 255) / 255f);
        e.setBlue((c & 255) / 255f);
    }

    @SubscribeEvent
    public void onFogDensity(EntityViewRenderEvent.FogDensity e) {
        if (!Module.NO_FOG.on()) return;
        e.setDensity(0f);
        e.setCanceled(true);
    }

    /** Добавка к обычному взмаху; вокруг точки, где держится предмет. */
    private static void swing(com.mojang.blaze3d.matrix.MatrixStack ms, float progress) {
        float wave = (float) Math.sin(progress * Math.PI);
        int style = Module.SWING.get();
        if (style == 3) {
            ms.translate(-0.25 * wave, 0.12 * wave, -0.55 * wave);
            return;
        }
        ms.translate(0.55, -0.45, -0.75);
        if (style == 0) ms.mulPose(Vector3f.XP.rotationDegrees(-70 * wave));
        else if (style == 1) ms.mulPose(Vector3f.ZP.rotationDegrees(65 * wave));
        else if (style == 2) ms.mulPose(Vector3f.XP.rotationDegrees(-360 * progress));
        else ms.mulPose(Vector3f.XP.rotationDegrees(progress < 0.35f ? progress / 0.35f * 55 : 55 - (progress - 0.35f) / 0.65f * 55 - 60 * wave));
        ms.translate(-0.55, 0.45, 0.75);
    }

    @SubscribeEvent
    public void onHand(RenderHandEvent e) {
        if (Module.HIT_ANIM.on() && e.getHand() == Hand.MAIN_HAND && e.getSwingProgress() > 0) swing(e.getMatrixStack(), e.getSwingProgress());
        // вторая рука рисуется следом и получает то же преобразование
        if (!Module.HAND.on() || e.getHand() != Hand.MAIN_HAND) return;
        int pos = Module.HAND_POS.get();
        float size = new float[]{0.7f, 1f, 1.3f}[Module.HAND_SIZE.get()];
        double x = pos == 0 ? -0.2 : pos == 2 ? 0.2 : 0, y = pos == 3 ? -0.2 : 0;
        com.mojang.blaze3d.matrix.MatrixStack ms = e.getMatrixStack();
        ms.translate(x + 0.55 * (1 - size), y - 0.45 * (1 - size), -0.7 * (1 - size));
        ms.scale(size, size, size);
        int spin = Module.HAND_SPIN.get();
        float angle = spin == 1 ? System.currentTimeMillis() % 3000 / 3000f * 360 : spin == 2 ? System.currentTimeMillis() % 800 / 800f * 360
                : spin == 3 ? e.getSwingProgress() * 360 : 0;
        if (angle != 0) {
            ms.translate(0.55, -0.4, -0.75);
            ms.mulPose(Vector3f.YP.rotationDegrees(angle));
            ms.translate(-0.55, 0.4, 0.75);
        }
    }

    @SubscribeEvent
    public void onFire(RenderBlockOverlayEvent e) {
        if (Module.NO_FIRE.on() && e.getOverlayType() == RenderBlockOverlayEvent.OverlayType.FIRE) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onOverlayPre(RenderGameOverlayEvent.Pre e) {
        RenderGameOverlayEvent.ElementType t = e.getType();
        if (t == RenderGameOverlayEvent.ElementType.VIGNETTE && Module.NO_VIGNETTE.on()
                || t == RenderGameOverlayEvent.ElementType.HELMET && Module.NO_PUMPKIN.on()
                || t == RenderGameOverlayEvent.ElementType.BOSSHEALTH && Module.NO_BOSSBAR.on()
                || t == RenderGameOverlayEvent.ElementType.CROSSHAIRS && Module.CROSSHAIR.on()) e.setCanceled(true);
    }

    // игра прячет свой ник, а мы разрешаем его показать
    @SubscribeEvent
    public void onNametag(RenderNameplateEvent e) {
        if (!Module.NAMETAG.on() || e.getEntity() != mc.player || mc.screen != null || mc.options.hideGui
                || mc.options.getCameraType().isFirstPerson() || mc.player.isInvisible()) return;
        e.setResult(net.minecraftforge.eventbus.api.Event.Result.ALLOW);
        int style = Module.TAG_STYLE.get();
        if (style == 1) {
            e.setContent(new StringTextComponent("§d[W] §r").append(e.getContent()));
        } else if (style == 2) {
            e.setContent(new StringTextComponent("").append(e.getContent()).append(" §c" + (int) Math.ceil(mc.player.getHealth()) + " ❤"));
        }
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent e) {
        if (!Module.STAMP.on()) return;
        String time = new SimpleDateFormat("HH:mm").format(new Date());
        e.setMessage(new StringTextComponent("§7[" + time + "] §r").append(e.getMessage()));
    }
}
