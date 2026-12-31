package com.example.watermark;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.particles.ParticleTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.RenderBlockOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class NewModules {
    private static boolean sneaking, walking, jumping, swimming, wasOnGround;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.level == null || mc.isPaused()) return;

        // Movement: клавишу отпускаем только если зажимали её сами
        if (WatermarkConfig.SNEAK.get()) { mc.options.keyShift.setDown(true); sneaking = true; }
        else if (sneaking) { mc.options.keyShift.setDown(false); sneaking = false; }

        if (WatermarkConfig.AUTOWALK.get()) { mc.options.keyUp.setDown(true); walking = true; }
        else if (walking) { mc.options.keyUp.setDown(false); walking = false; }

        if (WatermarkConfig.AUTOSWIM.get() && p.isInWater()) { mc.options.keyJump.setDown(true); swimming = true; }
        else if (swimming) { mc.options.keyJump.setDown(false); swimming = false; }

        // ванильный автопрыжок
        if (WatermarkConfig.AUTOJUMP.get()) { mc.options.autoJump = true; jumping = true; }
        else if (jumping) { mc.options.autoJump = false; jumping = false; }

        // Visual
        if (WatermarkConfig.NIGHT.get()) mc.level.setDayTime(18000L);

        if (WatermarkConfig.TRAIL.get() && !WatermarkConfig.ULTRA.get() && (p.getX() != p.xo || p.getZ() != p.zo)) {
            mc.level.addParticle(ParticleTypes.END_ROD, p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
        }

        if (WatermarkConfig.JUMPCIRCLE.get() && !WatermarkConfig.ULTRA.get() && wasOnGround && !p.isOnGround() && p.getDeltaMovement().y > 0) {
            for (int i = 0; i < 32; i++) {
                double a = Math.PI * 2 * i / 32;
                mc.level.addParticle(ParticleTypes.END_ROD, p.getX() + Math.cos(a), p.yo + 0.05,
                        p.getZ() + Math.sin(a), 0, 0, 0);
            }
        }
        wasOnGround = p.isOnGround();
    }

    @SubscribeEvent
    public static void onFog(EntityViewRenderEvent.FogDensity event) {
        if (!WatermarkConfig.NOFOG.get()) return;
        event.setDensity(0f);
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onFire(RenderBlockOverlayEvent event) {
        if (WatermarkConfig.LOWFIRE.get() && event.getOverlayType() == RenderBlockOverlayEvent.OverlayType.FIRE) {
            event.setCanceled(true);
        }
    }
}
