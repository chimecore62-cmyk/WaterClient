package wc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Функция клиента: название, описание на двух языках, значок и настройки. */
public class Module {
    public static final String[] TABS = {"Визуалы", "Камера", "Оптимизация", "Утилиты", "HUD", "Музыка", "Оформление", "Конфиги"};
    public static final String[] TABS_EN = {"Visuals", "Camera", "Optimization", "Utilities", "HUD", "Music", "Appearance", "Configs"};
    public static final String[] HINTS = {"Отображение мира", "Камера и обзор", "Больше FPS", "Полезные мелочи", "Что видно на экране",
            "Плеер и текст песни", "Цвета клиента", "Настройки клиента"};
    public static final String[] HINTS_EN = {"How the world looks", "Camera and view", "More FPS", "Handy tools", "On screen elements",
            "Player and lyrics", "Client colors", "Client settings"};
    public static final int HUD = 4, MUSIC = 5;

    public static class Option {
        final String key, name;
        final String[] values;
        final int standard;

        Option(String key, String name, int standard, String... values) {
            this.key = key;
            this.name = name;
            this.standard = standard;
            this.values = values;
        }

        int get() {
            return Math.floorMod(Config.get(key, standard), values.length);
        }

        void next() {
            Config.set(key, (get() + 1) % values.length);
        }
    }

    public static final List<Module> ALL = new ArrayList<>();

    final String id, ru, en, icon;
    final int tab;
    final boolean standard;
    final List<Option> options;

    private Module(int tab, String id, String icon, boolean standard, String ru, String en, Option... options) {
        this.tab = tab;
        this.id = id;
        this.icon = icon;
        this.standard = standard;
        this.ru = ru;
        this.en = en;
        this.options = Arrays.asList(options);
        ALL.add(this);
    }

    boolean on() {
        return Config.get("on." + id, standard ? 1 : 0) == 1;
    }

    void toggle() {
        Config.set("on." + id, on() ? 0 : 1);
    }

    static final Option ANCHOR = new Option("lyrics.anchor", "Где висит", 1, "Точка в мире", "Перед игроком", "Орбита");
    static final Option SCALE = new Option("lyrics.scale", "Размер", 2, "Очень мелкий", "Мелкий", "Обычный", "Крупный", "Огромный");
    static final Option LINES = new Option("lyrics.lines", "Строк", 1, "1", "2", "3");
    static final Option WALLS = new Option("lyrics.walls", "Сквозь блоки", 0, "Нет", "Да");
    static final Option BOB = new Option("lyrics.bob", "Покачивание", 2, "Нет", "Медленно", "Обычно", "Быстро");

    static final Module WATERMARK = new Module(HUD, "Watermark", "W", true, "Капсулы сверху: пинг, ник, время, FPS", "Top capsules: ping, name, time, FPS");
    static final Module COORDS = new Module(HUD, "Coordinates", "◎", true, "Координаты и сторона света", "Position and direction");
    static final Module KEYS = new Module(HUD, "Keystrokes", "▣", false, "Нажатые клавиши на экране", "Pressed keys on screen");
    static final Module ARMOR = new Module(HUD, "ArmorHUD", "♜", true, "Броня и её прочность", "Armor and durability");
    static final Module POTIONS = new Module(HUD, "Potions", "♦", true, "Активные эффекты и время", "Active effects and time");
    static final Module TARGET = new Module(HUD, "TargetHUD", "♥", true, "Здоровье того, на кого смотришь", "Health of who you look at");
    static final Module PLAYER = new Module(MUSIC, "MiniPlayer", "♫", true, "Карточка с песней и прогрессом", "Song card with progress");
    static final Module LINE = new Module(MUSIC, "Lyrics Capsule", "♪", true, "Строка песни под ватермаркой", "Lyric line under watermark");
    static final Module WORLD = new Module(MUSIC, "3D Lyrics", "✦", true, "Слова песни летают в мире", "Lyrics floating in the world",
            ANCHOR, SCALE, LINES, WALLS, BOB);
}
