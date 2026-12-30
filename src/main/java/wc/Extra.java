package wc;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.DrawBlockHighlightEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;

import java.text.SimpleDateFormat;
import java.util.*;

public class Extra {
    private static class Note {
        final String text;
        final boolean on;
        final long start = System.currentTimeMillis();
        Note(String text, boolean on) {
            this.text = text;
            this.on = on;
        }
    }

    private static class Fx {
        final double x, y, z;
        final String text;
        final int kind;
        final long start = System.currentTimeMillis();
        Fx(double x, double y, double z, String text, int kind) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.text = text;
            this.kind = kind;
        }
    }

    private static final List<Note> NOTES = new ArrayList<Note>();
    private final List<Fx> fx = new ArrayList<Fx>();
    private final Map<Integer, Float> health = new HashMap<Integer, Float>();
    private final LinkedList<double[]> path = new LinkedList<double[]>();
    private final int[] fpsGraph = new int[60];
    private final Minecraft mc = Minecraft.getMinecraft();
    private final float[][] seeds = new float[120][3];
    private Object world;
    private int ticks;

    public Extra() {
        Random r = new Random(7);
        for (float[] f : seeds) for (int i = 0; i < 3; i++) f[i] = r.nextFloat() * 24;
    }

    public static void note(String name, boolean on) {
        NOTES.add(new Note(name, on));
        if (NOTES.size() > 5) NOTES.remove(0);
    }

    public static int accent() {
        int n = Client.choice(4);
        if (n == 5) return 0xFF000000 | java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000f, 0.7f, 1f);
        return new int[]{0xFF40E0FF, 0xFFFF70B0, 0xFFA070FF, 0xFFFF8030, 0xFF30E090}[n];
    }

    /** Прямоугольник со скруглёнными краями. */
    public static void round(int x, int y, int w, int h, int r, int color) {
        for (int i = 0; i < r; i++) {
            int inset = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            Gui.drawRect(x + inset, y + i, x + w - inset, y + i + 1, color);
            Gui.drawRect(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
        Gui.drawRect(x, y + r, x + w, y + h - r, color);
    }

    private void text(String s, int x, int y, int color) {
        mc.fontRendererObj.drawStringWithShadow(s, x, y, color);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.thePlayer == null || mc.theWorld == null) return;
        if (world != mc.theWorld) {
            world = mc.theWorld;
            health.clear();
            path.clear();
            fx.clear();
        }
        ticks++;
        if (ticks % 4 == 0) {
            System.arraycopy(fpsGraph, 1, fpsGraph, 0, fpsGraph.length - 1);
            fpsGraph[fpsGraph.length - 1] = Minecraft.getDebugFPS();
        }
        path.add(new double[]{mc.thePlayer.posX, mc.thePlayer.posY + 0.1, mc.thePlayer.posZ});
        while (path.size() > 60 * Client.pct("Breadcrumbs", "count")) path.removeFirst();

        for (Entity en : mc.theWorld.loadedEntityList) {
            if (!(en instanceof EntityLivingBase) || en == mc.thePlayer || en.getDistanceSqToEntity(mc.thePlayer) > 576) continue;
            EntityLivingBase l = (EntityLivingBase) en;
            Float was = health.put(l.getEntityId(), l.getHealth());
            if (was != null && was - l.getHealth() > 0.05f && Client.on("DamageNumbers")) {
                fx.add(new Fx(l.posX, l.posY + l.height, l.posZ, String.format("%.1f", was - l.getHealth()), 0));
            }
            if (l.deathTime == 1) {
                if (Client.on("KillLightning")) fx.add(new Fx(l.posX, l.posY, l.posZ, null, 1));
                if (Client.on("KillBeam")) fx.add(new Fx(l.posX, l.posY, l.posZ, null, 2));
                if (Client.on("KillSound")) sound("random.levelup", 1.6f);
            }
        }
    }

    private void sound(String name, float pitch) {
        mc.getSoundHandler().playSound(PositionedSoundRecord.create(new ResourceLocation(name), pitch));
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer == mc.thePlayer && Client.on("HitSound")) sound("random.orb", 1.8f);
    }

    @SubscribeEvent
    public void onBlock(DrawBlockHighlightEvent e) {
        if (!Client.on("BlockOverlay") || e.target == null || e.target.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        BlockPos pos = e.target.getBlockPos();
        Block block = mc.theWorld.getBlockState(pos).getBlock();
        block.setBlockBoundsBasedOnState(mc.theWorld, pos);
        double x = e.player.lastTickPosX + (e.player.posX - e.player.lastTickPosX) * e.partialTicks;
        double y = e.player.lastTickPosY + (e.player.posY - e.player.lastTickPosY) * e.partialTicks;
        double z = e.player.lastTickPosZ + (e.player.posZ - e.player.lastTickPosZ) * e.partialTicks;
        AxisAlignedBB b = block.getSelectedBoundingBox(mc.theWorld, pos).expand(0.003, 0.003, 0.003).offset(-x, -y, -z);
        e.setCanceled(true);
        Draw.start();
        int c = 0xFF000000 | Client.color("BlockOverlay", accent());
        int fill = Math.min(200, (int) (50 * Client.pct("BlockOverlay", "alpha")));
        double x1 = b.minX, y1 = b.minY, z1 = b.minZ, x2 = b.maxX, y2 = b.maxY, z2 = b.maxZ;
        Draw.quad(c, fill, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        Draw.quad(c, fill, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2);
        Draw.quad(c, fill, x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1);
        Draw.quad(c, fill, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        Draw.quad(c, fill, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        Draw.quad(c, fill, x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1);
        GL11.glLineWidth(2);
        for (double yy : new double[]{y1, y2}) {
            Draw.line(c, x1, yy, z1, x2, yy, z1, x2, yy, z1, x2, yy, z2, x2, yy, z2, x1, yy, z2, x1, yy, z2, x1, yy, z1);
        }
        Draw.line(c, x1, y1, z1, x1, y2, z1, x2, y1, z1, x2, y2, z1, x2, y1, z2, x2, y2, z2, x1, y1, z2, x1, y2, z2);
        GL11.glLineWidth(1);
        Draw.stop();
    }

    private static double wrap(double v) {
        return ((v % 24) + 24) % 24 - 12;
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (mc.thePlayer == null) return;
        float pt = e.partialTicks;
        double cx = mc.getRenderManager().viewerPosX, cy = mc.getRenderManager().viewerPosY, cz = mc.getRenderManager().viewerPosZ;
        long now = System.currentTimeMillis();
        double t = now % 1000000L / 1000.0;
        net.minecraft.entity.player.EntityPlayer p = mc.thePlayer;
        double px = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt;
        double py = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt;
        double pz = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt;

        GlStateManager.pushMatrix();
        GlStateManager.translate(-cx, -cy, -cz);
        Draw.start();

        if (Client.on("Breadcrumbs")) {
            double[] last = null;
            GL11.glLineWidth(3);
            for (double[] q : path) {
                if (last != null) Draw.line(Client.color("Breadcrumbs", accent()), last[0], last[1], last[2], q[0], q[1], q[2]);
                last = q;
            }
            GL11.glLineWidth(1);
        }
        if (Client.on("Circle")) {
            double r = 0.75 * Client.pct("Circle", "size");
            Draw.ring(px, py + 0.03, pz, r, r + 0.07, Client.color("Circle", accent()), 200);
        }
        if (Client.on("PulseRings")) {
            for (int i = 0; i < 3; i++) {
                double k = (t * 0.7 * Client.pct("PulseRings", "speed") + i / 3.0) % 1;
                double s = 2 * Client.pct("PulseRings", "size");
                Draw.ring(px, py + 0.04, pz, k * s, k * s + 0.06, Client.color("PulseRings", accent()), (int) (200 * (1 - k)));
            }
        }
        if (Client.on("Ghosts") && World3d.target != null && World3d.target.isEntityAlive()) {
            EntityLivingBase l = World3d.target;
            for (int g = 0; g < 3; g++) {
                for (int i = 0; i < 10; i++) {
                    double a = t * 3 * Client.pct("Ghosts", "speed") + g * 2.094 - i * 0.14;
                    double x = l.posX + Math.cos(a) * l.width, z = l.posZ + Math.sin(a) * l.width;
                    double y = l.posY + l.height / 2 + Math.sin(a * 0.7 + g) * l.height / 3;
                    cross(x, y, z, (0.09 - i * 0.007) * Client.pct("Ghosts", "size"), Client.color("Ghosts", accent()), 220 - i * 20);
                }
            }
        }
        if (Client.on("Fireflies")) ambient("Fireflies", cx, cy, cz, t, 0xD0FF50, 0, 0.04);
        if (Client.on("Sakura")) ambient("Sakura", cx, cy, cz, t, 0xFF90C0, -0.6, 0.06);
        if (Client.on("StarDust")) ambient("StarDust", cx, cy, cz, t, 0xFFFFFF, -0.15, 0.025);
        if (Client.on("Bubbles")) ambient("Bubbles", cx, cy, cz, t, 0x60D0FF, 0.5, 0.05);
        if (Client.on("Embers")) ambient("Embers", cx, cy, cz, t, 0xFF7020, 0.8, 0.03);

        for (Iterator<Fx> it = fx.iterator(); it.hasNext(); ) {
            Fx f = it.next();
            float k = (now - f.start) / 900f;
            if (k >= 1) {
                it.remove();
            } else if (f.kind == 1) {
                Random r = new Random(f.start + (now / 80));
                double x = f.x, z = f.z;
                for (int i = 0; i < 10; i++) {
                    double nx = f.x + (r.nextDouble() - 0.5), nz = f.z + (r.nextDouble() - 0.5);
                    Mesh.flush();
                    GL11.glLineWidth(4);
                    Draw.line(Client.color("KillLightning", 0xC0E0FF), x, f.y + i * 0.8, z, nx, f.y + (i + 1) * 0.8, nz);
                    GL11.glLineWidth(1);
                    x = nx;
                    z = nz;
                }
            } else if (f.kind == 2) {
                double w = 0.4 * (1 - k) * Client.pct("KillBeam", "size");
                int beam = Client.color("KillBeam", accent());
                int a = (int) (180 * (1 - k));
                Draw.quad(beam, a, f.x - w, f.y, f.z, f.x + w, f.y, f.z, f.x + w, f.y + 12, f.z, f.x - w, f.y + 12, f.z);
                Draw.quad(beam, a, f.x, f.y, f.z - w, f.x, f.y, f.z + w, f.x, f.y + 12, f.z + w, f.x, f.y + 12, f.z - w);
            }
        }
        Draw.stop();

        for (Fx f : fx) {
            if (f.kind != 0) continue;
            double k = (now - f.start) / 900.0;
            GlStateManager.pushMatrix();
            GlStateManager.translate(f.x, f.y + k * 0.8, f.z);
            GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
            GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
            float size = 0.025f * Client.pct("DamageNumbers", "size");
            GlStateManager.scale(-size, -size, size);
            GlStateManager.disableLighting();
            text(f.text, -mc.fontRendererObj.getStringWidth(f.text) / 2, 0, 0xFF000000 | Client.color("DamageNumbers", 0xFF5050));
            GlStateManager.popMatrix();
        }
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.popMatrix();
    }

    private void cross(double x, double y, double z, double s, int c, int a) {
        Draw.quad(c, a, x - s, y, z, x, y - s, z, x + s, y, z, x, y + s, z);
        Draw.quad(c, a, x, y, z - s, x, y - s, z, x, y, z + s, x, y + s, z);
    }

    private void ambient(String name, double cx, double cy, double cz, double t, int color, double fall, double size) {
        int amount = (int) (120 * Client.pct(name, "count"));
        double scaled = size * Client.pct(name, "size");
        int tint = Client.color(name, color);
        t *= Client.pct(name, "speed");
        for (int i = 0; i < amount; i++) {
            float[] f = seeds[(i + (color & 63)) % seeds.length];
            double x = cx + wrap(f[0] - cx + Math.sin(t * 0.6 + i) * 0.7);
            double y = cy + wrap(f[1] - cy + t * fall + Math.sin(t + i) * 0.3);
            double z = cz + wrap(f[2] - cz + Math.cos(t * 0.5 + i) * 0.7);
            cross(x, y, z, scaled, tint, 200);
        }
    }

    @SubscribeEvent
    public void onCross(RenderGameOverlayEvent.Pre e) {
        if (e.type != RenderGameOverlayEvent.ElementType.CROSSHAIRS) return;
        boolean dot = Client.on("DotCrosshair"), circle = Client.on("CircleCrosshair");
        if (!dot && !circle) return;
        e.setCanceled(true);
        ScaledResolution sr = new ScaledResolution(mc);
        int x = sr.getScaledWidth() / 2, y = sr.getScaledHeight() / 2;
        if (dot) {
            int r = Math.max(1, Math.round(Client.pct("DotCrosshair", "size")));
            Gui.drawRect(x - r, y - r, x + r, y + r, 0xFF000000 | Client.color("DotCrosshair", accent()));
        }
        if (circle) {
            double r = 6 * Client.pct("CircleCrosshair", "size");
            int c = 0xFF000000 | Client.color("CircleCrosshair", accent());
            for (int i = 0; i < 32; i++) {
                int ax = x + (int) Math.round(Math.cos(i * Math.PI / 16) * r), ay = y + (int) Math.round(Math.sin(i * Math.PI / 16) * r);
                Gui.drawRect(ax, ay, ax + 1, ay + 1, c);
            }
        }
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        ScaledResolution sr = new ScaledResolution(mc);
        int width = sr.getScaledWidth(), height = sr.getScaledHeight();
        long now = System.currentTimeMillis();
        int top = BossStatus.bossName != null && BossStatus.statusBarTime > 0 ? 34 : 5;

        if (Client.on("HurtFlash") && mc.thePlayer.hurtTime > 0) edges(width, height, 0xFF2020, mc.thePlayer.hurtTime * 3);
        if (Client.on("LowHpGlow") && mc.thePlayer.getHealth() <= 8) edges(width, height, 0xFF0000, (int) (14 + 10 * Math.sin(now / 150.0)));
        if (Client.on("AccentGlow")) edges(width, height, Client.color("AccentGlow", accent()), (int) (10 * Client.pct("AccentGlow", "alpha")));
        if (Client.on("Cinematic")) {
            int bar = (int) (height / 10 * Client.pct("Cinematic", "size"));
            Gui.drawRect(0, 0, width, bar, 0xFF000000);
            Gui.drawRect(0, height - bar, width, height, 0xFF000000);
            top = bar + 3;
        }

        if (Client.on("Watermark")) {
            Client.push("Watermark");
            String s = mc.thePlayer.getName() + "  \u00b7  " + Minecraft.getDebugFPS() + " fps";
            NetworkPlayerInfo info = mc.getNetHandler() == null ? null : mc.getNetHandler().getPlayerInfo(mc.thePlayer.getUniqueID());
            if (info != null) s += "  \u00b7  " + info.getResponseTime() + " ms";
            s += "  \u00b7  " + new SimpleDateFormat("HH:mm").format(new Date());
            String name = "WaterClient";
            int nw = mc.fontRendererObj.getStringWidth(name), w = nw + mc.fontRendererObj.getStringWidth(s) + 34;
            int x = (width - w) / 2;
            round(x - 1, top - 1, w + 2, 20, 10, accent() & 0x80FFFFFF);
            round(x, top, w, 18, 9, 0xE0101018);
            text(name, x + 10, top + 5, 0xFF000000 | Client.color("Watermark", accent()));
            Gui.drawRect(x + nw + 16, top + 4, x + nw + 17, top + 14, 0x60FFFFFF);
            text(s, x + nw + 23, top + 5, 0xFFFFFF);
            top += 24;
            GlStateManager.popMatrix();
        }
        if (Client.on("Compass")) {
            Client.push("Compass");
            float yaw = ((mc.thePlayer.rotationYaw % 360) + 360) % 360;
            round(width / 2 - 91, top, 182, 14, 7, 0x90000000);
            String[] dirs = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            for (int i = 0; i < 8; i++) {
                float diff = ((i * 45 - yaw + 540) % 360) - 180;
                if (Math.abs(diff) < 80) {
                    text(dirs[i], width / 2 + (int) diff - mc.fontRendererObj.getStringWidth(dirs[i]) / 2, top + 3, i % 2 == 0 ? 0xFFFFFF : 0x909090);
                }
            }
            Gui.drawRect(width / 2, top + 11, width / 2 + 1, top + 15, 0xFF000000 | Client.color("Compass", accent()));
            GlStateManager.popMatrix();
        }

        if (Client.on("Notifications")) {
            Client.push("Notifications");
            int y = height - 40;
            for (Iterator<Note> it = NOTES.iterator(); it.hasNext(); ) {
                Note n = it.next();
                long age = now - n.start;
                if (age > 2000) {
                    it.remove();
                    continue;
                }
                String s = n.text + (n.on ? " включён" : " выключен");
                int w = mc.fontRendererObj.getStringWidth(s) + 16;
                int x = width - (int) (w * Math.min(1, Math.min(age / 200.0, (2000 - age) / 200.0))) - 4;
                round(x, y, w, 18, 6, 0xE0101018);
                Gui.drawRect(x + 4, y + 15, x + 4 + (int) ((w - 8) * (1 - age / 2000.0)), y + 16, n.on ? 0xFF30E090 : 0xFFFF5060);
                text(s, x + 8, y + 5, 0xFFFFFF);
                y -= 21;
            }
            GlStateManager.popMatrix();
        }

        if (Client.on("FpsGraph")) {
            Client.push("FpsGraph");
            int max = 1;
            for (int v : fpsGraph) max = Math.max(max, v);
            int x = width - 126, y = height - 72;
            round(x, y, 122, 42, 5, 0x90000000);
            for (int i = 0; i < fpsGraph.length; i++) {
                Gui.drawRect(x + 1 + i * 2, y + 40 - 28 * fpsGraph[i] / max, x + 3 + i * 2, y + 40, 0xC0000000 | Client.color("FpsGraph", accent()));
            }
            text("FPS " + Minecraft.getDebugFPS(), x + 4, y + 3, 0xFFFFFF);
            GlStateManager.popMatrix();
        }

        ItemStack held = mc.thePlayer.getHeldItem();
        if (Client.on("HeldItem") && held != null) {
            Client.push("HeldItem");
            String s = held.getDisplayName() + " x" + held.stackSize;
            text(s, (width - mc.fontRendererObj.getStringWidth(s)) / 2, height - 68, 0xFF000000 | Client.color("HeldItem", accent()));
            GlStateManager.popMatrix();
        }
        if (Client.on("BlockCounter")) {
            Client.push("BlockCounter");
            int n = 0;
            for (ItemStack s : mc.thePlayer.inventory.mainInventory) if (s != null && s.getItem() instanceof ItemBlock) n += s.stackSize;
            text("Блоков: " + n, width / 2 + 12, height / 2 - 4, 0xFF000000 | Client.color("BlockCounter", 0xFFFFFF));
            GlStateManager.popMatrix();
        }
        if (Client.on("InventoryHUD")) {
            Client.push("InventoryHUD");
            int x = width - 170, y = height - 132;
            round(x, y, 166, 56, 5, 0x90000000);
            GlStateManager.color(1, 1, 1, 1);
            RenderHelper.enableGUIStandardItemLighting();
            for (int i = 9; i < 36; i++) {
                ItemStack s = mc.thePlayer.inventory.mainInventory[i];
                if (s == null) continue;
                int ix = x + 2 + (i % 9) * 18, iy = y + 2 + (i / 9 - 1) * 18;
                mc.getRenderItem().renderItemAndEffectIntoGUI(s, ix, iy);
                mc.getRenderItem().renderItemOverlays(mc.fontRendererObj, s, ix, iy);
            }
            RenderHelper.disableStandardItemLighting();
            GlStateManager.popMatrix();
        }
    }

    private void edges(int w, int h, int color, int alpha) {
        for (int i = 1; i <= 6; i++) {
            int d = i * 4, c = Math.max(4, Math.min(255, alpha)) / 2 << 24 | color;
            Gui.drawRect(0, 0, w, d, c);
            Gui.drawRect(0, h - d, w, h, c);
            Gui.drawRect(0, d, d, h - d, c);
            Gui.drawRect(w - d, d, w, h - d, c);
        }
    }
}
