package com.example.watermark;

import net.minecraftforge.common.ForgeConfigSpec;

public class WatermarkConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> TEXT;
    public static final ForgeConfigSpec.IntValue X;
    public static final ForgeConfigSpec.IntValue Y;
    public static final ForgeConfigSpec.BooleanValue RAINBOW;
    public static final ForgeConfigSpec.BooleanValue INFO, KEYSTROKES, ARMOR, FULLBRIGHT;
    public static final ForgeConfigSpec.BooleanValue SPRINT, PING, CLOCK, SPEED, POTIONS, TARGET, CROSSHAIR, NORAIN;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("watermark");
        TEXT = b.comment("Watermark text").define("text", "WaterClient");
        X = b.comment("Offset from the left").defineInRange("x", 5, 0, 10000);
        Y = b.comment("Offset from the top").defineInRange("y", 5, 0, 10000);
        RAINBOW = b.comment("Rainbow color").define("rainbow", true);
        b.pop();
        b.push("modules");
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
        b.pop();
        SPEC = b.build();
    }
}
