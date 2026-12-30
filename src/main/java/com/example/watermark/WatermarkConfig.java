package com.example.watermark;

import net.minecraftforge.common.ForgeConfigSpec;

public class WatermarkConfig {
    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.ConfigValue<String> TEXT;
    public static final ForgeConfigSpec.IntValue X;
    public static final ForgeConfigSpec.IntValue Y;
    public static final ForgeConfigSpec.BooleanValue RAINBOW;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();
        b.push("watermark");
        TEXT = b.comment("Watermark text").define("text", "My Watermark");
        X = b.comment("Offset from the left").defineInRange("x", 5, 0, 10000);
        Y = b.comment("Offset from the top").defineInRange("y", 5, 0, 10000);
        RAINBOW = b.comment("Rainbow color").define("rainbow", true);
        b.pop();
        SPEC = b.build();
    }
}
