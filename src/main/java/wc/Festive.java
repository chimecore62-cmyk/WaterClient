package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.*;

/** Ещё визуалы и утилиты: сияние, магический круг, метки, счётчики, напоминания. */
public class Festive {
    private final Minecraft mc = Minecraft.getMinecraft();
    private final List<double[]> hits = new ArrayList<double[]>();
    private final Random random = new Random();
    private EntityLivingBase victim;
    private long victimTime, bannerTime, lastKill;
    private int streak, played, wasNight = -1;
    private float volume = -1;
    private boolean wasDead;
    private double[] death;

    private void say(String text) {
        mc.thePlayer.addChatMessage(new net.minecraft.util.ChatComponentText("\u00a7b[WaterClient]\u00a7r " + text));
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != mc.thePlayer || !(e.target instanceof EntityLivingBase)) return;
        victim = (EntityLivingBase) e.target;
        victimTime = System.currentTimeMillis();
        hits.add(new double[]{victim.posX, victim.posY + victim.height * 0.6, victim.posZ, victimTime, random.nextDouble() * 6});
        if (hits.size() > 12) hits.remove(0);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        boolean mute = Client.on("MuteInactive") && !org.lwjgl.opengl.Display.isActive();
        if (mute && volume < 0) {
            volume = mc.gameSettings.getSoundLevel(SoundCategory.MASTER);
            mc.gameSettings.setSoundLevel(SoundCategory.MASTER, 0);
        } else if (!mute && volume >= 0) {
            mc.gameSettings.setSoundLevel(SoundCategory.MASTER, volume);
            volume = -1;
        }
        if (mc.thePlayer == null || mc.theWorld == null) {
            hits.clear();
            victim = null;
            return;
        }
        long now = System.currentTimeMillis();
        if (victim != null && victim.deathTime > 0 && now - victimTime < 5000) {
            streak = now - lastKill < 15000 ? streak + 1 : 1;
            lastKill = bannerTime = now;
            victim = null;
        }
        boolean dead = mc.thePlayer.getHealth() <= 0;
        if (dead && !wasDead) {
            death = new double[]{mc.thePlayer.posX, mc.thePlayer.posY, mc.thePlayer.posZ, mc.thePlayer.dimension};
            streak = 0;
        }
        wasDead = dead;

        if (Client.on("SetWaypoint")) {
            Client.setGift("wp.x", (int) Math.floor(mc.thePlayer.posX));
            Client.setGift("wp.y", (int) Math.floor(mc.thePlayer.posY));
            Client.setGift("wp.z", (int) Math.floor(mc.thePlayer.posZ));
            Client.setGift("wp.dim", mc.thePlayer.dimension);
            Client.setGift("wp.set", 1);
            say("Метка поставлена здесь. Включи Waypoint Beam, чтобы видеть её");
            Client.toggle("SetWaypoint");
        }
        if (Client.on("ClearChat")) {
            mc.ingameGUI.getChatGUI().clearChatMessages();
            Client.toggle("ClearChat");
        }
        if (mc.isGamePaused()) return;
        if (++played % 72000 == 0 && Client.on("BreakReminder")) {
            say("Ты играешь уже " + played / 72000 + " ч. Разомнись и отдохни глазами");
        }
        if (mc.theWorld.provider.getDimensionId() == 0) {
            long time = mc.theWorld.getWorldTime() % 24000;
            int night = time > 13000 && time < 23000 ? 1 : 0;
            if (night == 1 && wasNight == 0 && Client.on("NightReminder")) {
                say("Наступает ночь, осторожно с мобами");
                mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation("note.pling"), 0.7f));
            }
            wasNight = night;
        }
    }

    private static void star(double x, double y, double z, double r, int color, int alpha) {
        Draw.quad(color, alpha, x - r, y, z, x, y - r * 0.25, z, x + r, y, z, x, y + r * 0.25, z);
        Draw.quad(color, alpha, x, y - r, z, x + r * 0.25, y, z, x, y + r, z, x - r * 0.25, y, z);
        Draw.quad(color, alpha, x, y, z - r, x, y - r * 0.25, z, x, y, z + r, x, y + r * 0.25, z);
    }

    private static void beam(double x, double y, double z, int color) {
        double r = 0.18;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2, b = a + Math.PI / 2;
            Draw.quad(color, 90, x + Math.cos(a) * r, y, z + Math.sin(a) * r, x + Math.cos(b) * r, y, z + Math.sin(b) * r,
                    x + Math.cos(b) * r, y + 120, z + Math.sin(b) * r, x + Math.cos(a) * r, y + 120, z + Math.sin(a) * r);
        }
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (mc.thePlayer == null) return;
        long now = System.currentTimeMillis();
        double t = now % 1000000L / 1000.0;
        float pt = e.partialTicks;
        double px = mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * pt;
        double py = mc.thePlayer.lastTickPosY + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * pt;
        double pz = mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * pt;
        int accent = Extra.accent();

        GlStateManager.pushMatrix();
        GlStateManager.translate(-mc.getRenderManager().viewerPosX, -mc.getRenderManager().viewerPosY, -mc.getRenderManager().viewerPosZ);
        Draw.start();

        if (Client.on("Aurora")) {
            for (int band = 0; band < 3; band++) {
                int color = new int[]{0x30FF90, 0x30C0FF, 0xB060FF}[band];
                for (int i = -16; i < 16; i++) {
                    double x = px + i * 3, nx = x + 3;
                    double z = pz - 30 + band * 9 + Math.sin(i * 0.35 + t * 0.5 + band) * 5;
                    double nz = pz - 30 + band * 9 + Math.sin((i + 1) * 0.35 + t * 0.5 + band) * 5;
                    double y = py + 24 + band * 3 + Math.sin(i * 0.5 + t) * 2;
                    int alpha = (int) (35 + 25 * Math.sin(i * 0.7 + t * 1.7 + band * 2));
                    Draw.quad(color, alpha, x, y, z, nx, y, nz, nx, y + 8, nz, x, y + 8, z);
                }
            }
        }
        if (Client.on("MagicCircle")) {
            double y = py + 0.03;
            Draw.ring(px, y, pz, 1.25, 1.3, accent, 190);
            Draw.ring(px, y, pz, 0.85, 0.88, accent, 150);
            for (int i = 0; i < 6; i++) {
                double a = t * 0.8 + i * Math.PI / 3, b = a + Math.PI * 2 / 3, w = 0.025;
                Draw.quad(accent, 140, px + Math.cos(a) * 1.25, y, pz + Math.sin(a) * 1.25, px + Math.cos(b) * 1.25, y, pz + Math.sin(b) * 1.25,
                        px + Math.cos(b) * (1.25 - w * 2), y, pz + Math.sin(b) * (1.25 - w * 2),
                        px + Math.cos(a) * (1.25 - w * 2), y, pz + Math.sin(a) * (1.25 - w * 2));
                star(px + Math.cos(-a) * 1.07, y + 0.08, pz + Math.sin(-a) * 1.07, 0.08, 0xFFFFFF, 200);
            }
        }
        if (Client.on("Lanterns")) {
            for (int i = 0; i < 18; i++) {
                double a = i * 2.39, d = 8 + i % 6 * 3;
                double y = py + 4 + (t * (0.5 + i % 3 * 0.2) + i * 2.7) % 18;
                double x = Math.floor(px / 16) * 16 + 8 + Math.cos(a) * d, z = Math.floor(pz / 16) * 16 + 8 + Math.sin(a) * d;
                for (int side = 0; side < 4; side++) {
                    double b = side * Math.PI / 2 + t * 0.3, c = b + Math.PI / 2;
                    Draw.quad(i % 2 == 0 ? 0xFF9030 : 0xFF5040, 150, x + Math.cos(b) * 0.3, y, z + Math.sin(b) * 0.3,
                            x + Math.cos(c) * 0.3, y, z + Math.sin(c) * 0.3, x + Math.cos(c) * 0.22, y + 0.55, z + Math.sin(c) * 0.22,
                            x + Math.cos(b) * 0.22, y + 0.55, z + Math.sin(b) * 0.22);
                }
                star(x, y + 0.1, z, 0.2, 0xFFE080, 220);
            }
        }
        if (Client.on("ShootingStars")) {
            for (int i = 0; i < 4; i++) {
                double k = (t * 0.35 + i * 0.27) % 1;
                double x = px - 30 + i * 18 + k * 22, y = py + 38 - k * 14, z = pz - 24 + i * 15;
                for (int j = 0; j < 8; j++) star(x - j * 0.55, y + j * 0.35, z, 0.35 - j * 0.035, 0xD0F0FF, (int) ((220 - j * 26) * (1 - k)));
            }
        }
        for (Iterator<double[]> it = hits.iterator(); it.hasNext(); ) {
            double[] h = it.next();
            double k = (now - h[3]) / 500.0;
            if (k >= 1) {
                it.remove();
                continue;
            }
            int alpha = (int) (230 * (1 - k));
            if (Client.on("HitStars")) {
                for (int i = 0; i < 7; i++) {
                    double a = h[4] + i * Math.PI * 2 / 7, d = 0.3 + k;
                    star(h[0] + Math.cos(a) * d, h[1] + Math.sin(a * 3) * 0.35 + k * 0.4, h[2] + Math.sin(a) * d, 0.16 * (1 - k * 0.5), i % 2 == 0 ? accent : 0xFFE060, alpha);
                }
            }
            if (Client.on("SlashEffect")) {
                for (int i = 0; i < 10; i++) {
                    double a = h[4] + k * 2 + i * 0.22, b = a + 0.22, r = 0.75, w = 0.02 + 0.012 * i;
                    Draw.quad(0xFFFFFF, alpha, h[0] + Math.cos(a) * r, h[1] + Math.sin(a) * 0.45, h[2] + Math.sin(a) * r,
                            h[0] + Math.cos(b) * r, h[1] + Math.sin(b) * 0.45, h[2] + Math.sin(b) * r,
                            h[0] + Math.cos(b) * r, h[1] + Math.sin(b) * 0.45 + w, h[2] + Math.sin(b) * r,
                            h[0] + Math.cos(a) * r, h[1] + Math.sin(a) * 0.45 + w, h[2] + Math.sin(a) * r);
                }
            }
        }
        // метки рисуются с проверкой глубины
        if (Client.on("WaypointBeam") && Client.gift("wp.set", 0) == 1 && Client.gift("wp.dim", 0) == mc.thePlayer.dimension) {
            beam(Client.gift("wp.x", 0) + 0.5, Client.gift("wp.y", 0), Client.gift("wp.z", 0) + 0.5, accent);
        }
        if (Client.on("DeathBeam") && death != null && death[3] == mc.thePlayer.dimension) {
            beam(death[0], death[1], death[2], 0xFF4050);
        }
        if (Client.on("ChunkBorders")) {
            double x0 = Math.floor(px / 16) * 16, z0 = Math.floor(pz / 16) * 16, y0 = Math.floor(py) - 8;
            for (int i = 0; i <= 16; i += 4) {
                int c = i % 16 == 0 ? 0xFF4050 : 0xFFE040;
                Draw.line(c, x0 + i, y0, z0, x0 + i, y0 + 24, z0, x0 + i, y0, z0 + 16, x0 + i, y0 + 24, z0 + 16);
                Draw.line(c, x0, y0, z0 + i, x0, y0 + 24, z0 + i, x0 + 16, y0, z0 + i, x0 + 16, y0 + 24, z0 + i);
            }
        }
        Draw.stop();
        GlStateManager.popMatrix();
    }

    private int amount(Item item) {
        int n = 0;
        for (ItemStack s : mc.thePlayer.inventory.mainInventory) if (s != null && s.getItem() == item) n += s.stackSize;
        return n;
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        ScaledResolution sr = new ScaledResolution(mc);
        int w = sr.getScaledWidth(), h = sr.getScaledHeight();
        long now = System.currentTimeMillis();

        if (Client.on("Vignette")) {
            int c = Extra.accent() & 0xFFFFFF;
            for (int i = 0; i < 14; i++) {
                int color = (70 - i * 5) << 24 | c, d = i * 2;
                Gui.drawRect(d, d, w - d, d + 2, color);
                Gui.drawRect(d, h - d - 2, w - d, h - d, color);
                Gui.drawRect(d, d + 2, d + 2, h - d - 2, color);
                Gui.drawRect(w - d - 2, d + 2, w - d, h - d - 2, color);
            }
        }
        if (Client.on("SpeedLines") && mc.thePlayer.isSprinting()) {
            for (int i = 0; i < 16; i++) {
                int y = (int) ((i * 61 + now / 90 * 23) % h), len = 14 + (int) ((i * 37 + now / 60) % 34);
                int x = i % 2 == 0 ? (i * 7) % 30 : w - len - (i * 7) % 30;
                Gui.drawRect(x, y, x + len, y + 1, 0x70FFFFFF);
            }
        }
        if (Client.on("KillBanner") && now - bannerTime < 2500) {
            String[] names = {"УБИЙСТВО", "ДВОЙНОЕ УБИЙСТВО", "ТРОЙНОЕ УБИЙСТВО", "СЕРИЯ"};
            String s = names[Math.min(streak, 4) - 1 < 0 ? 0 : Math.min(streak, 4) - 1] + (streak >= 4 ? " x" + streak : "");
            float pop = Math.min(1, (now - bannerTime) / 180f);
            GlStateManager.pushMatrix();
            GlStateManager.translate(w / 2f, h * 0.3f, 0);
            GlStateManager.scale(1 + (1 - pop) * 0.8f, 1 + (1 - pop) * 0.8f, 1);
            float width = Gfx.width(s, 16, true);
            Gfx.gradient(-width / 2 - 14, -5, width + 28, 26, 13, 0xD0C02038, 0xD0FF9020);
            Gfx.text(s, -width / 2, 0, 16, 0xFFFFFFFF, true);
            GlStateManager.popMatrix();
        }
        if (Client.on("ItemCounter")) {
            Item[] items = {Items.golden_apple, Items.ender_pearl, Items.arrow, Items.potionitem, Item.getItemFromBlock(Blocks.tnt)};
            int x = w / 2 + 96;
            for (Item item : items) {
                int n = amount(item);
                if (n == 0) continue;
                Blur.panel(x, h - 20, 34, 18, 5, 0x90101018);
                net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
                mc.getRenderItem().renderItemAndEffectIntoGUI(new ItemStack(item), x + 1, h - 19);
                net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
                mc.fontRendererObj.drawStringWithShadow(String.valueOf(n), x + 19, h - 15, 0xFFFFFF);
                x += 37;
            }
        }
        if (Client.on("NetherCoords") && mc.thePlayer.dimension != 1) {
            boolean nether = mc.thePlayer.dimension == -1;
            double k = nether ? 8 : 0.125;
            String s = (nether ? "Обычный мир: " : "Ад: ") + (int) Math.floor(mc.thePlayer.posX * k) + " " + (int) Math.floor(mc.thePlayer.posZ * k);
            mc.fontRendererObj.drawStringWithShadow(s, 5, h - 52, 0xFFB080);
        }
        if (Client.on("WaypointBeam") && Client.gift("wp.set", 0) == 1 && Client.gift("wp.dim", 0) == mc.thePlayer.dimension) {
            double dx = Client.gift("wp.x", 0) + 0.5 - mc.thePlayer.posX, dz = Client.gift("wp.z", 0) + 0.5 - mc.thePlayer.posZ;
            String s = "Метка: " + (int) Math.sqrt(dx * dx + dz * dz) + " м";
            mc.fontRendererObj.drawStringWithShadow(s, 5, h - 62, Extra.accent());
        }
        if (Client.on("InventoryFullWarning") && mc.thePlayer.inventory.getFirstEmptyStack() < 0) {
            String s = "Инвентарь полон!";
            mc.fontRendererObj.drawStringWithShadow(s, w / 2 - mc.fontRendererObj.getStringWidth(s) / 2, h / 4 - 16, 0xFFD060);
        }
    }
}
