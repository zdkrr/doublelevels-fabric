import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public final class GeneratedVariantMaker {
    private static BufferedImage scale(BufferedImage source, int w, int h) {
        BufferedImage result = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g.drawImage(source, 0, 0, w, h, null);
        g.dispose();
        return result;
    }

    private static BufferedImage variant(BufferedImage source, int mode) {
        BufferedImage result = new BufferedImage(source.getWidth(), source.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < source.getHeight(); y++) for (int x = 0; x < source.getWidth(); x++) {
            int argb = source.getRGB(x, y);
            int a = (argb >>> 24) & 255;
            int r = (argb >>> 16) & 255, g = (argb >>> 8) & 255, b = argb & 255;
            if (mode == 1) { r = Math.min(255, r + 18); g = Math.min(255, g + 28); b = Math.min(255, b + 8); }
            if (mode == 2) { r = (int) (r * 0.72); g = Math.min(255, (int) (g * 0.92 + 12)); b = (int) (b * 0.72); }
            if (mode == 3) { int gray = (r * 3 + g * 5 + b * 2) / 10; r = gray / 2; g = gray / 2; b = gray / 2; }
            result.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
        }
        return result;
    }

    private static void write(BufferedImage image, File file) throws Exception { ImageIO.write(image, "png", file); }

    public static void main(String[] args) throws Exception {
        File sourceDir = new File(args[0]);
        File outDir = new File(args[1]);
        if (!outDir.exists() && !outDir.mkdirs()) throw new IllegalStateException("Cannot create " + outDir);
        BufferedImage branch = ImageIO.read(new File(sourceDir, "branch_normal.png"));
        BufferedImage selected = ImageIO.read(new File(sourceDir, "branch_selected.png"));
        BufferedImage button = ImageIO.read(new File(sourceDir, "button_normal.png"));
        BufferedImage title = ImageIO.read(new File(sourceDir, "title_plate.png"));
        BufferedImage toast = ImageIO.read(new File(sourceDir, "toast.png"));
        write(branch, new File(outDir, "branch_normal.png"));
        write(variant(branch, 1), new File(outDir, "branch_hover.png"));
        write(selected, new File(outDir, "branch_selected.png"));
        write(button, new File(outDir, "button_normal.png"));
        write(variant(button, 1), new File(outDir, "button_hover.png"));
        write(variant(button, 2), new File(outDir, "button_pressed.png"));
        write(variant(button, 3), new File(outDir, "button_disabled.png"));
        write(scale(toast, 112, 34), new File(outDir, "balance_badge.png"));
        write(scale(branch, 240, 26), new File(outDir, "section_header.png"));
        write(scale(button, 220, 24), new File(outDir, "cost_plate.png"));
        write(scale(title, 480, 44), new File(outDir, "title_plate.png"));
    }
}
