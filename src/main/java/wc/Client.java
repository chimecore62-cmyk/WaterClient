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

    public static final String[] TABS = {"HUD", "Visual", "World", "Move", "FPS", "Cosmetic", "Wings", "Winter", "Extra", "Items"};
    public static final String[][] MODULES = {
            {"Watermark", "Info", "Keystrokes", "ArmorHUD", "Ping", "Clock", "Speed", "Potions", "TargetHUD", "Biome", "Day",
                    "Memory", "Server", "Durability", "LookingAt", "Light", "Arrows", "Saturation", "Session", "LowHealth", "ModList", "HudGirl",
                    "Compass", "Notifications", "FpsGraph", "HeldItem", "BlockCounter", "InventoryHUD"},
            {"FullBright", "Crosshair", "NoFire", "NoFog", "Trail", "JumpCircle", "HitEffect", "TargetEffect", "HitWave", "KillWave", "Prediction", "NoBob",
                    "BlockOverlay", "DamageNumbers", "HitSound", "KillSound", "KillLightning", "KillBeam", "Ghosts", "Circle", "PulseRings",
                    "Breadcrumbs", "DotCrosshair", "CircleCrosshair", "HurtFlash", "LowHpGlow", "AccentGlow", "Cinematic"},
            {"NoRain", "WetWorld", "MistFog", "Fireflies", "Sakura", "StarDust", "Bubbles", "Embers"},
            {"ToggleSprint", "ToggleSneak", "AutoWalk", "AutoSwim"},
            {"MaxFPS", "FastGraphics", "NoClouds", "FewParticles", "NoShadows", "NoSmoothLight", "Distance6", "NoVsync", "CullMobs", "NoNameTags"},
            {"AngelWings", "DemonWings", "AuroraWings", "Halo", "ChinaHat", "Horns", "Tail", "Cape", "Aura", "Hearts", "Notes", "Flames", "Souls", "Portal", "Enchant", "Snow"},
            {"ButterflyWings", "FlameWings", "CrystalWings", "FairyWings", "NeonWings", "RainbowCape", "FireCape", "GalaxyCape", "IceCape",
                    "CatEars", "BunnyEars", "Crown", "Orbit", "Katana", "Backpack", "DoubleHalo"},
            {"Snowfall", "SnowTrail", "FrostScreen", "SantaHat", "Scarf", "Garland", "IceCrown"},
            {"TopHat", "WizardHat", "CowboyHat", "MushroomHat", "Headphones", "Glasses", "Antennae", "Unicorn", "ClownNose"},
            {"Jetpack", "Shield", "Swords", "Quiver", "Saturn", "Balloon", "PetCube", "PetGhost", "OrbitSwords"}};
    private static final List<String> DEFAULT_ON = Arrays.asList("Watermark", "Info", "Keystrokes", "ArmorHUD", "Ping",
            "TargetHUD", "Notifications", "FullBright", "ToggleSprint", "MaxFPS");

    // переключатели с несколькими вариантами
    public static final String[][] CHOICES = {
            {"Без цвета", "Розовый", "Синий", "Фиолет", "Тёплый", "Изумруд"},
            {"Своё время: нет", "Утро", "Полдень", "Закат", "Ночь", "Полночь"},
            {"Без обоев", "Снегопад", "Звёзды", "Волны", "Сияние обои"},
            {"Без девочки", "Юки", "Хана", "Сора", "Ноэль"},
            {"Цвет: аква", "Цвет: роза", "Цвет: фиолет", "Цвет: огонь", "Цвет: изумруд", "Цвет: радуга"},
            {"Небо: обычное", "Сакура", "Комета", "Сияние", "Лето", "Зимнее утро", "Туманность"},
            {"GUI: окно", "GUI: боковая", "GUI: колонки"}};
    public static final String[] CHOICE_KEYS = {"tint", "time", "wallpaper", "girl", "accent", "sky", "layout"};

    private static Configuration config;

    public static boolean on(String name) {
        return config.get("modules", name, DEFAULT_ON.contains(name)).getBoolean();
    }

    public static void toggle(String name) {
        config.get("modules", name, DEFAULT_ON.contains(name)).set(!on(name));
        config.save();
        Extra.note(name, on(name));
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
    }
}
