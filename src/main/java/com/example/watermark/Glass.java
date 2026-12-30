package com.example.watermark;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MainWindow;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import com.mojang.blaze3d.matrix.MatrixStack;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** Жидкое стекло: копия кадра + шейдер с преломлением у краёв, размытием и бликом. */
public class Glass {
    public static class Style {
        final String name;
        final int tint;
        final float mix, blur, bend, chroma;
        Style(String name, int tint, float mix, float blur, float bend, float chroma) {
            this.name = name; this.tint = tint; this.mix = mix; this.blur = blur; this.bend = bend; this.chroma = chroma;
        }
    }

    public static final Style[] STYLES = {
            new Style("Капля", 0xFFFFFF, 0.06f, 1.0f, 26, 0.12f),
            new Style("Матовое", 0xDDE4EE, 0.22f, 7.0f, 10, 0.00f),
            new Style("Аква", 0x20C8FF, 0.22f, 3.0f, 22, 0.10f),
            new Style("Полночь", 0x0A0C24, 0.55f, 4.0f, 18, 0.06f),
            new Style("Закат", 0xFF6A3D, 0.25f, 3.0f, 20, 0.12f),
            new Style("Мята", 0x3DFFB0, 0.18f, 3.0f, 20, 0.08f),
            new Style("Роза", 0xFF5FA8, 0.22f, 3.5f, 20, 0.10f),
            new Style("Призма", 0xFFFFFF, 0.08f, 1.5f, 34, 0.45f),
            new Style("Неон", 0x8A3DFF, 0.30f, 2.5f, 24, 0.25f),
            new Style("Обсидиан", 0x000000, 0.68f, 6.0f, 14, 0.00f)};

    private static final String VERT = "#version 120\n"
            + "void main(){ gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; }";
    private static final String FRAG = "#version 120\n"
            + "uniform sampler2D tex; uniform vec2 screen; uniform vec4 rect; uniform vec3 tint;\n"
            + "uniform float radius, mixAmt, blur, bend, chroma, alpha;\n"
            + "float sdf(vec2 p, vec2 h){ vec2 q = abs(p) - h + radius; return length(max(q,0.0)) + min(max(q.x,q.y),0.0) - radius; }\n"
            + "vec3 soft(vec2 px){ vec3 s = texture2D(tex, px/screen).rgb; float n = 1.0;\n"
            + "  for(int i=0;i<6;i++){ float a = float(i)*2.39996; float r = blur*1.6*sqrt(float(i+1));\n"
            + "    s += texture2D(tex, (px + vec2(cos(a),sin(a))*r)/screen).rgb; n += 1.0; } return s/n; }\n"
            + "void main(){\n"
            + "  vec2 h = rect.zw*0.5; vec2 p = gl_FragCoord.xy - rect.xy - h;\n"
            + "  float d = sdf(p,h); if(d > 0.5) discard;\n"
            + "  vec2 n = normalize(vec2(sdf(p+vec2(1,0),h)-d, sdf(p+vec2(0,1),h)-d) + 0.0001);\n"
            + "  float edge = clamp(1.0 + d/max(radius*1.6,1.0), 0.0, 1.0);\n"
            + "  vec2 off = -n * edge*edge*edge * bend; vec2 at = gl_FragCoord.xy + off;\n"
            + "  vec3 c = soft(at);\n"
            + "  c.r = mix(c.r, soft(at + off*chroma).r, step(0.001,chroma));\n"
            + "  c.b = mix(c.b, soft(at - off*chroma).b, step(0.001,chroma));\n"
            + "  c = mix(c, tint, mixAmt);\n"
            + "  float rim = smoothstep(-3.0, -0.5, d); float light = abs(dot(n, normalize(vec2(-0.6,0.8))));\n"
            + "  c += rim*(0.15 + 0.55*light*light) + edge*0.04;\n"
            + "  gl_FragColor = vec4(c, alpha*clamp(0.5-d,0.0,1.0));\n"
            + "}";

    private static int program = -1, texture = -1, texW, texH;

    public static Style style() {
        return STYLES[WatermarkConfig.STYLE.get()];
    }

    private static int compile(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == 0) {
            System.out.println("[WaterClient] shader: " + GL20.glGetShaderInfoLog(id));
        }
        return id;
    }

    private static void init() {
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, compile(GL20.GL_VERTEX_SHADER, VERT));
        GL20.glAttachShader(p, compile(GL20.GL_FRAGMENT_SHADER, FRAG));
        GL20.glLinkProgram(p);
        program = GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0 ? 0 : p;
        texture = GL11.glGenTextures();
    }

    /** Один раз за кадр, до отрисовки панелей: запоминаем то, что за стеклом. */
    public static void grab() {
        if (WatermarkConfig.LITEMENU.get()) return;
        if (program == -1) init();
        MainWindow win = Minecraft.getInstance().getWindow();
        int old = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        if (texW != win.getWidth() || texH != win.getHeight()) {
            texW = win.getWidth();
            texH = win.getHeight();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGB, texW, texH, 0, GL11.GL_RGB, GL11.GL_UNSIGNED_BYTE, 0L);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, texW, texH);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, old);
    }

    private static void set(String name, float value) {
        GL20.glUniform1f(GL20.glGetUniformLocation(program, name), value);
    }

    /** scale - масштаб меню; extra - добавка к плотности тона (кнопки, наведение). */
    public static void panel(MatrixStack ms, float x, float y, float w, float h, float radius, float scale, float extra) {
        Style s = style();
        if (WatermarkConfig.LITEMENU.get() || program <= 0) { // лёгкий режим или нет шейдера
            AbstractGui.fill(ms, (int) x, (int) y, (int) (x + w), (int) (y + h), 0xA0000000 | s.tint);
            return;
        }
        float k = (float) Minecraft.getInstance().getWindow().getGuiScale() * scale;
        int oldProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int oldTexture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        GL20.glUseProgram(program);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "tex"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "screen"), texW, texH);
        GL20.glUniform4f(GL20.glGetUniformLocation(program, "rect"), x * k, texH - (y + h) * k, w * k, h * k);
        GL20.glUniform3f(GL20.glGetUniformLocation(program, "tint"),
                (s.tint >> 16 & 255) / 255f, (s.tint >> 8 & 255) / 255f, (s.tint & 255) / 255f);
        set("radius", Math.min(radius, Math.min(w, h) / 2) * k);
        set("mixAmt", Math.min(0.85f, s.mix + extra));
        set("blur", s.blur);
        set("bend", s.bend * Math.min(1f, h / 60f));
        set("chroma", s.chroma);
        set("alpha", 1f);
        GL11.glBegin(GL11.GL_QUADS);
        GL11.glVertex2f(x, y + h);
        GL11.glVertex2f(x + w, y + h);
        GL11.glVertex2f(x + w, y);
        GL11.glVertex2f(x, y);
        GL11.glEnd();
        GL20.glUseProgram(oldProgram);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, oldTexture);
    }
}
