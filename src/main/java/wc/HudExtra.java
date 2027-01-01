package wc;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.player.ClientPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.util.math.RayTraceResult;

import java.util.ArrayList;
import java.util.List;

/** Прицел, боевые надписи и столбик с информацией. */
final class HudExtra {
    private static final Minecraft mc = Minecraft.getInstance();

    static void draw(MatrixStack ms, int w, int h, int fps, long now) {
        ClientPlayerEntity p = mc.player;
        float cx = w / 2f, cy = h / 2f;
        if (Module.BARS.on()) {
            Gfx.rect(ms, 0, 0, w, h * 0.09f, 0, 0xFF000000);
            Gfx.rect(ms, 0, h * 0.91f, w, h * 0.09f, 0, 0xFF000000);
        }
        if (Module.LOW_HP.on() && p.getHealth() < 8 && p.isAlive()) {
            int a = (int) ((0.35 + Math.sin(now / 160.0) * 0.15) * 255 * (1 - p.getHealth() / 12));
            int c = a << 24 | 0xFF1030;
            for (int i = 0; i < 5; i++) {
                int edge = Gfx.fade(c, 1 - i / 5f), t = i * 4;
                Gfx.rect(ms, t, t, w - t * 2, 4, 0, edge);
                Gfx.rect(ms, t, h - t - 4, w - t * 2, 4, 0, edge);
                Gfx.rect(ms, t, t + 4, 4, h - t * 2 - 8, 0, edge);
                Gfx.rect(ms, w - t - 4, t + 4, 4, h - t * 2 - 8, 0, edge);
            }
        }
        if (Module.CROSSHAIR.on() && mc.options.getCameraType().isFirstPerson()) crosshair(ms, cx, cy, now);
        if (Module.MARKER.on() && now - Effects.hitAt < 250) {
            int c = Gfx.fade(Draw3D.color(Module.MARK_COLOR, 0), 1 - (now - Effects.hitAt) / 250f);
            ms.pushPose();
            ms.translate(cx, cy, 0);
            ms.mulPose(net.minecraft.util.math.vector.Vector3f.ZP.rotationDegrees(45));
            Gfx.rect(ms, -8, -0.75f, 5, 1.5f, 0, c);
            Gfx.rect(ms, 3, -0.75f, 5, 1.5f, 0, c);
            Gfx.rect(ms, -0.75f, -8, 1.5f, 5, 0, c);
            Gfx.rect(ms, -0.75f, 3, 1.5f, 5, 0, c);
            ms.popPose();
        }
        if (Module.COMBO.on() && Effects.combo > 1 && now - Effects.comboAt < 3000) {
            String s = Effects.combo + " COMBO";
            float size = 12 + Math.max(0, 1 - (now - Effects.comboAt) / 200f) * 5;
            Gfx.text(ms, s, cx - Gfx.width(s, size, true) / 2, cy - 38, size, Gfx.accent(), true);
        }
        if (Module.STREAK.on() && now - Effects.streakAt < 2200 && Effects.streak > 0) {
            String[] names = {"УБИЙСТВО", "ДВОЙНОЕ", "ТРОЙНОЕ", "ЖЁСТКО", "НЕУДЕРЖИМ", "ЛЕГЕНДА"};
            String s = names[Math.min(Effects.streak, names.length) - 1], n = "Серия: " + Effects.streak;
            float in = Math.min(1, (now - Effects.streakAt) / 200f);
            Gfx.alpha = Math.min(1, (2200 - (now - Effects.streakAt)) / 400f);
            float size = 30 - in * 12;
            Gfx.text(ms, s, cx - Gfx.width(s, size, true) / 2, h * 0.22f, size, Gfx.accent(), true);
            Gfx.text(ms, n, cx - Gfx.width(n, 9, false) / 2, h * 0.22f + 26, 9, 0xFFFFFFFF, false);
            Gfx.alpha = 1;
        }
        if (Module.DISTANCE.on() && now - Effects.hitAt < 1500) {
            String s = Math.round(Effects.distance * 10) / 10.0 + " бл.";
            Gfx.text(ms, s, cx - Gfx.width(s, 8, true) / 2, cy + 20, 8, 0xFFFFFFFF, true);
        }
        if (Module.COOLDOWN.on()) {
            float k = p.getAttackStrengthScale(0);
            if (k < 1) {
                Gfx.rect(ms, cx - 15, cy + 10, 30, 3, 1.5f, 0x60000000);
                Gfx.rect(ms, cx - 15, cy + 10, 30 * k, 3, 1.5f, Gfx.accent());
            }
        }
        if (Module.COMPASS.on()) compass(ms, w);
        if (Module.MODULE_LIST.on()) moduleList(ms, w);
        info(ms, w, h, now);
        warnings(ms, w, h, now);
        More.hud(ms, w, h, now);
    }

    private static void crosshair(MatrixStack ms, float x, float y, long now) {
        int c = Draw3D.color(Module.CROSS_COLOR, 0), style = Module.CROSS_STYLE.get();
        if (style == 1) {
            Gfx.rect(ms, x - 2, y - 2, 4, 4, 2, c);
        } else if (style == 2) {
            Gfx.border(ms, x - 5, y - 5, 10, 10, 5, c, 1);
            Gfx.rect(ms, x - 1, y - 1, 2, 2, 1, c);
        } else if (style == 3) {
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sy = -1; sy <= 1; sy += 2) {
                    Gfx.rect(ms, x + sx * 5 - (sx > 0 ? 3 : 0), y + sy * 5 - 0.5f, 3, 1, 0, c);
                    Gfx.rect(ms, x + sx * 5 - 0.5f, y + sy * 5 - (sy > 0 ? 3 : 0), 1, 3, 0, c);
                }
            }
        } else {
            ms.pushPose();
            ms.translate(x, y, 0);
            if (style == 4) ms.mulPose(net.minecraft.util.math.vector.Vector3f.ZP.rotationDegrees(now % 2400 / 2400f * 360));
            Gfx.rect(ms, -7, -0.5f, 5, 1, 0, c);
            Gfx.rect(ms, 2, -0.5f, 5, 1, 0, c);
            Gfx.rect(ms, -0.5f, -7, 1, 5, 0, c);
            Gfx.rect(ms, -0.5f, 2, 1, 5, 0, c);
            ms.popPose();
        }
    }

    private static void compass(MatrixStack ms, int width) {
        float cx = width / 2f, y = Module.WATERMARK.on() ? 46 : 6;
        Gfx.rect(ms, cx - 80, y, 160, 14, 6, 0xB0140D22);
        String[] sides = {"Ю", "ЮЗ", "З", "СЗ", "С", "СВ", "В", "ЮВ"};
        for (int i = 0; i < 8; i++) {
            float diff = net.minecraft.util.math.MathHelper.wrapDegrees(i * 45 - mc.player.yRot);
            if (Math.abs(diff) > 70) continue;
            float x = cx + diff;
            Gfx.text(ms, sides[i], x - Gfx.width(sides[i], 8, true) / 2, y + 2, 8, i % 2 == 0 ? 0xFFFFFFFF : 0xFF8A82A0, true);
        }
        Gfx.rect(ms, cx - 0.5f, y + 12, 1, 4, 0, Gfx.accent());
    }

    private static void moduleList(MatrixStack ms, int width) {
        List<String> names = new ArrayList<>();
        for (Module m : Module.ALL) if (m.on() && m != Module.MODULE_LIST) names.add(m.id);
        names.sort((a, b) -> Float.compare(Gfx.width(b, 7, true), Gfx.width(a, 7, true)));
        float y = Module.PLAYER.on() && Music.current() != null ? 70 : 4;
        int i = 0;
        for (String n : names) {
            if (y > mc.getWindow().getGuiScaledHeight() - 50) break;
            float tw = Gfx.width(n, 7, true);
            Gfx.rect(ms, width - tw - 9, y, tw + 7, 11, 3, 0x90140D22);
            Gfx.rect(ms, width - 2, y, 2, 11, 0, Gfx.accent());
            Gfx.text(ms, n, width - tw - 6, y + 0.5f, 7, i++ % 2 == 0 ? Gfx.accent() : 0xFFFFFFFF, true);
            y += 11.5f;
        }
    }

    private static int count(Item item) {
        int n = 0;
        for (ItemStack s : mc.player.inventory.items) if (s.getItem() == item) n += s.getCount();
        for (ItemStack s : mc.player.inventory.offhand) if (s.getItem() == item) n += s.getCount();
        return n;
    }

    private static String clock(long ms) {
        long s = ms / 1000;
        return s / 3600 + ":" + (s / 60 % 60 < 10 ? "0" : "") + s / 60 % 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    private static void info(MatrixStack ms, int width, int height, long now) {
        ClientPlayerEntity p = mc.player;
        List<String> out = new ArrayList<>();
        if (Module.SPEED.on()) out.add("Скорость: " + Math.round(Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 200) / 10.0 + " бл/с");
        if (Module.CPS.on()) out.add("CPS: " + Features.cps(Features.LEFT) + " | " + Features.cps(Features.RIGHT));
        if (Module.MEMORY.on()) {
            Runtime r = Runtime.getRuntime();
            out.add("Память: " + ((r.totalMemory() - r.freeMemory()) >> 20) + " / " + (r.maxMemory() >> 20) + " МБ");
        }
        if (Module.SESSION.on()) out.add("Игра " + clock(now - Features.STARTED) + " · убийств " + Effects.totalKills + " · смертей " + Features.deaths);
        if (Module.SERVER.on()) out.add("Сервер: " + (mc.getCurrentServer() == null ? "одиночная игра" : mc.getCurrentServer().ip));
        if (Module.BIOME.on()) {
            BlockPos at = p.blockPosition();
            net.minecraft.util.ResourceLocation biome = mc.level.getBiome(at).getRegistryName();
            out.add((biome == null ? "Биом" : biome.getPath().replace('_', ' ')) + " · день " + mc.level.getDayTime() / 24000
                    + " · свет " + mc.level.getMaxLocalRawBrightness(at));
        }
        if (Module.SATURATION.on()) out.add("Еда " + p.getFoodData().getFoodLevel() + " · насыщение " + Math.round(p.getFoodData().getSaturationLevel()));
        if (Module.ITEMS.on()) out.add("Тотемы " + count(Items.TOTEM_OF_UNDYING) + " · яблоки " + count(Items.GOLDEN_APPLE)
                + " · жемчуг " + count(Items.ENDER_PEARL) + " · стрелы " + count(Items.ARROW));
        if (Module.NETHER.on()) {
            boolean nether = mc.level.dimension() == net.minecraft.world.World.NETHER;
            double k = nether ? 8 : 0.125;
            out.add((nether ? "Обычный мир: " : "Незер: ") + (int) (p.getX() * k) + "  " + (int) (p.getZ() * k));
        }
        if (Module.TIMER.on()) out.add("Секундомер " + clock(now - Features.stopwatch));
        if (Module.DEATH_POINT.on() && Features.deathPoint != null) {
            int[] d = Features.deathPoint;
            out.add("Смерть: " + d[0] + " " + d[1] + " " + d[2] + " (" + (int) Math.sqrt(p.distanceToSqr(d[0], d[1], d[2])) + " бл.)");
        }
        if (Module.WAYPOINTS.on()) {
            for (int i = 1; i <= 3; i++) {
                if (!Extras.hasPoint(i) || Extras.point(i, "dim") != Extras.dimension()) continue;
                int far = (int) Math.sqrt(p.distanceToSqr(Extras.point(i, "x"), Extras.point(i, "y"), Extras.point(i, "z")));
                out.add("Метка " + i + ": " + far + " бл.");
            }
        }
        float y = height - 40 - out.size() * 13;
        if (Module.KEYS.on()) y -= 80;
        Extras.move("info");
        for (String s : out) {
            Gfx.rect(ms, 4, y, Gfx.width(s, 7.5f, true) + 12, 12, 4, 0xB0140D22);
            Gfx.text(ms, s, 10, y + 1, 7.5f, 0xFFFFFFFF, true);
            y += 13;
        }
        Extras.back();
        if (Module.BLOCK_NAME.on() && mc.hitResult instanceof BlockRayTraceResult && mc.hitResult.getType() == RayTraceResult.Type.BLOCK) {
            String s = mc.level.getBlockState(((BlockRayTraceResult) mc.hitResult).getBlockPos()).getBlock().getName().getString();
            float tw = Gfx.width(s, 8, true);
            Gfx.rect(ms, width / 2f - tw / 2 - 6, height - 62, tw + 12, 13, 5, 0xB0140D22);
            Gfx.text(ms, s, width / 2f - tw / 2, height - 60.5f, 8, 0xFFFFFFFF, true);
        }
    }

    private static void warnings(MatrixStack ms, int width, int height, long now) {
        String s = null;
        ItemStack held = mc.player.getMainHandItem();
        if (Module.DURABILITY.on() && held.isDamageableItem() && held.getMaxDamage() - held.getDamageValue() < held.getMaxDamage() / 10) {
            s = "Предмет скоро сломается!";
        } else if (Module.FOOD_WARN.on() && mc.player.getFoodData().getFoodLevel() <= 6) {
            s = "Пора поесть!";
        }
        if (s == null || now / 400 % 2 == 0) return;
        Gfx.text(ms, s, width / 2f - Gfx.width(s, 10, true) / 2, height * 0.68f, 10, 0xFFFF5060, true);
    }
}
