package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGameOver;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityTNTPrimed;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.Display;

import java.text.SimpleDateFormat;
import java.util.*;

/** Утилиты и дополнительные визуалы. */
public class Utility {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<double[]> steps = new ArrayList<double[]>();
    private final Map<EntityLivingBase, Long> attacked = new HashMap<EntityLivingBase, Long>();
    private String lastMessage = "";
    private int repeats, kills, deaths, hurt = -1, fpsLimit = -1;
    private long lastGg;
    private boolean wasDead, wasGround = true;
    private double lastX, lastZ;

    private void say(String text) {
        mc.thePlayer.addChatMessage(new ChatComponentText("\u00a7b[WaterClient]\u00a7r " + text));
    }

    private void sound(String name, float pitch) {
        mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation(name), pitch));
    }

    @SubscribeEvent
    public void onChat(ClientChatReceivedEvent e) {
        if (e.type == 2 || mc.thePlayer == null) return;
        String plain = e.message.getUnformattedText(), lower = plain.toLowerCase();
        long now = System.currentTimeMillis();
        if (Client.on("AutoGG") && now - lastGg > 30000
                && (lower.contains("winner") || lower.contains("победитель") || lower.contains("победил"))) {
            lastGg = now;
            mc.thePlayer.sendChatMessage("gg");
        }
        String name = mc.thePlayer.getName();
        if (Client.on("MentionSound") && plain.contains(name) && !plain.startsWith("<" + name + ">")) sound("random.orb", 1.2f);

        if (Client.on("ChatTime")) {
            e.message = new ChatComponentText("\u00a77[" + new SimpleDateFormat("HH:mm").format(new Date()) + "]\u00a7r ").appendSibling(e.message);
        }
        if (Client.on("AntiSpam")) {
            repeats = plain.equals(lastMessage) ? repeats + 1 : 1;
            lastMessage = plain;
            net.minecraft.util.IChatComponent shown = e.message.createCopy();
            if (repeats > 1) shown.appendSibling(new ChatComponentText(" \u00a77(x" + repeats + ")"));
            e.setCanceled(true);
            // одинаковый номер строки заменяет прошлую копию
            mc.ingameGUI.getChatGUI().printChatMessageWithOptionalDeletion(shown, 40000 + (plain.hashCode() & 0xFFFF));
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer == mc.thePlayer && e.target instanceof EntityLivingBase) {
            attacked.put((EntityLivingBase) e.target, System.currentTimeMillis());
        }
    }

    @SubscribeEvent
    public void onRenderTick(TickEvent.RenderTickEvent e) {
        if (mc.thePlayer == null) return;
        if (e.phase == TickEvent.Phase.START && Client.on("NoHurtCam")) {
            hurt = mc.thePlayer.hurtTime;
            mc.thePlayer.hurtTime = 0;
        } else if (e.phase == TickEvent.Phase.END) {
            restoreHurt();
        }
    }

    private void restoreHurt() {
        if (hurt >= 0 && mc.thePlayer != null) mc.thePlayer.hurtTime = hurt;
        hurt = -1;
    }

    @SubscribeEvent
    public void onOverlayStart(RenderGameOverlayEvent.Pre e) {
        if (e.type == RenderGameOverlayEvent.ElementType.ALL) restoreHurt();
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        // меньше кадров, когда игра свёрнута
        boolean idle = Client.on("IdleFpsLimit") && !Display.isActive();
        if (idle && fpsLimit < 0) {
            fpsLimit = mc.gameSettings.limitFramerate;
            mc.gameSettings.limitFramerate = 15;
        } else if (!idle && fpsLimit >= 0) {
            mc.gameSettings.limitFramerate = fpsLimit;
            fpsLimit = -1;
        }
        if (mc.thePlayer == null || mc.theWorld == null) {
            steps.clear();
            attacked.clear();
            return;
        }
        boolean dead = mc.thePlayer.getHealth() <= 0;
        if (dead && !wasDead) deaths++;
        wasDead = dead;
        if (Client.on("AutoRespawn") && mc.currentScreen instanceof GuiGameOver) {
            mc.thePlayer.respawnPlayer();
            mc.displayGuiScreen(null);
        }
        long now = System.currentTimeMillis();
        for (Iterator<Map.Entry<EntityLivingBase, Long>> it = attacked.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<EntityLivingBase, Long> a = it.next();
            if (a.getKey().deathTime > 0) {
                kills++;
                it.remove();
            } else if (now - a.getValue() > 5000) {
                it.remove();
            }
        }
        // разовые действия: включил - сработало - выключилось
        if (Client.on("CopyCoords")) {
            GuiScreen.setClipboardString((int) mc.thePlayer.posX + " " + (int) mc.thePlayer.posY + " " + (int) mc.thePlayer.posZ);
            say("Координаты скопированы");
            Client.toggle("CopyCoords");
        }
        if (Client.on("CopyServerIP")) {
            if (mc.getCurrentServerData() != null) {
                GuiScreen.setClipboardString(mc.getCurrentServerData().serverIP);
                say("IP сервера скопирован");
            }
            Client.toggle("CopyServerIP");
        }
        if (Client.on("DayCycle")) mc.theWorld.setWorldTime(mc.thePlayer.ticksExisted * 60L % 24000);

        boolean ground = mc.thePlayer.onGround;
        double dx = mc.thePlayer.posX - lastX, dz = mc.thePlayer.posZ - lastZ;
        if (Client.on("FootSteps") && ground && dx * dx + dz * dz > 0.8) {
            step(0.2, 1200);
        }
        if (Client.on("LandingRing") && ground && !wasGround) step(0.9, 600);
        wasGround = ground;

        if (Client.on("ArrowTrail")) {
            for (Entity en : mc.theWorld.loadedEntityList) {
                if (en instanceof EntityArrow && (en.posX != en.prevPosX || en.posZ != en.prevPosZ)) {
                    mc.theWorld.spawnParticle(EnumParticleTypes.FIREWORKS_SPARK, en.posX, en.posY, en.posZ, 0, 0, 0);
                }
            }
        }
    }

    private void step(double size, int life) {
        steps.add(new double[]{mc.thePlayer.posX, mc.thePlayer.posY + 0.02, mc.thePlayer.posZ, System.currentTimeMillis(), size, life});
        lastX = mc.thePlayer.posX;
        lastZ = mc.thePlayer.posZ;
        if (steps.size() > 60) steps.remove(0);
    }

    // подписи проверяют глубину, поэтому сквозь стены не видны
    private void tag(String text, double x, double y, double z) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(x - mc.getRenderManager().viewerPosX, y - mc.getRenderManager().viewerPosY, z - mc.getRenderManager().viewerPosZ);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
        GlStateManager.scale(-0.02f, -0.02f, 0.02f);
        GlStateManager.disableLighting();
        int half = mc.fontRendererObj.getStringWidth(text) / 2;
        Gui.drawRect(-half - 2, -2, half + 2, 9, 0x80000000);
        mc.fontRendererObj.drawString(text, -half, 0, 0xFFFFFF);
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (mc.thePlayer == null) return;
        boolean tnt = Client.on("TntTimer"), items = Client.on("ItemTags");
        if (tnt || items) {
            for (Entity en : mc.theWorld.loadedEntityList) {
                if (en.getDistanceSqToEntity(mc.thePlayer) > 256) continue;
                if (tnt && en instanceof EntityTNTPrimed) {
                    tag(String.format("%.1f", ((EntityTNTPrimed) en).fuse / 20f), en.posX, en.posY + 1.2, en.posZ);
                } else if (items && en instanceof EntityItem) {
                    ItemStack s = ((EntityItem) en).getEntityItem();
                    tag(s.getDisplayName() + " x" + s.stackSize, en.posX, en.posY + 0.7, en.posZ);
                }
            }
        }
        long now = System.currentTimeMillis();
        double t = now % 1000000L / 1000.0;
        GlStateManager.pushMatrix();
        GlStateManager.translate(-mc.getRenderManager().viewerPosX, -mc.getRenderManager().viewerPosY, -mc.getRenderManager().viewerPosZ);
        Draw.start();
        for (Iterator<double[]> it = steps.iterator(); it.hasNext(); ) {
            double[] s = it.next();
            double k = (now - s[3]) / s[5];
            if (k >= 1) {
                it.remove();
                continue;
            }
            double r = s[4] * (0.5 + k);
            Draw.ring(s[0], s[1], s[2], r, r + 0.05, Extra.accent(), (int) (200 * (1 - k)));
        }
        EntityLivingBase target = World3d.target;
        if (Client.on("TargetArrow") && target != null && target.isEntityAlive()) {
            double x = target.posX, z = target.posZ, y = target.posY + target.height + 0.7 + Math.sin(t * 4) * 0.1;
            for (int i = 0; i < 4; i++) {
                double a = t * 2 + i * Math.PI / 2, b = a + Math.PI / 2;
                Draw.quad(Extra.accent(), i % 2 == 0 ? 210 : 150, x, y, z, x + Math.cos(a) * 0.22, y + 0.35, z + Math.sin(a) * 0.22,
                        x + Math.cos(b) * 0.22, y + 0.35, z + Math.sin(b) * 0.22, x, y, z);
            }
        }
        if (Client.on("Comet")) {
            for (int i = 0; i < 20; i++) {
                double a = t * 3 - i * 0.12, x = mc.thePlayer.posX + Math.cos(a) * 1.1, z = mc.thePlayer.posZ + Math.sin(a) * 1.1;
                double y = mc.thePlayer.posY + 1 + Math.sin(a * 0.5) * 0.5, s = 0.1 * (1 - i / 20.0);
                Draw.quad(Extra.accent(), 220 - i * 10, x - s, y, z, x, y - s, z, x + s, y, z, x, y + s, z);
            }
        }
        Draw.stop();
        GlStateManager.popMatrix();
    }

    private List<String> warnings() {
        List<String> w = new ArrayList<String>();
        if (Client.on("DurabilityWarning")) {
            List<ItemStack> stacks = new ArrayList<ItemStack>(Arrays.asList(mc.thePlayer.inventory.armorInventory));
            stacks.add(mc.thePlayer.getHeldItem());
            for (ItemStack s : stacks) {
                if (s != null && s.isItemStackDamageable() && s.getMaxDamage() - s.getItemDamage() < s.getMaxDamage() / 10) {
                    w.add("Скоро сломается: " + s.getDisplayName());
                }
            }
        }
        if (Client.on("HungerWarning") && mc.thePlayer.getFoodStats().getFoodLevel() <= 6) w.add("Пора поесть!");
        if (Client.on("FireWarning") && mc.thePlayer.isBurning()) w.add("Ты горишь!");
        if (Client.on("PotionWarning")) {
            for (PotionEffect p : mc.thePlayer.getActivePotionEffects()) {
                if (p.getDuration() < 200) w.add("Заканчивается: " + net.minecraft.client.resources.I18n.format(p.getEffectName()));
            }
        }
        if (Client.on("ArrowWarning") && mc.thePlayer.getHeldItem() != null && mc.thePlayer.getHeldItem().getItem() == Items.bow) {
            int n = 0;
            for (ItemStack s : mc.thePlayer.inventory.mainInventory) if (s != null && s.getItem() == Items.arrow) n += s.stackSize;
            if (n < 8) w.add("Мало стрел: " + n);
        }
        return w;
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        ScaledResolution sr = new ScaledResolution(mc);
        int w = sr.getScaledWidth(), h = sr.getScaledHeight();

        if (Client.on("HotbarGlow")) {
            int c = 0xFF000000 | Extra.accent();
            Gui.drawRect(w / 2 - 92, h - 23, w / 2 + 92, h - 22, c);
            Gui.drawRect(w / 2 - 92, h - 22, w / 2 - 91, h, c);
            Gui.drawRect(w / 2 + 91, h - 22, w / 2 + 92, h, c);
        }
        int y = h / 4;
        for (String s : warnings()) {
            int half = mc.fontRendererObj.getStringWidth(s) / 2;
            Blur.panel(w / 2 - half - 7, y - 4, half * 2 + 14, 16, 6, 0xC0301418);
            mc.fontRendererObj.drawStringWithShadow(s, w / 2 - half, y, 0xFFFF8080);
            y += 19;
        }
        if (Client.on("KillStats")) {
            String s = "Убийства: " + kills + "  Смерти: " + deaths;
            Blur.panel(3, h - 42, mc.fontRendererObj.getStringWidth(s) + 10, 15, 5, 0x90101018);
            mc.fontRendererObj.drawStringWithShadow(s, 8, h - 38, 0xFFFFFF);
        }
    }
}
