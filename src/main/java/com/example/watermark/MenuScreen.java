package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.common.ForgeConfigSpec.BooleanValue;

public class MenuScreen extends Screen {
    public MenuScreen() {
        super(new StringTextComponent("WaterClient"));
    }

    @Override
    protected void init() {
        String[] names = {"Rainbow", "Info", "Keystrokes", "ArmorHUD", "FullBright", "ToggleSprint",
                "Ping", "Clock", "Speed", "Potions", "TargetHUD", "Crosshair", "NoRain"};
        BooleanValue[] values = {WatermarkConfig.RAINBOW, WatermarkConfig.INFO, WatermarkConfig.KEYSTROKES,
                WatermarkConfig.ARMOR, WatermarkConfig.FULLBRIGHT, WatermarkConfig.SPRINT, WatermarkConfig.PING,
                WatermarkConfig.CLOCK, WatermarkConfig.SPEED, WatermarkConfig.POTIONS, WatermarkConfig.TARGET,
                WatermarkConfig.CROSSHAIR, WatermarkConfig.NORAIN};
        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            BooleanValue value = values[i];
            int x = width / 2 - 154 + (i % 2) * 158;
            int y = 30 + (i / 2) * 22;
            addButton(new Button(x, y, 150, 20, label(name, value.get()), button -> {
                value.set(!value.get());
                value.save();
                button.setMessage(label(name, value.get()));
            }));
        }
    }

    private static StringTextComponent label(String name, boolean on) {
        return new StringTextComponent(name + (on ? ": \u00a7aON" : ": \u00a7cOFF"));
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        renderBackground(ms);
        drawCenteredString(ms, font, "WaterClient", width / 2, 12, 0x55FFFF);
        super.render(ms, mouseX, mouseY, partialTicks);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
