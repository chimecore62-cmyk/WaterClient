package com.example.watermark;

import net.minecraft.client.GameSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.AmbientOcclusionStatus;
import net.minecraft.client.settings.CloudOption;
import net.minecraft.client.settings.GraphicsFanciness;
import net.minecraft.client.settings.ParticleStatus;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderNameplateEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class Optimizer {
    // старые значения настроек, чтобы вернуть их при выключении
    private static final Map<String, Object> OLD = new HashMap<>();

    @SuppressWarnings("unchecked")
    private static <T> boolean apply(String name, Supplier<T> get, Consumer<T> set, T low) {
        if (WatermarkConfig.on(name) || (WatermarkConfig.MAXFPS.get() || WatermarkConfig.ULTRA.get()) && !name.equals("NoBob")) {
            if (OLD.containsKey(name)) return false;
            OLD.put(name, get.get());
            set.accept(low);
            return true;
        }
        if (!OLD.containsKey(name)) return false;
        set.accept((T) OLD.remove(name));
        return true;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        GameSettings o = mc.options;
        boolean reload = false;
        reload |= apply("FastGraphics", () -> o.graphicsMode, v -> o.graphicsMode = v, GraphicsFanciness.FAST);
        reload |= apply("NoSmoothLight", () -> o.ambientOcclusion, v -> o.ambientOcclusion = v, AmbientOcclusionStatus.OFF);
        reload |= apply("NoBiomeBlend", () -> o.biomeBlendRadius, v -> o.biomeBlendRadius = v, 0);
        reload |= apply("Distance6", () -> o.renderDistance, v -> o.renderDistance = v, WatermarkConfig.ULTRA.get() ? 4 : 6);
        apply("NoClouds", () -> o.renderClouds, v -> o.renderClouds = v, CloudOption.OFF);
        apply("FewParticles", () -> o.particles, v -> o.particles = v, ParticleStatus.MINIMAL);
        apply("NoShadows", () -> o.entityShadows, v -> o.entityShadows = v, false);
        apply("NearEntities", () -> o.entityDistanceScaling, v -> o.entityDistanceScaling = v, 0.5f);
        apply("NoBob", () -> o.bobView, v -> o.bobView = v, false);
        if (apply("NoVsync", () -> o.enableVsync, v -> o.enableVsync = v, false)) {
            mc.getWindow().updateVsync(o.enableVsync);
        }
        // без ограничения кадров
        if (WatermarkConfig.ULTRA.get() && o.framerateLimit < 260) {
            o.framerateLimit = 260;
            mc.getWindow().setFramerateLimit(260);
        }
        if (reload) mc.levelRenderer.allChanged();
    }

    @SubscribeEvent
    public static void onLiving(RenderLivingEvent.Pre<?, ?> event) {
        Minecraft mc = Minecraft.getInstance();
        if ((WatermarkConfig.on("CullMobs") || WatermarkConfig.MAXFPS.get() || WatermarkConfig.ULTRA.get()) && mc.player != null && !(event.getEntity() instanceof PlayerEntity)
                && event.getEntity().distanceToSqr(mc.player) > (WatermarkConfig.ULTRA.get() ? 20 * 20 : 32 * 32)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onName(RenderNameplateEvent event) {
        if (WatermarkConfig.on("NoNameTags")) event.setResult(Event.Result.DENY);
    }
}
