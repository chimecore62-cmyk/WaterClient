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
            Gfx.glass(ms, 3, height - 19, Gfx.width(info, 9, false) + 12, 16, 6, 0x90101018);
            Gfx.text(ms, info, 9, height - 18, 9, 0xFFFFFFFF, false);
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
        Gfx.glass(ms, x, y, w, 20, 5, down ? 0xD0FFFFFF : 0x80101018);
        if (down) Gfx.outline(ms, x, y, w, 20, 5, Gfx.a(), Gfx.b());
        Gfx.text(ms, label, x + (w - Gfx.width(label, 9, true)) / 2, y + 4, 9, down ? 0xFF101018 : 0xFFFFFFFF, true);
    }
}
