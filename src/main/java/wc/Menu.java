package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.text.StringTextComponent;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Меню: боковая панель, поиск и карточки в две колонки. */
public class Menu extends Screen {
    private static final float W = 690, H = 500;
    private static final String[] ICONS = {"×", "◎", "▣", "✦", "►", "⚙", "♦", "☰", "♫", "♥", "■"};
    private static int tab = Module.HUD;
    private final Screen parent;
    private String search = "";
    private float scroll, k, left, top, pressY, lastY;
    private boolean dragged;
    private Module opened;
    private boolean typing;
    private float bottom;
    private static final String[] RU = {"йцукенгшщзхъ", "фывапролджэё", "ячсмитьбю"}, EN = {"qwertyuiop", "asdfghjkl", "zxcvbnm"};
    private static boolean latin;
    private final long born = System.currentTimeMillis();

    public Menu(Screen parent) {
        super(new StringTextComponent("WaterClient"));
        this.parent = parent;
    }

    /** Карточка: функция, цвет темы или действие. */
    private static class Card {
        String name, hint, icon;
        boolean on, header;
        float x, y;
        Runnable click, settings;
    }

    private static boolean english() {
        return Config.get("lang", 0) == 1;
    }

    private static String tr(String ru, String en) {
        return english() ? en : ru;
    }

    private List<Card> cards() {
        List<Card> out = new ArrayList<>();
        String find = plain(search.trim());
        if (!find.isEmpty()) {
            for (Module m : Module.ALL) {
                if (plain(m.id + " " + m.ru + " " + m.en + " " + Module.TABS[m.tab]).contains(find)) add(out, m);
            }
            layout(out);
            return out;
        }
        if (tab == Module.THEME) {
            header(out, tr("Цвет клиента", "Client color"));
            for (int i = 0; i < Gfx.THEME_NAMES.length; i++) {
                int n = i;
                Card c = card(out, Gfx.THEME_NAMES[i], tr("Цвет клиента", "Client color"), "✦");
                c.on = Config.get("theme", 0) == i;
                c.click = () -> Config.set("theme", n);
            }
        } else if (tab == Module.MUSIC) {
            card(out, tr("Открыть плеер", "Open player"), tr("Песни, перемотка, текст", "Songs, seeking, lyrics"), "►")
                    .click = () -> minecraft.setScreen(new PlayerScreen(this));
        } else if (tab == Module.COMBAT) {
            card(out, tr("Свои звуки ударов", "Own hit sounds"), tr("hit и kill из Download", "hit and kill from Download"), "♪").click = () -> {
                int found = Sounds.reload();
                if (found == 0) {
                    Extras.note("Нет файлов hit или kill", false);
                    return;
                }
                if (!Module.HIT_SOUNDS.on()) Module.HIT_SOUNDS.toggle();
                Extras.note("Звуков загружено: " + found, true);
                Effects.hitSound();
            };
            card(out, tr("Проверить эффект", "Test effect"), tr("Килл-эффект перед тобой", "Kill effect in front of you"), "►").click = () -> {
                if (minecraft.player == null) return;
                double yaw = Math.toRadians(minecraft.player.yRot);
                Effects.kill(minecraft.player.getX() - Math.sin(yaw) * 4, minecraft.player.getY(), minecraft.player.getZ() + Math.cos(yaw) * 4, 1.8);
                onClose();
            };
        } else if (tab == Module.HUD) {
            card(out, tr("Переместить HUD", "Move HUD"), tr("Перетащи элементы пальцем", "Drag elements"), "✦").click = () -> minecraft.setScreen(new HudEditor(this));
        } else if (tab == Module.VISUALS) {
            card(out, tr("Следующее небо", "Next sky"), Module.SKY_KIND.values[Module.SKY_KIND.get()], "◎").click = () -> {
                if (Module.SKY.on()) Module.SKY_KIND.next();
                else Module.SKY.toggle();
            };
            card(out, tr("Салют!", "Fireworks!"), tr("Запустить прямо сейчас", "Launch right now"), "✦").click = () -> {
                More.salute();
                onClose();
            };
        } else if (tab == Module.UTILS) {
            card(out, tr("Скопировать координаты", "Copy coordinates"), tr("В буфер обмена", "To clipboard"), "▣").click = () -> {
                if (minecraft.player == null) return;
                minecraft.keyboardHandler.setClipboard((int) Math.floor(minecraft.player.getX()) + " " + (int) Math.floor(minecraft.player.getY())
                        + " " + (int) Math.floor(minecraft.player.getZ()));
                Extras.note("Координаты скопированы", true);
            };
            for (int i = 1; i <= 3; i++) {
                int n = i;
                Card c = card(out, tr("Метка ", "Marker ") + i, Extras.hasPoint(i) ? Extras.point(i, "x") + " " + Extras.point(i, "y") + " " + Extras.point(i, "z")
                        : tr("Поставить там, где стоишь", "Place where you stand"), "♦");
                c.on = Extras.hasPoint(i);
                c.click = () -> Extras.togglePoint(n);
            }
        } else if (tab == Module.COSMETICS) {
            card(out, tr("Загрузить свой скин", "Load own skin"), tr("skin.png из Download", "skin.png from Download"), "♥").click = () -> {
                String problem = Skin.reload();
                if (problem == null) {
                    if (!Module.SKIN.on()) Module.SKIN.toggle();
                    Extras.note("Скин загружен", true);
                } else {
                    Extras.note(problem, false);
                }
            };
            card(out, tr("Эмоции и танцы", "Emotes and dances"), tr("10 движений, кнопка B", "10 moves, B key"), "♫").click = () -> {
                if (minecraft.player != null) minecraft.setScreen(new EmoteScreen());
            };
            card(out, tr("Посмотреть на себя", "Look at yourself"), tr("Камера спереди, F5 вернёт", "Front camera, F5 to return"), "◎").click = () -> {
                minecraft.options.setCameraType(net.minecraft.client.settings.PointOfView.THIRD_PERSON_FRONT);
                onClose();
            };
            card(out, tr("Своя картинка на плащ", "Own cape picture"), tr("cape.png или cape.jpg из Download", "cape.png or cape.jpg from Download"), "■").click = () -> {
                if (Cape.reload()) {
                    Config.set("cape.art", 2);
                    if (!Module.CAPE.on()) Module.CAPE.toggle();
                    Extras.note("Картинка на плаще", true);
                } else {
                    Extras.note("Нет файла cape.png", false);
                }
            };
        } else if (tab == Module.CONFIGS) {
            for (int i = 1; i <= 3; i++) {
                int slot = i;
                card(out, tr("Сохранить ", "Save ") + i, tr("Запомнить настройки в слот", "Store settings in slot"), "▣").click = () -> Config.saveSlot(slot);
                card(out, tr("Загрузить ", "Load ") + i, Config.hasSlot(i) ? tr("Вернуть настройки из слота", "Restore from slot")
                        : tr("Слот пустой", "Slot is empty"), "►").click = () -> Config.loadSlot(slot);
            }
            card(out, tr("Всё красиво", "All visuals"), tr("Включить combat, визуалы и косметику", "Enable combat, visuals, cosmetics"), "✦").click = () -> {
                for (Module m : Module.ALL) {
                    if ((m.tab == Module.COMBAT || m.tab == Module.COSMETICS) && !m.on()) m.toggle();
                }
                for (Module m : new Module[]{Module.BLOCK_BOX, Module.JUMP, Module.TRAIL, Module.AMBIENT, Module.CROSSHAIR}) if (!m.on()) m.toggle();
                if (Module.LITE.on()) Module.LITE.toggle();
            };
            card(out, tr("Максимум FPS", "Max FPS"), tr("Включить оптимизацию и Lite", "Enable optimization and Lite"), "►").click = () -> {
                for (Module m : Module.ALL) if (m.tab == Module.OPT && !m.on()) m.toggle();
            };
            card(out, tr("Сбросить всё", "Reset all"), tr("Вернуть настройки по умолчанию", "Restore defaults"), "×").click = Config::reset;
        }
        Map<String, Module> all = Groups.byId();
        for (String[] group : Groups.TABS[tab]) {
            header(out, group[0]);
            for (int i = 1; i < group.length; i++) {
                Module m = all.get(group[i]);
                if (m != null) add(out, m);
            }
        }
        layout(out);
        return out;
    }

    private static String plain(String s) {
        return s.toLowerCase().replace('ё', 'е');
    }

    private void add(List<Card> out, Module m) {
        Card c = card(out, m.id, tr(m.ru, m.en), m.icon);
        c.on = m.on();
        c.click = m::toggle;
        if (!m.options.isEmpty()) c.settings = () -> opened = m;
    }

    private static void header(List<Card> list, String name) {
        card(list, name, "", "").header = true;
    }

    /** Две колонки; заголовок занимает всю строку. */
    private void layout(List<Card> list) {
        float y = 0;
        int col = 0;
        for (Card c : list) {
            if (c.header) {
                if (col == 1) y += 80;
                col = 0;
                c.x = 218;
                c.y = y;
                y += 24;
            } else {
                c.x = 218 + col * 232;
                c.y = y;
                if (++col == 2) {
                    col = 0;
                    y += 80;
                }
            }
        }
        bottom = y + (col == 1 ? 80 : 0);
    }

    private static Card card(List<Card> list, String name, String hint, String icon) {
        Card c = new Card();
        c.name = name;
        c.hint = hint;
        c.icon = icon;
        list.add(c);
        return c;
    }

    @Override
    public void render(MatrixStack ms, int mx, int my, float pt) {
        float open = Math.min(1, (System.currentTimeMillis() - born) / 160f);
        k = Math.min(width * 0.96f / W, height * 0.96f / H);
        left = (width - W * k) / 2;
        top = (height - H * k) / 2 + (1 - open) * 8;
        Gfx.alpha = open;
        Gfx.rect(ms, -2, -2, width + 4, height + 4, 0, 0x60050208);

        ms.pushPose();
        ms.translate(left, top, 0);
        ms.scale(k, k, 1);
        int a = Gfx.accent(), a2 = Gfx.accent2();
        float x = (mx - left) / k, y = (my - top) / k;

        Gfx.glow(ms, 0, 0, W, H, 18, a, 10);
        Gfx.rect(ms, 0, 0, W, H, 18, 0xF2171026);
        Gfx.rect(ms, 0, 0, 200, H, 18, 0x22000000);
        Gfx.border(ms, 0, 0, W, H, 18, Gfx.fade(a, 0.55f), 1);
        Gfx.rect(ms, 200, 10, 1, H - 20, 0, 0x22FFFFFF);

        // логотип
        Gfx.gradient(ms, 20, 24, 30, 30, 9, a, a2);
        Gfx.text(ms, "W", 35 - Gfx.width("W", 18, true) / 2, 27, 18, 0xFFFFFFFF, true);
        Gfx.text(ms, "WATERCLIENT", 58, 23, 17, a, true);
        Gfx.text(ms, "v2.0 · 1.16.5", 58, 43, 10, 0xFF8A82A0, false);

        String[] names = english() ? Module.TABS_EN : Module.TABS;
        for (int i = 0; i < names.length; i++) {
            float ty = 70 + i * 30;
            boolean sel = i == tab && search.isEmpty();
            if (sel) {
                Gfx.glow(ms, 14, ty, 174, 27, 9, a, 5);
                Gfx.gradient(ms, 14, ty, 174, 27, 9, Gfx.fade(a, 0.55f), Gfx.fade(a2, 0.25f));
                Gfx.border(ms, 14, ty, 174, 27, 9, Gfx.fade(a, 0.9f), 1);
                Gfx.rect(ms, 14, ty + 5, 3, 17, 1.5f, 0xFFFFFFFF);
            } else if (x > 14 && x < 188 && y > ty && y < ty + 27) {
                Gfx.rect(ms, 14, ty, 174, 27, 9, 0x18FFFFFF);
            }
            Gfx.text(ms, ICONS[i], 28, ty + 4, 13, sel ? 0xFFFFFFFF : 0xFF8A82A0, false);
            Gfx.text(ms, names[i], 52, ty + 5, 12, sel ? 0xFFFFFFFF : 0xFFB4ADC8, sel);
        }

        // язык и профиль
        for (int i = 0; i < 2; i++) {
            float bx = 20 + i * 82;
            boolean sel = Config.get("lang", 0) == i;
            Gfx.rect(ms, bx, 412, 78, 22, 11, sel ? Gfx.fade(a, 0.5f) : 0x14FFFFFF);
            String s = i == 0 ? "Russian" : "English";
            Gfx.text(ms, s, bx + 39 - Gfx.width(s, 10, sel) / 2, 416, 10, sel ? 0xFFFFFFFF : 0xFF8A82A0, sel);
        }
        Gfx.rect(ms, 14, 442, 174, 44, 12, 0x18FFFFFF);
        Gfx.gradient(ms, 22, 449, 30, 30, 8, a, a2);
        if (minecraft.player != null) {
            minecraft.getTextureManager().bind(minecraft.player.getSkinTextureLocation());
            com.mojang.blaze3d.systems.RenderSystem.color4f(1, 1, 1, open);
            AbstractGui.blit(ms, 24, 451, 26, 26, 8, 8, 8, 8, 64, 64);
        }
        String user = minecraft.getUser().getName();
        Gfx.text(ms, Gfx.cut(user, 12, true, 118), 60, 450, 12, 0xFFFFFFFF, true);
        Gfx.text(ms, tr("Твой клиент", "Your client"), 60, 466, 9, a, false);

        // шапка
        Gfx.text(ms, search.isEmpty() ? names[tab] : tr("Поиск", "Search"), 222, 20, 20, 0xFFFFFFFF, true);
        Gfx.text(ms, (english() ? Module.HINTS_EN : Module.HINTS)[tab], 222, 47, 10, 0xFF8A82A0, false);
        round(ms, 622, 22, "♫", x, y);
        round(ms, 658, 22, "×", x, y);

        Gfx.rect(ms, 218, 70, 456, 36, 11, Gfx.fade(a, 0.16f));
        Gfx.border(ms, 218, 70, 456, 36, 11, Gfx.fade(a, 0.35f), 1);
        boolean caret = System.currentTimeMillis() / 500 % 2 == 0;
        Gfx.text(ms, search.isEmpty() ? tr("Поиск функций...", "Search modules...") : search + (caret ? "|" : ""), 238, 79, 12,
                search.isEmpty() ? 0xFF8A82A0 : 0xFFFFFFFF, false);

        List<Card> cards = cards();
        float max = Math.max(0, bottom - (H - 128) + (typing ? 165 : 0));
        scroll = Math.max(0, Math.min(scroll, max));
        Gfx.scissor(left + 210 * k, top + 116 * k, 472 * k, (H - 126) * k);
        for (int i = 0; i < cards.size(); i++) {
            Card c = cards.get(i);
            float cx = c.x, cy = 118 + c.y - scroll;
            if (cy > H || cy < 40) continue;
            if (c.header) {
                Gfx.text(ms, c.name, cx + 4, cy + 3, 12, a, true);
                float tw = Gfx.width(c.name, 12, true);
                Gfx.rect(ms, cx + tw + 14, cy + 11, Math.max(0, 434 - tw), 1, 0, Gfx.fade(a, 0.3f));
                continue;
            }
            boolean hover = x > cx && x < cx + 224 && y > cy && y < cy + 70 && y > 116 && opened == null;
            Gfx.rect(ms, cx, cy, 224, 70, 14, c.on ? Gfx.fade(a, 0.22f) : hover ? 0x22FFFFFF : 0x12FFFFFF);
            Gfx.border(ms, cx, cy, 224, 70, 14, Gfx.fade(a, c.on ? 0.7f : 0.25f), 1);
            if (c.on) Gfx.glow(ms, cx + 12, cy + 17, 36, 36, 18, a, 6);
            Gfx.gradient(ms, cx + 12, cy + 17, 36, 36, 18, c.on ? a : 0x30FFFFFF, c.on ? a2 : 0x18FFFFFF);
            Gfx.text(ms, c.icon, cx + 30 - Gfx.width(c.icon, 16, true) / 2, cy + 24, 16, 0xFFFFFFFF, true);
            Gfx.text(ms, Gfx.cut(c.name, 13, true, 108), cx + 58, cy + 15, 13, 0xFFFFFFFF, true);
            Gfx.text(ms, Gfx.cut(c.hint, 10, false, 154), cx + 58, cy + 39, 10, 0xFF9B93B4, false);
            if (c.settings != null) Gfx.text(ms, "⚙", cx + 160, cy + 14, 13, 0xFFB4ADC8, false);
            Gfx.rect(ms, cx + 178, cy + 14, 34, 18, 9, c.on ? a : 0x30FFFFFF);
            Gfx.rect(ms, cx + (c.on ? 196 : 180), cy + 16, 14, 14, 7, 0xFFFFFFFF);
        }
        Gfx.noScissor();
        if (cards.isEmpty()) {
            String s = tr("Пока пусто. Скажи, что сюда добавить", "Nothing here yet. Say what to add");
            Gfx.text(ms, s, 445 - Gfx.width(s, 12, false) / 2, 270, 12, 0xFF8A82A0, false);
        }
        if (max > 0) Gfx.rect(ms, 679, 118 + (H - 140 - 60) * scroll / max, 3, 60, 1.5f, Gfx.fade(a, 0.7f));

        // крестик очищает поиск
        if (!search.isEmpty()) Gfx.text(ms, "×", 652, 77, 15, 0xFFFFFFFF, true);
        if (typing) keyboard(ms, x, y);

        if (opened != null) {
            Gfx.rect(ms, 0, 0, W, H, 18, 0xB0000000);
            float h = 70 + opened.options.size() * 42;
            float oy = (H - h) / 2;
            Gfx.rect(ms, 205, oy, 280, h, 16, 0xFF1D1430);
            Gfx.border(ms, 205, oy, 280, h, 16, a, 1);
            Gfx.text(ms, opened.id, 225, oy + 16, 16, 0xFFFFFFFF, true);
            round(ms, 452, oy + 14, "×", x, y);
            for (int i = 0; i < opened.options.size(); i++) {
                Module.Option o = opened.options.get(i);
                float ry = oy + 52 + i * 42;
                Gfx.rect(ms, 217, ry, 256, 34, 10, 0x18FFFFFF);
                Gfx.text(ms, o.name, 230, ry + 8, 12, 0xFFB4ADC8, false);
                String v = o.values[o.get()];
                Gfx.text(ms, v, 460 - Gfx.width(v, 12, true), ry + 8, 12, a, true);
            }
        }
        ms.popPose();
        Gfx.alpha = 1;
        Extras.drawNotes(ms, width, height, System.currentTimeMillis());
    }

    private void round(MatrixStack ms, float x, float y, String icon, float mx, float my) {
        Gfx.rect(ms, x - 14, y, 28, 28, 14, Math.hypot(mx - x, my - y - 14) < 16 ? 0x40FFFFFF : 0x18FFFFFF);
        Gfx.text(ms, icon, x - Gfx.width(icon, 15, true) / 2, y + 4, 15, 0xFFFFFFFF, true);
    }

    // своя клавиатура: на телефоне системная здесь не появляется
    private void keyboard(MatrixStack ms, float mx, float my) {
        Gfx.rect(ms, 205, H - 168, 480, 162, 14, 0xFA100A1C);
        Gfx.border(ms, 205, H - 168, 480, 162, 14, Gfx.fade(Gfx.accent(), 0.5f), 1);
        String[] rows = latin ? EN : RU;
        for (int r = 0; r < rows.length; r++) {
            float kx = 445 - rows[r].length() * 39 / 2f, ky = H - 162 + r * 38;
            for (int i = 0; i < rows[r].length(); i++) {
                key(ms, kx + i * 39, ky, 36, String.valueOf(rows[r].charAt(i)), mx, my);
            }
        }
        float ky = H - 162 + 3 * 38;
        key(ms, 213, ky, 70, latin ? "РУС" : "ENG", mx, my);
        key(ms, 289, ky, 190, "пробел", mx, my);
        key(ms, 485, ky, 90, "стереть", mx, my);
        key(ms, 581, ky, 96, "готово", mx, my);
    }

    private void key(MatrixStack ms, float x, float y, float w, String label, float mx, float my) {
        boolean hover = mx > x && mx < x + w && my > y && my < y + 34;
        Gfx.rect(ms, x, y, w, 34, 8, hover ? Gfx.fade(Gfx.accent(), 0.6f) : 0x22FFFFFF);
        Gfx.text(ms, label, x + w / 2 - Gfx.width(label, 13, true) / 2, y + 8, 13, 0xFFFFFFFF, true);
    }

    private void press(float x, float y) {
        int row = (int) ((y - (H - 162)) / 38);
        String[] rows = latin ? EN : RU;
        if (row >= 0 && row < rows.length) {
            int i = (int) Math.floor((x - (445 - rows[row].length() * 39 / 2f)) / 39);
            if (i >= 0 && i < rows[row].length() && search.length() < 24) search += rows[row].charAt(i);
        } else if (row == 3) {
            if (x < 284) latin = !latin;
            else if (x < 480) search += search.isEmpty() || search.length() >= 24 ? "" : " ";
            else if (x < 578) search = search.isEmpty() ? "" : search.substring(0, search.length() - 1);
            else typing = false;
        }
        scroll = 0;
        Effects.click();
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        pressY = lastY = (float) my;
        dragged = false;
        return true;
    }

    // тап срабатывает при отпускании, чтобы прокрутка ничего не включала
    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (Math.abs(my - pressY) > 5) dragged = true;
        if (dragged) scroll -= (float) (my - lastY) / k;
        lastY = (float) my;
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (dragged) return true;
        float x = (float) (mx - left) / k, y = (float) (my - top) / k;
        if (opened != null) {
            float h = 70 + opened.options.size() * 42, oy = (H - h) / 2;
            for (int i = 0; i < opened.options.size(); i++) {
                if (x > 217 && x < 473 && y > oy + 52 + i * 42 && y < oy + 86 + i * 42) opened.options.get(i).next();
            }
            if (x < 205 || x > 485 || y < oy || y > oy + h || Math.hypot(x - 452, y - oy - 28) < 18) opened = null;
            Config.save();
            return true;
        }
        if (typing && y > H - 168 && x > 205) {
            press(x, y);
            return true;
        }
        if (x > 218 && x < 674 && y > 70 && y < 106) {
            if (!search.isEmpty() && x > 640) {
                search = "";
                typing = false;
            } else {
                typing = true;
            }
            scroll = 0;
            return true;
        }
        if (Math.hypot(x - 658, y - 36) < 17) onClose();
        else if (Math.hypot(x - 622, y - 36) < 17) minecraft.setScreen(new PlayerScreen(this));
        for (int i = 0; i < Module.TABS.length; i++) {
            if (x > 14 && x < 188 && y > 70 + i * 30 && y < 99 + i * 30) {
                tab = i;
                search = "";
                typing = false;
                scroll = 0;
            }
        }
        if (y > 412 && y < 434 && x > 20 && x < 180) Config.set("lang", x < 100 ? 0 : 1);
        if (y > 116 && y < H - 10) {
            List<Card> cards = cards();
            for (int i = 0; i < cards.size(); i++) {
                Card c = cards.get(i);
                if (c.header) continue;
                float cx = c.x, cy = 118 + c.y - scroll;
                if (x < cx || x > cx + 224 || y < cy || y > cy + 70) continue;
                // шестерёнка или правый клик открывают настройки
                Effects.click();
                if (c.settings != null && (button == 1 || x > cx + 148 && x < cx + 176 && y < cy + 40)) c.settings.run();
                else c.click.run();
            }
        }
        Config.save();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double delta) {
        scroll -= (float) delta * 40;
        return true;
    }

    @Override
    public boolean charTyped(char c, int mods) {
        if (c >= ' ' && search.length() < 24) {
            search += c;
            scroll = 0;
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (key == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
