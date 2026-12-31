package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.scoreboard.Team;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Размытие в движении, круги прыжка и свои таблички над игроками. */
public class Effects {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<double[]> jumps = new ArrayList<double[]>();
    private int texture = -1, w, h;
    private boolean filled, ground;

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null) {
            return;
        }
        if (Client.on("JumpCircle") && ground && !mc.thePlayer.onGround && mc.thePlayer.motionY > 0) {
            jumps.add(new double[]{mc.thePlayer.posX, mc.thePlayer.prevPosY + 0.03, mc.thePlayer.posZ, System.currentTimeMillis()});
        }
        ground = mc.thePlayer.onGround;
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (jumps.isEmpty()) return;
        GlStateManager.pushMatrix();
        GlStateManager.translate(-mc.getRenderManager().viewerPosX, -mc.getRenderManager().viewerPosY, -mc.getRenderManager().viewerPosZ);
        Draw.start();
        int color = Client.color("JumpCircle", Extra.accent());
        for (Iterator<double[]> it = jumps.iterator(); it.hasNext(); ) {
            double[] j = it.next();
            double k = (System.currentTimeMillis() - j[3]) * Client.pct("JumpCircle", "speed") / 900.0;
            if (k >= 1) {
                it.remove();
                continue;
            }
            double r = (0.2 + 1.4 * k) * Client.pct("JumpCircle", "size");
            Draw.ring(j[0], j[1], j[2], r, r + 0.07, color, (int) (230 * (1 - k)));
            Draw.ring(j[0], j[1] + 0.001, j[2], r * 0.8, r, color, (int) (80 * (1 - k)));
        }
        Draw.stop();
        GlStateManager.popMatrix();
    }

    // смешиваем новый кадр мира с предыдущим, интерфейс не размывается
    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.HELMET) return;
        if (!Client.on("MotionBlur")) {
            filled = false;
            return;
        }
        if (texture == -1) texture = GL11.glGenTextures();
        GlStateManager.bindTexture(texture);
        if (w != mc.displayWidth || h != mc.displayHeight) {
            w = mc.displayWidth;
            h = mc.displayHeight;
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, w, h, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            filled = false;
        }
        if (filled) {
            ScaledResolution sr = new ScaledResolution(mc);
            double sw = sr.getScaledWidth_double(), sh = sr.getScaledHeight_double();
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
            GlStateManager.disableAlpha();
            GlStateManager.disableDepth();
            GlStateManager.color(1, 1, 1, Math.min(0.85f, 0.4f * Client.pct("MotionBlur", "alpha")));
            Tessellator t = Tessellator.getInstance();
            WorldRenderer b = t.getWorldRenderer();
            b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
            b.pos(0, sh, 0).tex(0, 0).endVertex();
            b.pos(sw, sh, 0).tex(1, 0).endVertex();
            b.pos(sw, 0, 0).tex(1, 1).endVertex();
            b.pos(0, 0, 0).tex(0, 1).endVertex();
            t.draw();
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableDepth();
            GlStateManager.enableAlpha();
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        filled = true;
    }

    // табличка с HP; сквозь стены не видна и не показывается там, где ваниль имя прячет
    @SubscribeEvent
    public void onName(RenderLivingEvent.Specials.Pre e) {
        if (!Client.on("Nametags") || Client.on("NoNameTags") || !(e.entity instanceof EntityPlayer)) return;
        EntityPlayer p = (EntityPlayer) e.entity;
        if (p == mc.thePlayer || p.isInvisible() || p.isSneaking() || p.getDistanceSqToEntity(mc.thePlayer) > 1024) return;
        Team team = p.getTeam();
        if (team != null && team.getNameTagVisibility() != Team.EnumVisible.ALWAYS) return;
        e.setCanceled(true);
        String s = p.getDisplayName().getFormattedText() + String.format(" \u00a7a%.0f HP", p.getHealth());
        float size = 0.026f * Client.pct("Nametags", "size");
        GlStateManager.pushMatrix();
        GlStateManager.translate(e.x, e.y + p.height + 0.45, e.z);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
        GlStateManager.scale(-size, -size, size);
        GlStateManager.disableLighting();
        int half = mc.fontRendererObj.getStringWidth(s) / 2;
        Extra.round(-half - 4, -3, half * 2 + 8, 14, 4, 0xC0101018);
        net.minecraft.client.gui.Gui.drawRect(-half, 10, -half + (int) (half * 2 * Math.min(1, p.getHealth() / Math.max(1, p.getMaxHealth()))), 11,
                0xFF000000 | Client.color("Nametags", Extra.accent()));
        mc.fontRendererObj.drawString(s, -half, 0, 0xFFFFFF);
        GlStateManager.enableLighting();
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }
}
