import cohorthub.ui.Icons;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/**
 * Draws the app icon from code (the same logo as inside the app) and writes:
 *   out/icon.iconset/*.png   -> turned into CohortHub.icns on macOS with "iconutil"
 *   out/CohortHub.ico        -> Windows icon (PNG images inside an .ico file)
 *   out/icon-256.png         -> for the download page
 * Usage: java -cp build/classes:packaging MakeIcons out
 */
public class MakeIcons {

    public static void main(String[] args) throws IOException {
        File out = new File(args.length > 0 ? args[0] : "out");
        File iconset = new File(out, "icon.iconset");
        iconset.mkdirs();

        // macOS: artwork sits inside a margin, like other Mac app icons
        int[] macSizes = {16, 32, 128, 256, 512};
        for (int s : macSizes) {
            ImageIO.write(draw(s, true), "png", new File(iconset, "icon_" + s + "x" + s + ".png"));
            ImageIO.write(draw(s * 2, true), "png", new File(iconset, "icon_" + s + "x" + s + "@2x.png"));
        }

        // Windows: full-size artwork
        int[] winSizes = {16, 24, 32, 48, 64, 128, 256};
        writeIco(new File(out, "CohortHub.ico"), winSizes);
        ImageIO.write(draw(256, false), "png", new File(out, "icon-256.png"));
        System.out.println("Icons written to " + out.getAbsolutePath());
    }

    private static BufferedImage draw(int size, boolean macMargin) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int pad = macMargin ? Math.round(size * 0.1f) : 0;
        g.translate(pad, pad);
        Icons.logo(size - 2 * pad).paintIcon(null, g, 0, 0);
        g.dispose();
        return img;
    }

    /** ICO file = small header + one directory entry per size + the PNG data of each size. */
    private static void writeIco(File file, int[] sizes) throws IOException {
        byte[][] pngs = new byte[sizes.length][];
        for (int i = 0; i < sizes.length; i++) {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            ImageIO.write(draw(sizes[i], false), "png", buf);
            pngs[i] = buf.toByteArray();
        }
        try (DataOutputStream out = new DataOutputStream(new FileOutputStream(file))) {
            writeShort(out, 0);              // reserved
            writeShort(out, 1);              // type 1 = icon
            writeShort(out, sizes.length);   // number of images
            int offset = 6 + 16 * sizes.length;
            for (int i = 0; i < sizes.length; i++) {
                out.writeByte(sizes[i] >= 256 ? 0 : sizes[i]);   // width (0 means 256)
                out.writeByte(sizes[i] >= 256 ? 0 : sizes[i]);   // height
                out.writeByte(0);                                // colours in palette
                out.writeByte(0);                                // reserved
                writeShort(out, 1);                              // colour planes
                writeShort(out, 32);                             // bits per pixel
                writeInt(out, pngs[i].length);                   // size of the data
                writeInt(out, offset);                           // where the data starts
                offset += pngs[i].length;
            }
            for (byte[] png : pngs) {
                out.write(png);
            }
        }
    }

    // ICO numbers are little-endian
    private static void writeShort(DataOutputStream out, int v) throws IOException {
        out.writeByte(v & 0xFF);
        out.writeByte((v >> 8) & 0xFF);
    }

    private static void writeInt(DataOutputStream out, int v) throws IOException {
        writeShort(out, v & 0xFFFF);
        writeShort(out, (v >> 16) & 0xFFFF);
    }
}
