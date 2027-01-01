package wc;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.util.*;

/** ClickGUI по макету 1024x576. */
public class WaterGui extends GuiScreen {
    private static final String[] CATEGORIES = {"Combat", "Movement", "HUD", "Visuals", "Cosmetics", "World", "Utility", "Configs", "Kill FX", "FPS"};
    private static final String[] COMBAT = {"TargetHUD", "TargetEffect", "TargetArrow", "Ghosts", "Combo", "HitDistance", "Hitmarker", "Crosshair", "DotCrosshair", "CircleCrosshair", "HitEffect", "HitWave", "HitStars", "SlashEffect", "SwirlHit", "DamageNumbers", "HitSound", "SoundOrb", "SoundPling", "SoundAnvil", "SoundPop", "SoundGlass", "SoundDrum", "SoundBell", "SoundCat", "SoundFirework", "SoundGolem", "PartHearts", "PartNotes", "PartFlames", "PartStars", "PartMagic", "PartEmerald", "PartSnow", "PartLava", "PartRainbow", "PartPortal"};
    private static final String[] MOVEMENT = {"ToggleSprint", "ToggleSneak", "AutoWalk", "AutoSwim", "SmoothZoom"};
    private static final String[] VISUALS = {"KnifeSpin", "JumpCircle", "LandingRing", "FootSteps", "MagicCircle", "Circle", "PulseRings", "Helix", "Comet", "Trail", "ArrowTrail", "Breadcrumbs", "Prediction", "BlockOverlay", "Nametags", "MotionBlur", "Cinematic", "Vignette", "SpeedLines", "HurtFlash", "LowHpGlow", "AccentGlow", "ScreenSnow", "HotbarGlow", "FullBright", "NoFire", "NoFog", "NoBob", "NoHurtCam"};
    private static final String[] PLAYER = {"VideoStyle", "TextureEditor", "SkyStudio", "MusicPlayer", "Lyrics3D", "FreeCam", "Buddy", "BuddyVoice", "AutoGG", "AutoRespawn", "ChatTime", "AntiSpam", "MentionSound", "CopyCoords", "CopyServerIP", "IdleFpsLimit", "DurabilityWarning", "HungerWarning", "FireWarning", "PotionWarning", "ArrowWarning", "KillStats", "SetWaypoint", "WaypointBeam", "DeathBeam", "TntTimer", "ItemTags", "ItemCounter", "NetherCoords", "InventoryFullWarning", "NightReminder", "BreakReminder", "ClearChat", "MuteInactive"};
    private static final String[] WORLD = {"NoRain", "WetWorld", "MistFog", "Aurora", "Lanterns", "ShootingStars", "Fireflies", "Sakura", "StarDust", "Bubbles", "Embers", "Snowfall", "SnowTrail", "FrostScreen", "ChunkBorders", "DayCycle"};
    private static final String[] KILLFX = {"KillBanner", "KillSound", "KillWave", "KillBeam", "KillLightning", "SwirlKill", "SoulHeaven", "SoulHell", "GoldStatue", "GiantSoul", "DeathSoul", "DeathTornado", "DeathConfetti", "DeathCross", "DeathCrystals", "DeathBlackHole", "DeathRings", "DeathExplosion", "DeathHearts", "DeathSnowburst", "DeathFirework", "DeathJingle"};
    private static final String[] SPEED = {"MaxFPS", "FastGraphics", "NoClouds", "FewParticles", "NoShadows", "NoSmoothLight", "Distance6", "NoVsync", "CullMobs", "NoNameTags"};

    private static final String[] GROUPS = {"WINGS", "CAPES", "HATS", "BODY", "AURA", "PETS", "NY"};
    private static final String[][] ITEMS = {
            {"AngelWings", "DemonWings", "AuroraWings", "ButterflyWings", "FlameWings", "CrystalWings", "FairyWings", "NeonWings"},
            {"Cape", "RainbowCape", "FireCape", "GalaxyCape", "IceCape"},
            {"Crown", "IceCrown", "Halo", "DoubleHalo", "ChinaHat", "Horns", "CatEars", "BunnyEars", "SantaHat", "TopHat", "WizardHat",
                    "CowboyHat", "MushroomHat", "Headphones", "Glasses", "Antennae", "Unicorn", "ClownNose"},
            {"Katana", "Swords", "Shield", "Quiver", "Backpack", "Jetpack", "Tail", "Scarf"},
            {"Aura", "Orbit", "Saturn", "Garland", "OrbitSwords", "Hearts", "Notes", "Flames", "Souls", "Portal", "Enchant", "Snow"},
            {"PetCube", "PetGhost", "Balloon"},
            {"SnowmanPet", "TreeBack", "DeerAntlers", "RedNose", "ElfHat", "GiftBag", "CandyCanes", "StarCrown", "SnowflakeWings",
                    "TinselAura", "NumbersOrbit", "Fireworks"}};

    // тема: акцент слева, акцент справа, фон окна, карточка, текст
    static final int[][] THEMES = {
            {0xFF35D6F0, 0xFFA855F7, 0xEE141821, 0xEE1C212C, 0xFFFFFFFF},
            {0xFF22D3EE, 0xFF2563EB, 0xEE0C1A2A, 0xEE132438, 0xFFFFFFFF},
            {0xFFFFA14A, 0xFFF0478B, 0xEE211419, 0xEE2D1C22, 0xFFFFFFFF},
            {0xFF9CA3AF, 0xFF6B7280, 0xF0101012, 0xF01A1A1E, 0xFFFFFFFF},
            {0xFF0EA5E9, 0xFF8B5CF6, 0xF0E9EDF5, 0xF0FFFFFF, 0xFF1A2030},
            {0xFF2AABEE, 0xFF5EC1F5, 0xF017212B, 0xF0232E3C, 0xFFFFFFFF},
            {0xFF3390EC, 0xFF3390EC, 0xF0F4F4F5, 0xF0FFFFFF, 0xFF111111},
            {0xFF6AB2F2, 0xFF5288C1, 0xF01D2733, 0xF0242F3D, 0xFFFFFFFF},
            {0xFF39FF14, 0xFF00E5FF, 0xF007090A, 0xF011161A, 0xFFFFFFFF},
            {0xFFFF7AB8, 0xFFFF4D7D, 0xF024141C, 0xF0321C27, 0xFFFFFFFF},
            {0xFF3EE6A8, 0xFF2BB3A3, 0xF00F1D1A, 0xF0172B27, 0xFFFFFFFF},
            {0xFFFF3B4E, 0xFF9B1C2C, 0xF0150C0E, 0xF0221316, 0xFFFFFFFF},
            {0xFFFF3B4E, 0xFF22B455, 0xF0101C16, 0xF01A2A20, 0xFFFFFFFF},
            {0xFF9BE8FF, 0xFF5A9BFF, 0xF0101A2E, 0xF01A2842, 0xFFFFFFFF}};

    private static int category = 3, group = 0;
    private static float scroll, itemScroll;
    private String search = "", binding, dragName, dragSetting;
    private boolean typing, blurred;
    private float dragX, dragW;
    private long opened, pressed;
    private int pressX, pressY, lastY, list = -1;
    private boolean waiting, moved;
    private float dragged;

    private static class Card {
        final String name;
        float x, y, h;
        Card(String name) {
            this.name = name;
        }
    }

    private float scale() {
        return Math.min(width / 725f, height / 428f);
    }

    // у вариантов 4-6: без превью / больше колонок / крупнее
    private boolean showPreview() {
        return Client.choice(6) == 0 || Client.choice(6) == 6;
    }

    private int columns() {
        return Client.choice(6) == 4 ? 4 : 3;
    }

    private float areaWidth() {
        return showPreview() ? 393 : 588;
    }

    private float zoom() {
        return areaWidth() / (columns() * 133.5f - 6.5f);
    }

    private float localX(float mx) {
        return 270 + (mx - 270) / zoom();
    }

    private float localY(float my) {
        return 177 + (my - 177) / zoom();
    }

    private float originX() {
        return width / 2f - 512.5f * scale();
    }

    private float originY() {
        return height / 2f - 288 * scale();
    }

    private int[] theme() {
        return THEMES[Client.choice(7)];
    }

    private static boolean in(float mx, float my, float x, float y, float w, float h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    static String label(String name) {
        if (name.equals("Breadcrumbs")) return "Water Trails";
        if (name.equals("JumpCircle")) return "Jump Circles";
        if (name.equals("DamageNumbers")) return "Damage Indicators";
        return name.replaceAll("(?<=[a-z])(?=[A-Z0-9])", " ");
    }

    private List<String> modules() {
        List<String> all = new ArrayList<String>();
        for (String[] tab : Client.MODULES) all.addAll(Arrays.asList(tab));
        List<String> out = new ArrayList<String>();
        if (!search.isEmpty()) {
            for (String n : all) if (label(n).toLowerCase().contains(search.toLowerCase())) out.add(n);
            return out;
        }
        List<String> cosmetics = new ArrayList<String>();
        for (String[] g : ITEMS) cosmetics.addAll(Arrays.asList(g));
        if (category == 0) return Arrays.asList(COMBAT);
        if (category == 1) return Arrays.asList(MOVEMENT);
        if (category == 8) return Arrays.asList(KILLFX);
        if (category == 9) return Arrays.asList(SPEED);
        if (category == 3) return Arrays.asList(VISUALS);
        if (category == 4) return cosmetics;
        if (category == 5) return Arrays.asList(WORLD);
        if (category == 6) return Arrays.asList(PLAYER);
        if (category == 2) {
            // всё, что не попало в другие разделы, это элементы экрана
            List<String> used = new ArrayList<String>(cosmetics);
            for (String[] g : new String[][]{COMBAT, MOVEMENT, VISUALS, WORLD, PLAYER, KILLFX, SPEED}) used.addAll(Arrays.asList(g));
            for (String n : all) if (!used.contains(n)) out.add(n);
        }
        return out;
    }

    private static float rowHeight(String s) {
        return s.equals("bind") ? 16 : 24;
    }

    private static float descHeight(String name) {
        return Desc.lines(name).size() * 9;
    }

    private List<Card> cards() {
        List<Card> list = new ArrayList<Card>();
        float[] bottom = new float[columns()];
        Arrays.fill(bottom, 177);
        for (String name : modules()) {
            Card c = new Card(name);
            c.h = 28 + descHeight(name);
            for (String s : Client.settings(name)) c.h += rowHeight(s);
            int col = 0;
            for (int i = 1; i < bottom.length; i++) if (bottom[i] < bottom[col]) col = i;
            c.x = 270 + col * 133.5f;
            c.y = bottom[col] - scroll;
            bottom[col] += c.h + 6;
            list.add(c);
        }
        float max = 0;
        for (float b : bottom) max = Math.max(max, b);
        scroll = Math.max(0, Math.min(scroll, Math.max(0, max - 177 - 313 / zoom())));
        return list;
    }

    private static int[] range(String s) {
        if (s.equals("x") || s.equals("y")) return new int[]{-600, 600};
        if (s.equals("distance")) return new int[]{8, 96};
        return new int[]{25, 300};
    }

    private static String settingName(String s) {
        return s.equals("bind") ? "Keybind" : s.equals("color") ? "Color" : s.equals("size") ? "Scale" : s.equals("speed") ? "Speed"
                : s.equals("count") ? "Particle density" : s.equals("alpha") ? "Strength" : s.equals("distance") ? "Distance"
                : s.equals("zoom") ? "HUD scale" : s.equals("x") ? "Position X" : "Position Y";
    }

    @Override
    public void initGui() {
        opened = System.currentTimeMillis();
        if (!blurred && OpenGlHelper.shadersSupported && mc.getRenderViewEntity() instanceof EntityPlayer) {
            mc.entityRenderer.loadShader(new ResourceLocation("shaders/post/blur.json"));
            blurred = true;
        }
    }

    @Override
    public void onGuiClosed() {
        if (blurred) mc.entityRenderer.stopUseShader();
        blurred = false;
        Client.save();
    }

    private void scissor(float x, float y, float w, float h) {
        float k = scale();
        int f = new ScaledResolution(mc).getScaleFactor();
        GL11.glScissor((int) ((originX() + x * k) * f), (int) (mc.displayHeight - (originY() + (y + h) * k) * f),
                (int) (w * k * f), (int) (h * k * f));
    }

    private void toggle(float x, float y, boolean on) {
        int[] t = theme();
        if (on) Gfx.gradient(x, y, 18, 9, 4.5, t[0], t[1]);
        else Gfx.rect(x, y, 18, 9, 4.5, 0xFF3A4150);
        Gfx.rect(x + (on ? 10 : 1), y + 1, 7, 7, 3.5, 0xFFFFFFFF);
    }

    private void icon(int i, float x, float y, int c) {
        float t = 1.6f * scale() * new ScaledResolution(mc).getScaleFactor() * 0.7f;
        if (i == 0) {
            Gfx.lines(c, t, x, y + 10, x + 10, y, x + 10, y + 3);
            Gfx.lines(c, t, x + 1, y + 6, x + 5, y + 10);
        } else if (i == 1) {
            Gfx.lines(c, t, x, y + 2, x + 4, y + 2, x + 5, y + 7, x + 11, y + 8, x + 11, y + 10, x + 1, y + 10, x, y + 2);
        } else if (i == 2) {
            Gfx.lines(c, t, x, y + 5, x + 3, y + 2, x + 8, y + 2, x + 11, y + 5, x + 8, y + 8, x + 3, y + 8, x, y + 5);
            Gfx.rect(x + 4, y + 3.5, 3, 3, 1.5, c);
        } else if (i == 3) {
            Gfx.lines(c, t, x + 1, y + 9, x + 9, y + 1, x + 11, y + 3, x + 3, y + 11, x + 1, y + 9);
        } else if (i == 4) {
            Gfx.lines(c, t, x + 5, y + 6, x, y + 1, x + 1, y + 9, x + 5, y + 7, x + 10, y + 9, x + 11, y + 1, x + 6, y + 6);
        } else if (i == 5) {
            Gfx.outline(x, y, 11, 11, 5.5, c, c, 1.4f, t / 1.4f);
            Gfx.lines(c, t, x + 1, y + 4, x + 5, y + 4, x + 6, y + 7, x + 10, y + 7);
        } else if (i == 6) {
            Gfx.rect(x + 3, y, 5, 5, 2.5, c);
            Gfx.rect(x + 1, y + 6, 9, 5, 2.5, c);
        } else if (i == 8) {
            Gfx.outline(x + 1, y, 9, 9, 4.5, c, c, 1.4f, t / 1.4f);
            Gfx.rect(x + 3, y + 3, 2, 2, 1, c);
            Gfx.rect(x + 7, y + 3, 2, 2, 1, c);
            Gfx.lines(c, t, x + 4, y + 8, x + 4, y + 11, x + 8, y + 11, x + 8, y + 8);
        } else if (i == 9) {
            Gfx.lines(c, t, x + 7, y, x + 2, y + 6, x + 6, y + 6, x + 4, y + 11, x + 10, y + 4, x + 6, y + 4, x + 7, y);
        } else {
            for (int r = 0; r < 3; r++) {
                Gfx.lines(c, t, x, y + 1 + r * 4, x + 11, y + 1 + r * 4);
                Gfx.rect(x + 2 + r * 3, y - 0.5 + r * 4, 3, 3, 1.5, c);
            }
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float pt) {
        float k = scale();
        float mx = (mouseX - originX()) / k, my = (mouseY - originY()) / k;
        int[] t = theme();
        float line = k * new ScaledResolution(mc).getScaleFactor();
        int text = t[4], dim = (text & 0xFFFFFF) | 0xA0000000;
        if (dragSetting != null) slide(mx);
        drawRect(0, 0, width, height, 0x30000000);

        float open = Math.min(1, (System.currentTimeMillis() - opened) / 180f);
        float zoom = 0.94f + 0.06f * (1 - (1 - open) * (1 - open));
        GlStateManager.pushMatrix();
        GlStateManager.translate(width / 2f, height / 2f, 0);
        GlStateManager.scale(zoom, zoom, 1);
        GlStateManager.translate(-width / 2f, -height / 2f, 0);
        GlStateManager.translate(originX(), originY(), 0);
        GlStateManager.scale(k, k, 1);

        // тень, окно и градиентная рамка
        for (int i = 8; i > 0; i -= 2) Gfx.rect(155 - i, 79 - i + 3, 715 + i * 2, 418 + i * 2, 12 + i, 0x14000000);
        Gfx.rect(155, 79, 715, 418, 12, Client.choice(6) == 6 ? t[2] & 0x00FFFFFF | 0x80000000 : t[2]);
        Gfx.outline(155, 79, 715, 418, 12, t[0], t[1], 2, line);

        // капля
        for (int i = 0; i < 12; i++) {
            float w = i < 8 ? i * 1.1f + 1 : (float) Math.sqrt(Math.max(0, 64 - (i - 6) * (i - 6) * 2.2)) * 1.4f;
            Gfx.gradient(185 - w, 96 + i * 2.6, w * 2, 2.8, 1.4, 0xFFB8F4FF, t[0]);
        }
        Gfx.text("WATER", 211, 93, 21, t[0], true);
        Gfx.text("CLIENT", 211 + Gfx.width("WATER ", 21, true), 93, 21, t[1], true);
        Gfx.text("v1.8.9", 211, 114, 11, text, false);

        Gfx.rect(265, 120, 157, 17, 4, 0x40808898);
        Gfx.outline(265, 120, 157, 17, 4, typing ? t[0] : 0x30FFFFFF, typing ? t[1] : 0x30FFFFFF, 1, line);
        Gfx.outline(271, 124, 6, 6, 3, dim, dim, 1, line);
        Gfx.lines(dim, line, 276, 129, 279, 133);
        Gfx.text(search.isEmpty() && !typing ? "Search modules..." : search + (typing ? "_" : ""), 283, 122, 9.5f, search.isEmpty() ? dim : text, false);

        Gfx.rect(629, 120, 116, 17, 4, 0x40808898);
        Gfx.text(Client.CHOICES[6][Client.choice(6)], 634, 123, 8.2f, text, false);
        Gfx.rect(752, 120, 106, 17, 4, 0x40808898);
        String themeName = Client.CHOICES[7][Client.choice(7)].replace("Тема: ", "");
        Gfx.text("Themes: " + themeName, 757, 123, 8.2f, text, false);
        for (float x : new float[]{738, 851}) Gfx.lines(dim, line, x - 4, 127, x - 1, 130, x + 2, 127);
        Gfx.gradient(752, 84, 72, 17, 5, t[0], t[1]);
        Gfx.text("Edit HUD", 788 - Gfx.width("Edit HUD", 9, true) / 2, 87, 9, 0xFFFFFFFF, true);
        Gfx.lines(dim, line, 850, 87, 858, 95);
        Gfx.lines(dim, line, 858, 87, 850, 95);

        // боковая панель
        Gfx.rect(260, 148, 1, 340, 0, 0x28FFFFFF);
        for (int i = 0; i < CATEGORIES.length; i++) {
            float y = 157 + i * 25.5f;
            if (i == category && search.isEmpty()) Gfx.gradient(163, y, 89, 22, 6, t[0], t[1]);
            else if (in(mx, my, 163, y, 89, 22)) Gfx.rect(163, y, 89, 22, 6, 0x28808898);
            boolean sel = i == category && search.isEmpty();
            icon(i, 172, y + 6, sel ? 0xFFFFFFFF : t[0]);
            Gfx.text(CATEGORIES[i], 191, y + 5, 10.5f, sel ? 0xFFFFFFFF : text, false);
        }

        Gfx.text(search.isEmpty() ? CATEGORIES[category] : "Search", 270, 152, 14, text, true);

        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        scissor(266, 176, areaWidth() + 12, 314);
        if (category == 7 && search.isEmpty()) {
            for (int g = 0; g < 10; g++) {
                float x = 270 + g % 3 * 133.5f, y = 177 + g / 3 * 56;
                Gfx.rect(x, y, 127, 50, 6, t[3]);
                Gfx.text(new String[]{"World Color", "Time", "Wallpaper", "HUD Girl", "Accent", "Sky Shader", "GUI Style", "Theme", "Watermark", "Glass"}[g], x + 8, y + 6, 10, text, true);
                Gfx.rect(x + 8, y + 25, 111, 17, 4, 0x40808898);
                Gfx.text(Client.CHOICES[g][Client.choice(g)], x + 13, y + 28, 8.5f, text, false);
            }
        } else {
            GlStateManager.pushMatrix();
            GlStateManager.translate(270, 177, 0);
            GlStateManager.scale(zoom(), zoom(), 1);
            GlStateManager.translate(-270, -177, 0);
            for (Card c : cards()) {
                if (c.y > 177 + 315 / zoom() || c.y + c.h < 174) continue;
                boolean on = Client.on(c.name);
                Gfx.rect(c.x, c.y, 127, c.h, 6, Client.choice(6) == 6 ? t[3] & 0x00FFFFFF | 0x70000000 : t[3]);
                Gfx.outline(c.x, c.y, 127, c.h, 6, 0x28FFFFFF, 0x28FFFFFF, 1, line);
                Gfx.rect(c.x + 8, c.y + 9, 6, 6, 3, on ? t[0] : dim);
                String title = label(c.name);
                float size = Math.min(10, 10 * 80 / Gfx.width(title, 10, true));
                Gfx.text(title, c.x + 18, c.y + 5, size, text, true);
                toggle(c.x + 102, c.y + 7, on);
                float y = c.y + 20;
                for (String d : Desc.lines(c.name)) {
                    Gfx.text(d, c.x + 8, y, 7.5f, dim, false);
                    y += 9;
                }
                y += 4;
                for (String s : Client.settings(c.name)) {
                    int v = Client.get(c.name, s);
                    Gfx.text(settingName(s), c.x + 8, y, 8.5f, text, false);
                    if (s.equals("bind")) {
                        String key = c.name.equals(binding) ? "..." : v == 0 ? "None" : Keyboard.getKeyName(v);
                        Gfx.text(key, c.x + 119 - Gfx.width(key, 8.5f, false), y, 8.5f, t[0], false);
                    } else if (s.equals("color")) {
                        int a = v == 0 ? t[0] : 0xFF000000 | Client.color(c.name, 0xFFFFFF), b = v == 0 ? t[1] : a;
                        Gfx.gradient(c.x + 52, y + 1, 67, 10, 3, a, b);
                        Gfx.text(Client.COLOR_NAMES[Math.max(0, Math.min(9, v))], c.x + 8, y + 10, 7.5f, dim, false);
                    } else {
                        int[] r = range(s);
                        float part = Math.max(0, Math.min(1, (v - r[0]) / (float) (r[1] - r[0])));
                        String value = String.valueOf(v);
                        Gfx.text(value, c.x + 119 - Gfx.width(value, 8, false), y, 8, dim, false);
                        Gfx.rect(c.x + 8, y + 15, 111, 2.5, 1.2, 0xFF3A4150);
                        Gfx.gradient(c.x + 8, y + 15, Math.max(3, 111 * part), 2.5, 1.2, t[0], t[1]);
                        Gfx.rect(c.x + 8 + 111 * part - 3.5, y + 12.7, 7, 7, 3.5, 0xFFFFFFFF);
                    }
                    y += rowHeight(s);
                }
            }
            GlStateManager.popMatrix();
        }
        GL11.glDisable(GL11.GL_SCISSOR_TEST);

        GlStateManager.pushMatrix();
        GlStateManager.translate(155, 74, 0);
        Gifts.garland(715, 0);
        GlStateManager.popMatrix();
        if (showPreview()) preview(mx, my, t, line, text, dim);
        if (list >= 0) {
            Gfx.rect(155, 79, 715, 418, 12, 0xC0000000);
            Gfx.text(list == 7 ? "Выбери тему" : list == 6 ? "Выбери ClickGUI" : list == 8 ? "Выбери ватермарку" : "Выбери стекло", 340, 120, 16, 0xFFFFFFFF, true);
            for (int i = 0; i < Client.CHOICES[list].length; i++) {
                float[] b = option(i);
                if (list == 7) Gfx.gradient(b[0], b[1], b[2], b[3], 7, THEMES[i][0], THEMES[i][1]);
                else Gfx.rect(b[0], b[1], b[2], b[3], 7, 0xFF2A3040);
                if (i == Client.choice(list)) Gfx.outline(b[0], b[1], b[2], b[3], 7, 0xFFFFFFFF, 0xFFFFFFFF, 2, line);
                Gfx.text(Client.CHOICES[list][i].replaceAll(".*: ", ""), b[0] + 10, b[1] + 10, 11, 0xFFFFFFFF, true);
            }
        }
        GlStateManager.popMatrix();
    }

    private void preview(float mx, float my, int[] t, float line, int text, int dim) {
        Gfx.rect(680, 157, 178, 332, 8, t[3]);
        Gfx.outline(680, 157, 178, 332, 8, 0x28FFFFFF, 0x28FFFFFF, 1, line);
        Gfx.text("3D COSMETICS", 769 - Gfx.width("3D COSMETICS", 11, true) / 2, 163, 11, text, true);
        for (int i = 0; i < 3; i++) {
            Gfx.outline(769 - 52 + i * 11, 344 + i * 3, 104 - i * 22, 20 - i * 6, 10 - i * 3, t[0], t[1], 2 - i * 0.4f, line);
        }
        if (mc.thePlayer != null) {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            scissor(682, 180, 174, 190);
            GlStateManager.color(1, 1, 1, 1);
            GlStateManager.enableDepth();
            float turn = (float) Math.sin(System.currentTimeMillis() / 1400.0) * 60;
            GuiInventory.drawEntityOnScreen(769, 355, 62, turn, 0, mc.thePlayer);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GlStateManager.disableDepth();
            GlStateManager.disableLighting();
        }
        float x = 686;
        for (int i = 0; i < GROUPS.length; i++) {
            Gfx.text(GROUPS[i], x, 372, 7f, i == group ? text : dim, true);
            float w = Gfx.width(GROUPS[i], 7f, true);
            if (i == group) Gfx.gradient(x, 384, w, 1.5, 0.7, t[0], t[1]);
            x += w + 4;
        }
        String[] items = ITEMS[group];
        itemScroll = Math.max(0, Math.min(itemScroll, items.length - 3));
        for (int r = 0; r < 3 && r + (int) itemScroll < items.length; r++) {
            String name = items[r + (int) itemScroll];
            float y = 394 + r * 27;
            boolean on = Client.on(name);
            Gfx.rect(685, y, 168, 24, 5, in(mx, my, 685, y, 168, 24) ? 0x50808898 : 0x30808898);
            Gfx.gradient(690, y + 5, 14, 14, 4, t[0], t[1]);
            Gfx.text(label(name), 710, y + 2, 9, text, true);
            String[] rare = {"[LEGENDARY]", "[EPIC]", "[MYTHIC]"};
            int kind = Math.abs(name.hashCode()) % 3;
            Gfx.text(rare[kind], 710, y + 12, 7, new int[]{0xFFF5B942, 0xFFC084FC, 0xFFF472B6}[kind], false);
            Gfx.outline(799, y + 6, 49, 12, 3, on ? 0xFF34D399 : dim, on ? 0xFF34D399 : dim, 1, line);
            String state = Gifts.locked(name) ? "IN GIFT" : on ? "EQUIPPED" : "EQUIP";
            Gfx.text(state, 823.5f - Gfx.width(state, 7.5f, true) / 2, y + 7, 7.5f, on ? 0xFF34D399 : dim, true);
        }
    }

    private void equip(String name) {
        boolean was = Client.on(name);
        // крылья и плащи надеваются по одному
        if (!was && group < 2) for (String other : ITEMS[group]) if (Client.on(other)) Client.toggle(other);
        Client.toggle(name);
    }

    private void slide(float mx) {
        int[] r = range(dragSetting);
        int v = r[0] + Math.round((r[1] - r[0]) * Math.max(0, Math.min(1, (localX(mx) - dragX) / dragW)));
        Client.set(dragName, dragSetting, v);
    }

    private float[] option(int i) {
        return new float[]{340 + i % 2 * 180, 145 + i / 2 * 34, 170, 30};
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        pressX = mouseX;
        pressY = lastY = mouseY;
        pressed = System.currentTimeMillis();
        moved = false;
        dragged = 0;
        float mx = (mouseX - originX()) / scale(), my = (mouseY - originY()) / scale();
        // ползунок берём сразу, остальное нажимается при отпускании пальца
        waiting = !(list < 0 && startSlider(mx, my));
        if (!waiting) slide(mx);
    }

    private boolean startSlider(float mx, float my) {
        if (!in(mx, my, 266, 176, areaWidth() + 12, 314) || category == 7 && search.isEmpty()) return false;
        mx = localX(mx);
        my = localY(my);
        for (Card c : cards()) {
            float y = c.y + 24 + descHeight(c.name);
            for (String s : Client.settings(c.name)) {
                if (!s.equals("bind") && !s.equals("color") && in(mx, my, c.x, y + 9, 127, 15)) {
                    dragName = c.name;
                    dragSetting = s;
                    dragX = c.x + 8;
                    dragW = 111;
                    return true;
                }
                y += rowHeight(s);
            }
        }
        return false;
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long time) {
        if (!waiting) return;
        if (Math.abs(mouseY - pressY) > 6 || Math.abs(mouseX - pressX) > 6) moved = true;
        if (!moved || list >= 0) return;
        float dy = (mouseY - lastY) / scale();
        lastY = mouseY;
        if (showPreview() && (pressX - originX()) / scale() > 675) {
            dragged += dy;
            while (dragged > 27) {
                itemScroll--;
                dragged -= 27;
            }
            while (dragged < -27) {
                itemScroll++;
                dragged += 27;
            }
        } else {
            scroll -= dy / zoom();
        }
    }

    private void tap(int mouseX, int mouseY, int button) {
        float mx = (mouseX - originX()) / scale(), my = (mouseY - originY()) / scale();
        typing = in(mx, my, 265, 120, 157, 17);
        if (in(mx, my, 836, 80, 32, 28)) {
            mc.displayGuiScreen(null);
            return;
        }
        if (list >= 0) {
            for (int i = 0; i < Client.CHOICES[list].length; i++) {
                float[] b = option(i);
                if (in(mx, my, b[0], b[1], b[2], b[3])) {
                    Client.choose(list, i);
                    if (list == 6 && !Client.water()) mc.displayGuiScreen(new Menu());
                }
            }
            list = -1;
            return;
        }
        if (in(mx, my, 752, 84, 72, 17)) {
            mc.displayGuiScreen(new HudEditor());
            return;
        }
        if (in(mx, my, 752, 120, 106, 17)) {
            list = 7;
            return;
        }
        if (in(mx, my, 629, 120, 116, 17)) {
            list = 6;
            return;
        }
        for (int i = 0; i < CATEGORIES.length; i++) {
            if (in(mx, my, 163, 157 + i * 25.5f, 89, 22)) {
                category = i;
                search = "";
                scroll = 0;
            }
        }
        float x = 686;
        for (int i = 0; showPreview() && i < GROUPS.length; i++) {
            float w = Gfx.width(GROUPS[i], 7f, true);
            if (in(mx, my, x - 3, 369, w + 6, 18)) {
                group = i;
                itemScroll = 0;
            }
            x += w + 4;
        }
        for (int r = 0; showPreview() && r < 3 && r + (int) itemScroll < ITEMS[group].length; r++) {
            if (in(mx, my, 685, 394 + r * 27, 168, 24)) equip(ITEMS[group][r + (int) itemScroll]);
        }
        if (!in(mx, my, 266, 176, areaWidth() + 12, 314)) return;
        if (category == 7 && search.isEmpty()) {
            for (int g = 0; g < 10; g++) {
                if (!in(mx, my, 270 + g % 3 * 133.5f, 177 + g / 3 * 56, 127, 50)) continue;
                if (g >= 6) {
                    list = g;
                    return;
                }
                int n = Client.CHOICES[g].length;
                Client.choose(g, (Client.choice(g) + (button == 1 ? n - 1 : 1)) % n);
            }
            return;
        }
        mx = localX(mx);
        my = localY(my);
        for (Card c : cards()) {
            if (!in(mx, my, c.x, c.y, 127, c.h)) continue;
            if (my < c.y + 24 + descHeight(c.name)) {
                Client.toggle(c.name);
                return;
            }
            float y = c.y + 24 + descHeight(c.name);
            for (String s : Client.settings(c.name)) {
                if (in(mx, my, c.x, y, 127, rowHeight(s))) {
                    if (s.equals("bind")) {
                        binding = c.name;
                    } else if (s.equals("color")) {
                        Client.set(c.name, s, (Client.get(c.name, s) + (button == 1 ? 9 : 1)) % 10);
                        Client.save();
                    }
                    return;
                }
                y += rowHeight(s);
            }
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (dragSetting != null) Client.save();
        else if (waiting && !moved) tap(mouseX, mouseY, System.currentTimeMillis() - pressed > 450 ? 1 : state);
        dragSetting = null;
        waiting = false;
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;
        float x = Mouse.getEventX() * width / (float) mc.displayWidth;
        if (showPreview() && (x - originX()) / scale() > 675) itemScroll += wheel > 0 ? -1 : 1;
        else scroll += wheel > 0 ? -30 : 30;
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (binding != null) {
            boolean clear = key == Keyboard.KEY_ESCAPE || key == Keyboard.KEY_DELETE || key == Keyboard.KEY_BACK;
            Client.set(binding, "bind", clear ? 0 : key);
            Client.save();
            binding = null;
        } else if (typing && key != Keyboard.KEY_ESCAPE) {
            if (key == Keyboard.KEY_BACK) {
                if (!search.isEmpty()) search = search.substring(0, search.length() - 1);
            } else if (c >= 32 && search.length() < 24) {
                search += c;
            }
            scroll = 0;
        } else {
            super.keyTyped(c, key);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
