package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import javax.imageio.ImageIO;
import java.io.File;
import java.io.IOException;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.client.event.EntityViewRenderEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;

/** Шейдерное небо, только в обычном мире. */
public class Sky {
    // горизонт и зенит для каждого неба
    private static final int[][] COLORS = {{0, 0}, {0xFFB3C1, 0x6A5ACD}, {0x3B3F8F, 0x050720}, {0x123456, 0x020818},
            {0xBFE9FF, 0x1E6FE0}, {0xFFE3D0, 0x7FA8E8}, {0x5A2A7A, 0x0B0320}};

    // {горизонт, зенит, эффект}
    private static final int[][] MORE = {
            {0xFF8A3D, 0x2B1B5E, 0}, {0x101018, 0x000000, 2}, {0xFF2D55, 0x16001E, 0}, {0x00E5A0, 0x03122B, 3},
            {0xC9A8FF, 0x3A2370, 6}, {0xFFD1E8, 0x8EC5FF, 1}, {0xFF6A00, 0x3B0000, 5}, {0x9BE8FF, 0x0B3A8C, 4},
            {0x7A7F8C, 0x2A2E38, 0}, {0xFFF1B8, 0x5AB0FF, 5}, {0x39FF14, 0x001A08, 2}, {0x8B5CF6, 0x07030F, 2},
            {0xF8FBFF, 0x9FB8D8, 4}, {0x0A4D68, 0x05101E, 3}, {0xFF77AA, 0x2D1B4E, 6}, {0xB30000, 0x080000, 2},
            {0xFFC371, 0xFF5F6D, 1}, {0x232526, 0x0F2027, 6}};
    static final String[] MORE_NAMES = {"Рассвет", "Космос", "Кровавый закат", "Полярное", "Фиолетовое", "Пастель", "Пожар", "Глубокое синее",
            "Пасмурное", "Утреннее", "Матрица", "Аметист", "Снежное", "Море", "Конфета", "Кровавая луна", "Персик", "Дым"};
    static final int CUSTOM = 7 + MORE.length;

    private static int[] sky(int mode) {
        if (mode < 7) return new int[]{COLORS[mode][0], COLORS[mode][1], mode};
        if (mode == CUSTOM) return new int[]{Client.gift("sky.low", 0x8B5CF6), Client.gift("sky.high", 0x07030F), Client.gift("sky.style", 2)};
        return MORE[mode - 7];
    }

    private static ResourceLocation picture;
    private static long pictureDate;

    /** Своя картинка неба: config/waterclient/sky.png. */
    private static ResourceLocation picture() {
        File f = new File(Minecraft.getMinecraft().mcDataDir, "config/waterclient/sky.png");
        if (!f.isFile()) return null;
        if (f.lastModified() != pictureDate) {
            pictureDate = f.lastModified();
            try {
                java.awt.image.BufferedImage img = ImageIO.read(f);
                picture = img == null ? null : Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("wc_sky", new DynamicTexture(img));
            } catch (IOException e) {
                picture = null;
            }
        }
        return picture;
    }

    private static final String VERT = "#version 120\nvarying vec3 dir;\n"
            + "void main(){ dir = gl_Vertex.xyz; gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; }";
    private static final String FRAG = "#version 120\n"
            + "varying vec3 dir; uniform float time; uniform int mode; uniform vec3 low, high; uniform sampler2D image;\n"
            + "float hash(vec3 p){ return fract(sin(dot(p,vec3(12.9898,78.233,37.719)))*43758.5453); }\n"
            + "float noise(vec3 p){ vec3 i=floor(p), f=fract(p); f=f*f*(3.0-2.0*f);\n"
            + "  return mix(mix(mix(hash(i),hash(i+vec3(1,0,0)),f.x), mix(hash(i+vec3(0,1,0)),hash(i+vec3(1,1,0)),f.x),f.y),\n"
            + "    mix(mix(hash(i+vec3(0,0,1)),hash(i+vec3(1,0,1)),f.x), mix(hash(i+vec3(0,1,1)),hash(i+vec3(1,1,1)),f.x),f.y), f.z); }\n"
            + "float fbm(vec3 p){ float s=0.0, a=0.5; for(int i=0;i<3;i++){ s+=a*noise(p); p*=2.03; a*=0.5; } return s; }\n"
            + "float stars(vec3 d){ vec3 p=d*120.0; float h=hash(floor(p));\n"
            + "  return step(0.985,h)*smoothstep(0.45,0.0,length(fract(p)-0.5))*(0.6+0.4*sin(time*3.0+h*900.0)); }\n"
            + "void main(){\n"
            + "  vec3 d = normalize(dir); float up = max(d.y,0.0);\n"
            + "  vec3 c = mix(low, high, pow(up,0.6));\n"
            + "  vec3 sky = d*vec3(2.0,5.0,2.0) + vec3(time*0.02,0.0,0.0);\n"
            + "  float fade = smoothstep(0.0,0.15,d.y);\n"
            + "  float cl = fbm(sky);\n"
            + "  if(mode==1){ c = mix(c, vec3(1.0,0.75,0.82), smoothstep(0.45,0.7,cl)*fade);\n"
            + "    float s = max(dot(d,normalize(vec3(-1.0,0.15,0.0))),0.0); c += vec3(1.0,0.6,0.35)*(pow(s,600.0)+0.4*pow(s,12.0)); }\n"
            + "  if(mode==2){ c += stars(d)*fade + vec3(0.25,0.15,0.45)*smoothstep(0.45,0.8,fbm(d*3.0));\n"
            + "    vec3 head=normalize(vec3(0.5,0.45,0.7)), axis=normalize(vec3(-0.8,0.5,0.3));\n"
            + "    vec3 q=d-head; float t=dot(q,axis); float side=length(q-axis*t);\n"
            + "    float tail=smoothstep(0.0,0.02,t)*exp(-t*3.0)*exp(-side*side/(0.0002+t*t*0.01));\n"
            + "    c += vec3(0.4,0.8,1.0)*tail + vec3(1.0)*exp(-dot(q,q)*3000.0); }\n"
            + "  if(mode==3){ c += stars(d)*fade;\n"
            + "    float a=atan(d.z,d.x);\n"
            + "    for(int i=0;i<3;i++){ float k=float(i);\n"
            + "      float base=0.2+0.13*k+0.12*sin(a*(2.0+k)+time*0.3+k*2.0); float h=d.y-base;\n"
            + "      float band=smoothstep(-0.02,0.01,h)*exp(-max(h,0.0)*9.0);\n"
            + "      float rays=0.5+0.5*noise(vec3(d.x*40.0,d.z*40.0,time*0.5+k));\n"
            + "      c += mix(vec3(0.1,1.0,0.6),vec3(0.6,0.3,1.0),clamp(h*5.0+k*0.25,0.0,1.0))*band*rays*0.7; } }\n"
            + "  if(mode==4){ float puff=fbm(d*vec3(3.0,4.0,3.0)+vec3(time*0.015,0.0,0.0));\n"
            + "    float body=smoothstep(0.5,0.56,puff+(0.3-up)*0.35)*fade;\n"
            + "    c = mix(c, mix(vec3(0.72,0.82,0.98),vec3(1.0),smoothstep(0.55,0.68,puff)), body); }\n"
            + "  if(mode==5){ c = mix(c, vec3(1.0,0.97,0.97), smoothstep(0.4,0.75,cl)*fade*0.8);\n"
            + "    float s = max(dot(d,normalize(vec3(1.0,0.2,0.2))),0.0); c += vec3(1.0,0.9,0.7)*(pow(s,800.0)+0.35*pow(s,20.0));\n"
            + "    c += stars(floor(d*60.0)/60.0+d*0.001)*0.3; }\n"
            + "  if(mode==6){ c += vec3(0.9,0.2,0.7)*smoothstep(0.45,0.8,fbm(d*2.5+time*0.01))*0.7;\n"
            + "    c += vec3(0.1,0.7,1.0)*smoothstep(0.5,0.85,fbm(d*3.5+7.0))*0.6; c += stars(d); }\n"
            + "  if(mode==7) c = texture2D(image, vec2(atan(d.z,d.x)/6.2831853+0.5, acos(d.y)/3.14159265)).rgb;\n"
            + "  gl_FragColor = vec4(c,1.0);\n"
            + "}";

    private static int program = -1;

    private final IRenderHandler handler = new IRenderHandler() {
        @Override
        public void render(float partialTicks, WorldClient world, Minecraft mc) {
            draw();
        }
    };

    private static int compile(int type, String source) {
        int id = GL20.glCreateShader(type);
        GL20.glShaderSource(id, source);
        GL20.glCompileShader(id);
        if (GL20.glGetShaderi(id, GL20.GL_COMPILE_STATUS) == 0) {
            System.out.println("[WaterClient] sky: " + GL20.glGetShaderInfoLog(id, 1024));
        }
        return id;
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent event) {
        WorldClient world = Minecraft.getMinecraft().theWorld;
        if (event.phase != TickEvent.Phase.END || world == null) return;
        if (program == -1) {
            int p = GL20.glCreateProgram();
            GL20.glAttachShader(p, compile(GL20.GL_VERTEX_SHADER, VERT));
            GL20.glAttachShader(p, compile(GL20.GL_FRAGMENT_SHADER, FRAG));
            GL20.glLinkProgram(p);
            program = GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == 0 ? 0 : p;
        }
        boolean wanted = program > 0 && Client.choice(5) > 0 && world.provider.getDimensionId() == 0;
        if (wanted) world.provider.setSkyRenderer(handler);
        else if (world.provider.getSkyRenderer() == handler) world.provider.setSkyRenderer(null);
    }

    private void draw() {
        int chosen = Client.choice(5);
        if (chosen == 0) return;
        int[] look = sky(chosen);
        ResourceLocation image = chosen == CUSTOM && look[2] == 7 ? picture() : null;
        int mode = look[2] == 7 && image == null ? 0 : look[2];
        GlStateManager.disableTexture2D();
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        GL20.glUseProgram(program);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "time"), (System.currentTimeMillis() % 1000000L) / 1000f);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "mode"), mode);
        color("low", look[0]);
        color("high", look[1]);
        if (image != null) {
            GlStateManager.enableTexture2D();
            Minecraft.getMinecraft().getTextureManager().bindTexture(image);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "image"), 0);
        }
        float s = 60;
        float[][] corners = {{-s, -s, -s}, {s, -s, -s}, {s, s, -s}, {-s, s, -s}, {-s, -s, s}, {s, -s, s}, {s, s, s}, {-s, s, s}};
        int[] faces = {0, 1, 2, 3, 4, 5, 6, 7, 0, 1, 5, 4, 3, 2, 6, 7, 0, 3, 7, 4, 1, 2, 6, 5};
        GL11.glBegin(GL11.GL_QUADS);
        for (int i : faces) GL11.glVertex3f(corners[i][0], corners[i][1], corners[i][2]);
        GL11.glEnd();
        GL20.glUseProgram(0);
        GlStateManager.depthMask(true);
        GlStateManager.enableCull();
        GlStateManager.enableAlpha();
        GlStateManager.enableFog();
        GlStateManager.enableTexture2D();
    }

    private static void color(String name, int c) {
        GL20.glUniform3f(GL20.glGetUniformLocation(program, name),
                (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f);
    }

    // туман под цвет горизонта, чтобы не было шва
    @SubscribeEvent
    public void onFogColor(EntityViewRenderEvent.FogColors event) {
        WorldClient world = Minecraft.getMinecraft().theWorld;
        int mode = Client.choice(5);
        if (world == null || mode == 0 || world.provider.getDimensionId() != 0 || event.block.getMaterial().isLiquid()) return;
        int c = sky(mode)[0];
        event.red = (c >> 16 & 255) / 255f;
        event.green = (c >> 8 & 255) / 255f;
        event.blue = (c & 255) / 255f;
    }

    /** Выбор неба: готовые и своё (цвета, эффект или картинка). */
    public static class Screen extends GuiScreen {
        private static final int[] PALETTE = {0x000000, 0xFFFFFF, 0xFF3040, 0xFF8A3D, 0xFFD040, 0x39FF14, 0x00E5A0, 0x40E0FF,
                0x1E6FE0, 0x07030F, 0x3A2370, 0x8B5CF6, 0xC9A8FF, 0xFF70B0};
        private static final String[] EFFECTS = {"Чисто", "Облака", "Звёзды", "Сияние", "Пух", "Солнце", "Туман", "Картинка"};

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawRect(0, 0, width, height, 0xB0000008);
            drawCenteredString(fontRendererObj, "Небо: тапни, чтобы выбрать", width / 2, 6, 0xFFFFFF);
            int w = (width - 16) / 5, chosen = Client.choice(5);
            for (int i = 0; i <= CUSTOM; i++) {
                int x = 8 + i % 5 * w, y = 18 + i / 5 * 20;
                int[] look = sky(i == 0 ? 1 : i);
                Gfx.gradient(x, y, w - 3, 17, 5, 0xFF000000 | look[1], 0xFF000000 | look[0]);
                if (i == chosen) Gfx.outline(x, y, w - 3, 17, 5, 0xFFFFFFFF, 0xFFFFFFFF, 1.5f, 2);
                String name = i == 0 ? "Обычное" : i < 7 ? Client.CHOICES[5][i] : i == CUSTOM ? "СВОЁ" : MORE_NAMES[i - 7];
                drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(name, w - 5), x + w / 2 - 1, y + 5, 0xFFFFFF);
            }
            int base = height - 76;
            drawString(fontRendererObj, "Низ", 8, base + 3, 0xFFFFFF);
            drawString(fontRendererObj, "Верх", 8, base + 19, 0xFFFFFF);
            for (int i = 0; i < PALETTE.length; i++) {
                drawRect(36 + i * 16, base, 50 + i * 16, base + 14, 0xFF000000 | PALETTE[i]);
                drawRect(36 + i * 16, base + 16, 50 + i * 16, base + 30, 0xFF000000 | PALETTE[i]);
            }
            int e = (width - 16) / 8;
            for (int i = 0; i < 8; i++) {
                Gfx.rect(8 + i * e, base + 34, e - 3, 16, 5, Client.gift("sky.style", 2) == i ? 0xFF7C4DDB : 0xFF2A3148);
                drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(EFFECTS[i], e - 4), 8 + i * e + e / 2 - 1, base + 38, 0xFFFFFF);
            }
            drawCenteredString(fontRendererObj, "Картинка: config/waterclient/sky.png     [ Назад ]", width / 2, height - 14, 0xA0A0B0);
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) throws IOException {
            int base = height - 76, w = (width - 16) / 5;
            if (my >= height - 18) {
                mc.displayGuiScreen(null);
                return;
            }
            if (my >= base && my < base + 30 && mx >= 36 && mx < 36 + PALETTE.length * 16) {
                Client.setGift(my < base + 15 ? "sky.low" : "sky.high", PALETTE[(mx - 36) / 16]);
                Client.choose(5, CUSTOM);
            } else if (my >= base + 34 && my < base + 50) {
                int i = (mx - 8) / ((width - 16) / 8);
                if (i >= 0 && i < 8) {
                    Client.setGift("sky.style", i);
                    Client.choose(5, CUSTOM);
                }
            } else if (my >= 18 && mx >= 8) {
                int i = (my - 18) / 20 * 5 + Math.min(4, (mx - 8) / w);
                if (i <= CUSTOM) Client.choose(5, i);
            }
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
