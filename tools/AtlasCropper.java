import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

public final class AtlasCropper {
    private static BufferedImage crop(BufferedImage source, int x, int y, int w, int h, int outW, int outH) {
        BufferedImage result = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = result.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
        g.drawImage(source, 0, 0, outW, outH, x, y, x + w, y + h, null);
        g.dispose();
        return result;
    }

    public static void main(String[] args) throws Exception {
        BufferedImage source = ImageIO.read(new File(args[0]));
        File out = new File(args[1]);
        if (!out.exists() && !out.mkdirs()) throw new IllegalStateException("Cannot create " + out);
        save(source, out, "medieval_background.png", 20, 250, 715, 415, 512, 288);
        save(source, out, "title_plate.png", 780, 18, 730, 233, 480, 44);
        save(source, out, "branch_normal.png", 780, 294, 730, 174, 224, 38);
        save(source, out, "branch_selected.png", 780, 498, 730, 189, 224, 38);
        save(source, out, "button_normal.png", 45, 836, 453, 168, 192, 28);
        save(source, out, "toast.png", 580, 836, 556, 166, 320, 38);
        save(source, out, "progress_empty.png", 55, 710, 297, 83, 48, 14);
        save(source, out, "progress_filled.png", 416, 708, 292, 85, 48, 14);
    }

    private static void save(BufferedImage source, File out, String name, int x, int y, int w, int h, int outW, int outH) throws Exception {
        ImageIO.write(crop(source, x, y, w, h, outW, outH), "png", new File(out, name));
    }
}
