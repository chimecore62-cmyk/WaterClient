package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.*;

/** 3D-эффекты: душа уходит в небо, золотая статуя, великан, вихри как на видео. */
public class SoulFx {
    private static class Ghost {
        EntityLivingBase body;
        double x, y, z;
        float yaw;
        long born;
    }

    private static class Swirl {
        double x, y, z, seed;
        long born, life;
        double size;
    }

    private final Minecraft mc = Minecraft.getMinecraft();
    private final Random random = new Random();
    private final Map<EntityLivingBase, Long> attacked = new HashMap<EntityLivingBase, Long>();
    private final List<Ghost> ghosts = new ArrayList<Ghost>();
    private final List<Swirl> swirls = new ArrayList<Swirl>();

    private void swirl(EntityLivingBase t, double size, long life) {
        Swirl s = new Swirl();
        s.x = t.posX;
        s.y = t.posY + t.height * 0.55;
        s.z = t.posZ;
        s.seed = random.nextDouble() * 6;
        s.born = System.currentTimeMillis();
        s.size = size;
        s.life = life;
        swirls.add(s);
        if (swirls.size() > 12) swirls.remove(0);
    }

    @SubscribeEvent
    public void onAttack(AttackEntityEvent e) {
        if (e.entityPlayer != mc.thePlayer || !(e.target instanceof EntityLivingBase)) return;
        EntityLivingBase t = (EntityLivingBase) e.target;
        if (!t.isEntityAlive()) return;
        attacked.put(t, System.currentTimeMillis());
        if (Client.on("SwirlHit")) swirl(t, 0.9, 450);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (mc.theWorld == null) {
            attacked.clear();
            ghosts.clear();
            swirls.clear();
            return;
        }
        long now = System.currentTimeMillis();
        for (Iterator<Map.Entry<EntityLivingBase, Long>> it = attacked.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<EntityLivingBase, Long> a = it.next();
            EntityLivingBase t = a.getKey();
            if (t.deathTime > 0) {
                Ghost g = new Ghost();
                g.body = t;
                g.x = t.posX;
                g.y = t.posY;
                g.z = t.posZ;
                g.yaw = t.renderYawOffset;
                g.born = now;
                ghosts.add(g);
                if (ghosts.size() > 6) ghosts.remove(0);
                if (Client.on("SwirlKill")) swirl(t, 2.2, 900);
                it.remove();
            } else if (now - a.getValue() > 5000) {
                it.remove();
            }
        }
    }

    /** Рисует копию моба поверх мира с нужным цветом и прозрачностью. */
    private void copy(Ghost g, double x, double y, double z, float yaw, float scale, float r, float gr, float b, float a) {
        EntityLivingBase m = g.body;
        int death = m.deathTime, hurt = m.hurtTime;
        float yawBody = m.renderYawOffset, yawPrev = m.prevRenderYawOffset, head = m.rotationYawHead, headPrev = m.prevRotationYawHead;
        float swing = m.limbSwingAmount, swingPrev = m.prevLimbSwingAmount;
        m.deathTime = 0;
        m.hurtTime = 0;
        m.renderYawOffset = m.prevRenderYawOffset = m.rotationYawHead = m.prevRotationYawHead = yaw;
        m.limbSwingAmount = m.prevLimbSwingAmount = 0;

        GlStateManager.pushMatrix();
        GlStateManager.translate(x - mc.getRenderManager().viewerPosX, y - mc.getRenderManager().viewerPosY, z - mc.getRenderManager().viewerPosZ);
        GlStateManager.scale(scale, scale, scale);
        RenderHelper.enableStandardItemLighting();
        GlStateManager.enableBlend();
        GlStateManager.blendFunc(770, 771);
        GlStateManager.color(r, gr, b, a);
        mc.getRenderManager().setRenderShadow(false);
        mc.getRenderManager().renderEntityWithPosYaw(m, 0, 0, 0, yaw, 1f);
        mc.getRenderManager().setRenderShadow(true);
        GlStateManager.color(1, 1, 1, 1);
        GlStateManager.disableBlend();
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();

        m.deathTime = death;
        m.hurtTime = hurt;
        m.renderYawOffset = yawBody;
        m.prevRenderYawOffset = yawPrev;
        m.rotationYawHead = head;
        m.prevRotationYawHead = headPrev;
        m.limbSwingAmount = swing;
        m.prevLimbSwingAmount = swingPrev;
    }

    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        if (mc.thePlayer == null || (ghosts.isEmpty() && swirls.isEmpty())) return;
        long now = System.currentTimeMillis();
        mc.entityRenderer.disableLightmap();
        for (Iterator<Ghost> it = ghosts.iterator(); it.hasNext(); ) {
            Ghost g = it.next();
            double k = (now - g.born) / 3000.0;
            if (k >= 1) {
                it.remove();
                continue;
            }
            float fade = (float) (1 - k);
            if (Client.on("SoulHeaven")) copy(g, g.x, g.y + k * k * 9 + k, g.z, g.yaw + (float) k * 180, 1, 0.75f, 0.9f, 1f, 0.65f * fade);
            if (Client.on("SoulHell")) copy(g, g.x, g.y - k * 2.5, g.z, g.yaw - (float) k * 540, 1, 1f, 0.25f, 0.1f, 0.75f * fade);
            if (Client.on("GoldStatue")) copy(g, g.x, g.y - Math.max(0, k - 0.6) * 4, g.z, g.yaw, 1.05f, 1f, 0.8f, 0.15f, 0.9f);
            if (Client.on("GiantSoul")) copy(g, g.x, g.y + k, g.z, g.yaw, 1 + (float) k * 3, 0.7f, 0.4f, 1f, 0.4f * fade);
        }

        GlStateManager.pushMatrix();
        GlStateManager.translate(-mc.getRenderManager().viewerPosX, -mc.getRenderManager().viewerPosY, -mc.getRenderManager().viewerPosZ);
        Draw.start();
        for (Ghost g : ghosts) {
            double k = (now - g.born) / 3000.0, top = g.body.height;
            int alpha = (int) (220 * (1 - k));
            if (alpha <= 0) continue;
            if (Client.on("SoulHeaven")) {
                double y = g.y + k * k * 9 + k;
                Draw.ring(g.x, y + top + 0.25, g.z, 0.24, 0.34, 0xFFE060, alpha);
                double flap = Math.sin(now / 110.0) * 0.35;
                for (int side = -1; side <= 1; side += 2) {
                    for (int i = 0; i < 6; i++) {
                        double reach = 0.5 + i * 0.22, lift = 0.75 - i * 0.14 + flap;
                        Draw.quad(0xFFFFFF, alpha / 3, g.x, y + top * 0.7, g.z, g.x + side * reach, y + top * 0.7 + lift, g.z,
                                g.x + side * (reach + 0.1), y + top * 0.7 + lift - 0.2, g.z, g.x, y + top * 0.45, g.z);
                    }
                }
                // столб света в небо
                for (int i = 0; i < 2; i++) {
                    double dx = i == 0 ? 0.35 : 0, dz = i == 0 ? 0 : 0.35;
                    Draw.quad(0xFFF0B0, alpha / 6, g.x - dx, g.y, g.z - dz, g.x + dx, g.y, g.z + dz,
                            g.x + dx, g.y + 14, g.z + dz, g.x - dx, g.y + 14, g.z - dz);
                }
            }
            if (Client.on("SoulHell")) {
                for (int i = 0; i < 3; i++) Draw.ring(g.x, g.y + 0.04 + i * 0.03, g.z, 0.3 + i * 0.25 + k, 0.42 + i * 0.25 + k, 0xFF3010, alpha);
            }
        }
        for (Iterator<Swirl> it = swirls.iterator(); it.hasNext(); ) {
            Swirl s = it.next();
            double k = (now - s.born) / (double) s.life;
            if (k >= 1) {
                it.remove();
                continue;
            }
            int color = Extra.accent();
            // три серпа крутятся в наклонных плоскостях
            for (int blade = 0; blade < 3; blade++) {
                double start = s.seed + blade * 2.1 + k * 7, tilt = (blade - 1) * 0.5;
                double r = s.size * (0.5 + k * 0.6);
                for (int i = 0; i < 16; i++) {
                    double a = start + i * 0.17, b = a + 0.17;
                    double wa = r * 0.28 * Math.sin(Math.PI * i / 16.0), wb = r * 0.28 * Math.sin(Math.PI * (i + 1) / 16.0);
                    Draw.quad(color, (int) (190 * (1 - k)),
                            s.x + Math.cos(a) * r, s.y + Math.sin(a) * tilt * r, s.z + Math.sin(a) * r,
                            s.x + Math.cos(b) * r, s.y + Math.sin(b) * tilt * r, s.z + Math.sin(b) * r,
                            s.x + Math.cos(b) * (r - wb), s.y + Math.sin(b) * tilt * r + wb * 0.5, s.z + Math.sin(b) * (r - wb),
                            s.x + Math.cos(a) * (r - wa), s.y + Math.sin(a) * tilt * r + wa * 0.5, s.z + Math.sin(a) * (r - wa));
                }
            }
        }
        Draw.stop();
        GlStateManager.popMatrix();
    }
}
