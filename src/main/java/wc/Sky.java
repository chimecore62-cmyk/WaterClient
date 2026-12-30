package wc;

import net.minecraft.client.Minecraft;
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

    private static final String VERT = "#version 120\nvarying vec3 dir;\n"
            + "void main(){ dir = gl_Vertex.xyz; gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex; }";
    private static final String FRAG = "#version 120\n"
            + "varying vec3 dir; uniform float time; uniform int mode; uniform vec3 low, high;\n"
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
        int mode = Client.choice(5);
        if (mode == 0) return;
        GlStateManager.disableTexture2D();
        GlStateManager.disableFog();
        GlStateManager.disableAlpha();
        GlStateManager.disableBlend();
        GlStateManager.disableCull();
        GlStateManager.depthMask(false);
        GL20.glUseProgram(program);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "time"), (System.currentTimeMillis() % 1000000L) / 1000f);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "mode"), mode);
        color("low", COLORS[mode][0]);
        color("high", COLORS[mode][1]);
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
        int c = COLORS[mode][0];
        event.red = (c >> 16 & 255) / 255f;
        event.green = (c >> 8 & 255) / 255f;
        event.blue = (c & 255) / 255f;
    }
}
