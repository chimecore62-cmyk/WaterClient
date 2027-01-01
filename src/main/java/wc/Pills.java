package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

/** Плашки и хотбар как на видео, плюс своя картинка-маскот. */
public class Pills {
    private final Minecraft mc = Minecraft.getMinecraft();
    private ResourceLocation mascot;
    private long mascotDate = -1;
    private int mascotWidth = 1, mascotHeight = 1;

    @SubscribeEvent
    public void onHotbar(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.HOTBAR || !Client.on("PillHotbar")
                || mc.thePlayer == null || mc.thePlayer.isSpectator()) return;
        e.setCanceled(true);
        ScaledResolution sr = new ScaledResolution(mc);
        int x = sr.getScaledWidth() / 2 - 91, y = sr.getScaledHeight() - 22;
        Gfx.rect(x - 2, y, 186, 20, 9, 0xD0101018);
        int selected = mc.thePlayer.inventory.currentItem;
        int accent = 0xFF000000 | Extra.accent();
        Gfx.rect(x + selected * 20 + 1, y + 1, 19, 18, 6, accent & 0x70FFFFFF);
        Gfx.outline(x + selected * 20 + 1, y + 1, 19, 18, 6, accent, accent, 1, 2);
        GlStateManager.enableRescaleNormal();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < 9; i++) {
            ItemStack s = mc.thePlayer.inventory.mainInventory[i];
            if (s == null) continue;
            mc.getRenderItem().renderItemAndEffectIntoGUI(s, x + i * 20 + 2, y + 2);
            mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, s, x + i * 20 + 2, y + 2);
        }
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableRescaleNormal();
    }

    private void pill(String text, int x, int y) {
        Gfx.rect(x, y, Gfx.width(text, 8, true) + 12, 14, 7, 0xD0101018);
        Gfx.text(text, x + 6, y + 2, 8, 0xFFFFFFFF, true);
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        ScaledResolution sr = new ScaledResolution(mc);
        if (Client.on("PillInfo")) {
            double dx = mc.thePlayer.posX - mc.thePlayer.prevPosX, dz = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
            String where = "x " + (int) Math.floor(mc.thePlayer.posX) + "  y " + (int) Math.floor(mc.thePlayer.posY)
                    + "  z " + (int) Math.floor(mc.thePlayer.posZ);
            pill(where, 4, 4);
            pill(String.format("%.1f bps", Math.sqrt(dx * dx + dz * dz) * 20), (int) Gfx.width(where, 8, true) + 20, 4);
            NetworkPlayerInfo info = mc.getNetHandler() == null ? null : mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            String right = new SimpleDateFormat("HH:mm").format(new Date()) + "   " + (info == null ? 0 : info.getResponseTime()) + " ms";
            pill(right, sr.getScaledWidth() - (int) Gfx.width(right, 8, true) - 16, 4);
        }
        if (Client.on("MyMascot")) mascot(sr);
    }

    private void mascot(ScaledResolution sr) {
        File f = new File(mc.mcDataDir, "config/waterclient/mascot.png");
        if (!f.isFile()) {
            Gfx.text("MyMascot: положи config/waterclient/mascot.png", 4, sr.getScaledHeight() - 90, 8, 0xFFFFD060, false);
            return;
        }
        if (f.lastModified() != mascotDate) {
            mascotDate = f.lastModified();
            try {
                java.awt.image.BufferedImage img = ImageIO.read(f);
                if (img == null) return;
                mascotWidth = img.getWidth();
                mascotHeight = img.getHeight();
                mascot = mc.getTextureManager().getDynamicTextureLocation("wc_mascot", new DynamicTexture(img));
            } catch (IOException ex) {
                return;
            }
        }
        if (mascot == null) return;
        int h = sr.getScaledHeight() / 3, w = h * mascotWidth / mascotHeight;
        mc.getTextureManager().bindTexture(mascot);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.enableBlend();
        Gui.drawModalRectWithCustomSizedTexture(6, sr.getScaledHeight() - h - 4, 0, 0, w, h, w, h);
    }
}
