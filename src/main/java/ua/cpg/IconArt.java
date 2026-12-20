package ua.cpg;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class IconArt {
    private static final int MAX_SIDE = 1024;
    private static final int COVERAGE = 128;

    private IconArt() {
    }

    public static String[] load(Path file) throws IOException {
        try (InputStream stream = Files.newInputStream(file)) {
            BufferedImage image = ImageIO.read(stream);
            if (image == null) {
                throw new IOException("not an image this system can read: " + file.getFileName());
            } else if (image.getWidth() > 1024 || image.getHeight() > 1024) {
                throw new IOException("image is " + image.getWidth() + "x" + image.getHeight() + "; icons are read up to 1024 a side");
            } else {
                return reduce(image);
            }
        }
    }

    static String[] reduce(BufferedImage image) {
        boolean useAlpha = hasTransparency(image);
        int width = image.getWidth();
        int height = image.getHeight();
        String[] rows = new String[8];

        for (int row = 0; row < 8; row++) {
            StringBuilder line = new StringBuilder(8);

            for (int column = 0; column < 8; column++) {
                int fromX = column * width / 8;
                int toX = Math.max(fromX + 1, (column + 1) * width / 8);
                int fromY = row * height / 8;
                int toY = Math.max(fromY + 1, (row + 1) * height / 8);
                line.append((char)(covered(image, fromX, toX, fromY, toY, useAlpha) ? '#' : ' '));
            }

            rows[row] = line.toString();
        }

        return rows;
    }

    private static boolean covered(BufferedImage image, int fromX, int toX, int fromY, int toY, boolean useAlpha) {
        long total = 0L;
        int counted = 0;

        for (int y = fromY; y < toY && y < image.getHeight(); y++) {
            for (int x = fromX; x < toX && x < image.getWidth(); x++) {
                int argb = image.getRGB(x, y);
                total += useAlpha ? alphaOf(argb) : 255 - luminanceOf(argb);
                counted++;
            }
        }

        return counted > 0 && total / counted >= 128L;
    }

    private static boolean hasTransparency(BufferedImage image) {
        if (!image.getColorModel().hasAlpha()) {
            return false;
        }

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (alphaOf(image.getRGB(x, y)) < 250) {
                    return true;
                }
            }
        }

        return false;
    }

    private static int alphaOf(int argb) {
        return argb >>> 24 & 0xFF;
    }

    private static int luminanceOf(int argb) {
        int r = argb >> 16 & 0xFF;
        int g = argb >> 8 & 0xFF;
        int b = argb & 0xFF;
        return (r * 299 + g * 587 + b * 114) / 1000;
    }
}
