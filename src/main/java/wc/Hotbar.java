package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Свой хотбар того же размера, что ванильный, с плавным выделением. */
public class Hotbar {
    private final Minecraft mc = Minecraft.getInstance();
    private float selected;
    private long last;

    @SubscribeEvent
    public void onHotbar(RenderGameOverlayEvent.Pre e) {
        if (e.getType() != RenderGameOverlayEvent.ElementType.HOTBAR || !Module.HOTBAR.on()) return;
        ClientPlayerEntity p = mc.player;
        if (p == null || p.isSpectator()) return;
        e.setCanceled(true);
        MatrixStack ms = e.getMatrixStack();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        int x = w / 2 - 91, y = h - 22, a = Gfx.accent();

        long now = System.currentTimeMillis();
        float step = Math.min(1, (now - last) / 60f);
        last = now;
        selected += (p.inventory.selected - selected) * step;

        int style = Module.HOTBAR_STYLE.get();
        if (style != 2) {
            Gfx.rect(ms, x, y, 182, 21, 7, style == 0 ? 0xD0140D22 : 0x60101014);
            Gfx.border(ms, x, y, 182, 21, 7, Gfx.fade(a, 0.5f), 0.7f);
        } else {
            for (int i = 0; i < 9; i++) Gfx.rect(ms, x + 1.5f + i * 20, y + 1, 19, 19, 6, 0x90140D22);
        }
        float sx = x + 1 + selected * 20;
        Gfx.glow(ms, sx, y + 0.5f, 20, 20, 6, a, 5);
        Gfx.gradient(ms, sx, y + 0.5f, 20, 20, 6, Gfx.fade(a, 0.6f), Gfx.fade(Gfx.accent2(), 0.4f));
        Gfx.rect(ms, sx + 5, y + 19, 10, 1.5f, 0.7f, 0xFFFFFFFF);

        ItemStack off = p.getOffhandItem();
        if (!off.isEmpty()) {
            Gfx.rect(ms, x - 26, y, 22, 21, 7, 0xD0140D22);
            Gfx.border(ms, x - 26, y, 22, 21, 7, Gfx.fade(a, 0.5f), 0.7f);
        }
        RenderSystem.enableRescaleNormal();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int i = 0; i < 9; i++) item(p.inventory.items.get(i), x + 3 + i * 20, y + 3);
        if (!off.isEmpty()) item(off, x - 23, y + 3);
        RenderSystem.disableRescaleNormal();
        RenderSystem.disableBlend();
        RenderSystem.color4f(1, 1, 1, 1);
    }

    private void item(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        mc.getItemRenderer().renderAndDecorateItem(stack, x, y);
        mc.getItemRenderer().renderGuiItemDecorations(mc.font, stack, x, y);
    }
}
