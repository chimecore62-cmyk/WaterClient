package com.example.watermark;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.*;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Главное меню с анимированным фоном. */
public class ClientMainMenu extends Screen {
    private static final String[] BUTTONS = {"Одиночная игра", "Сетевая игра", "Аккаунты", "Настройки", "Выход"};
    private final float[] glow = new float[BUTTONS.length];
    private long last = System.currentTimeMillis();

    @Mod.EventBusSubscriber(modid = WatermarkMod.MOD_ID, value = Dist.CLIENT)
    public static class Opener {
        @SubscribeEvent
        public static void onOpen(GuiOpenEvent event) {
            if (event.getGui() != null && event.getGui().getClass() == MainMenuScreen.class && WatermarkConfig.MAINMENU.get()) {
                event.setGui(new ClientMainMenu());
            }
        }
    }

    public ClientMainMenu() {
        super(new StringTextComponent("WaterClient"));
    }

    private int top() {
        return Math.max(60, height / 2 - 50);
    }

    private int step() {
        return Math.min(28, (height - top() - 16) / BUTTONS.length);
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        long now = System.currentTimeMillis();
        float delta = Math.min(1, (now - last) / 120f);
        last = now;
        double t = now % 1000000L / 1000.0;
        fillGradient(ms, 0, 0, width, height, 0xFF0B1020, 0xFF1D3A5C);
        for (int i = 0; i < 60; i++) {
            int x = (int) ((i * 97 + Math.sin(t * 0.5 + i) * 20 + width) % width);
            int y = (int) (height - (i * 53 + t * (8 + i % 5 * 4)) % (height + 10));
            fill(ms, x, y, x + 2, y + 2, i % 2 == 0 ? 0x8035D6F0 : 0x80A855F7);
        }
        for (int layer = 0; layer < 3; layer++) {
            for (int x = 0; x < width; x += 4) {
                int y = (int) (height * (0.75 + layer * 0.07) + Math.sin(x / 45.0 + t * (0.8 + layer * 0.3) + layer * 2) * 10);
                fill(ms, x, y, x + 4, height, layer % 2 == 0 ? 0x2835D6F0 : 0x28A855F7);
            }
        }

        ms.pushPose();
        ms.translate(width / 2.0, top() - 36, 0);
        ms.scale(2.5f, 2.5f, 1);
        drawCenteredString(ms, font, "WaterClient", 0, 0, 0x55E0FF);
        ms.popPose();

        int step = step(), h = step - 5;
        for (int i = 0; i < BUTTONS.length; i++) {
            int y = top() + i * step, x = width / 2 - 90;
            boolean over = mouseX >= x && mouseX < x + 180 && mouseY >= y && mouseY < y + h;
            glow[i] += ((over ? 1 : 0) - glow[i]) * delta;
            int grow = (int) (glow[i] * 6);
            fill(ms, x - grow, y, x + 180 + grow, y + h, 0x70101828);
            fill(ms, x - grow, y, x + 180 + grow, y + h, (int) (glow[i] * 140) << 24 | 0x35A0E0);
            fill(ms, x - grow, y, x - grow + 2, y + h, 0xFF35D6F0);
            drawCenteredString(ms, font, BUTTONS[i], width / 2, y + (h - 8) / 2, 0xFFFFFF);
        }
        drawString(ms, font, "Игрок: " + minecraft.getUser().getName(), 4, height - 12, 0x90FFFFFF);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int step = step();
        for (int i = 0; button == 0 && i < BUTTONS.length; i++) {
            int y = top() + i * step;
            if (mouseX < width / 2 - 90 || mouseX >= width / 2 + 90 || mouseY < y || mouseY >= y + step - 5) continue;
            if (i == 0) minecraft.setScreen(new WorldSelectionScreen(this));
            else if (i == 1) minecraft.setScreen(new MultiplayerScreen(this));
            else if (i == 2) minecraft.setScreen(new AltManagerScreen(this));
            else if (i == 3) minecraft.setScreen(new OptionsScreen(this, minecraft.options));
            else minecraft.stop();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }
}
