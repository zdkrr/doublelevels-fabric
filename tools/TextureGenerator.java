import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Random;

/** Hand-authored pixel-art atlas for the Double Levels release GUI. */
public final class TextureGenerator {
    private static final Color GOLD_DARK = new Color(0x704317);
    private static final Color GOLD = new Color(0xc58b28);
    private static final Color GOLD_LIGHT = new Color(0xffdf68);
    private static final Color EMERALD = new Color(0x62b83b);
    private static final Color EMERALD_BRIGHT = new Color(0xa6ff55);
    private static final Color INK = new Color(0x0b0e13);
    private static final Color STONE = new Color(0x171b22);
    private static final Color WOOD = new Color(0x241815);

    public static void main(String[] args) throws Exception {
        File out = new File(args.length == 0 ? "src/main/resources/assets/doublelevels/textures/gui" : args[0]);
        if (!out.exists() && !out.mkdirs()) throw new IllegalStateException("Could not create " + out);
        write(background(), out, "medieval_background.png");
        write(panel(512, 320), out, "panel.png");
        write(titlePlate(480, 44), out, "title_plate.png");
        write(balanceBadge(112, 34), out, "balance_badge.png");
        write(sectionHeader(240, 26), out, "section_header.png");
        write(costPlate(220, 24), out, "cost_plate.png");
        write(toast(320, 38), out, "toast.png");
        write(button(192, 28, 0), out, "button_normal.png");
        write(button(192, 28, 1), out, "button_hover.png");
        write(button(192, 28, 2), out, "button_pressed.png");
        write(button(192, 28, 3), out, "button_disabled.png");
        write(branch(224, 38, 0), out, "branch_normal.png");
        write(branch(224, 38, 1), out, "branch_hover.png");
        write(branch(224, 38, 2), out, "branch_selected.png");
        write(progress(48, 14, false), out, "progress_empty.png");
        write(progress(48, 14, true), out, "progress_filled.png");
        File particleDir = new File(out.getParentFile().getParentFile(), "particles");
        if (!particleDir.exists() && !particleDir.mkdirs()) throw new IllegalStateException("Could not create particles");
        write(spark(), particleDir, "level_spark.png");
    }

    private static BufferedImage background() {
        BufferedImage image = new BufferedImage(512, 288, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        g.setColor(new Color(0x080a0e)); g.fillRect(0, 0, 512, 288);
        g.setColor(new Color(0x11151b)); g.fillRect(8, 8, 496, 272);
        // Large ashlar blocks with restrained, readable pixel cracks.
        for (int row = 0; row < 17; row++) {
            int y = 16 + row * 15;
            int offset = (row & 1) == 0 ? 0 : 28;
            for (int x = 12 - offset; x < 512; x += 56) {
                int left = Math.max(12, x + 3);
                int right = Math.min(500, x + 51);
                g.setColor(new Color(0x20262d)); g.fillRect(left, y, Math.max(1, right - left), 2);
                g.setColor(new Color(0x0c1015)); g.fillRect(left + 3, y + 11, Math.max(1, right - left - 8), 2);
                if ((row + x) % 3 == 0) {
                    g.setColor(new Color(0x35312a)); g.fillRect(left + 12, y + 5, 6, 1);
                    g.fillRect(left + 17, y + 6, 1, 4);
                }
            }
        }
        // Outer timber and brass frame.
        g.setColor(new Color(0x3a2419)); g.fillRect(3, 3, 506, 8); g.fillRect(3, 277, 506, 8);
        g.fillRect(3, 3, 8, 282); g.fillRect(501, 3, 8, 282);
        g.setColor(GOLD_DARK); g.fillRect(10, 10, 492, 4); g.fillRect(10, 274, 492, 4);
        g.fillRect(10, 10, 4, 268); g.fillRect(498, 10, 4, 268);
        g.setColor(GOLD); g.fillRect(16, 16, 480, 2); g.fillRect(16, 270, 480, 2);
        for (int x = 24; x < 490; x += 32) {
            g.setColor(new Color(0x6a431f)); g.fillRect(x, 5, 16, 4); g.fillRect(x, 279, 16, 4);
        }
        pillar(g, 26, 42); pillar(g, 474, 42);
        hangingBanner(g, 61, 25); hangingBanner(g, 437, 25);
        rune(g, 36, 104); rune(g, 466, 104);
        rune(g, 36, 196); rune(g, 466, 196);
        crystal(g, 256, 28, 18);
        candle(g, 40, 246); candle(g, 472, 246);
        g.dispose();
        return image;
    }

    private static BufferedImage panel(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        g.setColor(new Color(0xf00d1118, true)); g.fillRect(0, 0, w, h);
        g.setColor(new Color(0xff131922, true)); g.fillRect(9, 9, w - 18, h - 18);
        for (int y = 20; y < h - 18; y += 16) {
            g.setColor(new Color(0x231e21)); g.fillRect(16, y, w - 32, 1);
            g.setColor(new Color(0x0b1017)); g.fillRect(20, y + 8, w - 40, 1);
        }
        g.setColor(new Color(0x432819)); g.fillRect(0, 0, w, 5); g.fillRect(0, h - 5, w, 5);
        g.fillRect(0, 0, 5, h); g.fillRect(w - 5, 0, 5, h);
        g.setColor(GOLD_DARK); g.fillRect(7, 7, w - 14, 3); g.fillRect(7, h - 10, w - 14, 3);
        g.fillRect(7, 7, 3, h - 14); g.fillRect(w - 10, 7, 3, h - 14);
        g.setColor(GOLD); g.fillRect(14, 13, w - 28, 2); g.fillRect(14, h - 15, w - 28, 2);
        corner(g, 12, 12, false, false); corner(g, w - 28, 12, true, false);
        corner(g, 12, h - 28, false, true); corner(g, w - 28, h - 28, true, true);
        for (int x = 24; x < w - 22; x += 34) {
            g.setColor(new Color(0x443020)); g.fillRect(x, 18, 19, 2); g.fillRect(x + 7, h - 20, 13, 2);
        }
        g.dispose();
        return image;
    }

    private static BufferedImage titlePlate(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        plaque(g, w, h, new Color(0x163c27), new Color(0x0e251b), GOLD);
        g.setColor(EMERALD); g.fillRect(22, 8, w - 44, 2); g.fillRect(22, h - 10, w - 44, 2);
        filigree(g, 28, h / 2, w - 56, EMERALD_BRIGHT);
        g.dispose(); return image;
    }

    private static BufferedImage balanceBadge(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        plaque(g, w, h, new Color(0x33231a), new Color(0x18141a), GOLD);
        g.setColor(GOLD_LIGHT); g.fillRect(12, 8, 3, 3); g.fillRect(w - 15, 8, 3, 3);
        g.dispose(); return image;
    }

    private static BufferedImage sectionHeader(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        plaque(g, w, h, new Color(0x222b22), new Color(0x11171a), GOLD_DARK);
        g.setColor(EMERALD); g.fillRect(12, h - 6, w - 24, 2);
        g.setColor(GOLD); g.fillRect(12, 5, w - 24, 1);
        g.dispose(); return image;
    }

    private static BufferedImage costPlate(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        plaque(g, w, h, new Color(0x36231a), new Color(0x1a1415), GOLD_DARK);
        g.setColor(GOLD); g.fillRect(12, 5, w - 24, 2); g.fillRect(12, h - 7, w - 24, 2);
        g.dispose(); return image;
    }

    private static BufferedImage toast(int w, int h) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        plaque(g, w, h, new Color(0x173924), new Color(0x0b1215), GOLD);
        g.setColor(EMERALD_BRIGHT); g.fillRect(16, 8, 3, 22); g.fillRect(w - 19, 8, 3, 22);
        g.setColor(new Color(0x77c74c)); g.fillRect(28, 8, w - 56, 1); g.fillRect(28, h - 9, w - 56, 1);
        filigree(g, 27, h / 2, w - 54, GOLD_LIGHT);
        g.dispose(); return image;
    }

    private static BufferedImage button(int w, int h, int state) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        Color outer = state == 3 ? new Color(0x4d5050) : state == 1 ? GOLD_LIGHT : GOLD;
        Color inner = state == 3 ? new Color(0x242a2d) : state == 2 ? new Color(0x1b4a2d) : state == 1 ? new Color(0x314e31) : new Color(0x202a2b);
        plaque(g, w, h, inner, new Color(0x0e1518), outer);
        g.setColor(state == 3 ? new Color(0x596060) : state == 1 ? EMERALD_BRIGHT : new Color(0x4e8d49));
        g.fillRect(12, 7, w - 24, 2);
        g.setColor(new Color(0x0b1115)); g.fillRect(12, h - 9, w - 24, 2);
        if (state != 3) filigree(g, 14, h / 2, w - 28, state == 1 ? EMERALD_BRIGHT : new Color(0x376b3b));
        g.dispose(); return image;
    }

    private static BufferedImage branch(int w, int h, int state) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        Color outer = state == 2 ? GOLD_LIGHT : state == 1 ? GOLD_LIGHT : GOLD;
        Color inner = state == 2 ? new Color(0x1b5630) : state == 1 ? new Color(0x2d4430) : new Color(0x1d2829);
        plaque(g, w, h, inner, new Color(0x0c1317), outer);
        g.setColor(state == 2 ? EMERALD_BRIGHT : state == 1 ? new Color(0x8bcf51) : new Color(0x397349));
        g.fillRect(12, 7, w - 24, 2);
        g.setColor(new Color(0x10181b)); g.fillRect(12, h - 9, w - 24, 2);
        g.setColor(state == 2 ? new Color(0x4a9b48) : new Color(0x294e37));
        for (int x = 22; x < w - 20; x += 28) {
            g.fillRect(x, h / 2, 8, 1); g.fillRect(x + 4, h / 2 - 2, 1, 5);
        }
        corner(g, 5, 5, false, false); corner(g, w - 11, 5, true, false);
        corner(g, 5, h - 11, false, true); corner(g, w - 11, h - 11, true, true);
        g.dispose(); return image;
    }

    private static BufferedImage progress(int w, int h, boolean filled) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        g.setColor(new Color(0x5b3b1c)); g.fillRect(0, 2, w, h - 4);
        g.setColor(GOLD); g.fillRect(1, 1, w - 2, 2); g.fillRect(1, h - 3, w - 2, 2);
        g.setColor(filled ? new Color(0x245e2b) : new Color(0x11161b)); g.fillRect(4, 4, w - 8, h - 8);
        g.setColor(filled ? EMERALD : new Color(0x292d32)); g.fillRect(5, 5, w - 10, 2);
        if (filled) {
            g.setColor(EMERALD_BRIGHT); g.fillRect(8, 7, w - 16, 2);
            g.setColor(new Color(0xd0ff91)); g.fillRect(10, 7, 5, 1);
        }
        g.dispose(); return image;
    }

    private static void plaque(Graphics2D g, int w, int h, Color fill, Color shadow, Color edge) {
        g.setColor(shadow); g.fillRect(0, 4, w, h - 8); g.fillRect(4, 0, w - 8, h);
        g.setColor(edge); g.fillRect(4, 0, w - 8, 2); g.fillRect(4, h - 2, w - 8, 2);
        g.fillRect(0, 4, 2, h - 8); g.fillRect(w - 2, 4, 2, h - 8);
        g.setColor(new Color(0x51331b));
        g.fillRect(2, 2, 5, 4); g.fillRect(w - 7, 2, 5, 4);
        g.fillRect(2, h - 6, 5, 4); g.fillRect(w - 7, h - 6, 5, 4);
        g.setColor(fill); g.fillRect(7, 5, w - 14, h - 10);
    }

    private static void filigree(Graphics2D g, int x, int y, int w, Color color) {
        g.setColor(color);
        g.fillRect(x, y, 8, 1); g.fillRect(x + 4, y - 2, 1, 5);
        g.fillRect(x + w - 8, y, 8, 1); g.fillRect(x + w - 5, y - 2, 1, 5);
        if (w > 80) {
            g.fillRect(x + 18, y - 1, 5, 1); g.fillRect(x + 25, y - 2, 3, 1);
            g.fillRect(x + w - 28, y - 2, 3, 1); g.fillRect(x + w - 23, y - 1, 5, 1);
        }
    }

    private static BufferedImage spark() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = pixel(image);
        g.setColor(new Color(0x00000000, true)); g.fillRect(0, 0, 16, 16);
        g.setColor(new Color(0x244d22, true)); g.fillRect(7, 1, 2, 14); g.fillRect(1, 7, 14, 2);
        g.setColor(new Color(0x6fff49, true)); g.fillRect(7, 3, 2, 10); g.fillRect(3, 7, 10, 2);
        g.setColor(new Color(0xc9ff9b, true)); g.fillRect(7, 6, 2, 4); g.fillRect(6, 7, 4, 2);
        g.dispose(); return image;
    }

    private static void rune(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x5a4a31));
        g.fillRect(x, y, 2, 20); g.fillRect(x + 9, y + 4, 2, 20);
        g.fillRect(x + 2, y + 8, 7, 2); g.fillRect(x + 2, y + 15, 7, 2);
        g.fillRect(x + 4, y + 2, 2, 5);
    }

    private static void pillar(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x35271f)); g.fillRect(x, y, 14, 210);
        g.setColor(new Color(0x65462b)); g.fillRect(x + 2, y + 4, 4, 202);
        g.setColor(new Color(0x171419)); g.fillRect(x + 10, y + 4, 2, 202);
        for (int yy = y + 9; yy < y + 204; yy += 17) {
            g.setColor(new Color(0x8a632c)); g.fillRect(x - 2, yy, 18, 2);
        }
    }

    private static void hangingBanner(Graphics2D g, int x, int y) {
        g.setColor(new Color(0x1f4d2a)); g.fillRect(x, y, 16, 58);
        g.setColor(GOLD); g.fillRect(x, y, 2, 58); g.fillRect(x + 14, y, 2, 58);
        g.fillRect(x + 3, y + 54, 10, 3);
        g.setColor(EMERALD); g.fillRect(x + 5, y + 10, 6, 4); g.fillRect(x + 4, y + 25, 8, 2);
    }

    private static void crystal(Graphics2D g, int x, int y, int s) {
        g.setColor(new Color(0x1c4a26)); g.fillRect(x - s / 2, y - s / 2, s, s);
        g.setColor(EMERALD_BRIGHT); g.fillRect(x - 2, y - s / 2, 4, s); g.fillRect(x - s / 2, y - 2, s, 4);
        g.setColor(new Color(0xe0ffad)); g.fillRect(x - 1, y - s / 2 + 3, 2, 5);
    }

    private static void candle(Graphics2D g, int x, int y) {
        g.setColor(new Color(0xbd8b3d)); g.fillRect(x - 3, y, 6, 19);
        g.setColor(new Color(0xffeea0)); g.fillRect(x - 1, y - 5, 2, 5);
        g.setColor(new Color(0xe9a33b)); g.fillRect(x - 2, y - 2, 4, 2);
    }

    private static void corner(Graphics2D g, int x, int y, boolean flipX, boolean flipY) {
        g.setColor(GOLD);
        int sx = flipX ? -1 : 1, sy = flipY ? -1 : 1;
        g.fillRect(x + (flipX ? 8 : 0), y + (flipY ? 8 : 0), 8 * sx, 2 * sy);
        g.fillRect(x + (flipX ? 8 : 0), y + (flipY ? 8 : 0), 2 * sx, 8 * sy);
        g.setColor(GOLD_LIGHT);
        g.fillRect(x + (flipX ? 5 : 2), y + (flipY ? 5 : 2), 3, 3);
    }

    private static Graphics2D pixel(BufferedImage image) {
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        return g;
    }

    private static void write(BufferedImage image, File out, String name) throws Exception {
        ImageIO.write(image, "png", new File(out, name));
    }
}






