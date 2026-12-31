package com.example.watermark;

import net.minecraftforge.common.ForgeConfigSpec;

public class WatermarkConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> TEXT;
    public static final ForgeConfigSpec.IntValue X;
    public static final ForgeConfigSpec.IntValue Y;
    public static final ForgeConfigSpec.BooleanValue RAINBOW;
    public static final ForgeConfigSpec.BooleanValue MAXFPS, LITEMENU, ULTRA, MAINMENU, INFO, KEYSTROKES, ARMOR, FULLBRIGHT;
    public static final ForgeConfigSpec.BooleanValue SPRINT, PING, CLOCK, SPEED, POTIONS, TARGET, CROSSHAIR, NORAIN;

    public static final ForgeConfigSpec.BooleanValue TRAIL, JUMPCIRCLE, NIGHT, NOFOG, LOWFIRE;
    public static final ForgeConfigSpec.BooleanValue SNEAK, AUTOWALK, AUTOJUMP, AUTOSWIM;

    public static final ForgeConfigSpec.IntValue STYLE, LAYOUT, SKY, GIRL;
    public static final String[] WINTER = {"Snowfall", "SnowTrail", "FrostScreen", "SantaHat", "Scarf", "Garland", "IceCrown"};

    public static final ForgeConfigSpec.IntValue TINT, TIME, WALL;
    public static final String[] WORLD = {"WetWorld", "MistFog", "Prediction", "HitWave", "KillWave"};
    public static final String[] COSMETIC2 = {"ButterflyWings", "FlameWings", "CrystalWings", "FairyWings", "NeonWings",
            "RainbowCape", "FireCape", "GalaxyCape", "IceCape", "CatEars", "BunnyEars", "Crown", "Orbit", "Katana", "Backpack", "DoubleHalo"};

    public static final java.util.Map<String, ForgeConfigSpec.BooleanValue> EXTRA = new java.util.HashMap<>();
    public static final String[] HUD2 = {"Biome", "Day", "Memory", "Server", "Durability", "LookingAt", "Light", "Arrows", "Totems", "Saturation", "Session",
            "ModList", "Nametags", "GameTime", "Facing", "NetherCoords", "Entities", "LowHealth", "ToolWarn", "HitEffect"};
    public static final String[] FPS = {"FastGraphics", "NoClouds", "FewParticles", "NoShadows", "NoSmoothLight", "NoBiomeBlend", "NearEntities", "Distance6", "NoVsync", "CullMobs", "NoNameTags"};
    public static final String[] COSMETIC = {"AngelWings", "DemonWings", "AuroraWings", "Halo", "ChinaHat", "Horns", "Tail", "Cape", "Aura", "Hearts", "Notes", "Flames", "Souls", "Portal", "Enchant", "Snow", "TargetEffect", "DeathEffect"};

    // тяжёлые эффекты, которые UltraFPS временно выключает
    private static final java.util.List<String> HEAVY = java.util.Arrays.asList("Snowfall", "SnowTrail", "FrostScreen", "WetWorld",
            "MistFog", "Hearts", "Notes", "Flames", "Souls", "Portal", "Enchant", "Snow", "HudGirl");

    public static boolean on(String name) {
        if (ULTRA.get() && HEAVY.contains(name)) return false;
        return EXTRA.get(name).get();
    }

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("watermark");
        TEXT = b.comment("Watermark text").define("text", "WaterClient");
        X = b.comment("Offset from the left").defineInRange("x", 5, 0, 10000);
        Y = b.comment("Offset from the top").defineInRange("y", 5, 0, 10000);
        RAINBOW = b.comment("Rainbow color").define("rainbow", true);
        b.pop();
        b.push("modules");
        MAXFPS = b.define("maxFps", true);
        LITEMENU = b.define("liteMenu", true);
        ULTRA = b.define("ultraFps", true);
        MAINMENU = b.define("customMainMenu", true);
        INFO = b.define("fpsAndCoords", true);
        KEYSTROKES = b.define("keystrokesAndCps", true);
        ARMOR = b.define("armorHud", true);
        FULLBRIGHT = b.define("fullBright", true);
        SPRINT = b.define("toggleSprint", true);
        PING = b.define("ping", true);
        CLOCK = b.define("clock", true);
        SPEED = b.define("speed", true);
        POTIONS = b.define("potions", true);
        TARGET = b.define("targetHud", true);
        CROSSHAIR = b.define("customCrosshair", false);
        NORAIN = b.define("noRain", false);
        TRAIL = b.define("trail", false);
        JUMPCIRCLE = b.define("jumpCircle", false);
        NIGHT = b.define("nightSky", false);
        NOFOG = b.define("noFog", false);
        LOWFIRE = b.define("noFireOverlay", false);
        SNEAK = b.define("toggleSneak", false);
        AUTOWALK = b.define("autoWalk", false);
        AUTOJUMP = b.define("autoJump", false);
        AUTOSWIM = b.define("autoSwim", false);
        b.pop();
        b.push("extra");
        for (String[] group : new String[][]{HUD2, FPS, COSMETIC, COSMETIC2, WORLD, WINTER, {"NoBob", "HudGirl"}}) {
            for (String name : group) EXTRA.put(name, b.define(name, false));
        }
        b.pop();
        SKY = b.defineInRange("animeSky", 0, 0, 6);
        GIRL = b.defineInRange("animeGirl", 1, 0, 5);
        TINT = b.defineInRange("worldColor", 0, 0, 5);
        TIME = b.defineInRange("worldTime", 0, 0, 5);
        WALL = b.defineInRange("wallpaper", 1, 0, 4);
        b.push("glass");
        STYLE = b.defineInRange("style", 0, 0, 9);
        LAYOUT = b.defineInRange("layout", 0, 0, 2);
        b.pop();
        SPEC = b.build();
    }
}
