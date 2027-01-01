package wc;

/** Восемь видов ватермарки. */
public class Marks {
    public static void draw(float screenWidth, float y, String ping) {
        int style = Client.choice(8);
        int[] t = WaterGui.THEMES[Client.choice(7)];
        int a = 0xFF000000 | Client.color("Watermark", t[0]), b = Client.get("Watermark", "color") == 0 ? t[1] : a;
        String song = Music.line();
        String name = song == null ? "WaterClient" : song.length() > 34 ? song.substring(0, 33) + "..." : song;
        float nw = Gfx.width(name, 10, true), pw = Gfx.width(ping, 9, true);
        float w = 28 + nw + 10 + 13 + pw + 10, x = (screenWidth - w) / 2;
        int textColor = 0xFFFFFFFF;

        if (style == 0) {
            Blur.panel(x, y, w, 22, 11, 0x80404654);
        } else if (style == 1) {
            Blur.panel(x, y, w, 22, 11, 0xE0141821);
            Gfx.outline(x, y, w, 22, 11, a, b, 1, 2);
        } else if (style == 2) {
            Gfx.gradient(x, y, w, 22, 11, a, b);
        } else if (style == 4) {
            Blur.panel(x - 3, y, nw + 38, 22, 11, 0xD010131A);
            Blur.panel(x + nw + 39, y, pw + 27, 22, 11, 0xD010131A);
        } else if (style == 5) {
            for (int i = 3; i > 0; i--) Gfx.rect(x - i, y - i, w + i * 2, 22 + i * 2, 11 + i, a & 0x00FFFFFF | 0x30000000);
            Gfx.rect(x, y, w, 22, 11, 0xF00A0D14);
            Gfx.outline(x, y, w, 22, 11, a, b, 1.5f, 2);
        } else if (style == 6) {
            Gfx.rect(x, y, w, 22, 9, 0xF017212B);
            Gfx.rect(x, y + 14, 10, 8, 2, 0xF017212B);
        } else if (style == 7) {
            Blur.panel(x, y, w, 22, 3, 0xE0101018);
            Gfx.gradient(x, y, w, 2, 0, a, b);
        }

        if (style == 8) {
            Gfx.gradient(x, y, w, 22, 11, 0xF0C02038, 0xF0148A40);
            Gfx.outline(x, y, w, 22, 11, 0xFFFFD860, 0xFFFFD860, 1, 2);
            // снежная шапка и снежинки
            for (int i = 8; i < w - 10; i += 9) Gfx.rect(x + i, y - 2, 11, 4 + (i % 2) * 2, 2, 0xFFFFFFFF);
            double time = System.currentTimeMillis() / 700.0;
            for (int i = 0; i < 5; i++) Gfx.rect(x + (i * 37) % w, y + 4 + (time * 6 + i * 7) % 16, 2, 2, 1, 0x90FFFFFF);
        }

        if (style == 3) {
            Gfx.text(name, x + 29, y + 5, 10, 0xFF000000, true);
            Gfx.text(name, x + 28, y + 4, 10, a, true);
            Gfx.text("| " + ping, x + 34 + nw, y + 5, 9, textColor, true);
            return;
        }
        Gfx.rect(x + 4, y + 3, 16, 16, 8, style == 2 ? 0x50FFFFFF : a);
        String icon = style == 8 ? "27" : "W";
        Gfx.text(icon, x + 12 - Gfx.width(icon, 9, true) / 2, y + 4.5f, 9, textColor, true);
        // подсветка бежит по строке песни
        if (song != null) Gfx.rect(x + 23, y + 4, (nw + 4) * Music.progress(), 14, 5, a & 0x00FFFFFF | 0x80000000);
        Gfx.text(name, x + 25, y + 4, 10, textColor, true);
        float px = x + 25 + nw + 12;
        for (int i = 0; i < 3; i++) Gfx.rect(px + i * 3, y + 13 - i * 2.5, 2, 3 + i * 2.5, 0.5, 0xFF6EE7B7);
        Gfx.text(ping, px + 13, y + 5, 9, textColor, true);
    }
}
