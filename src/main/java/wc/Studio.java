package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.ResourcePackRepository;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.*;

/** РП-хелпер: рисуем свои текстуры мечей, луков и блоков и сразу включаем их. */
public class Studio {
    static final List<String> SCREENS = Arrays.asList("TextureEditor", "SkyStudio", "MusicPlayer", "VideoStyle");
    static String open;

    private static final String PACK = "WaterClientPack";
    private static final String[] TEXTURES = {"items/diamond_sword", "items/iron_sword", "items/stone_sword", "items/wood_sword", "items/gold_sword",
            "items/bow_standby", "items/bow_pulling_0", "items/bow_pulling_1", "items/bow_pulling_2", "items/diamond_pickaxe", "items/diamond_axe",
            "items/fishing_rod_uncast", "items/ender_pearl", "items/apple_golden", "items/arrow", "blocks/stone", "blocks/cobblestone", "blocks/dirt",
            "blocks/grass_top", "blocks/sand", "blocks/gravel", "blocks/planks_oak", "blocks/log_oak", "blocks/obsidian", "blocks/wool_colored_white"};
    private static final String[] NAMES = {"Алмазный меч", "Железный меч", "Каменный меч", "Деревянный меч", "Золотой меч", "Лук", "Лук 1", "Лук 2", "Лук 3",
            "Алмазная кирка", "Алмазный топор", "Удочка", "Эндер-жемчуг", "Золотое яблоко", "Стрела", "Камень", "Булыжник", "Земля", "Трава сверху",
            "Песок", "Гравий", "Доски", "Дерево", "Обсидиан", "Белая шерсть"};

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || open == null) return;
        String what = open;
        open = null;
        Minecraft mc = Minecraft.getMinecraft();
        if (what.equals("TextureEditor")) mc.displayGuiScreen(new Editor());
        else if (what.equals("SkyStudio")) mc.displayGuiScreen(new Sky.Screen());
        else if (what.equals("MusicPlayer")) mc.displayGuiScreen(new Music.Screen());
        else videoStyle();
    }

    /** Один тап: всё оформление как на видео. */
    static void videoStyle() {
        for (String m : new String[]{"KnifeSpin", "SwirlHit", "SwirlKill", "SoulHeaven", "PillHotbar", "PillInfo", "Lyrics3D", "Watermark",
                "Vignette", "TargetHUD", "BlockOverlay"}) {
            if (!Client.on(m)) Client.toggle(m);
        }
        Client.choose(4, 2);
        Client.choose(8, 0);
        try {
            for (String t : TEXTURES) {
                // то, что нарисовано своими руками, не трогаем
                if (file(t).isFile()) continue;
                BufferedImage img = original(t);
                if (img == null) continue;
                if (t.contains("diamond_sword")) img = knife();
                else if (t.startsWith("items/")) img = recolor(img, 0);
                else img = recolor(img, 4);
                write(t, img);
            }
            apply();
        } catch (IOException ex) {
            ex.printStackTrace();
        }
    }

    private static File root() {
        return new File(Minecraft.getMinecraft().mcDataDir, "resourcepacks/" + PACK);
    }

    private static File file(String texture) {
        return new File(root(), "assets/minecraft/textures/" + texture + ".png");
    }

    private static BufferedImage original(String texture) {
        try {
            InputStream in = Minecraft.getMinecraft().getResourceManager()
                    .getResource(new ResourceLocation("textures/" + texture + ".png")).getInputStream();
            BufferedImage src = ImageIO.read(in);
            in.close();
            // у анимаций берём первый кадр, всё приводим к 16x16
            int side = src.getWidth();
            BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) out.setRGB(x, y, src.getRGB(x * side / 16, y * Math.min(side, src.getHeight()) / 16));
            }
            return out;
        } catch (IOException e) {
            return null;
        }
    }

    private static void write(String texture, BufferedImage img) throws IOException {
        File f = file(texture);
        f.getParentFile().mkdirs();
        ImageIO.write(img, "png", f);
    }

    /** 0 фиолет, 1 золото, 2 лёд, 3 радуга, 4 серый. */
    private static BufferedImage recolor(BufferedImage src, int mode) {
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        float[] hsb = new float[3];
        for (int x = 0; x < 16; x++) {
            for (int y = 0; y < 16; y++) {
                int c = src.getRGB(x, y);
                Color.RGBtoHSB(c >> 16 & 255, c >> 8 & 255, c & 255, hsb);
                float h = mode == 0 ? 0.73f : mode == 1 ? 0.12f : mode == 2 ? 0.54f : (x + y) / 30f;
                float s = mode == 4 ? 0 : mode == 2 ? 0.45f : 0.7f;
                float b = mode == 4 ? hsb[2] * 0.9f : Math.min(1, hsb[2] * 1.15f);
                // тёмную рукоять оставляем
                int rgb = Color.HSBtoRGB(h, s, b);
                out.setRGB(x, y, c & 0xFF000000 | rgb & 0xFFFFFF);
            }
        }
        return out;
    }

    /** Свой нож-бабочка вместо меча. */
    private static BufferedImage knife() {
        String[] art = {
                "..............##", ".............#o#", "............#oo#", "...........#oo#.",
                "..........#oo#..", ".........#oo#...", "........#oo#....", ".....##.#o#.....",
                ".....#%##%##....", "......#%%#%#....", ".....#%#%%#.....", "....#%#.##%#....",
                "...#%#....#%#...", "..#%#......##...", ".#%#............", ".##............."};
        BufferedImage out = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                char c = art[y].charAt(x);
                out.setRGB(x, y, c == '#' ? 0xFF3A2370 : c == 'o' ? 0xFFC9A8FF : c == '%' ? 0xFF8B5CF6 : 0);
            }
        }
        return out;
    }

    static void apply() throws IOException {
        Minecraft mc = Minecraft.getMinecraft();
        root().mkdirs();
        Files.write(new File(root(), "pack.mcmeta").toPath(),
                "{\"pack\":{\"pack_format\":1,\"description\":\"WaterClient\"}}".getBytes(Charset.forName("UTF-8")));
        ResourcePackRepository repo = mc.getResourcePackRepository();
        repo.updateRepositoryEntriesAll();
        List<ResourcePackRepository.Entry> active = new ArrayList<ResourcePackRepository.Entry>();
        for (ResourcePackRepository.Entry old : repo.getRepositoryEntries()) {
            if (!old.getResourcePackName().equals(PACK)) active.add(old);
        }
        for (ResourcePackRepository.Entry all : repo.getRepositoryEntriesAll()) {
            if (all.getResourcePackName().equals(PACK)) active.add(all);
        }
        repo.setRepositories(active);
        mc.gameSettings.resourcePacks.remove(PACK);
        mc.gameSettings.resourcePacks.add(PACK);
        mc.gameSettings.saveOptions();
        Music.stop();
        mc.refreshResources();
    }

    public static class Editor extends GuiScreen {
        private static final int[] PALETTE = {0xFF000000, 0xFF555555, 0xFFAAAAAA, 0xFFFFFFFF, 0xFF7A1020, 0xFFE02838, 0xFFFF8030, 0xFFFFD040,
                0xFF1E6B30, 0xFF30D060, 0xFF106070, 0xFF40E0FF, 0xFF1830A0, 0xFF4080FF, 0xFF3A2370, 0xFF8B5CF6,
                0xFFC9A8FF, 0xFFFF70B0, 0xFF5A3A1E, 0xFF9A6A38, 0xFFFFDCBE, 0xFFD8F4FF, 0xFFB0FF60, 0x00000000};
        private static final String[] BUTTONS = {"Кисть", "Заливка", "Пипетка", "Фиолет", "Золото", "Лёд", "Радуга", "Серый", "Нож", "Из файла",
                "Сброс", "Сохранить"};
        private static int item;
        private BufferedImage image;
        private int color = PALETTE[15], tool;
        private String status = "";

        private void load() {
            image = original(TEXTURES[item]);
            if (image == null) image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        }

        @Override
        public void initGui() {
            if (image == null) load();
        }

        private int cell() {
            return Math.max(6, Math.min((height - 58) / 16, (width - 200) / 16));
        }

        private int left() {
            return (width - cell() * 16) / 2;
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawRect(0, 0, width, height, 0xF0101420);
            int cell = cell(), left = left(), top = 26;
            drawCenteredString(fontRendererObj, "<   " + NAMES[item] + "   >", width / 2, 9, 0xFFFFFF);
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    int c = image.getRGB(x, y);
                    if ((c >>> 24) < 20) c = (x + y) % 2 == 0 ? 0xFF2A2F40 : 0xFF343A4E;
                    drawRect(left + x * cell, top + y * cell, left + x * cell + cell, top + y * cell + cell, c);
                }
            }
            for (int i = 0; i < PALETTE.length; i++) {
                int x = 8 + i % 4 * 20, y = 30 + i / 4 * 20;
                if (PALETTE[i] == color) drawRect(x - 2, y - 2, x + 18, y + 18, 0xFFFFFFFF);
                drawRect(x, y, x + 16, y + 16, PALETTE[i] == 0 ? 0xFF404050 : PALETTE[i]);
                if (PALETTE[i] == 0) drawString(fontRendererObj, "x", x + 5, y + 4, 0xFFFFFF);
            }
            for (int i = 0; i < BUTTONS.length; i++) {
                int x = width - 92 + i % 2 * 44, y = 30 + i / 2 * 22;
                Gfx.rect(x, y, 42, 19, 6, i == tool && i < 3 ? 0xFF7C4DDB : i == 11 ? 0xFF208850 : 0xFF2A3148);
                GlStateManager.pushMatrix();
                GlStateManager.translate(x + 21, y + 6, 0);
                GlStateManager.scale(0.75, 0.75, 1);
                drawCenteredString(fontRendererObj, BUTTONS[i], 0, 0, 0xFFFFFF);
                GlStateManager.popMatrix();
            }
            // как выглядит в размере предмета
            for (int x = 0; x < 16; x++) {
                for (int y = 0; y < 16; y++) {
                    int c = image.getRGB(x, y);
                    if ((c >>> 24) > 20) drawRect(width - 60 + x * 2, height - 62 + y * 2, width - 58 + x * 2, height - 60 + y * 2, c);
                }
            }
            drawCenteredString(fontRendererObj, status, width / 2, height - 24, 0xFFD060);
            drawCenteredString(fontRendererObj, "Назад", width / 2, height - 12, 0xA0A0B0);
        }

        private boolean paint(int mx, int my) {
            int cell = cell(), x = (mx - left()) / cell, y = (my - 26) / cell;
            if (mx < left() || my < 26 || x > 15 || y > 15) return false;
            if (tool == 2) {
                color = image.getRGB(x, y);
                tool = 0;
            } else if (tool == 1) {
                fill(x, y, image.getRGB(x, y), color);
            } else {
                image.setRGB(x, y, color);
            }
            return true;
        }

        private void fill(int x, int y, int from, int to) {
            if (x < 0 || y < 0 || x > 15 || y > 15 || from == to || image.getRGB(x, y) != from) return;
            image.setRGB(x, y, to);
            fill(x + 1, y, from, to);
            fill(x - 1, y, from, to);
            fill(x, y + 1, from, to);
            fill(x, y - 1, from, to);
        }

        private void button(int i) throws IOException {
            if (i < 3) {
                tool = i;
            } else if (i < 8) {
                image = recolor(image, i - 3);
            } else if (i == 8) {
                image = knife();
            } else if (i == 9) {
                File dir = new File(mc.mcDataDir, "config/waterclient/textures");
                dir.mkdirs();
                String name = TEXTURES[item].substring(TEXTURES[item].indexOf('/') + 1) + ".png";
                BufferedImage src = new File(dir, name).isFile() ? ImageIO.read(new File(dir, name)) : null;
                if (src == null) {
                    status = "Положи " + name + " в config/waterclient/textures";
                } else {
                    for (int x = 0; x < 16; x++) {
                        for (int y = 0; y < 16; y++) image.setRGB(x, y, src.getRGB(x * src.getWidth() / 16, y * src.getHeight() / 16));
                    }
                }
            } else if (i == 10) {
                if (file(TEXTURES[item]).delete()) apply();
                load();
                status = "Вернул обычную текстуру";
            } else {
                write(TEXTURES[item], image);
                apply();
                status = "Сохранено и включено";
            }
        }

        @Override
        protected void mouseClicked(int mx, int my, int button) throws IOException {
            if (paint(mx, my)) return;
            if (my < 22) {
                item = (item + (mx < width / 2 ? TEXTURES.length - 1 : 1)) % TEXTURES.length;
                load();
                status = "";
            } else if (my > height - 16 && Math.abs(mx - width / 2) < 40) {
                mc.displayGuiScreen(null);
            } else if (mx >= 8 && mx < 88 && my >= 30 && my < 150) {
                color = PALETTE[(my - 30) / 20 * 4 + (mx - 8) / 20];
                if (tool == 2) tool = 0;
            } else if (mx >= width - 92 && my >= 30 && my < 162) {
                int i = (my - 30) / 22 * 2 + Math.min(1, (mx - (width - 92)) / 44);
                if (i < BUTTONS.length) button(i);
            }
        }

        @Override
        protected void mouseClickMove(int mx, int my, int button, long time) {
            if (tool == 0) paint(mx, my);
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }
    }
}
