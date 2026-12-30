package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Keyboard;

/** Бинды модулей, комбо, хитмаркер, секундомер и прочее. */
public class More {
    private final Minecraft mc = Minecraft.getMinecraft();
    private long hit, watch;
    private int combo;
    private double distance;
    private String death;

    @SubscribeEvent
    public void onKey(InputEvent.KeyInputEvent e) {
        if (!Keyboard.getEventKeyState() || Keyboard.isRepeatEvent() || mc.currentScreen != null) return;
        int key = Keyboard.getEventKey();
        if (key == 0) return;
        for (String[] group : Client.MODULES) {
            for (String name : group) {
                if (Client.get(name, "bind") != key) continue;
                Client.toggle(name);
                if (name.equals("Stopwatch")) watch = System.currentTimeMillis();
            }
        }
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != mc.thePlayer) return;
        long now = System.currentTimeMillis();
        combo = now - hit < 3000 ? combo + 1 : 1;
        hit = now;
        distance = mc.thePlayer.getDistanceToEntity(e.target);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null) return;
        if (mc.thePlayer.hurtTime > 0 || System.currentTimeMillis() - hit > 3000) combo = 0;
        if (mc.thePlayer.getHealth() <= 0) {
            death = (int) mc.thePlayer.posX + " " + (int) mc.thePlayer.posY + " " + (int) mc.thePlayer.posZ;
        }
    }

    private void line(String module, String text, int x, int y) {
        Client.push(module);
        mc.fontRendererObj.drawStringWithShadow(text, x, y, 0xFF000000 | Client.color(module, 0xFFFFFF));
        GlStateManager.popMatrix();
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        ScaledResolution sr = new ScaledResolution(mc);
        int w = sr.getScaledWidth(), h = sr.getScaledHeight();
        long now = System.currentTimeMillis();

        if (Client.on("RainbowBar")) {
            for (int x = 0; x < w; x += 4) {
                Gui.drawRect(x, 0, x + 4, 2, 0xFF000000 | java.awt.Color.HSBtoRGB(x / (float) w + now % 4000 / 4000f, 0.8f, 1f));
            }
        }
        if (Client.on("Combo") && combo > 0) line("Combo", "Combo x" + combo, w / 2 + 12, h / 2 - 16);
        if (Client.on("HitDistance") && now - hit < 2000) line("HitDistance", String.format("%.2f m", distance), w / 2 - 50, h / 2 - 16);
        if (Client.on("Stopwatch")) {
            if (watch == 0) watch = now;
            long s = now - watch;
            line("Stopwatch", String.format("%02d:%02d.%d", s / 60000, s / 1000 % 60, s / 100 % 10), w / 2 - 20, h - 80);
        } else {
            watch = 0;
        }
        if (Client.on("DeathCoords") && death != null) line("DeathCoords", "Смерть: " + death, 5, h - 24);
        if (Client.on("Hitmarker") && now - hit < 250) {
            int c = 0xFF000000 | Client.color("Hitmarker", 0xFFFFFF);
            int n = Math.max(2, Math.round(4 * Client.pct("Hitmarker", "size")));
            for (int i = 3; i < 3 + n; i++) {
                for (int sx = -1; sx <= 1; sx += 2) {
                    for (int sy = -1; sy <= 1; sy += 2) {
                        Gui.drawRect(w / 2 + sx * i, h / 2 + sy * i, w / 2 + sx * i + 1, h / 2 + sy * i + 1, c);
                    }
                }
            }
        }
        if (Client.on("ScreenSnow")) {
            int c = 0xB0000000 | Client.color("ScreenSnow", 0xFFFFFF);
            double t = now % 1000000L / 1000.0;
            for (int i = 0; i < 50; i++) {
                int x = (int) ((i * 97 + Math.sin(t + i) * 8 + w) % w), y = (int) ((i * 53 + t * (15 + i % 4 * 6)) % h);
                Gui.drawRect(x, y, x + 2, y + 2, c);
            }
        }
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (mc.thePlayer == null || !Client.on("Helix")) return;
        double t = System.currentTimeMillis() % 1000000L / 1000.0 * Client.pct("Helix", "speed");
        float pt = e.partialTicks;
        double x = mc.thePlayer.lastTickPosX + (mc.thePlayer.posX - mc.thePlayer.lastTickPosX) * pt - mc.getRenderManager().viewerPosX;
        double y = mc.thePlayer.lastTickPosY + (mc.thePlayer.posY - mc.thePlayer.lastTickPosY) * pt - mc.getRenderManager().viewerPosY;
        double z = mc.thePlayer.lastTickPosZ + (mc.thePlayer.posZ - mc.thePlayer.lastTickPosZ) * pt - mc.getRenderManager().viewerPosZ;
        double r = 0.8 * Client.pct("Helix", "size");
        int color = Client.color("Helix", Extra.accent());
        Draw.start();
        for (int strand = 0; strand < 2; strand++) {
            for (int i = 0; i < 40; i++) {
                double a = t * 2 + i * 0.25 + strand * Math.PI, px = x + Math.cos(a) * r, pz = z + Math.sin(a) * r, py = y + i * 0.05;
                Draw.quad(color, 200, px - 0.04, py, pz, px, py - 0.04, pz, px + 0.04, py, pz, px, py + 0.04, pz);
                Draw.quad(color, 200, px, py, pz - 0.04, px, py - 0.04, pz, px, py, pz + 0.04, px, py + 0.04, pz);
            }
        }
        Draw.stop();
    }
}
