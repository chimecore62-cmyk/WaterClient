package wc;

import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.lwjgl.input.Keyboard;

import java.util.*;

@Mod(modid = "waterclient", version = "1.0.0", clientSideOnly = true, acceptedMinecraftVersions = "[1.8.9]")
public class Client {
    public static final KeyBinding ZOOM = new KeyBinding("Zoom", Keyboard.KEY_C, "WaterClient");
    public static final KeyBinding MENU = new KeyBinding("Menu", Keyboard.KEY_RSHIFT, "WaterClient");

    public static final String[] TABS = {"HUD", "Visual", "World", "Util", "FPS", "Cosmetic", "Wings", "Winter", "Extra", "Items"};
    public static final String[][] MODULES = {
            {"Watermark", "Info", "Keystrokes", "ArmorHUD", "Ping", "Clock", "Speed", "Potions", "TargetHUD", "Biome", "Day",
                    "Memory", "Server", "Durability", "LookingAt", "Light", "Arrows", "Saturation", "Session", "LowHealth", "ModList", "HudGirl",
                    "CustomMenu", "TopGarland", "GiftCounter", "HudBlur", "Compass", "Notifications", "FpsGraph", "HeldItem", "BlockCounter", "InventoryHUD",
                    "Combo", "HitDistance", "Stopwatch", "DeathCoords", "RainbowBar", "PillHotbar", "PillInfo", "MyMascot"},
            {"FullBright", "Crosshair", "NoFire", "NoFog", "Trail", "JumpCircle", "HitEffect", "TargetEffect", "HitWave", "KillWave", "Prediction", "NoBob", "NoHurtCam", "SmoothZoom", "TntTimer", "ItemTags", "ArrowTrail", "FootSteps", "LandingRing",
                    "TargetArrow", "Comet", "HotbarGlow", "DayCycle", "MotionBlur", "Nametags",
                    "BlockOverlay", "DamageNumbers", "HitSound", "KillSound", "KillLightning", "KillBeam", "Ghosts", "Circle", "PulseRings",
                    "Breadcrumbs", "DotCrosshair", "CircleCrosshair", "HurtFlash", "LowHpGlow", "AccentGlow", "Cinematic", "Hitmarker", "Helix", "ScreenSnow", "Aurora", "MagicCircle", "Lanterns", "ShootingStars", "HitStars", "SlashEffect", "SpeedLines", "Vignette", "KillBanner", "WaypointBeam", "DeathBeam", "ChunkBorders", "SoundOrb", "SoundPling", "SoundAnvil", "SoundPop", "SoundGlass", "SoundDrum", "SoundBell", "SoundCat", "SoundFirework", "SoundGolem", "PartHearts", "PartNotes", "PartFlames", "PartStars", "PartMagic", "PartEmerald", "PartSnow", "PartLava", "PartRainbow", "PartPortal", "DeathTornado", "DeathSoul", "DeathConfetti", "DeathCross", "DeathCrystals", "DeathBlackHole", "DeathRings", "DeathExplosion", "DeathHearts", "DeathSnowburst", "DeathFirework", "DeathJingle", "SoulHeaven", "SoulHell", "GoldStatue", "GiantSoul", "KnifeSpin", "SwirlHit", "SwirlKill", "Lyrics3D"},
            {"NoRain", "WetWorld", "MistFog", "Fireflies", "Sakura", "StarDust", "Bubbles", "Embers"},
            {"ToggleSprint", "ToggleSneak", "AutoWalk", "AutoSwim", "AutoGG", "AutoRespawn", "ChatTime", "AntiSpam", "MentionSound", "CopyCoords", "CopyServerIP",
                    "IdleFpsLimit", "DurabilityWarning", "HungerWarning", "FireWarning", "PotionWarning", "ArrowWarning", "KillStats", "SetWaypoint", "ItemCounter", "NetherCoords", "InventoryFullWarning", "NightReminder", "BreakReminder", "ClearChat", "MuteInactive", "Buddy", "BuddyVoice", "VideoStyle", "TextureEditor", "SkyStudio", "MusicPlayer", "FreeCam"},
            {"MaxFPS", "FastGraphics", "NoClouds", "FewParticles", "NoShadows", "NoSmoothLight", "Distance6", "NoVsync", "CullMobs", "NoNameTags"},
            {"AngelWings", "DemonWings", "AuroraWings", "Halo", "ChinaHat", "Horns", "Tail", "Cape", "Aura", "Hearts", "Notes", "Flames", "Souls", "Portal", "Enchant", "Snow"},
            {"ButterflyWings", "FlameWings", "CrystalWings", "FairyWings", "NeonWings", "RainbowCape", "FireCape", "GalaxyCape", "IceCape",
                    "CatEars", "BunnyEars", "Crown", "Orbit", "Katana", "Backpack", "DoubleHalo"},
            {"Snowfall", "SnowTrail", "FrostScreen", "SantaHat", "Scarf", "Garland", "IceCrown", "SnowmanPet", "TreeBack", "DeerAntlers", "RedNose", "ElfHat", "GiftBag",
                    "CandyCanes", "StarCrown", "SnowflakeWings", "TinselAura", "NumbersOrbit", "Fireworks"},
            {"TopHat", "WizardHat", "CowboyHat", "MushroomHat", "Headphones", "Glasses", "Antennae", "Unicorn", "ClownNose"},
            {"Jetpack", "Shield", "Swords", "Quiver", "Saturn", "Balloon", "PetCube", "PetGhost", "OrbitSwords"}};
    private static final List<String> DEFAULT_ON = Arrays.asList("Watermark", "Info", "Keystrokes", "ArmorHUD", "Ping",
            "TargetHUD", "Notifications", "HudBlur", "CustomMenu", "TopGarland", "GiftCounter", "Snowfall", "SantaHat", "FullBright", "ToggleSprint", "MaxFPS", "BuddyVoice");

    // переключатели с несколькими вариантами
    public static final String[][] CHOICES = {
            {"Без цвета", "Розовый", "Синий", "Фиолет", "Тёплый", "Изумруд"},
            {"Своё время: нет", "Утро", "Полдень", "Закат", "Ночь", "Полночь"},
            {"Без обоев", "Снегопад", "Звёзды", "Волны", "Сияние обои"},
            {"Без девочки", "Юки", "Хана", "Сора", "Ноэль"},
            {"Цвет: аква", "Цвет: роза", "Цвет: фиолет", "Цвет: огонь", "Цвет: изумруд", "Цвет: радуга"},
            {"Небо: обычное", "Сакура", "Комета", "Сияние", "Лето", "Зимнее утро", "Туманность",
                    "Рассвет", "Космос", "Кровавый закат", "Полярное", "Фиолетовое", "Пастель", "Пожар", "Глубокое синее", "Пасмурное", "Утреннее", "Матрица", "Аметист", "Снежное", "Море", "Конфета", "Кровавая луна", "Персик", "Дым", "своё"},
            {"GUI: Water", "GUI: боковая", "GUI: колонки", "GUI: окно", "GUI: Water широкий", "GUI: Water крупный", "GUI: Water стекло"},
            {"Тема: Obsidian Water", "Тема: Ocean", "Тема: Sunset", "Тема: Dark", "Тема: Light",
                    "Тема: TG Night", "Тема: TG Day", "Тема: TG Tinted", "Тема: Neon", "Тема: Rose", "Тема: Mint", "Тема: Blood", "Тема: New Year", "Тема: Снежная"},
            {"Марка: стекло", "Марка: обводка", "Марка: градиент", "Марка: минимал", "Марка: капсулы", "Марка: неон", "Марка: telegram", "Марка: карточка", "Марка: новогодняя"},
            {"Стекло: капля", "Стекло: матовое", "Стекло: аква", "Стекло: полночь", "Стекло: закат", "Стекло: мята", "Стекло: роза", "Стекло: призма", "Стекло: неон", "Стекло: обсидиан"}};
    public static final String[] CHOICE_KEYS = {"tint", "time", "wallpaper", "girl", "accent", "sky", "layout", "theme", "mark", "glass"};

    private static Configuration config;

    public static final String[] COLOR_NAMES = {"стандарт", "аква", "роза", "фиолет", "огонь", "изумруд", "белый", "жёлтый", "красный", "радуга"};
    private static final int[] PALETTE = {0, 0x40E0FF, 0xFF70B0, 0xA070FF, 0xFF8030, 0x30E090, 0xFFFFFF, 0xFFE040, 0xFF3040};
    static final List<String> MOVABLE = Arrays.asList("Watermark", "Info", "Keystrokes", "ArmorHUD", "Compass", "FpsGraph",
            "InventoryHUD", "Notifications", "TargetHUD", "HeldItem", "BlockCounter", "HudGirl", "Combo", "HitDistance", "Stopwatch", "DeathCoords", "ModList", "RightList", "LeftList");
    private static final List<String> AMBIENT = Arrays.asList("Fireflies", "Sakura", "StarDust", "Bubbles", "Embers", "Snowfall");
    private static final List<String> VANILLA = Arrays.asList("Hearts", "Notes", "Flames", "Souls", "Portal", "Enchant", "Snow", "SnowTrail", "Trail");
    private static final List<String> COLORED = Arrays.asList("Watermark", "Info", "Compass", "FpsGraph", "HeldItem", "BlockCounter", "Combo",
            "HitDistance", "Stopwatch", "DeathCoords", "Circle", "PulseRings", "Breadcrumbs", "Ghosts", "TargetEffect", "HitWave", "KillWave",
            "KillBeam", "KillLightning", "BlockOverlay", "DotCrosshair", "CircleCrosshair", "Crosshair", "DamageNumbers", "AccentGlow",
            "Helix", "Hitmarker", "ScreenSnow", "JumpCircle", "Nametags", "KnifeSpin");
    private static final List<String> SIZED = Arrays.asList("Circle", "PulseRings", "Ghosts", "HitWave", "KillWave", "KillBeam",
            "DotCrosshair", "CircleCrosshair", "Crosshair", "DamageNumbers", "Helix", "Hitmarker", "Cinematic", "JumpCircle", "Nametags");

    private static boolean cosmetic(String m) {
        if (VANILLA.contains(m) || m.equals("Snowfall") || m.equals("FrostScreen")) return false;
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i].equals("Cosmetic") || TABS[i].equals("Wings") || TABS[i].equals("Winter") || TABS[i].equals("Extra") || TABS[i].equals("Items")) {
                if (Arrays.asList(MODULES[i]).contains(m)) return true;
            }
        }
        return false;
    }

    /** Какие настройки есть у модуля. Клавиша есть у всех. */
    public static List<String> settings(String m) {
        List<String> l = new ArrayList<String>();
        l.add("bind");
        boolean c = cosmetic(m), a = AMBIENT.contains(m);
        if (c || a || COLORED.contains(m)) l.add("color");
        if (c || a || SIZED.contains(m)) l.add("size");
        if (a || m.endsWith("Wings") || Arrays.asList("PulseRings", "Ghosts", "TargetEffect", "Helix", "JumpCircle", "KnifeSpin").contains(m)) l.add("speed");
        if (a || m.equals("Breadcrumbs") || VANILLA.contains(m)) l.add("count");
        if (m.equals("BlockOverlay") || m.equals("AccentGlow") || m.equals("MotionBlur")) l.add("alpha");
        if (m.equals("CullMobs")) l.add("distance");
        if (MOVABLE.contains(m)) {
            l.add("x");
            l.add("y");
            l.add("zoom");
        }
        return l;
    }

    public static int def(String s) {
        return s.equals("size") || s.equals("speed") || s.equals("count") || s.equals("alpha") || s.equals("zoom") ? 100 : s.equals("distance") ? 32 : 0;
    }

    public static int get(String m, String s) {
        return config.get("settings", m + "." + s, def(s)).getInt();
    }

    public static void set(String m, String s, int v) {
        config.get("settings", m + "." + s, def(s)).set(v);
    }

    public static void save() {
        config.save();
    }

    public static float pct(String m, String s) {
        return get(m, s) / 100f;
    }

    public static int color(String m, int standard) {
        int n = get(m, "color");
        if (n <= 0 || n > 9) return standard & 0xFFFFFF;
        if (n == 9) return java.awt.Color.HSBtoRGB(System.currentTimeMillis() % 4000 / 4000f, 0.7f, 1f) & 0xFFFFFF;
        return PALETTE[n];
    }

    /** Обычное место элемента: x, y, ширина, высота. */
    public static float[] box(String m, int w, int h) {
        if (m.equals("Watermark")) return new float[]{w / 2 - 80, 5, 160, 22};
        if (m.equals("Info")) return new float[]{5, h - 12, 190, 10};
        if (m.equals("Keystrokes")) return new float[]{5, 25, 64, 86};
        if (m.equals("ArmorHUD")) return new float[]{w - 22, h / 2 - 36, 18, 72};
        if (m.equals("Compass")) return new float[]{w / 2 - 91, 33, 182, 15};
        if (m.equals("FpsGraph")) return new float[]{w - 126, h - 72, 122, 42};
        if (m.equals("InventoryHUD")) return new float[]{w - 170, h - 132, 166, 56};
        if (m.equals("Notifications")) return new float[]{w - 130, h - 40, 126, 18};
        if (m.equals("TargetHUD")) return new float[]{w / 2 + 14, h / 2 + 12, 140, 44};
        if (m.equals("HeldItem")) return new float[]{w / 2 - 60, h - 68, 120, 10};
        if (m.equals("BlockCounter")) return new float[]{w / 2 + 12, h / 2 - 4, 70, 10};
        if (m.equals("HudGirl")) return new float[]{w - 52, h - 76, 48, 72};
        if (m.equals("Combo")) return new float[]{w / 2 + 12, h / 2 - 16, 60, 10};
        if (m.equals("HitDistance")) return new float[]{w / 2 - 50, h / 2 - 16, 40, 10};
        if (m.equals("Stopwatch")) return new float[]{w / 2 - 20, h - 80, 45, 10};
        if (m.equals("DeathCoords")) return new float[]{5, h - 24, 120, 10};
        if (m.equals("ModList")) return new float[]{w - 85, h / 2 + 46, 80, h / 2 - 50};
        if (m.equals("RightList")) return new float[]{w - 85, 5, 80, 40};
        return new float[]{5, 118, 100, 50};
    }

    public static void push(String m) {
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
        float[] b = box(m, sr.getScaledWidth(), sr.getScaledHeight());
        float z = pct(m, "zoom");
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(get(m, "x") + b[0], get(m, "y") + b[1], 0);
        net.minecraft.client.renderer.GlStateManager.scale(z, z, 1);
        net.minecraft.client.renderer.GlStateManager.translate(-b[0], -b[1], 0);
    }

    public static int gift(String key, int standard) {
        return config.get("gifts", key, standard).getInt();
    }

    public static void setGift(String key, int value) {
        config.get("gifts", key, 0).set(value);
    }

    public static boolean on(String name) {
        if (Gifts.locked(name)) return false;
        return config.get("modules", name, DEFAULT_ON.contains(name)).getBoolean();
    }

    public static void toggle(String name) {
        // это не переключатели, а кнопки, открывающие окно
        if (Studio.SCREENS.contains(name)) {
            Studio.open = name;
            return;
        }
        if (name.equals("FreeCam") && !on(name) && !FreeCam.allowed()) {
            Extra.note("FreeCam работает только в своём мире!", false);
            return;
        }
        if (Gifts.locked(name)) {
            Extra.note(WaterGui.label(name) + " лежит в подарке и пока", false);
            return;
        }
        config.get("modules", name, DEFAULT_ON.contains(name)).set(!on(name));
        // звук удара всегда один
        if (HitFx.SOUNDS.contains(name) && on(name)) {
            for (String other : HitFx.SOUNDS) if (!other.equals(name)) config.get("modules", other, false).set(false);
            HitFx.preview(name);
        }
        config.save();
        Extra.note(name, on(name));
    }

    public static boolean water() {
        return choice(6) == 0 || choice(6) >= 4;
    }

    public static int choice(int i) {
        int v = config.get("choices", CHOICE_KEYS[i], i == 3 ? 1 : 0).getInt();
        return v >= 0 && v < CHOICES[i].length ? v : 0;
    }

    public static void choose(int i, int v) {
        config.get("choices", CHOICE_KEYS[i], 0).set(v);
        config.save();
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        config = new Configuration(event.getSuggestedConfigurationFile());
        config.load();
        config.get("modules", "FreeCam", false).set(false);
        if (!config.hasKey("gifts", "buddy")) {
            config.get("modules", "Buddy", false).set(true);
            setGift("buddy", 1);
            config.save();
        }
        if (!config.hasKey("gifts", "newyear2027")) {
            choose(7, 12);
            choose(8, 8);
            setGift("newyear2027", 1);
            config.save();
        }
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ClientRegistry.registerKeyBinding(ZOOM);
        ClientRegistry.registerKeyBinding(MENU);
        MinecraftForge.EVENT_BUS.register(new Hud());
        MinecraftForge.EVENT_BUS.register(new Modules());
        MinecraftForge.EVENT_BUS.register(new World3d());
        MinecraftForge.EVENT_BUS.register(new Cosmetics());
        MinecraftForge.EVENT_BUS.register(new Extra());
        MinecraftForge.EVENT_BUS.register(new Sky());
        MinecraftForge.EVENT_BUS.register(new More());
        MinecraftForge.EVENT_BUS.register(new Effects());
        MinecraftForge.EVENT_BUS.register(new Blur());
        MinecraftForge.EVENT_BUS.register(new Phone());
        MinecraftForge.EVENT_BUS.register(new Utility());
        MinecraftForge.EVENT_BUS.register(new Gifts());
        MinecraftForge.EVENT_BUS.register(new Festive());
        MinecraftForge.EVENT_BUS.register(new HitFx());
        MinecraftForge.EVENT_BUS.register(new SoulFx());
        MinecraftForge.EVENT_BUS.register(new Music());
        MinecraftForge.EVENT_BUS.register(new FreeCam());
        MinecraftForge.EVENT_BUS.register(new Studio());
        MinecraftForge.EVENT_BUS.register(new Pills());
        MinecraftForge.EVENT_BUS.register(new Knife());
        Buddy buddy = new Buddy();
        MinecraftForge.EVENT_BUS.register(buddy);
        net.minecraftforge.client.ClientCommandHandler.instance.registerCommand(buddy);
        MinecraftForge.EVENT_BUS.register(new MainMenu.Opener());
    }
}
