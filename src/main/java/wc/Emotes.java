package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.client.renderer.entity.LivingRenderer;
import net.minecraft.client.renderer.entity.PlayerRenderer;
import net.minecraft.client.renderer.entity.model.EntityModel;
import net.minecraft.client.renderer.entity.model.PlayerModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.settings.PointOfView;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.lang.reflect.Field;

/** Эмоции и танцы своего персонажа. Видно только на этом устройстве. */
public class Emotes {
    static final String[] NAMES = {"Помахать", "Хлопать", "Дэб", "Флосс", "Диско", "Юла", "Сальто", "Поклон", "Сесть", "Зомби"};
    private static int current = -1;
    private static long started;
    private static boolean installed, pushed;
    private static PointOfView before;

    static int current() {
        return current;
    }

    static void start(int emote) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !install()) {
            Extras.note("Эмоции тут не работают", false);
            return;
        }
        if (current < 0) before = mc.options.getCameraType();
        current = emote;
        started = System.currentTimeMillis();
        mc.options.setCameraType(PointOfView.THIRD_PERSON_FRONT);
    }

    static void stop() {
        if (current < 0) return;
        current = -1;
        if (before != null) Minecraft.getInstance().options.setCameraType(before);
    }

    /** Подменяет модель игрока на свою, которая умеет танцевать. */
    private static boolean install() {
        if (installed) return true;
        try {
            Field field = null;
            for (Field f : LivingRenderer.class.getDeclaredFields()) {
                if (EntityModel.class.isAssignableFrom(f.getType())) field = f;
            }
            if (field == null) return false;
            field.setAccessible(true);
            java.util.Map<String, PlayerRenderer> skins = Minecraft.getInstance().getEntityRenderDispatcher().getSkinMap();
            for (java.util.Map.Entry<String, PlayerRenderer> e : skins.entrySet()) {
                field.set(e.getValue(), new Dancer<>("slim".equals(e.getKey())));
            }
            installed = true;
            return true;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    private static class Dancer<T extends LivingEntity> extends PlayerModel<T> {
        Dancer(boolean slim) {
            super(0f, slim);
        }

        @Override
        public void setupAnim(T entity, float swing, float amount, float age, float headYaw, float headPitch) {
            super.setupAnim(entity, swing, amount, age, headYaw, headPitch);
            Minecraft mc = Minecraft.getInstance();
            if (current < 0 || entity != mc.player || mc.options.getCameraType().isFirstPerson()) return;
            pose(this, (System.currentTimeMillis() - started) / 1000f);
            hat.copyFrom(head);
            jacket.copyFrom(body);
            leftSleeve.copyFrom(leftArm);
            rightSleeve.copyFrom(rightArm);
            leftPants.copyFrom(leftLeg);
            rightPants.copyFrom(rightLeg);
        }
    }

    private static void set(ModelRenderer part, float x, float y, float z) {
        part.xRot = x;
        part.yRot = y;
        part.zRot = z;
    }

    private static void pose(PlayerModel<?> m, float t) {
        float s = (float) Math.sin(t * 8), c = (float) Math.cos(t * 8), slow = (float) Math.sin(t * 3);
        switch (current) {
            case 0: // помахать
                set(m.rightArm, -0.2f, 0, 2.6f + s * 0.45f);
                m.head.zRot = slow * 0.12f;
                break;
            case 1: // хлопать
                set(m.rightArm, -1.4f, -0.35f - s * 0.35f, 0);
                set(m.leftArm, -1.4f, 0.35f + s * 0.35f, 0);
                break;
            case 2: // дэб
                set(m.rightArm, -1.7f, -0.9f, 0);
                set(m.leftArm, -0.3f, 0, -2.0f);
                set(m.head, 0.6f, -0.4f, 0.15f);
                break;
            case 3: { // флосс: прямые руки ходят вбок, то перед собой, то за спиной
                float side = (float) Math.sin(t * 9), front = Math.sin(t * 4.5) > 0 ? -0.45f : 0.45f;
                set(m.rightArm, front, 0, side * 0.9f);
                set(m.leftArm, front, 0, side * 0.9f);
                set(m.body, 0, -side * 0.2f, 0);
                m.rightLeg.zRot = -side * 0.08f;
                m.leftLeg.zRot = -side * 0.08f;
                break;
            }
            case 4: // диско
                if ((int) (t * 2) % 2 == 0) {
                    set(m.rightArm, -2.7f, 0, 0.5f);
                    set(m.leftArm, 0.2f, 0, -0.9f);
                } else {
                    set(m.rightArm, -0.6f, -0.6f, 0);
                    set(m.leftArm, -0.6f, 0.6f, 0);
                }
                m.rightLeg.xRot = Math.max(0, s) * -0.5f;
                m.leftLeg.xRot = Math.max(0, -s) * -0.5f;
                m.head.xRot = Math.abs(c) * 0.25f;
                break;
            case 5: // юла
                set(m.rightArm, 0, 0, 1.55f);
                set(m.leftArm, 0, 0, -1.55f);
                break;
            case 6: // сальто
                set(m.rightArm, -2.9f, 0, 0.1f);
                set(m.leftArm, -2.9f, 0, -0.1f);
                set(m.rightLeg, -0.7f, 0, 0);
                set(m.leftLeg, -0.7f, 0, 0);
                break;
            case 7: { // поклон
                float bend = Math.min(1, t * 2) * (0.7f + 0.15f * slow);
                set(m.body, bend, 0, 0);
                set(m.head, bend, 0, 0);
                set(m.rightArm, -0.3f, -0.7f, 0);
                set(m.leftArm, 0.4f, 0, -0.3f);
                // верх тела наклоняется вперёд вокруг пояса
                m.head.z = m.rightArm.z = m.leftArm.z = m.body.z = -(float) Math.sin(bend) * 12;
                return;
            }
            case 8: // сесть
                set(m.rightLeg, -1.45f, 0.3f, 0);
                set(m.leftLeg, -1.45f, -0.3f, 0);
                set(m.rightArm, -0.6f, 0, 0.1f);
                set(m.leftArm, -0.6f, 0, -0.1f);
                m.head.zRot = slow * 0.1f;
                break;
            default: // зомби
                set(m.rightArm, -1.55f + s * 0.2f, -0.1f, 0);
                set(m.leftArm, -1.55f - s * 0.2f, 0.1f, 0);
                m.head.zRot = slow * 0.35f;
                m.rightLeg.xRot = slow * 0.4f;
                m.leftLeg.xRot = -slow * 0.4f;
        }
        // после поклона возвращаем части на место
        m.head.z = m.rightArm.z = m.leftArm.z = m.body.z = 0;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || current < 0) return;
        ClientPlayerEntity p = Minecraft.getInstance().player;
        // пошёл, прыгнул или ударил: танец окончен
        if (p == null || p.input.forwardImpulse != 0 || p.input.leftImpulse != 0 || p.input.jumping || p.swinging || p.hurtTime > 0) stop();
    }

    @SubscribeEvent
    public void onRender(RenderPlayerEvent.Pre e) {
        if (current < 0 || e.getPlayer() != Minecraft.getInstance().player) return;
        float t = (System.currentTimeMillis() - started) / 1000f;
        MatrixStack ms = e.getMatrixStack();
        ms.pushPose();
        pushed = true;
        if (current == 5) {
            ms.translate(0, Math.abs(Math.sin(t * 5)) * 0.15, 0);
            ms.mulPose(Vector3f.YP.rotationDegrees(t * 420 % 360));
        } else if (current == 6) {
            float part = t % 1.4f / 0.9f;
            if (part < 1) {
                float yaw = e.getPlayer().yBodyRot;
                ms.translate(0, Math.sin(part * Math.PI) * 0.9 + 0.9, 0);
                ms.mulPose(Vector3f.YP.rotationDegrees(-yaw));
                ms.mulPose(Vector3f.XP.rotationDegrees(part * 360));
                ms.mulPose(Vector3f.YP.rotationDegrees(yaw));
                ms.translate(0, -0.9, 0);
            }
        } else if (current == 8) {
            ms.translate(0, -0.62, 0);
        } else if (current == 4 || current == 9) {
            ms.translate(0, Math.abs(Math.sin(t * 8)) * 0.07, 0);
        }
    }

    @SubscribeEvent
    public void onRendered(RenderPlayerEvent.Post e) {
        if (!pushed || e.getPlayer() != Minecraft.getInstance().player) return;
        pushed = false;
        e.getMatrixStack().popPose();
    }
}
