package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Matrix4f;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.client.ISkyRenderHandler;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

/** Небо из одной картинки: шесть квадратов, без шейдеров. */
public class Sky implements ISkyRenderHandler {
    private static final Sky INSTANCE = new Sky();
    private static final int[] HORIZON = {0x4F297D, 0xF58E47, 0x071D2C, 0xFECBD9, 0x680D13, 0xC4E5FE, 0x35508A};
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[HORIZON.length];
    private static ClientWorld applied;

    static {
        for (int i = 0; i < TEXTURES.length; i++) TEXTURES[i] = new ResourceLocation("waterclient", "textures/sky/sky" + (i + 1) + ".png");
    }

    private static int index() {
        return Module.SKY_KIND.get();
    }

    /** Цвет горизонта, чтобы туман не спорил с небом. */
    static int horizon() {
        return HORIZON[index()];
    }

    static boolean active() {
        Minecraft mc = Minecraft.getInstance();
        return Module.SKY.on() && mc.level != null && mc.level.dimension() == net.minecraft.world.World.OVERWORLD;
    }

    /** Раз в тик подключает или отключает своё небо. */
    static void tick() {
        ClientWorld level = Minecraft.getInstance().level;
        if (active()) {
            level.effects().setSkyRenderHandler(INSTANCE);
            applied = level;
        } else if (applied != null) {
            applied.effects().setSkyRenderHandler(null);
            applied = null;
        }
    }

    @Override
    public void render(int ticks, float partialTicks, MatrixStack ms, ClientWorld world, Minecraft mc) {
        RenderSystem.disableFog();
        RenderSystem.disableBlend();
        RenderSystem.disableAlphaTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableTexture();
        RenderSystem.color4f(1, 1, 1, 1);
        mc.getTextureManager().bind(TEXTURES[index()]);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        ms.pushPose();
        ms.mulPose(Vector3f.XP.rotationDegrees(90));
        ms.mulPose(Vector3f.ZP.rotationDegrees(-90));
        side(ms, 4);
        ms.pushPose();
        ms.mulPose(Vector3f.XP.rotationDegrees(90));
        side(ms, 1);
        ms.popPose();
        ms.pushPose();
        ms.mulPose(Vector3f.XP.rotationDegrees(-90));
        side(ms, 0);
        ms.popPose();
        for (int s : new int[]{5, 2, 3}) {
            ms.mulPose(Vector3f.ZP.rotationDegrees(90));
            side(ms, s);
        }
        ms.popPose();
        RenderSystem.depthMask(true);
        RenderSystem.enableAlphaTest();
        RenderSystem.enableFog();
    }

    private static void side(MatrixStack ms, int side) {
        // отступ в полпикселя, чтобы на стыках не было полосок
        float pad = 0.5f / 1152f;
        float u = side % 3 / 3f + pad, v = side / 3 / 2f + pad, u2 = side % 3 / 3f + 1 / 3f - pad, v2 = side / 3 / 2f + 0.5f - pad;
        Matrix4f m = ms.last().pose();
        Tessellator t = Tessellator.getInstance();
        BufferBuilder b = t.getBuilder();
        b.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        b.vertex(m, -100, -100, -100).uv(u, v).endVertex();
        b.vertex(m, -100, -100, 100).uv(u, v2).endVertex();
        b.vertex(m, 100, -100, 100).uv(u2, v2).endVertex();
        b.vertex(m, 100, -100, -100).uv(u2, v).endVertex();
        t.end();
    }
}
