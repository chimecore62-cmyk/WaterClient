package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.settings.GameSettings;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.EnumParticleTypes;
import net.minecraftforge.client.event.*;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.Display;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Modules {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Set<KeyBinding> held = new HashSet<KeyBinding>();
    private final Map<String, Object> old = new HashMap<String, Object>();
    private boolean bright, onGround;
    private float gamma = 1;

    // клавишу отпускаем только если зажимали её сами
    private void hold(KeyBinding key, boolean wanted) {
        if (wanted) {
            KeyBinding.setKeyBindState(key.getKeyCode(), true);
            held.add(key);
        } else if (held.remove(key)) {
            KeyBinding.setKeyBindState(key.getKeyCode(), false);
        }
    }

    // ставит низкое значение и помнит старое
    private Object swap(String name, boolean wanted, Object now, Object low) {
        if (wanted && !old.containsKey(name)) {
            old.put(name, now);
            return low;
        }
        if (!wanted && old.containsKey(name)) return old.remove(name);
        return now;
    }

    private boolean fps(String name) {
        return Client.on(name) || Client.on("MaxFPS");
    }

    private void optimize() {
        GameSettings o = mc.gameSettings;
        boolean fancy = o.fancyGraphics;
        int ao = o.ambientOcclusion, dist = o.renderDistanceChunks;
        boolean vsync = o.enableVsync;
        o.fancyGraphics = (Boolean) swap("g", fps("FastGraphics"), o.fancyGraphics, false);
        o.ambientOcclusion = (Integer) swap("ao", fps("NoSmoothLight"), o.ambientOcclusion, 0);
        o.renderDistanceChunks = (Integer) swap("d", fps("Distance6"), o.renderDistanceChunks, 6);
        o.clouds = (Integer) swap("c", fps("NoClouds"), o.clouds, 0);
        o.particleSetting = (Integer) swap("p", fps("FewParticles"), o.particleSetting, 2);
        o.entityShadows = (Boolean) swap("s", fps("NoShadows"), o.entityShadows, false);
        o.viewBobbing = (Boolean) swap("b", Client.on("NoBob"), o.viewBobbing, false);
        o.enableVsync = (Boolean) swap("v", fps("NoVsync"), o.enableVsync, false);
        if (vsync != o.enableVsync) Display.setVSyncEnabled(o.enableVsync);
        if (fancy != o.fancyGraphics || ao != o.ambientOcclusion || dist != o.renderDistanceChunks) mc.renderGlobal.loadRenderers();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) return;
        while (Client.MENU.isPressed()) {
            if (mc.currentScreen == null) mc.displayGuiScreen(new Menu());
        }
        GameSettings g = mc.gameSettings;
        if (mc.currentScreen == null) {
            hold(g.keyBindSprint, Client.on("ToggleSprint"));
            hold(g.keyBindSneak, Client.on("ToggleSneak"));
            hold(g.keyBindForward, Client.on("AutoWalk"));
            hold(g.keyBindJump, Client.on("AutoSwim") && mc.thePlayer.isInWater());
        }
        if (Client.on("FullBright")) {
            if (!bright) gamma = Math.min(g.gammaSetting, 1);
            g.gammaSetting = 100;
            bright = true;
        } else if (bright) {
            g.gammaSetting = gamma;
            bright = false;
        }
        optimize();

        if (Client.on("NoRain")) mc.theWorld.setRainStrength(0);
        int time = Client.choice(1);
        if (time > 0) mc.theWorld.setWorldTime(new long[]{0, 0, 6000, 12500, 14000, 18000}[time]);

        boolean moving = mc.thePlayer.posX != mc.thePlayer.prevPosX || mc.thePlayer.posZ != mc.thePlayer.prevPosZ;
        if (moving && Client.on("Trail") && Math.random() < Client.pct("Trail", "count")) particle(EnumParticleTypes.FIREWORKS_SPARK, 0, 0.1, 0);
        if (moving && Client.on("SnowTrail") && Math.random() < Client.pct("SnowTrail", "count")) particle(EnumParticleTypes.SNOWBALL, 0, 0.1, 0);
        if (Client.on("JumpCircle") && onGround && !mc.thePlayer.onGround && mc.thePlayer.motionY > 0) {
            int dots = Math.max(4, (int) (24 * Client.pct("JumpCircle", "count")));
            for (int i = 0; i < dots; i++) {
                double a = i * Math.PI * 2 / dots;
                particle(EnumParticleTypes.FIREWORKS_SPARK, Math.cos(a), 0.05, Math.sin(a));
            }
        }
        onGround = mc.thePlayer.onGround;

        if (mc.thePlayer.ticksExisted > 0) {
            String[] names = {"Hearts", "Notes", "Flames", "Souls", "Portal", "Enchant", "Snow"};
            EnumParticleTypes[] types = {EnumParticleTypes.HEART, EnumParticleTypes.NOTE, EnumParticleTypes.FLAME,
                    EnumParticleTypes.SPELL_WITCH, EnumParticleTypes.PORTAL, EnumParticleTypes.ENCHANTMENT_TABLE, EnumParticleTypes.SNOWBALL};
            double a = mc.thePlayer.ticksExisted * 0.3;
            for (int i = 0; i < names.length; i++) {
                if (Client.on(names[i]) && mc.thePlayer.ticksExisted % Math.max(1, 500 / Math.max(1, Client.get(names[i], "count"))) == 0) particle(types[i], Math.cos(a) * 0.8, 1, Math.sin(a) * 0.8);
            }
        }
    }

    private void particle(EnumParticleTypes type, double dx, double dy, double dz) {
        mc.theWorld.spawnParticle(type, mc.thePlayer.posX + dx, mc.thePlayer.posY + dy, mc.thePlayer.posZ + dz, 0, 0, 0);
    }

    @SubscribeEvent
    public void onFov(EntityViewRenderEvent.FOVModifier e) {
        if (Client.ZOOM.isKeyDown()) e.setFOV(e.getFOV() / 4);
    }

    @SubscribeEvent
    public void onFog(EntityViewRenderEvent.FogDensity e) {
        if (Client.on("MistFog")) e.density = 0.035f;
        else if (Client.on("NoFog")) e.density = 0;
        else return;
        e.setCanceled(true);
    }

    @SubscribeEvent
    public void onFire(RenderBlockOverlayEvent e) {
        if (Client.on("NoFire") && e.overlayType == RenderBlockOverlayEvent.OverlayType.FIRE) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onLiving(RenderLivingEvent.Pre e) {
        if (fps("CullMobs") && mc.thePlayer != null && !(e.entity instanceof EntityPlayer)
                && e.entity.getDistanceSqToEntity(mc.thePlayer) > Math.pow(Client.get("CullMobs", "distance"), 2)) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onName(RenderLivingEvent.Specials.Pre e) {
        if (Client.on("NoNameTags")) e.setCanceled(true);
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != mc.thePlayer) return;
        if (Client.on("HitEffect")) mc.effectRenderer.emitParticleAtEntity(e.target, EnumParticleTypes.CRIT_MAGIC);
        if (Client.on("HitWave")) World3d.wave(e.target, false);
    }

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Pre e) {
        ScaledResolution sr = new ScaledResolution(mc);
        int tint = Client.choice(0);
        if (e.type == RenderGameOverlayEvent.ElementType.HELMET && tint > 0) {
            Gui.drawRect(0, 0, sr.getScaledWidth(), sr.getScaledHeight(),
                    new int[]{0, 0x20FF60B0, 0x203060FF, 0x208A3DFF, 0x20FF9A30, 0x2020E090}[tint]);
        }
        if (e.type == RenderGameOverlayEvent.ElementType.CROSSHAIRS && Client.on("Crosshair")) {
            e.setCanceled(true);
            int x = sr.getScaledWidth() / 2, y = sr.getScaledHeight() / 2;
            int c = 0xFF000000 | Client.color("Crosshair", 0x00FFFF), n = Math.max(2, Math.round(4 * Client.pct("Crosshair", "size")));
            Gui.drawRect(x - 1 - n, y, x - 1, y + 1, c);
            Gui.drawRect(x + 2, y, x + 2 + n, y + 1, c);
            Gui.drawRect(x, y - 1 - n, x + 1, y - 1, c);
            Gui.drawRect(x, y + 2, x + 1, y + 2 + n, c);
        }
    }
}
