package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** Размытие под плашками HUD. Если шейдеры не работают, рисуется обычная полупрозрачная плашка. */
public class Blur {
    private static int program = -1, texture, w, h;
    private static boolean grabbed;

    @SubscribeEvent
    public void onFrame(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.START) grabbed = false;
    }

    private static int compile(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        return id;
    }

    private static void init() {
        program = 0;
        if (!OpenGlHelper.shadersSupported) return;
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, compile(GL20.GL_VERTEX_SHADER, "#version 120\nvoid main(){ gl_FrontColor = gl_Color; gl_Position = ftransform(); }"));
        GL20.glAttachShader(p, compile(GL20.GL_FRAGMENT_SHADER, "#version 120\nuniform sampler2D tex; uniform vec2 screen;\n"
                + "void main(){ vec2 uv = gl_FragCoord.xy / screen; vec3 s = texture2D(tex, uv).rgb;\n"
                + "  for(int i=0;i<12;i++){ float a = float(i)*2.39996; float r = 3.0*sqrt(float(i+1));\n"
                + "    s += texture2D(tex, uv + vec2(cos(a),sin(a))*r/screen).rgb; }\n"
                + "  gl_FragColor = vec4(mix(s/13.0, gl_Color.rgb, gl_Color.a), 1.0); }"));
        GL20.glLinkProgram(p);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) != 0) program = p;
        texture = GL11.glGenTextures();
    }

    private static void grab() {
        Minecraft mc = Minecraft.getMinecraft();
        GlStateManager.bindTexture(texture);
        if (w != mc.displayWidth || h != mc.displayHeight) {
            w = mc.displayWidth;
            h = mc.displayHeight;
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, w, h, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, w, h);
        grabbed = true;
    }

    /** Стеклянная плашка со скруглением; tint - цвет с прозрачностью поверх размытия. */
    public static void panel(double x, double y, double width, double height, double r, int tint) {
        if (program == -1) init();
        if (program == 0 || !Client.on("HudBlur")) {
            Gfx.rect(x, y, width, height, r, tint);
            return;
        }
        if (!grabbed) grab();
        GL20.glUseProgram(program);
        GlStateManager.bindTexture(texture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "tex"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "screen"), w, h);
        Gfx.rect(x, y, width, height, r, tint);
        GL20.glUseProgram(0);
    }
}
