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
        GL20.glAttachShader(p, compile(GL20.GL_FRAGMENT_SHADER, "#version 120\nuniform sampler2D tex; uniform vec2 screen; uniform vec3 tint; uniform float amount, radius, chroma;\n"
                + "void main(){ vec2 uv = gl_FragCoord.xy / screen; vec3 s = texture2D(tex, uv).rgb;\n"
                + "  for(int i=0;i<12;i++){ float a = float(i)*2.39996; float r = radius*sqrt(float(i+1));\n"
                + "    s += texture2D(tex, uv + vec2(cos(a),sin(a))*r/screen).rgb; }\n"
                + "  vec3 c = s/13.0; vec2 o = vec2(chroma, 0.0)/screen;\n"
                + "  if(chroma > 0.0){ c.r += texture2D(tex, uv+o).r - texture2D(tex, uv).r; c.b += texture2D(tex, uv-o).b - texture2D(tex, uv).b; }\n"
                + "  gl_FragColor = vec4(mix(mix(c, gl_Color.rgb, gl_Color.a*0.6), tint, amount), 1.0); }"));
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

    // цвет, плотность, размытие, радужные края
    private static final float[][] STYLES = {{0xFFFFFF, 0.06f, 1, 3}, {0xDDE4EE, 0.22f, 5, 0}, {0x20C8FF, 0.22f, 2.5f, 2},
            {0x0A0C24, 0.55f, 3.5f, 1}, {0xFF6A3D, 0.25f, 2.5f, 2}, {0x3DFFB0, 0.18f, 2.5f, 1}, {0xFF5FA8, 0.22f, 3, 2},
            {0xFFFFFF, 0.08f, 1.2f, 9}, {0x8A3DFF, 0.30f, 2, 5}, {0x000000, 0.68f, 4.5f, 0}};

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
        float[] s = STYLES[Client.choice(9)];
        int c = (int) s[0];
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "tint"), (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "amount"), s[1]);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "radius"), s[2]);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "chroma"), s[3]);
        Gfx.rect(x, y, width, height, r, tint);
        GL20.glUseProgram(0);
    }
}
