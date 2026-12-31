package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.Session;
import org.lwjgl.input.Keyboard;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Оффлайн-ники: одиночная игра и пиратские серверы. Паролей и токенов тут нет. */
public class Accounts extends GuiScreen {
    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static Session original;
    private final GuiScreen parent;
    private final List<String> names = new ArrayList<String>();
    private GuiTextField input;
    private String status = "";
    private int page;

    public Accounts(GuiScreen parent) {
        this.parent = parent;
    }

    private File file() {
        return new File(mc.mcDataDir, "config/waterclient_accounts.txt");
    }

    private void load() {
        names.clear();
        try {
            if (file().isFile()) {
                for (String s : Files.readAllLines(file().toPath(), UTF8)) if (valid(s)) names.add(s);
            }
        } catch (IOException e) {
            status = "Не удалось прочитать список";
        }
    }

    private void save() {
        try {
            file().getParentFile().mkdirs();
            Files.write(file().toPath(), names, UTF8);
        } catch (IOException e) {
            status = "Не удалось сохранить";
        }
    }

    private static boolean valid(String s) {
        return s.matches("[A-Za-z0-9_]{3,16}");
    }

    private void login(Session session) {
        try {
            if (original == null) original = mc.getSession();
            for (Field f : Minecraft.class.getDeclaredFields()) {
                if (f.getType() == Session.class) {
                    f.setAccessible(true);
                    f.set(mc, session);
                    status = "Выбран ник: " + session.getUsername();
                    return;
                }
            }
            status = "Не получилось сменить ник";
        } catch (IllegalAccessException e) {
            status = "Не получилось сменить ник";
        }
    }

    private void login(String name) {
        String id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(UTF8)).toString().replace("-", "");
        login(new Session(name, id, "0", "legacy"));
    }

    private int rows() {
        return Math.max(1, (height - 130) / 22);
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        load();
        rebuild();
    }

    private void rebuild() {
        String typed = input == null ? "" : input.getText();
        buttonList.clear();
        input = new GuiTextField(0, fontRendererObj, width / 2 - 100, 32, 130, 18);
        input.setMaxStringLength(16);
        input.setText(typed);
        input.setFocused(true);
        buttonList.add(new GuiButton(1, width / 2 + 35, 31, 65, 20, "Добавить"));
        int rows = rows();
        page = Math.max(0, Math.min(page, (names.size() - 1) / rows));
        for (int i = 0; i < rows && page * rows + i < names.size(); i++) {
            int n = page * rows + i, y = 56 + i * 22;
            buttonList.add(new GuiButton(100 + n, width / 2 - 100, y, 176, 20, names.get(n)));
            buttonList.add(new GuiButton(1000 + n, width / 2 + 80, y, 20, 20, "x"));
        }
        if (names.size() > rows) {
            buttonList.add(new GuiButton(2, width / 2 - 128, 56, 24, 20, "<"));
            buttonList.add(new GuiButton(3, width / 2 + 104, 56, 24, 20, ">"));
        }
        buttonList.add(new GuiButton(4, width / 2 - 100, height - 50, 98, 20, "Случайный ник"));
        buttonList.add(new GuiButton(5, width / 2 + 2, height - 50, 98, 20, "Мой аккаунт"));
        buttonList.add(new GuiButton(6, width / 2 - 100, height - 26, 200, 20, "Назад"));
    }

    @Override
    protected void actionPerformed(GuiButton b) {
        if (b.id == 1) {
            String name = input.getText().trim();
            if (!valid(name)) {
                status = "Ник: 3-16 латинских букв, цифр или _";
                return;
            }
            if (!names.contains(name)) names.add(name);
            save();
            input.setText("");
        } else if (b.id == 2) {
            page--;
        } else if (b.id == 3) {
            page++;
        } else if (b.id == 4) {
            String[] a = {"Water", "Frost", "Neon", "Shadow", "Pixel", "Storm"};
            Random r = new Random();
            input.setText(a[r.nextInt(a.length)] + "_" + (1000 + r.nextInt(9000)));
        } else if (b.id == 5) {
            if (original != null) login(original);
        } else if (b.id == 6) {
            mc.displayGuiScreen(parent);
            return;
        } else if (b.id >= 1000) {
            names.remove(b.id - 1000);
            save();
        } else if (b.id >= 100) {
            login(names.get(b.id - 100));
        }
        rebuild();
    }

    @Override
    protected void keyTyped(char c, int key) throws IOException {
        if (key == Keyboard.KEY_ESCAPE) mc.displayGuiScreen(parent);
        else input.textboxKeyTyped(c, key);
    }

    @Override
    protected void mouseClicked(int x, int y, int button) throws IOException {
        input.mouseClicked(x, y, button);
        super.mouseClicked(x, y, button);
    }

    @Override
    public void drawScreen(int mx, int my, float pt) {
        drawGradientRect(0, 0, width, height, 0xFF0B1020, 0xFF1D3A5C);
        drawCenteredString(fontRendererObj, "Аккаунты (оффлайн) - сейчас: " + mc.getSession().getUsername(), width / 2, 14, 0x55E0FF);
        input.drawTextBox();
        drawCenteredString(fontRendererObj, status, width / 2, height - 64, 0xFFFF80);
        super.drawScreen(mx, my, pt);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }
}
