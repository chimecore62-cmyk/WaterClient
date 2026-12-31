package wc;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/** Новогодние подарки: 5 штук за каждый час игры, внутри эксклюзивная косметика. */
public class Gifts {
    public static final List<String> ITEMS = Arrays.asList("SnowmanPet", "TreeBack", "DeerAntlers", "RedNose", "ElfHat", "GiftBag",
            "CandyCanes", "StarCrown", "SnowflakeWings", "TinselAura", "NumbersOrbit", "Fireworks");
    private static final int PER_HOUR = 5, HOUR = 72000;
    private static final Random RANDOM = new Random();
    private final Minecraft mc = Minecraft.getMinecraft();
    private int ticks = Client.gift("ticks", 0), launch;

    public static boolean locked(String name) {
        return ITEMS.contains(name) && Client.gift("has." + name, 0) == 0;
    }

    public static int count() {
        return Client.gift("available", PER_HOUR);
    }

    /** Открывает один подарок и говорит, что внутри. */
    public static String open() {
        if (count() <= 0) return null;
        Client.setGift("available", count() - 1);
        List<String> left = new ArrayList<String>();
        for (String s : ITEMS) if (locked(s)) left.add(s);
        String got = null;
        if (!left.isEmpty()) {
            got = left.get(RANDOM.nextInt(left.size()));
            Client.setGift("has." + got, 1);
        }
        Client.save();
        salute();
        return got == null ? "Праздничный салют!" : WaterGui.label(got);
    }

    public static void salute() {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null || mc.thePlayer == null) return;
        int[] colors = {0xFF3040, 0x30FF70, 0xFFD040, 0x40C0FF, 0xFF70E0, 0xFFFFFF};
        NBTTagCompound burst = new NBTTagCompound();
        burst.setByte("Type", (byte) RANDOM.nextInt(5));
        burst.setIntArray("Colors", new int[]{colors[RANDOM.nextInt(6)], colors[RANDOM.nextInt(6)]});
        burst.setBoolean("Trail", true);
        burst.setBoolean("Flicker", RANDOM.nextBoolean());
        NBTTagList list = new NBTTagList();
        list.appendTag(burst);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("Explosions", list);
        mc.theWorld.makeFireworks(mc.thePlayer.posX + RANDOM.nextInt(17) - 8, mc.thePlayer.posY + 8 + RANDOM.nextInt(6),
                mc.thePlayer.posZ + RANDOM.nextInt(17) - 8, 0, 0, 0, tag);
    }

    @SubscribeEvent
    public void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || mc.theWorld == null || mc.isGamePaused()) return;
        ticks++;
        if (ticks >= HOUR) {
            ticks = 0;
            Client.setGift("available", count() + PER_HOUR);
            Extra.note("+" + PER_HOUR + " подарков! Открой в меню паузы!", true);
        }
        if (ticks % 1200 == 0) {
            Client.setGift("ticks", ticks);
            Client.save();
        }
        if (Client.on("Fireworks") && ++launch >= 30) {
            launch = 0;
            salute();
        }
    }

    @SubscribeEvent
    public void onHud(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || mc.thePlayer == null || mc.gameSettings.showDebugInfo) return;
        net.minecraft.client.gui.ScaledResolution sr = new net.minecraft.client.gui.ScaledResolution(mc);
        if (Client.on("TopGarland")) garland(sr.getScaledWidth(), 0);
        if (count() > 0 && Client.on("GiftCounter")) {
            String s = "Подарки: " + count();
            int w = mc.fontRendererObj.getStringWidth(s);
            Blur.panel(3, sr.getScaledHeight() / 2 + 46, w + 24, 16, 6, 0xB0301018);
            box(7, sr.getScaledHeight() / 2 + 49, 10);
            mc.fontRendererObj.drawStringWithShadow(s, 21, sr.getScaledHeight() / 2 + 50, 0xFFFFE080);
        }
    }

    /** Гирлянда поперёк экрана. */
    public static void garland(int width, int y) {
        long t = System.currentTimeMillis() / 400;
        int[] lamps = {0xFFFF3040, 0xFF30FF70, 0xFFFFD040, 0xFF40C0FF};
        for (int x = 0; x < width; x += 3) {
            int sag = (int) (Math.abs(Math.sin(x * Math.PI / 80)) * 6);
            Gui.drawRect(x, y + sag, x + 3, y + sag + 1, 0xFF1E5A30);
            if (x % 15 == 0) {
                int c = lamps[(int) ((x / 15 + t) % 4)];
                Gui.drawRect(x - 1, y + sag + 1, x + 3, y + sag + 6, c & 0x50FFFFFF);
                Gui.drawRect(x, y + sag + 1, x + 2, y + sag + 5, c);
            }
        }
    }

    public static void box(int x, int y, int s) {
        Gui.drawRect(x, y + s / 4, x + s, y + s, 0xFFD82838);
        Gui.drawRect(x - 1, y + s / 5, x + s + 1, y + s / 5 + Math.max(2, s / 5), 0xFFF04050);
        Gui.drawRect(x + s * 2 / 5, y + s / 5, x + s * 3 / 5, y + s, 0xFFFFD040);
        Gui.drawRect(x + s / 5, y, x + s * 2 / 5, y + s / 5, 0xFFFFD040);
        Gui.drawRect(x + s * 3 / 5, y, x + s * 4 / 5, y + s / 5, 0xFFFFD040);
    }

    public static class Screen extends GuiScreen {
        private final GuiScreen parent;
        private String result;
        private long opened;

        public Screen(GuiScreen parent) {
            this.parent = parent;
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawGradientRect(0, 0, width, height, 0xF0101830, 0xF0401020);
            double t = System.currentTimeMillis() % 1000000L / 1000.0;
            for (int i = 0; i < 80; i++) {
                int x = (int) ((i * 97 + Math.sin(t + i) * 8 + width) % width), y = (int) ((i * 53 + t * (18 + i % 4 * 8)) % height);
                drawRect(x, y, x + 2, y + 2, 0xC0FFFFFF);
            }
            garland(width, 2);
            drawCenteredString(fontRendererObj, "Новогодние подарки: " + count(), width / 2, 20, 0xFFE080);
            int size = 44, bounce = (int) (Math.abs(Math.sin(t * 3)) * 6);
            if (count() > 0) box(width / 2 - size / 2, height / 2 - size / 2 - bounce, size);
            drawCenteredString(fontRendererObj, count() > 0 ? "Нажми на подарок" : "Следующие 5 через час игры", width / 2, height / 2 + 34, 0xFFFFFF);
            if (result != null && System.currentTimeMillis() - opened < 5000) {
                drawCenteredString(fontRendererObj, "Внутри: " + result, width / 2, height / 2 + 50, 0x60FF90);
            }
            int open = 0;
            for (String s : ITEMS) if (!locked(s)) open++;
            drawCenteredString(fontRendererObj, "Открыто предметов: " + open + " из " + ITEMS.size() + " (вкладка NY в меню)", width / 2, height - 46, 0xC0C0D0);
            Gfx.rect(width / 2 - 50, height - 30, 100, 20, 8, 0xC0203050);
            drawCenteredString(fontRendererObj, "Назад", width / 2, height - 24, 0xFFFFFF);
        }

        @Override
        protected void mouseClicked(int x, int y, int button) throws IOException {
            if (y >= height - 30 && x > width / 2 - 50 && x < width / 2 + 50) {
                mc.displayGuiScreen(parent);
            } else if (Math.abs(x - width / 2) < 34 && Math.abs(y - height / 2) < 34 && count() > 0) {
                result = open();
                opened = System.currentTimeMillis();
            }
        }
    }
}
