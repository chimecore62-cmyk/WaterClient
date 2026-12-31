package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.AbstractClientPlayer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.text.SimpleDateFormat;
import java.util.*;

public class Hud {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final Deque<Long> left = new ArrayDeque<Long>(), right = new ArrayDeque<Long>();
    private final long start = System.currentTimeMillis();

    private static int cps(Deque<Long> q) {
        long limit = System.currentTimeMillis() - 1000;
        while (!q.isEmpty() && q.peekFirst() < limit) q.pollFirst();
        return q.size();
    }

    @SubscribeEvent
    public void onMouse(MouseEvent e) {
        if (!e.buttonstate) return;
        if (e.button == 0) left.add(System.currentTimeMillis());
        if (e.button == 1) right.add(System.currentTimeMillis());
    }

    private void text(String s, float x, float y, int color) {
        mc.fontRendererObj.drawStringWithShadow(s, x, y, color);
    }

    private void key(String label, int x, int y, int w, KeyBinding k) {
        boolean down = k.isKeyDown();
        Blur.panel(x, y, w, 20, 4, down ? 0xC0FFFFFF : 0x66000000);
        mc.fontRendererObj.drawString(label, x + (w - mc.fontRendererObj.getStringWidth(label)) / 2, y + 6, down ? 0 : 0xFFFFFF);
    }

    private int count(net.minecraft.item.Item item) {
        int n = 0;
        for (ItemStack s : mc.thePlayer.inventory.mainInventory) if (s != null && s.getItem() == item) n += s.stackSize;
        return n;
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        ScaledResolution sr = new ScaledResolution(mc);
        int width = sr.getScaledWidth(), height = sr.getScaledHeight();
        BlockPos pos = new BlockPos(mc.thePlayer);

        if (Client.on("Info")) {
            Client.push("Info");
            text("FPS: " + Minecraft.getDebugFPS() + "  XYZ: " + pos.getX() + " " + pos.getY() + " " + pos.getZ()
                    + "  " + mc.thePlayer.getHorizontalFacing().getName(), 5, height - 12, 0xFF000000 | Client.color("Info", 0xFFFFFF));
            GlStateManager.popMatrix();
        }
        if (Client.on("Keystrokes")) {
            Client.push("Keystrokes");
            net.minecraft.client.settings.GameSettings g = mc.gameSettings;
            key("W", 27, 25, 20, g.keyBindForward);
            key("A", 5, 47, 20, g.keyBindLeft);
            key("S", 27, 47, 20, g.keyBindBack);
            key("D", 49, 47, 20, g.keyBindRight);
            key("LMB " + cps(left), 5, 69, 31, g.keyBindAttack);
            key("RMB " + cps(right), 38, 69, 31, g.keyBindUseItem);
            key("SPACE", 5, 91, 64, g.keyBindJump);
            GlStateManager.popMatrix();
        }

        List<String> top = new ArrayList<String>();
        if (Client.on("Ping") && mc.getNetHandler() != null) {
            NetworkPlayerInfo info = mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            if (info != null) top.add("Ping: " + info.getResponseTime() + " ms");
        }
        if (Client.on("Clock")) top.add(new SimpleDateFormat("HH:mm").format(new Date()));
        if (Client.on("Speed")) {
            double dx = mc.thePlayer.posX - mc.thePlayer.prevPosX, dz = mc.thePlayer.posZ - mc.thePlayer.prevPosZ;
            top.add(String.format("%.1f b/s", Math.sqrt(dx * dx + dz * dz) * 20));
        }
        if (Client.on("Potions")) {
            for (PotionEffect p : mc.thePlayer.getActivePotionEffects()) {
                int s = p.getDuration() / 20;
                top.add(String.format("%s %d  %d:%02d", I18n.format(p.getEffectName()), p.getAmplifier() + 1, s / 60, s % 60));
            }
        }
        Client.push("RightList");
        int y = 5;
        for (String s : top) {
            text(s, width - mc.fontRendererObj.getStringWidth(s) - 5, y, 0xFFFFFF);
            y += 10;
        }

        GlStateManager.popMatrix();

        List<String> lines = new ArrayList<String>();
        if (Client.on("Biome")) lines.add("Biome: " + mc.theWorld.getBiomeGenForCoords(pos).biomeName);
        if (Client.on("Day")) lines.add("Day: " + mc.theWorld.getWorldTime() / 24000);
        if (Client.on("Memory")) {
            Runtime r = Runtime.getRuntime();
            lines.add("RAM: " + (r.totalMemory() - r.freeMemory()) / 1048576 + " / " + r.maxMemory() / 1048576 + " MB");
        }
        if (Client.on("Server")) lines.add(mc.getCurrentServerData() == null ? "Singleplayer" : mc.getCurrentServerData().serverIP);
        ItemStack held = mc.thePlayer.getHeldItem();
        if (Client.on("Durability") && held != null && held.isItemStackDamageable()) {
            lines.add("Durability: " + (held.getMaxDamage() - held.getItemDamage()));
        }
        MovingObjectPosition hit = mc.objectMouseOver;
        if (Client.on("LookingAt") && hit != null && hit.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK) {
            lines.add(mc.theWorld.getBlockState(hit.getBlockPos()).getBlock().getLocalizedName());
        }
        if (Client.on("Light")) lines.add("Light: " + mc.theWorld.getLightFromNeighbors(pos));
        if (Client.on("Arrows")) lines.add("Arrows: " + count(Items.arrow));
        if (Client.on("Saturation")) lines.add(String.format("Saturation: %.1f", mc.thePlayer.getFoodStats().getSaturationLevel()));
        if (Client.on("Session")) {
            long s = (System.currentTimeMillis() - start) / 1000;
            lines.add(String.format("Session: %d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        }
        Client.push("LeftList");
        y = 118;
        for (String s : lines) {
            text(s, 5, y, 0xC9A8FF);
            y += 10;
        }
        GlStateManager.popMatrix();

        if (Client.on("LowHealth") && mc.thePlayer.getHealth() <= 6) text("Мало здоровья!", width / 2 - 40, height / 2 - 30, 0xFF4040);

        if (Client.on("ModList")) {
            Client.push("ModList");
            int ly = height - 12;
            for (String[] group : Client.MODULES) {
                for (String n : group) {
                    if (ly > height / 2 + 45 && Client.on(n)) {
                        text(n, width - mc.fontRendererObj.getStringWidth(n) - 5, ly, 0x7CFFDA);
                        ly -= 10;
                    }
                }
            }
            GlStateManager.popMatrix();
        }

        if (Client.on("FrostScreen")) {
            for (int i = 1; i <= 8; i++) {
                int d = i * 3;
                Gui.drawRect(0, 0, width, d, 0x0CCFEFFF);
                Gui.drawRect(0, height - d, width, height, 0x0CCFEFFF);
                Gui.drawRect(0, d, d, height - d, 0x0CCFEFFF);
                Gui.drawRect(width - d, d, width, height - d, 0x0CCFEFFF);
            }
        }

        if (Client.on("ArmorHUD")) {
            Client.push("ArmorHUD");
            GlStateManager.color(1, 1, 1, 1);
            RenderHelper.enableGUIStandardItemLighting();
            int ay = height / 2 - 36;
            for (int i = 3; i >= 0; i--) {
                ItemStack s = mc.thePlayer.inventory.armorInventory[i];
                if (s != null) {
                    mc.getRenderItem().renderItemAndEffectIntoGUI(s, width - 22, ay);
                    mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, s, width - 22, ay);
                }
                ay += 18;
            }
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
        }

        if (Client.on("TargetHUD") && World3d.target != null) {
            Client.push("TargetHUD");
            target(width / 2 + 14, height / 2 + 12, World3d.target);
            GlStateManager.popMatrix();
        }
        if (Client.on("HudGirl") && mc.currentScreen == null) {
            Client.push("HudGirl");
            girl(width - 4, height - 4, 72);
            GlStateManager.popMatrix();
        }
    }

    private void target(int x, int y, EntityLivingBase t) {
        Blur.panel(x, y, 140, 44, 7, 0x99000000);
        GlStateManager.color(1, 1, 1, 1);
        if (t instanceof AbstractClientPlayer) {
            mc.getTextureManager().bindTexture(((AbstractClientPlayer) t).getLocationSkin());
            Gui.drawScaledCustomSizeModalRect(x + 6, y + 6, 8, 8, 8, 8, 32, 32, 64, 64);
            Gui.drawScaledCustomSizeModalRect(x + 6, y + 6, 40, 8, 8, 8, 32, 32, 64, 64);
        } else {
            float size = Math.max(t.height, t.width * 1.3f);
            GuiInventory.drawEntityOnScreen(x + 22, y + 39, Math.max(1, (int) (32 / size)), -20, 10, t);
        }
        text(mc.fontRendererObj.trimStringToWidth(t.getName(), 90), x + 44, y + 7, 0xFFFFFF);
        text(String.format("%.1f HP", t.getHealth()), x + 44, y + 19, 0xDDDDDD);
        float part = Math.max(0, Math.min(1, t.getHealth() / Math.max(1, t.getMaxHealth())));
        Gui.drawRect(x + 44, y + 32, x + 132, y + 37, 0x80000000);
        Gui.drawRect(x + 44, y + 32, x + 44 + (int) (88 * part), y + 37, 0xFF000000 | java.awt.Color.HSBtoRGB(part * 0.33f, 0.8f, 1f));
    }

    public static void girl(int right, int bottom, int h) {
        int n = Client.choice(3);
        if (n == 0) return;
        GlStateManager.enableBlend();
        GlStateManager.color(1, 1, 1, 1);
        Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation("watermark", "textures/girls/" + n + ".png"));
        int w = h * 128 / 192;
        Gui.drawModalRectWithCustomSizedTexture(right - w, bottom - h, 0, 0, w, h, w, h);
    }
}
