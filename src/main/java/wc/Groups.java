package wc;

import java.util.HashMap;
import java.util.Map;

/** Кто в каком разделе и в каком порядке стоит в меню. */
final class Groups {
    // первый элемент строки: заголовок, дальше id функций
    static final String[][][] TABS = {
            { // Combat
                    {"Удары", "Hit Sound", "Hit Particles", "Damage Numbers", "Hit Marker", "Crit Stars", "Hit Animation", "Combo Melody", "Hit Shake"},
                    {"Убийства", "Kill Effect 3D", "Kill Sound", "Kill Banner"},
                    {"Информация в бою", "TargetHUD", "Target Ring", "Combo Counter", "Hit Distance", "Cooldown Bar"},
                    {"Когда бьют тебя", "Hurt Flash", "Low HP"}},
            { // Визуалы
                    {"Небо и мир", "Custom Sky", "Time Changer", "Weather", "Color Fog", "Fullbright", "Aurora", "Shooting Stars", "Sky Lanterns"},
                    {"Частицы и следы", "Ambient", "Trail", "Footprints", "Jump Circles", "Landing Wave", "Projectile Trails"},
                    {"Эффекты действий", "Blade Trail", "Use Ripple", "Heal Hearts", "Level Up Salute"},
                    {"Рука, прицел, экран", "View Model", "Crosshair", "Block Overlay", "Screen Snow"}},
            { // HUD
                    {"Главное", "Watermark", "Hotbar", "ArmorHUD", "Potions", "Keystrokes", "Module List"},
                    {"Игра и телефон", "Coordinates", "Speed", "CPS", "Memory", "FPS Graph", "Date and Time", "Server", "Session"},
                    {"Мир и предметы", "Compass", "Biome and Day", "Day Night Timer", "Block Name", "Block Position", "Held Item", "Item Counter",
                            "Saturation", "XP Info", "Elytra Info"}},
            { // Косметика
                    {"Голова", "China Hat", "Santa Hat", "Top Hat", "Wizard Hat", "Crown", "Halo", "Horns", "Ears", "Headphones", "Glasses"},
                    {"Спина и тело", "Wings", "Cape", "Katana", "Flying Swords", "Jetpack", "Scarf", "Tail"},
                    {"Вокруг тебя", "Aura", "Orbit Cubes", "Ghosts", "Butterflies", "Balloon"},
                    {"Питомцы", "Cube Pet", "Dragon Pet", "Snowman Pet"},
                    {"Скин и ник", "Own Skin", "Nametag"}},
            { // Камера
                    {"Обзор", "Zoom", "Static FOV", "No Bobbing", "Camera Tilt", "Cinema Bars"}},
            { // Оптимизация
                    {"Больше FPS", "Lite Mode", "Fast Graphics", "Low Distance", "No Smooth Light", "No Clouds", "No Shadows", "Low Particles", "No Fog"},
                    {"Убрать с экрана", "No Fire", "No Pumpkin", "No Vignette", "No Bossbar"}},
            { // Разное
                    {"Игра", "Toggle Sprint", "Auto Respawn", "Chat Time"}},
            { // Утилиты
                    {"Помощники", "Waypoints", "Death Point", "Nether Coords", "Stopwatch"},
                    {"Напоминания", "Notifications", "Durability Warning", "Hunger Warning", "Break Reminder"}},
            { // Музыка
                    {"Плеер и текст", "MiniPlayer", "Lyrics Capsule", "3D Lyrics", "Visualizer"}},
            { // Оформление
                    {"Меню", "Main Menu", "Menu Sounds"}},
            {} // Конфиги
    };

    static Map<String, Module> byId() {
        Map<String, Module> out = new HashMap<>();
        for (Module m : Module.ALL) out.put(m.id, m);
        return out;
    }
}
