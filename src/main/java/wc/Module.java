package wc;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Функция клиента: название, описание на двух языках, значок и настройки. */
public class Module {
    public static final String[] TABS = {"Combat", "Визуалы", "HUD", "Косметика", "Камера", "Оптимизация", "Разное", "Утилиты", "Музыка", "Оформление", "Конфиги"};
    public static final String[] TABS_EN = {"Combat", "Visuals", "HUD", "Cosmetics", "Camera", "Optimization", "Misc", "Utilities", "Music", "Appearance", "Configs"};
    public static final String[] HINTS = {"Эффекты боя", "Как выглядит мир", "Что видно на экране", "3D на твоём персонаже (вид от 3-го лица)", "Камера и обзор",
            "Больше FPS", "Мелочи", "Полезное в игре", "Плеер и текст песни", "Цвета клиента", "Пресеты и слоты"};
    public static final String[] HINTS_EN = {"Fight effects", "How the world looks", "On screen elements", "3D on your character (third person)", "Camera and view",
            "More FPS", "Small things", "Handy tools", "Player and lyrics", "Client colors", "Presets and slots"};
    public static final int COMBAT = 0, VISUALS = 1, HUD = 2, COSMETICS = 3, CAMERA = 4, OPT = 5, MISC = 6, UTILS = 7, MUSIC = 8, THEME = 9, CONFIGS = 10;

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
        Extras.note(id + (on() ? " включён" : " выключен"), on());
    }

    private static Option opt(String key, String name, int standard, String... values) {
        return new Option(key, name, standard, values);
    }

    private static Option color(String key) {
        return opt(key, "Цвет", 0, "Тема", "Белый", "Красный", "Золото", "Зелёный", "Голубой", "Радуга");
    }

    private static Option size(String key) {
        return opt(key, "Размер", 1, "Мелкий", "Обычный", "Крупный", "Огромный");
    }

    // ---------- combat ----------
    static final Option KILL_TYPE = opt("kill.type", "Эффект", 0, "Душа", "Молния", "Взрыв", "Вихрь", "Салют", "Сердца", "Надгробие", "Кристаллы", "Спираль", "Чёрная дыра", "Столб света", "Пузыри", "Конфетти", "Портал", "Случайный");
    static final Option KILL_COLOR = color("kill.color"), KILL_SIZE = size("kill.size");
    static final Option KILL_TIME = opt("kill.time", "Длительность", 1, "1 сек", "2 сек", "3 сек", "5 сек");
    static final Option HIT_SOUND = opt("hit.sound", "Звук", 0, "Орб", "Стрела", "Колокольчик", "Пинг", "Щелчок", "Стекло", "Ксилофон");
    static final Option HIT_VOLUME = opt("hit.volume", "Громкость", 2, "Тихо", "Средне", "Громко");
    static final Option HIT_PITCH = opt("hit.pitch", "Тон", 1, "Низкий", "Обычный", "Высокий", "Случайный");
    static final Option PART_TYPE = opt("part.type", "Форма", 0, "Звёзды", "Сердца", "Кубики", "Искры", "Снежинки", "Ромбы");
    static final Option PART_COUNT = opt("part.count", "Сколько", 1, "Мало", "Средне", "Много");
    static final Option PART_COLOR = color("part.color");
    static final Option MARK_COLOR = color("mark.color"), RING_COLOR = color("ring.color");

    static final Module KILL_FX = new Module(COMBAT, "Kill Effect 3D", "✦", true, "3D-эффект там, где упал враг", "3D effect where enemy dies", KILL_TYPE, KILL_COLOR, KILL_SIZE, KILL_TIME);
    static final Module KILL_SOUND = new Module(COMBAT, "Kill Sound", "♫", true, "Звук при убийстве", "Sound on kill",
            opt("killsound", "Звук", 0, "Уровень", "Тотем", "Гром", "Наковальня"));
    static final Module HIT_SOUNDS = new Module(COMBAT, "Hit Sound", "♪", true, "Звук при ударе", "Sound on hit", HIT_SOUND, HIT_VOLUME, HIT_PITCH);
    static final Module HIT_PARTS = new Module(COMBAT, "Hit Particles", "♦", true, "3D-частицы от ударов", "3D hit particles", PART_TYPE, PART_COUNT, PART_COLOR);
    static final Module DAMAGE = new Module(COMBAT, "Damage Numbers", "♥", true, "Цифры урона над целью", "Damage numbers over target");
    static final Module MARKER = new Module(COMBAT, "Hit Marker", "×", true, "Крестик на прицеле при ударе", "Cross on crosshair on hit", MARK_COLOR);
    static final Module COMBO = new Module(COMBAT, "Combo Counter", "☰", true, "Сколько ударов подряд", "Hits in a row");
    static final Module STREAK = new Module(COMBAT, "Kill Banner", "■", true, "Надпись и серия убийств", "Kill banner and streak");
    static final Module DISTANCE = new Module(COMBAT, "Hit Distance", "◎", false, "С какого расстояния ударил", "Distance of last hit");
    static final Module COOLDOWN = new Module(COMBAT, "Cooldown Bar", "▣", false, "Полоска перезарядки удара", "Attack cooldown bar");
    static final Module RING = new Module(COMBAT, "Target Ring", "◎", false, "Кольцо вокруг того, на кого смотришь", "Ring around aimed entity", RING_COLOR);
    static final Module LOW_HP = new Module(COMBAT, "Low HP", "♥", true, "Красные края при малом здоровье", "Red edges at low health");
    static final Module TARGET = new Module(COMBAT, "TargetHUD", "♥", true, "Здоровье того, на кого смотришь", "Health of who you look at");

    // ---------- визуалы ----------
    static final Option SKY_KIND = opt("sky.kind", "Небо", 0, "Галактика", "Закат", "Сияние", "Сакура", "Кровавая луна", "Облака", "Новый год");
    static final Module SKY = new Module(VISUALS, "Custom Sky", "✦", false, "7 небес без шейдеров", "7 skies without shaders", SKY_KIND);
    static final Option STEP_COLOR = color("steps.color"), LAND_COLOR = color("land.color"), SHOT_COLOR = color("shot.color");
    static final Module FOOTPRINTS = new Module(VISUALS, "Footprints", "◎", false, "Светящиеся следы", "Glowing footprints", STEP_COLOR);
    static final Module LANDING = new Module(VISUALS, "Landing Wave", "◎", true, "Волна при приземлении", "Wave on landing", LAND_COLOR);
    static final Module PROJECTILES = new Module(VISUALS, "Projectile Trails", "►", false, "Шлейф за стрелами и жемчугом", "Trails behind arrows and pearls", SHOT_COLOR);
    static final Module FULLBRIGHT = new Module(VISUALS, "Fullbright", "✦", false, "Видно в темноте", "See in the dark");
    static final Option TIME = opt("time", "Время", 0, "Утро", "День", "Закат", "Ночь", "Полночь");
    static final Module TIME_CHANGER = new Module(VISUALS, "Time Changer", "◎", false, "Своё время суток", "Your own time of day", TIME);
    static final Option WEATHER = opt("weather", "Погода", 0, "Ясно", "Дождь");
    static final Module WEATHER_CHANGER = new Module(VISUALS, "Weather", "♦", false, "Своя погода", "Your own weather", WEATHER);
    static final Option FOG_COLOR = color("fog.color");
    static final Module FOG = new Module(VISUALS, "Color Fog", "■", false, "Цветной туман и горизонт", "Colored fog and horizon", FOG_COLOR);
    static final Option BOX_COLOR = color("box.color");
    static final Module BLOCK_BOX = new Module(VISUALS, "Block Overlay", "▣", true, "Подсветка блока под прицелом", "Highlight aimed block", BOX_COLOR);
    static final Option JUMP_COLOR = color("jump.color");
    static final Module JUMP = new Module(VISUALS, "Jump Circles", "◎", true, "Круг на земле при прыжке", "Ring when you jump", JUMP_COLOR);
    static final Option TRAIL_COLOR = color("trail.color");
    static final Module TRAIL = new Module(VISUALS, "Trail", "✦", false, "Шлейф за персонажем", "Trail behind you", TRAIL_COLOR);
    static final Option AMBIENT_TYPE = opt("ambient.type", "Что летает", 0, "Светлячки", "Снег", "Звёзды", "Сердца", "Кубики");
    static final Option AMBIENT_COLOR = color("ambient.color");
    static final Module AMBIENT = new Module(VISUALS, "Ambient", "♦", false, "Частицы вокруг тебя", "Particles around you", AMBIENT_TYPE, AMBIENT_COLOR);
    static final Option HAND_SIZE = opt("hand.size", "Размер", 1, "Мелкий", "Обычный", "Крупный");
    static final Option HAND_POS = opt("hand.pos", "Положение", 1, "Ближе к центру", "Обычное", "Дальше вбок", "Ниже");
    static final Option HAND_SPIN = opt("hand.spin", "Крутить", 0, "Нет", "Медленно", "Быстро", "При ударе");
    static final Module HAND = new Module(VISUALS, "View Model", "▣", false, "Рука и предмет: размер и вращение", "Hand size and spin", HAND_SIZE, HAND_POS, HAND_SPIN);
    static final Option CROSS_STYLE = opt("cross.style", "Вид", 0, "Плюс", "Точка", "Кольцо", "Уголки", "Крутящийся");
    static final Option CROSS_COLOR = color("cross.color");
    static final Module CROSSHAIR = new Module(VISUALS, "Crosshair", "×", false, "Свой прицел", "Custom crosshair", CROSS_STYLE, CROSS_COLOR);

    // ---------- HUD ----------
    static final Option HOTBAR_STYLE = opt("hotbar.style", "Вид", 0, "Тёмный", "Прозрачный", "Ячейки");
    static final Module HOTBAR = new Module(HUD, "Hotbar", "▣", true, "Свой хотбар с плавным выбором", "Custom smooth hotbar", HOTBAR_STYLE);
    static final Module WATERMARK = new Module(HUD, "Watermark", "W", true, "Капсулы сверху: пинг, ник, время, FPS", "Top capsules: ping, name, time, FPS");
    static final Module COORDS = new Module(HUD, "Coordinates", "◎", true, "Координаты и сторона света", "Position and direction");
    static final Module KEYS = new Module(HUD, "Keystrokes", "▣", false, "Нажатые клавиши и CPS", "Pressed keys and CPS");
    static final Module ARMOR = new Module(HUD, "ArmorHUD", "♜", true, "Броня и её прочность", "Armor and durability");
    static final Module POTIONS = new Module(HUD, "Potions", "♦", true, "Активные эффекты и время", "Active effects and time");
    static final Module MODULE_LIST = new Module(HUD, "Module List", "☰", false, "Список включённых функций", "List of enabled modules");
    static final Module SPEED = new Module(HUD, "Speed", "►", false, "Скорость в блоках в секунду", "Blocks per second");
    static final Module COMPASS = new Module(HUD, "Compass", "◎", false, "Компас сверху экрана", "Compass at the top");
    static final Module CPS = new Module(HUD, "CPS", "×", false, "Клики в секунду", "Clicks per second");
    static final Module MEMORY = new Module(HUD, "Memory", "▣", false, "Занятая память", "Memory usage");
    static final Module SESSION = new Module(HUD, "Session", "◎", false, "Время игры, убийства, смерти", "Play time, kills, deaths");
    static final Module SERVER = new Module(HUD, "Server", "☰", false, "Адрес сервера", "Server address");
    static final Module BIOME = new Module(HUD, "Biome and Day", "♦", false, "Биом, день и освещение", "Biome, day and light");
    static final Module BLOCK_NAME = new Module(HUD, "Block Name", "▣", false, "Название блока под прицелом", "Aimed block name");
    static final Module SATURATION = new Module(HUD, "Saturation", "♥", false, "Еда и насыщение", "Food and saturation");
    static final Module ITEMS = new Module(HUD, "Item Counter", "■", false, "Тотемы, яблоки, жемчуг, стрелы", "Totems, apples, pearls, arrows");

    // ---------- косметика ----------
    static final Option KATANA_COLOR = color("katana.color"), FLY_COLOR = color("fly.color"), PHONES_COLOR = color("phones.color");
    static final Option GLASS_COLOR = color("glass.color"), SCARF_COLOR = color("scarf.color");
    static final Module KATANA = new Module(COSMETICS, "Katana", "×", false, "Катана за спиной", "Katana on your back", KATANA_COLOR);
    static final Module BUTTERFLIES = new Module(COSMETICS, "Butterflies", "✦", false, "Бабочки вокруг тебя", "Butterflies around you", FLY_COLOR);
    static final Module PHONES = new Module(COSMETICS, "Headphones", "♫", false, "Наушники", "Headphones", PHONES_COLOR);
    static final Module GLASSES = new Module(COSMETICS, "Glasses", "■", false, "Очки", "Glasses", GLASS_COLOR);
    static final Module SCARF = new Module(COSMETICS, "Scarf", "☰", false, "Шарф развевается", "Waving scarf", SCARF_COLOR);
    static final Module JETPACK = new Module(COSMETICS, "Jetpack", "►", false, "Ранец с огнём в прыжке", "Jetpack with flames");
    static final Option WING_TYPE = opt("wings.type", "Вид", 0, "Ангел", "Демон", "Бабочка", "Энергия");
    static final Option WING_COLOR = color("wings.color");
    static final Module WINGS = new Module(COSMETICS, "Wings", "✦", false, "Машущие 3D-крылья", "Flapping 3D wings", WING_TYPE, WING_COLOR);
    static final Option CAPE_COLOR = color("cape.color");
    static final Option CAPE_ART = opt("cape.art", "Рисунок", 1, "Просто цвет", "Демон", "Своя картинка");
    static final Module CAPE = new Module(COSMETICS, "Cape", "■", false, "Плащ с картинкой или цветной", "Cape with a picture or color", CAPE_ART, CAPE_COLOR);
    static final Option HAT_COLOR = color("hat.color");
    static final Module HAT = new Module(COSMETICS, "China Hat", "◎", true, "Конусная шляпа", "Cone hat", HAT_COLOR);
    static final Option HALO_COLOR = color("halo.color");
    static final Module HALO = new Module(COSMETICS, "Halo", "◎", false, "Крутящийся нимб", "Spinning halo", HALO_COLOR);
    static final Option CROWN_COLOR = color("crown.color");
    static final Module CROWN = new Module(COSMETICS, "Crown", "♜", false, "Корона с камнями", "Crown with gems", CROWN_COLOR);
    static final Option HORN_COLOR = color("horns.color");
    static final Module HORNS = new Module(COSMETICS, "Horns", "♦", false, "Рожки", "Horns", HORN_COLOR);
    static final Option ORBIT_COLOR = color("orbit.color");
    static final Module ORBIT = new Module(COSMETICS, "Orbit Cubes", "▣", false, "Кубики на орбите", "Cubes in orbit", ORBIT_COLOR);
    static final Option AURA_COLOR = color("aura.color");
    static final Module AURA = new Module(COSMETICS, "Aura", "◎", false, "Кольца вокруг тела", "Rings around body", AURA_COLOR);
    static final Option GHOST_COLOR = color("ghost.color");
    static final Module GHOSTS = new Module(COSMETICS, "Ghosts", "✦", false, "Духи летают вокруг", "Spirits flying around", GHOST_COLOR);
    static final Option PET_COLOR = color("pet.color");
    static final Module PET = new Module(COSMETICS, "Cube Pet", "♥", false, "Летающий питомец-кубик", "Floating cube pet", PET_COLOR);

    static final Module SANTA = new Module(COSMETICS, "Santa Hat", "✦", false, "Новогодняя шапка", "Christmas hat");
    static final Option TOPHAT_COLOR = color("tophat.color"), WIZARD_COLOR = color("wizard.color"), EARS_COLOR = color("ears.color");
    static final Option TAIL_COLOR = color("tail.color"), DRAGON_COLOR = color("dragon.color"), SWORDS_COLOR = color("swords.color"), BALLOON_COLOR = color("balloon.color");
    static final Module TOPHAT = new Module(COSMETICS, "Top Hat", "■", false, "Цилиндр", "Top hat", TOPHAT_COLOR);
    static final Module WIZARD = new Module(COSMETICS, "Wizard Hat", "✦", false, "Шляпа волшебника со звёздами", "Wizard hat with stars", WIZARD_COLOR);
    static final Option EARS_TYPE = opt("ears.type", "Вид", 0, "Кошачьи", "Заячьи");
    static final Module EARS = new Module(COSMETICS, "Ears", "♥", false, "Ушки, иногда дёргаются", "Twitching ears", EARS_TYPE, EARS_COLOR);
    static final Module TAIL = new Module(COSMETICS, "Tail", "☰", false, "Пушистый хвост виляет", "Wagging fluffy tail", TAIL_COLOR);
    static final Module DRAGON = new Module(COSMETICS, "Dragon Pet", "♦", false, "Маленький дракон летает вокруг", "Little dragon flying around", DRAGON_COLOR);
    static final Module SNOWMAN = new Module(COSMETICS, "Snowman Pet", "♥", false, "Снеговик прыгает рядом", "Hopping snowman");
    static final Module SWORDS = new Module(COSMETICS, "Flying Swords", "×", false, "Мечи парят за спиной", "Swords floating behind you", SWORDS_COLOR);
    static final Module BALLOON = new Module(COSMETICS, "Balloon", "◎", false, "Воздушный шарик на нитке", "Balloon on a string", BALLOON_COLOR);

    static final Option SKIN_ARMS = opt("skin.hands", "Руки", 0, "Тонкие", "Обычные");
    static final Module SKIN = new Module(COSMETICS, "Own Skin", "♥", false, "Свой скин из skin.png (видишь только ты)", "Own skin from skin.png (only you see it)", SKIN_ARMS);

    static final Option TAG_STYLE = opt("nametag.style", "Вид", 1, "Только ник", "Значок клиента", "Со здоровьем");
    static final Module NAMETAG = new Module(COSMETICS, "Nametag", "W", true, "Свой ник над головой от 3-го лица", "Own nametag in third person", TAG_STYLE);

    // ---------- камера ----------
    static final Option ZOOM_POWER = opt("zoom.power", "Сила", 1, "x2", "x3", "x5", "x8");
    static final Option ZOOM_MODE = opt("zoom.mode", "Как", 0, "Клавиша C", "Всегда");
    static final Module ZOOM = new Module(CAMERA, "Zoom", "◎", true, "Приближение", "Zoom in", ZOOM_POWER, ZOOM_MODE);
    static final Module STATIC_FOV = new Module(CAMERA, "Static FOV", "▣", false, "Обзор не дёргается при беге", "No FOV change when running");
    static final Module NO_BOB = new Module(CAMERA, "No Bobbing", "■", false, "Камера не качается", "No view bobbing");
    static final Module TILT = new Module(CAMERA, "Camera Tilt", "✦", false, "Наклон при ходьбе вбок", "Tilt when strafing");
    static final Module BARS = new Module(CAMERA, "Cinema Bars", "☰", false, "Чёрные полосы как в кино", "Movie black bars");

    // ---------- оптимизация ----------
    static final Module NO_CLOUDS = new Module(OPT, "No Clouds", "■", false, "Убрать облака", "Disable clouds");
    static final Module NO_SHADOWS = new Module(OPT, "No Shadows", "■", false, "Убрать тени существ", "Disable entity shadows");
    static final Module MIN_PARTS = new Module(OPT, "Low Particles", "♦", false, "Минимум ванильных частиц", "Minimal particles");
    static final Module FAST_GFX = new Module(OPT, "Fast Graphics", "►", false, "Быстрая графика", "Fast graphics");
    static final Module NO_SMOOTH = new Module(OPT, "No Smooth Light", "▣", false, "Без мягкого освещения", "No smooth lighting");
    static final Module LOW_DISTANCE = new Module(OPT, "Low Distance", "◎", false, "Прорисовка 6 чанков", "Render distance 6");
    static final Module NO_VIGNETTE = new Module(OPT, "No Vignette", "■", false, "Без затемнения по краям", "No vignette");
    static final Module NO_FIRE = new Module(OPT, "No Fire", "×", false, "Огонь не закрывает экран", "No fire overlay");
    static final Module NO_PUMPKIN = new Module(OPT, "No Pumpkin", "×", false, "Без рамки тыквы", "No pumpkin overlay");
    static final Module NO_BOSSBAR = new Module(OPT, "No Bossbar", "×", false, "Скрыть полоску босса", "Hide boss bar");
    static final Module NO_FOG = new Module(OPT, "No Fog", "×", false, "Убрать туман", "Disable fog");
    static final Module LITE = new Module(OPT, "Lite Mode", "►", false, "Выключить все 3D-эффекты клиента", "Turn off client 3D effects");

    // ---------- разное ----------
    static final Module SPRINT = new Module(MISC, "Toggle Sprint", "►", true, "Бег без удержания клавиши", "Sprint without holding");
    static final Module RESPAWN = new Module(MISC, "Auto Respawn", "♥", false, "Сразу возрождаться", "Respawn instantly");
    static final Module STAMP = new Module(MISC, "Chat Time", "◎", false, "Время у сообщений в чате", "Timestamps in chat");
    static final Module UI_SOUND = new Module(MISC, "Menu Sounds", "♪", true, "Щелчки в меню клиента", "Client menu clicks");

    static final Module MAIN_MENU = new Module(MISC, "Main Menu", "■", true, "Своё главное меню", "Custom main menu");

    // ---------- утилиты ----------
    static final Module WAYPOINTS = new Module(UTILS, "Waypoints", "♦", true, "Метки и лучи к ним", "Markers with beams");
    static final Module NOTIFY = new Module(UTILS, "Notifications", "☰", true, "Всплывающие уведомления", "Popup notifications");
    static final Module GRAPH = new Module(HUD, "FPS Graph", "▣", false, "График FPS", "FPS graph");
    static final Module DEATH_POINT = new Module(UTILS, "Death Point", "×", true, "Где умер и сколько идти", "Where you died and how far");
    static final Module DURABILITY = new Module(UTILS, "Durability Warning", "♜", true, "Предупредить, что вещь ломается", "Warn before item breaks");
    static final Module NETHER = new Module(UTILS, "Nether Coords", "◎", false, "Координаты в другом мире", "Coordinates in other dimension");
    static final Module TIMER = new Module(UTILS, "Stopwatch", "►", false, "Секундомер с момента включения", "Stopwatch since enabled");
    static final Module FOOD_WARN = new Module(UTILS, "Hunger Warning", "♦", false, "Напомнить поесть", "Remind to eat");

    // ---------- ещё ----------
    static final Option SWING = opt("swing.style", "Взмах", 1, "Рубящий", "Вбок", "Вращение", "Укол", "Замах");
    static final Module HIT_ANIM = new Module(COMBAT, "Hit Animation", "►", false, "Другой взмах рукой при ударе", "Different swing animation", SWING);
    static final Module CRIT_FX = new Module(COMBAT, "Crit Stars", "✦", true, "Золотые звёзды при крите", "Golden stars on crits");
    static final Module COMBO_SOUND = new Module(COMBAT, "Combo Melody", "♫", false, "Тон растёт с каждым ударом", "Pitch rises with combo");
    static final Module SHAKE = new Module(COMBAT, "Hit Shake", "►", false, "Лёгкая тряска камеры при ударе", "Small camera shake on hit");
    static final Module HURT_FLASH = new Module(COMBAT, "Hurt Flash", "♥", true, "Красная вспышка, когда бьют тебя", "Red flash when hurt");
    static final Option AURORA_COLOR = color("aurora.color"), BLADE_COLOR = color("blade.color"), CLICK_COLOR = color("click.color");
    static final Module AURORA = new Module(VISUALS, "Aurora", "✦", false, "Северное сияние в небе", "Northern lights", AURORA_COLOR);
    static final Module METEORS = new Module(VISUALS, "Shooting Stars", "►", false, "Падающие звёзды", "Shooting stars");
    static final Module LANTERNS = new Module(VISUALS, "Sky Lanterns", "■", false, "Небесные фонарики", "Floating lanterns");
    static final Module BLADE = new Module(VISUALS, "Blade Trail", "×", true, "Дуга за взмахом оружия", "Arc behind your swing", BLADE_COLOR);
    static final Module CLICK_RING = new Module(VISUALS, "Use Ripple", "◎", true, "Круг там, где поставил блок", "Ripple where you place", CLICK_COLOR);
    static final Module HEAL_FX = new Module(VISUALS, "Heal Hearts", "♥", true, "Сердечки при лечении", "Hearts on healing");
    static final Module LEVEL_FX = new Module(VISUALS, "Level Up Salute", "✦", true, "Салют при новом уровне", "Firework on level up");
    static final Module SCREEN_SNOW = new Module(VISUALS, "Screen Snow", "◎", false, "Новогодний снег на экране", "Snow on screen");
    static final Module DATE = new Module(HUD, "Date and Time", "◎", false, "Дата и время с секундами", "Date and time");
    static final Module HELD = new Module(HUD, "Held Item", "▣", false, "Что в руке, сколько и прочность", "Item in hand info");
    static final Module XP_INFO = new Module(HUD, "XP Info", "♦", false, "Сколько до уровня", "Progress to next level");
    static final Module SUN = new Module(HUD, "Day Night Timer", "☰", false, "Сколько до ночи или утра", "Time until night or day");
    static final Module ELYTRA = new Module(HUD, "Elytra Info", "►", false, "Высота и скорость в полёте", "Height and speed in flight");
    static final Module LOOK_POS = new Module(HUD, "Block Position", "▣", false, "Координаты блока под прицелом", "Aimed block position");
    static final Module VISUALIZER = new Module(MUSIC, "Visualizer", "♫", true, "Полоски, пляшущие под музыку", "Bars moving with music");
    static final Module BREAK_TIME = new Module(UTILS, "Break Reminder", "♥", false, "Напомнить отдохнуть раз в час", "Hourly rest reminder");

    // ---------- музыка ----------
    static final Option ANCHOR = opt("lyrics.anchor", "Где висит", 1, "Точка в мире", "Перед игроком", "Орбита");
    static final Option SCALE = opt("lyrics.scale", "Размер", 2, "Очень мелкий", "Мелкий", "Обычный", "Крупный", "Огромный");
    static final Option LINES = opt("lyrics.lines", "Строк", 1, "1", "2", "3");
    static final Option WALLS = opt("lyrics.walls", "Сквозь блоки", 0, "Нет", "Да");
    static final Option BOB = opt("lyrics.bob", "Покачивание", 2, "Нет", "Медленно", "Обычно", "Быстро");
    static final Module PLAYER = new Module(MUSIC, "MiniPlayer", "♫", true, "Карточка с песней и прогрессом", "Song card with progress");
    static final Module LINE = new Module(MUSIC, "Lyrics Capsule", "♪", true, "Строка песни под ватермаркой", "Lyric line under watermark");
    static final Module WORLD = new Module(MUSIC, "3D Lyrics", "✦", true, "Слова песни летают в мире", "Lyrics floating in the world",
            ANCHOR, SCALE, LINES, WALLS, BOB);
}
