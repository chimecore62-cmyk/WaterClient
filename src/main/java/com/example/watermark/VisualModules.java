package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.Deque;

@Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
public class VisualModules {
    private static final Deque<Long> FRAMES = new ArrayDeque<>();
    private static final Deque<Long> LEFT = new ArrayDeque<>();
    private static final Deque<Long> RIGHT = new ArrayDeque<>();
    private static double oldGamma = 1.0;
    private static boolean bright = false;

    // сколько событий было за последнюю секунду
    private static int perSecond(Deque<Long> times) {
        long limit = System.currentTimeMillis() - 1000;
        while (!times.isEmpty() && times.peekFirst() < limit) times.pollFirst();
        return times.size();
    }

    @SubscribeEvent
    public static void onMouse(InputEvent.MouseInputEvent event) {
        if (Minecraft.getInstance().screen != null || event.getAction() != 1) return;
        if (event.getButton() == 0) LEFT.add(System.currentTimeMillis());
        if (event.getButton() == 1) RIGHT.add(System.currentTimeMillis());
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        boolean wanted = WatermarkConfig.FULLBRIGHT.get();
        if (wanted) {
            if (!bright) oldGamma = Math.min(mc.options.gamma, 1.0);
            mc.options.gamma = 100.0;
        } else if (bright) {
            mc.options.gamma = oldGamma;
        }
        bright = wanted;
    }

    @SubscribeEvent
    public static void onFov(EntityViewRenderEvent.FOVModifier event) {
        if (ClientSetup.ZOOM.isDown()) event.setFOV(event.getFOV() / 4);
    }

    @SubscribeEvent
    public static void onRender(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getInstance();
        FRAMES.add(System.currentTimeMillis());
        int fps = perSecond(FRAMES);
        if (mc.player == null || mc.options.renderDebug) return;

        MatrixStack ms = event.getMatrixStack();
        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        if (WatermarkConfig.INFO.get()) {
            String info = String.format("FPS: %d  XYZ: %d %d %d  %s", fps,
                    (int) Math.floor(mc.player.getX()), (int) Math.floor(mc.player.getY()),
                    (int) Math.floor(mc.player.getZ()), mc.player.getDirection().getName());
            mc.font.drawShadow(ms, info, 5, height - 12, 0xFFFFFF);
        }

        if (WatermarkConfig.KEYSTROKES.get()) {
            int x = 5, y = 25;
            key(ms, "W", x + 22, y, 20, mc.options.keyUp);
            key(ms, "A", x, y + 22, 20, mc.options.keyLeft);
            key(ms, "S", x + 22, y + 22, 20, mc.options.keyDown);
            key(ms, "D", x + 44, y + 22, 20, mc.options.keyRight);
            key(ms, "LMB " + perSecond(LEFT), x, y + 44, 31, mc.options.keyAttack);
            key(ms, "RMB " + perSecond(RIGHT), x + 33, y + 44, 31, mc.options.keyUse);
            key(ms, "SPACE", x, y + 66, 64, mc.options.keyJump);
        }

        if (WatermarkConfig.ARMOR.get()) {
            int y = height / 2 - 36;
            for (int i = 3; i >= 0; i--) {
                ItemStack stack = mc.player.inventory.armor.get(i);
                if (!stack.isEmpty()) {
                    mc.getItemRenderer().renderAndDecorateItem(stack, width - 22, y);
                    mc.getItemRenderer().renderGuiItemDecorations(mc.font, stack, width - 22, y);
                }
                y += 18;
            }
        }
    }

    private static void key(MatrixStack ms, String label, int x, int y, int w, KeyBinding key) {
        boolean down = key.isDown();
        AbstractGui.fill(ms, x, y, x + w, y + 20, down ? 0xAAFFFFFF : 0x66000000);
        Minecraft mc = Minecraft.getInstance();
        mc.font.draw(ms, label, x + (w - mc.font.width(label)) / 2f, y + 6, down ? 0x000000 : 0xFFFFFF);
    }
}
