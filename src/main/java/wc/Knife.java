package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.util.glu.Project;

import static wc.Mesh.*;

/** 3D нож-бабочка вместо меча в руке: крутится сам, при ударе и когда достаёшь. */
public class Knife {
    private final Minecraft mc = Minecraft.getMinecraft();
    private long trickStart;
    private int trick, slot = -1;
    private boolean wasSwinging;

    private void trick(long now) {
        trickStart = now;
        trick = (trick + 1) % 3;
    }

    private static double ease(double t) {
        return t * t * (3 - 2 * t);
    }

    @SubscribeEvent
    public void onHand(RenderHandEvent e) {
        if (!Client.on("KnifeSpin") || mc.thePlayer == null || mc.gameSettings.thirdPersonView != 0
                || mc.getRenderViewEntity() != mc.thePlayer || mc.gameSettings.hideGUI) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held == null || !(held.getItem() instanceof ItemSword)) {
            slot = -1;
            return;
        }
        e.setCanceled(true);

        long now = System.currentTimeMillis();
        double length = 900 / Math.max(0.25, Client.pct("KnifeSpin", "speed"));
        boolean swinging = mc.thePlayer.isSwingInProgress;
        // достал нож, ударил или просто давно не крутил
        if (slot != mc.thePlayer.inventory.currentItem || (swinging && !wasSwinging && now - trickStart > length)
                || now - trickStart > length + 2200) trick(now);
        slot = mc.thePlayer.inventory.currentItem;
        wasSwinging = swinging;
        double t = Math.min(1, (now - trickStart) / length), k = ease(t);

        double blade = 0, handle = 180, whole = 0, lift = 0;
        if (trick == 0) {
            // рукоять делает круг, лезвие откидывается и возвращается
            handle = 180 + 360 * k;
            blade = -140 * Math.sin(Math.PI * t);
        } else if (trick == 1) {
            // подброс с двойным вращением
            whole = 720 * k;
            lift = Math.sin(Math.PI * t) * 0.28;
        } else {
            // веер: лезвие и рукоять крутятся навстречу
            blade = 360 * k;
            handle = 180 - 360 * k;
            whole = -30 * Math.sin(Math.PI * t);
        }
        float swing = mc.thePlayer.getSwingProgress(e.partialTicks);
        double hit = Math.sin(Math.sqrt(swing) * Math.PI);
        double bob = Math.sin(now / 600.0) * 0.008;

        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        Project.gluPerspective(70, mc.displayWidth / (float) mc.displayHeight, 0.05f, 10);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
        mc.entityRenderer.disableLightmap();
        GlStateManager.disableTexture2D();
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableDepth();
        GlStateManager.depthMask(true);
        GlStateManager.disableBlend();

        int oldTint = tint;
        double oldScale = scale;
        tint = 0;
        scale = 1;
        GlStateManager.translate(0.42 - hit * 0.22, -0.28 + bob + hit * 0.04, -0.85 - hit * 0.18);
        GlStateManager.rotate((float) (-hit * 55), 1, 0, 0);
        GlStateManager.rotate(18, 0, 0, 1);
        GlStateManager.rotate(-12, 0, 1, 0);

        // рука
        tube(0xC98E6A, p(0.34, -0.75, 0.22), p(0.02, -0.2, 0.06), 0.1, 0.055);
        box(0xC98E6A, -0.06, -0.24, -0.02, 0.07, -0.13, 0.09);

        push();
        GlStateManager.translate(0, lift, 0);
        GlStateManager.rotate((float) whole, 0, 0, 1);
        int main = Client.color("KnifeSpin", 0x8B5CF6);
        // неподвижная рукоять в ладони
        handle(main, 180, 0.018);
        handle(main, handle, -0.018);
        push();
        GlStateManager.rotate((float) blade, 0, 0, 1);
        slab(0xC9A8FF, 0, 0.012, -0.03, 0, 0.032, 0, 0.045, 0.24, 0.006, 0.38, -0.028, 0.26);
        slab(main, 0, 0.016, -0.008, 0.04, 0.008, 0.04, 0.008, 0.22, -0.008, 0.22);
        pop();
        ball(0xE8E0FF, 0, 0, 0, 0.022);
        pop();

        flush();
        tint = oldTint;
        scale = oldScale;
        GlStateManager.enableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
    }

    /** Рукоять из двух планок с перемычками, повёрнута вокруг оси ножа. */
    private static void handle(int color, double angle, double z) {
        push();
        GlStateManager.rotate((float) angle, 0, 0, 1);
        box(color, -0.038, 0, z - 0.012, -0.016, 0.32, z + 0.012);
        box(color, 0.016, 0, z - 0.012, 0.038, 0.32, z + 0.012);
        box(0x3A2370, -0.038, 0.3, z - 0.014, 0.038, 0.34, z + 0.014);
        box(0x3A2370, -0.02, 0.14, z - 0.008, 0.02, 0.17, z + 0.008);
        pop();
    }
}
