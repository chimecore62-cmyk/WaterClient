package myclient;

import com.mojang.blaze3d.matrix.MatrixStack;

/** Базовый модуль. Замени на свой, если в клиенте уже есть такой класс. */
public abstract class Module {
    public final String name, category;
    private boolean enabled = true;

    protected Module(String name, String category) {
        this.name = name;
        this.category = category;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean value) {
        if (enabled == value) return;
        enabled = value;
        if (!value) onDisable();
    }

    public void onDisable() {
    }

    public void onTick() {
    }

    public void onRenderHud(MatrixStack ms, int width, int height) {
    }

    public void onRenderWorld(MatrixStack ms) {
    }
}
