package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.*;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.*;

public class World3d {
    public static EntityLivingBase target;
    private static long seen;

    private static class Wave {
        final double x, y, z;
        final float w, h;
        final boolean kill;
        final long start = System.currentTimeMillis();
        Wave(Entity e, boolean kill) {
            x = e.posX;
            y = e.posY;
            z = e.posZ;
            w = e.width;
            h = e.height;
            this.kill = kill;
        }
    }

    private static final List<Wave> WAVES = new ArrayList<Wave>();
    private final float[][] flakes = new float[750][3];
    private final Minecraft mc = Minecraft.getMinecraft();

    public World3d() {
        Random r = new Random(1);
        for (float[] f : flakes) for (int i = 0; i < 3; i++) f[i] = r.nextFloat() * 32;
    }

    public static void wave(Entity e, boolean kill) {
        if (e instanceof EntityLivingBase) WAVES.add(new Wave(e, kill));
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.thePlayer == null || mc.theWorld == null) {
            target = null;
            WAVES.clear();
            return;
        }
        Entity pick = mc.pointedEntity;
        if (pick instanceof EntityLivingBase && !(pick instanceof EntityArmorStand) && !pick.isInvisible()) {
            target = (EntityLivingBase) pick;
            seen = System.currentTimeMillis();
        }
        if (target != null && (target.worldObj != mc.theWorld || System.currentTimeMillis() - seen > 2000)) target = null;
        if (Client.on("KillWave")) {
            for (Entity en : mc.theWorld.loadedEntityList) {
                if (en != mc.thePlayer && en instanceof EntityLivingBase && ((EntityLivingBase) en).deathTime == 1) wave(en, true);
            }
        }
    }

    private static double wrap(double v) {
        return ((v % 32) + 32) % 32 - 16;
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (mc.thePlayer == null) return;
        float pt = e.partialTicks;
        double cx = mc.getRenderManager().viewerPosX, cy = mc.getRenderManager().viewerPosY, cz = mc.getRenderManager().viewerPosZ;
        long now = System.currentTimeMillis();
        double t = now % 1000000L / 1000.0;

        GlStateManager.pushMatrix();
        GlStateManager.translate(-cx, -cy, -cz);
        Draw.start();

        for (Iterator<Wave> it = WAVES.iterator(); it.hasNext(); ) {
            Wave w = it.next();
            float p = (now - w.start) / (w.kill ? 1200f : 450f);
            if (p >= 1) {
                it.remove();
                continue;
            }
            int a = (int) (220 * (1 - p));
            if (w.kill) {
                for (int i = 0; i < 3; i++) {
                    double r = w.w + p * (3 - i);
                    r *= Client.pct("KillWave", "size");
                    Draw.ring(w.x, w.y + 0.05 + i * p, w.z, r, r + 0.15, Client.color("KillWave", 0xA050FF), a);
                }
            } else {
                double r = w.w * (0.8 + p * 0.5);
                r *= Client.pct("HitWave", "size");
                Draw.ring(w.x, w.y + w.h * p, w.z, r, r + 0.08, Client.color("HitWave", 0x40E0FF), a);
            }
        }

        if (Client.on("TargetEffect") && target != null && target.isEntityAlive()) {
            double x = target.lastTickPosX + (target.posX - target.lastTickPosX) * pt;
            double y = target.lastTickPosY + (target.posY - target.lastTickPosY) * pt;
            double z = target.lastTickPosZ + (target.posZ - target.lastTickPosZ) * pt;
            double sp = t * 2.5 * Client.pct("TargetEffect", "speed");
            double r = target.width * 0.9, h = y + target.height * (Math.sin(sp) + 1) / 2;
            for (int i = 0; i < 6; i++) {
                Draw.ring(x, h - Math.cos(sp) * i * 0.05, z, r, r + 0.06,
                        Client.color("TargetEffect", java.awt.Color.HSBtoRGB((float) t / 5, 0.6f, 1f)), 160 - i * 25);
            }
        }

        BlockPos me = new BlockPos(mc.thePlayer);
        if (Client.on("WetWorld")) {
            for (int dx = -7; dx <= 7; dx++) {
                for (int dz = -7; dz <= 7; dz++) {
                    int x = me.getX() + dx, z = me.getZ() + dz;
                    int y = mc.theWorld.getPrecipitationHeight(new BlockPos(x, 0, z)).getY();
                    if (Math.abs(y - me.getY()) > 8) continue;
                    double h = y + 0.012;
                    Draw.quad(0x70A8FF, (int) (22 + 10 * Math.sin(t * 1.5 + x * 0.7 + z * 0.4)),
                            x, h, z, x, h, z + 1, x + 1, h, z + 1, x + 1, h, z);
                }
            }
        }

        if (Client.on("Snowfall")) {
            int amount = Math.min(flakes.length, (int) (250 * Client.pct("Snowfall", "count")));
            double s = 0.03 * Client.pct("Snowfall", "size"), fall = Client.pct("Snowfall", "speed");
            int snow = Client.color("Snowfall", 0xE6F0FF);
            for (int i = 0; i < amount; i++) {
                double x = cx + wrap(flakes[i][0] - cx + Math.sin(t * 0.7 + i) * 0.4);
                double y = cy + wrap(flakes[i][1] - cy - t * fall * (1.2 + i % 5 * 0.2));
                double z = cz + wrap(flakes[i][2] - cz + Math.cos(t * 0.5 + i) * 0.4);
                if (!mc.theWorld.canSeeSky(new BlockPos(x, y, z))) continue;
                Draw.quad(snow, 200, x - s, y, z, x, y - s, z, x + s, y, z, x, y + s, z);
            }
        }

        if (Client.on("Prediction")) trajectory(pt);
        Draw.stop();
        GlStateManager.popMatrix();
    }

    // только рисует линию полёта, не целится
    private void trajectory(float pt) {
        ItemStack s = mc.thePlayer.getHeldItem();
        if (s == null) return;
        double speed, gravity;
        if (s.getItem() == Items.ender_pearl) {
            speed = 1.5;
            gravity = 0.03;
        } else if (s.getItem() == Items.bow && mc.thePlayer.isUsingItem()) {
            float f = mc.thePlayer.getItemInUseDuration() / 20f;
            speed = Math.min(1, (f * f + 2 * f) / 3) * 3;
            gravity = 0.05;
        } else {
            return;
        }
        Vec3 pos = mc.thePlayer.getPositionEyes(pt).addVector(0, -0.1, 0);
        Vec3 look = mc.thePlayer.getLook(pt);
        double mx = look.xCoord * speed, my = look.yCoord * speed, mz = look.zCoord * speed;
        for (int i = 0; i < 120; i++) {
            Vec3 next = pos.addVector(mx, my, mz);
            MovingObjectPosition hit = mc.theWorld.rayTraceBlocks(pos, next, false, true, false);
            boolean stop = hit != null;
            if (stop) next = hit.hitVec;
            int color = 0x40FFD0;
            AxisAlignedBB area = new AxisAlignedBB(pos.xCoord, pos.yCoord, pos.zCoord, next.xCoord, next.yCoord, next.zCoord).expand(1, 1, 1);
            for (Entity en : mc.theWorld.getEntitiesWithinAABBExcludingEntity(mc.thePlayer, area)) {
                if (!(en instanceof EntityLivingBase)) continue;
                MovingObjectPosition h = en.getEntityBoundingBox().expand(0.3, 0.3, 0.3).calculateIntercept(pos, next);
                if (h != null) {
                    next = h.hitVec;
                    color = 0xFF4040;
                    stop = true;
                    break;
                }
            }
            if (i > 0) Draw.line(color, pos.xCoord, pos.yCoord, pos.zCoord, next.xCoord, next.yCoord, next.zCoord);
            if (stop) {
                Draw.ring(next.xCoord, next.yCoord, next.zCoord, 0.2, 0.3, color, 220);
                break;
            }
            pos = next;
            mx *= 0.99;
            my = my * 0.99 - gravity;
            mz *= 0.99;
        }
    }
}
