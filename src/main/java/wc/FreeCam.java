package wc;

import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.util.MovementInput;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.UUID;

/** Свободная камера. Только в своём мире: на серверах это чит. */
public class FreeCam {
    private final Minecraft mc = Minecraft.getMinecraft();
    private EntityOtherPlayerMP camera;
    private MovementInput input;
    private float yaw, pitch;

    static boolean allowed() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.getIntegratedServer() != null && !mc.getIntegratedServer().getPublic();
    }

    private void stop() {
        if (camera == null) return;
        camera = null;
        if (mc.thePlayer != null) {
            mc.setRenderViewEntity(mc.thePlayer);
            mc.thePlayer.movementInput = input;
            mc.thePlayer.rotationYaw = yaw;
            mc.thePlayer.rotationPitch = pitch;
        }
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.START) return;
        if (mc.thePlayer == null || mc.theWorld == null) {
            camera = null;
            return;
        }
        if (Client.on("FreeCam") && (!allowed() || mc.thePlayer.getHealth() <= 0)) Client.toggle("FreeCam");
        if (!Client.on("FreeCam") || (camera != null && camera.worldObj != mc.theWorld)) {
            stop();
            return;
        }
        if (camera == null) {
            camera = new EntityOtherPlayerMP(mc.theWorld, new GameProfile(UUID.randomUUID(), "cam"));
            camera.copyLocationAndAnglesFrom(mc.thePlayer);
            camera.prevPosX = camera.lastTickPosX = camera.posX;
            camera.prevPosY = camera.lastTickPosY = camera.posY;
            camera.prevPosZ = camera.lastTickPosZ = camera.posZ;
            yaw = mc.thePlayer.rotationYaw;
            pitch = mc.thePlayer.rotationPitch;
            input = mc.thePlayer.movementInput;
            mc.thePlayer.movementInput = new MovementInput();
            mc.setRenderViewEntity(camera);
        }
        camera.prevPosX = camera.lastTickPosX = camera.posX;
        camera.prevPosY = camera.lastTickPosY = camera.posY;
        camera.prevPosZ = camera.lastTickPosZ = camera.posZ;
        if (mc.currentScreen != null) return;
        double forward = (mc.gameSettings.keyBindForward.isKeyDown() ? 1 : 0) - (mc.gameSettings.keyBindBack.isKeyDown() ? 1 : 0);
        double side = (mc.gameSettings.keyBindLeft.isKeyDown() ? 1 : 0) - (mc.gameSettings.keyBindRight.isKeyDown() ? 1 : 0);
        double up = (mc.gameSettings.keyBindJump.isKeyDown() ? 1 : 0) - (mc.gameSettings.keyBindSneak.isKeyDown() ? 1 : 0);
        double speed = mc.gameSettings.keyBindSprint.isKeyDown() ? 1.2 : 0.5, a = Math.toRadians(camera.rotationYaw);
        camera.setPosition(camera.posX + (-Math.sin(a) * forward + Math.cos(a) * side) * speed, camera.posY + up * speed,
                camera.posZ + (Math.cos(a) * forward + Math.sin(a) * side) * speed);
    }

    // мышь крутит игрока, камера повторяет поворот
    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.START || camera == null || mc.thePlayer == null) return;
        camera.rotationYaw = camera.prevRotationYaw = camera.rotationYawHead = camera.prevRotationYawHead = mc.thePlayer.rotationYaw;
        camera.rotationPitch = camera.prevRotationPitch = mc.thePlayer.rotationPitch;
    }

    // из камеры нельзя бить и ставить блоки
    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (camera != null && e.button >= 0 && e.buttonstate) e.setCanceled(true);
    }
}
