package com.example.watermark;

import com.google.gson.Gson;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.Session;
import net.minecraft.util.text.StringTextComponent;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** Оффлайн-ники: работают только в одиночной игре и на пиратских серверах. Паролей и токенов нет. */
public class AltManagerScreen extends Screen {
    private static Session original;
    private final Screen parent;
    private final List<String> names = new ArrayList<>();
    private TextFieldWidget input;
    private String status = "";
    private int page = 0;

    public AltManagerScreen(Screen parent) {
        super(new StringTextComponent("Аккаунты"));
        this.parent = parent;
    }

    private static File file() {
        return new File(Minecraft.getInstance().gameDirectory, "config/waterclient_alts.json");
    }

    private void load() {
        names.clear();
        try {
            if (!file().isFile()) return;
            String[] saved = new Gson().fromJson(new String(Files.readAllBytes(file().toPath()), StandardCharsets.UTF_8), String[].class);
            if (saved != null) names.addAll(Arrays.asList(saved));
        } catch (IOException | RuntimeException e) {
            status = "Не удалось прочитать список";
        }
    }

    private void save() {
        try {
            file().getParentFile().mkdirs();
            Files.write(file().toPath(), new Gson().toJson(names).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            status = "Не удалось сохранить";
        }
    }

    private static void setSession(Session session) throws ReflectiveOperationException {
        Minecraft mc = Minecraft.getInstance();
        if (original == null) original = mc.getUser();
        for (Field field : Minecraft.class.getDeclaredFields()) {
            if (field.getType() == Session.class) {
                field.setAccessible(true);
                field.set(mc, session);
                return;
            }
        }
        throw new NoSuchFieldException("session");
    }

    private void login(Session session) {
        try {
            setSession(session);
            status = "Выбран ник: " + session.getName();
        } catch (ReflectiveOperationException e) {
            status = "Не получилось сменить ник";
        }
    }

    private void login(String name) {
        String id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)).toString().replace("-", "");
        login(new Session(name, id, "0", "legacy"));
    }

    @Override
    protected void init() {
        load();
        rebuild();
    }

    private void rebuild() {
        String typed = input == null ? "" : input.getValue();
        buttons.clear();
        children.clear();
        input = new TextFieldWidget(font, width / 2 - 100, 34, 140, 20, new StringTextComponent("Ник"));
        input.setMaxLength(16);
        input.setValue(typed);
        children.add(input);
        addButton(new Button(width / 2 + 45, 34, 55, 20, new StringTextComponent("Добавить"), b -> {
            String name = input.getValue().trim();
            if (!name.matches("[A-Za-z0-9_]{3,16}")) {
                status = "Ник: 3-16 латинских букв, цифр или _";
                return;
            }
            if (!names.contains(name)) names.add(name);
            save();
            input.setValue("");
            rebuild();
        }));
        int rows = Math.max(1, (height - 124) / 22);
        page = Math.max(0, Math.min(page, (names.size() - 1) / rows));
        for (int i = 0; i < rows && page * rows + i < names.size(); i++) {
            String name = names.get(page * rows + i);
            int y = 62 + i * 22;
            addButton(new Button(width / 2 - 100, y, 176, 20, new StringTextComponent(name), b -> login(name)));
            addButton(new Button(width / 2 + 80, y, 20, 20, new StringTextComponent("x"), b -> {
                names.remove(name);
                save();
                rebuild();
            }));
        }
        if (names.size() > rows) {
            addButton(new Button(width / 2 - 130, 62, 24, 20, new StringTextComponent("<"), b -> { page--; rebuild(); }));
            addButton(new Button(width / 2 + 106, 62, 24, 20, new StringTextComponent(">"), b -> { page++; rebuild(); }));
        }
        addButton(new Button(width / 2 - 100, height - 28, 98, 20, new StringTextComponent("Мой аккаунт"), b -> {
            if (original != null) login(original);
        }));
        addButton(new Button(width / 2 + 2, height - 28, 98, 20, new StringTextComponent("Назад"), b -> minecraft.setScreen(parent)));
    }

    @Override
    public void render(MatrixStack ms, int mouseX, int mouseY, float partialTicks) {
        fillGradient(ms, 0, 0, width, height, 0xFF0B1020, 0xFF1D3A5C);
        drawCenteredString(ms, font, "Аккаунты (оффлайн)", width / 2, 14, 0x55E0FF);
        input.render(ms, mouseX, mouseY, partialTicks);
        drawCenteredString(ms, font, status, width / 2, height - 42, 0xFFFF80);
        super.render(ms, mouseX, mouseY, partialTicks);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
