package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.SoundCategory;
import net.minecraft.client.audio.SoundHandler;
import net.minecraft.client.audio.SoundManager;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.input.Mouse;
import paulscode.sound.SoundSystem;

import java.io.File;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Плеер своих песен (.ogg и .wav) с текстом из файла .lrc. */
public class Music {
    private static final String SOURCE = "waterclient_music";
    private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,3}):(\\d{1,2}(?:\\.\\d+)?)\\]");
    private static final List<Long> times = new ArrayList<Long>();
    private static final List<String> words = new ArrayList<String>();
    private static File current;
    private static long started;
    private static float volume = 0.7f;

    public static File folder() {
        File f = new File(Minecraft.getMinecraft().mcDataDir, "config/waterclient/music");
        f.mkdirs();
        return f;
    }

    static List<File> songs() {
        List<File> out = new ArrayList<File>();
        File[] all = folder().listFiles();
        if (all != null) {
            for (File f : all) {
                String n = f.getName().toLowerCase();
                if (n.endsWith(".ogg") || n.endsWith(".wav")) out.add(f);
            }
        }
        Collections.sort(out);
        return out;
    }

    private static Object field(Object from, Class<?> type) throws IllegalAccessException {
        for (Field f : from.getClass().getDeclaredFields()) {
            if (type.isAssignableFrom(f.getType())) {
                f.setAccessible(true);
                return f.get(from);
            }
        }
        return null;
    }

    private static SoundSystem system() {
        try {
            SoundHandler handler = Minecraft.getMinecraft().getSoundHandler();
            Object manager = field(handler, SoundManager.class);
            return manager == null ? null : (SoundSystem) field(manager, SoundSystem.class);
        } catch (IllegalAccessException e) {
            return null;
        }
    }

    static String title(File f) {
        String n = f.getName();
        return n.substring(0, n.lastIndexOf('.'));
    }

    static void play(File file) {
        SoundSystem s = system();
        if (s == null) return;
        try {
            stop();
            s.newStreamingSource(false, SOURCE, file.toURI().toURL(), file.getName(), false, 0, 0, 0, 0, 0);
            s.setVolume(SOURCE, level());
            s.play(SOURCE);
            current = file;
            started = System.currentTimeMillis();
            lyrics(file);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    static void stop() {
        SoundSystem s = system();
        if (s != null && current != null) {
            s.stop(SOURCE);
            s.removeSource(SOURCE);
        }
        current = null;
    }

    private static float level() {
        return volume * Minecraft.getMinecraft().gameSettings.getSoundLevel(SoundCategory.MASTER);
    }

    private static void step(int direction) {
        List<File> all = songs();
        if (all.isEmpty()) {
            stop();
            return;
        }
        int i = current == null ? 0 : (all.indexOf(current) + direction + all.size()) % all.size();
        play(all.get(Math.max(0, i)));
    }

    private static void lyrics(File song) {
        times.clear();
        words.clear();
        File lrc = new File(song.getParentFile(), title(song) + ".lrc");
        if (!lrc.isFile()) return;
        try {
            // порядок строк в файле может быть любым
            TreeMap<Long, String> sorted = new TreeMap<Long, String>();
            for (String line : Files.readAllLines(lrc.toPath(), Charset.forName("UTF-8"))) {
                Matcher m = STAMP.matcher(line);
                List<Long> stamps = new ArrayList<Long>();
                int end = 0;
                while (m.find()) {
                    stamps.add(Long.parseLong(m.group(1)) * 60000 + (long) (Double.parseDouble(m.group(2)) * 1000));
                    end = m.end();
                }
                for (Long t : stamps) sorted.put(t, line.substring(end).trim());
            }
            times.addAll(sorted.keySet());
            words.addAll(sorted.values());
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private static int index() {
        if (current == null) return -1;
        long at = System.currentTimeMillis() - started;
        int i = -1;
        while (i + 1 < times.size() && times.get(i + 1) <= at) i++;
        return i;
    }

    /** Что показать в ватермарке: строка песни или название. null, если тихо. */
    public static String line() {
        if (current == null) return null;
        int i = index();
        return i < 0 || words.get(i).isEmpty() ? title(current) : words.get(i);
    }

    public static float progress() {
        int i = index();
        if (i < 0) return 0;
        long from = times.get(i), to = i + 1 < times.size() ? times.get(i + 1) : from + 4000;
        return Math.min(1, (System.currentTimeMillis() - started - from) / (float) Math.max(1, to - from));
    }

    private int shown = -1;
    private double[] anchor;
    private final Random random = new Random();

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || current == null) return;
        SoundSystem s = system();
        if (s == null) return;
        s.setVolume(SOURCE, level());
        if (System.currentTimeMillis() - started > 3000 && !s.playing(SOURCE)) step(1);
    }

    // слова висят в мире перед игроком, как на видео
    @SubscribeEvent
    public void onWorld(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        int i = index();
        if (i < 0 || mc.thePlayer == null || !Client.on("Lyrics3D") || words.get(i).isEmpty()) return;
        if (i != shown || anchor == null) {
            shown = i;
            double yaw = Math.toRadians(mc.thePlayer.rotationYaw + random.nextInt(41) - 20);
            anchor = new double[]{mc.thePlayer.posX - Math.sin(yaw) * 4, mc.thePlayer.posY + 1.6 + random.nextDouble(),
                    mc.thePlayer.posZ + Math.cos(yaw) * 4, random.nextInt(17) - 8};
        }
        long age = System.currentTimeMillis() - started - times.get(i);
        String[] parts = words.get(i).split(" ");
        float k = progress();
        GlStateManager.pushMatrix();
        GlStateManager.translate(anchor[0] - mc.getRenderManager().viewerPosX, anchor[1] - mc.getRenderManager().viewerPosY,
                anchor[2] - mc.getRenderManager().viewerPosZ);
        GlStateManager.rotate(-mc.getRenderManager().playerViewY, 0, 1, 0);
        GlStateManager.rotate(mc.getRenderManager().playerViewX, 1, 0, 0);
        GlStateManager.rotate((float) anchor[3], 0, 0, 1);
        GlStateManager.scale(-0.028f, -0.028f, 0.028f);
        GlStateManager.disableLighting();
        GlStateManager.enableBlend();
        int visible = Math.min(parts.length, 1 + (int) (k * 1.5f * parts.length));
        List<String> rows = mc.fontRendererObj.listFormattedStringToWidth(join(parts, visible), 120);
        int alpha = (int) Math.max(30, Math.min(255, age * 2));
        for (int r = 0; r < rows.size(); r++) {
            int half = mc.fontRendererObj.getStringWidth(rows.get(r)) / 2, y = (r - rows.size() / 2) * 12;
            mc.fontRendererObj.drawString(rows.get(r), -half + 1, y + 1, alpha << 24 | Extra.accent() & 0xFFFFFF);
            mc.fontRendererObj.drawString(rows.get(r), -half, y, alpha << 24 | 0xFFFFFF);
        }
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }

    private static String join(String[] parts, int n) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < n; i++) b.append(i > 0 ? " " : "").append(parts[i]);
        return b.toString();
    }

    public static class Screen extends GuiScreen {
        private int scroll, lastY, pressY;

        private int rows() {
            return Math.max(1, (height - 96) / 18);
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawDefaultBackground();
            drawCenteredString(fontRendererObj, "Мои песни", width / 2, 12, 0xFFFFFF);
            List<File> all = songs();
            scroll = Math.max(0, Math.min(scroll, all.size() - rows()));
            if (all.isEmpty()) {
                drawCenteredString(fontRendererObj, "Положи .ogg или .wav в папку", width / 2, 50, 0xFFD060);
                drawCenteredString(fontRendererObj, "config/waterclient/music", width / 2, 64, 0xFFFFFF);
                drawCenteredString(fontRendererObj, "Текст: файл .lrc с тем же названием", width / 2, 82, 0xA0A0B0);
            }
            for (int i = 0; i < rows() && i + scroll < all.size(); i++) {
                File f = all.get(i + scroll);
                int y = 30 + i * 18;
                Gfx.rect(width / 2 - 120, y, 240, 16, 6, f.equals(current) ? 0xE0704CC0 : 0xB0202432);
                drawCenteredString(fontRendererObj, fontRendererObj.trimStringToWidth(title(f), 230), width / 2, y + 4, 0xFFFFFF);
            }
            String[] buttons = {"<<", "Стоп", ">>", "Тише", "Громче", "Назад"};
            for (int i = 0; i < 6; i++) {
                int x = width / 2 - 150 + i * 50;
                Gfx.rect(x + 1, height - 40, 48, 18, 7, 0xD0303850);
                drawCenteredString(fontRendererObj, buttons[i], x + 25, height - 35, 0xFFFFFF);
            }
            drawCenteredString(fontRendererObj, "Громкость " + Math.round(volume * 100) + "%", width / 2, height - 54, 0xA0A0B0);
        }

        @Override
        public void handleMouseInput() throws IOException {
            super.handleMouseInput();
            int wheel = Mouse.getEventDWheel();
            if (wheel != 0) scroll += wheel > 0 ? -1 : 1;
        }

        @Override
        protected void mouseClicked(int x, int y, int button) throws IOException {
            lastY = pressY = y;
            if (y >= height - 40 && y < height - 22 && x >= width / 2 - 150 && x < width / 2 + 150) {
                int i = (x - (width / 2 - 150)) / 50;
                if (i == 0) step(-1);
                else if (i == 1) stop();
                else if (i == 2) step(1);
                else if (i == 3) volume = Math.max(0.1f, volume - 0.1f);
                else if (i == 4) volume = Math.min(1f, volume + 0.1f);
                else mc.displayGuiScreen(null);
            }
        }

        @Override
        protected void mouseClickMove(int x, int y, int button, long time) {
            if (Math.abs(y - lastY) >= 18) {
                scroll += y < lastY ? 1 : -1;
                lastY = y;
            }
        }

        // песня включается при отпускании, чтобы свайп не запускал её
        @Override
        protected void mouseReleased(int x, int y, int state) {
            List<File> all = songs();
            int row = (y - 30) / 18;
            if (state == 0 && Math.abs(y - pressY) < 6 && y >= 30 && row < rows() && row + scroll < all.size() && Math.abs(x - width / 2) < 120) {
                play(all.get(row + scroll));
            }
        }
    }
}
