package dev.vincentchambers.aurora.theme;

import dev.vincentchambers.aurora.core.Colors;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

/** Builds a theme from the colours of a picture. Everything happens in memory on this computer; the picture is only read. */
public final class PictureTheme {
    private static final int CLUSTERS = 8;
    private static final int ROUNDS = 12;
    private static final int SIDE = 128;
    private static final long MAX_BYTES = 100L * 1024 * 1024;

    /** A main colour of the picture and the share of the picture it covers. */
    public record Swatch(int color, double share) {
    }

    private PictureTheme() {
    }

    public static boolean readable(Path file) {
        String n = file.getFileName().toString().toLowerCase(Locale.ROOT);
        return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".bmp") || n.endsWith(".gif");
    }

    /** Main colours, most common first. Large pictures are thinned out while decoding. */
    public static List<Swatch> read(Path file) throws IOException {
        if (Files.size(file) > MAX_BYTES) {
            throw new IOException("The picture is too large");
        }
        try (ImageInputStream in = ImageIO.createImageInputStream(file.toFile())) {
            var readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) {
                throw new IOException("Not a picture that can be read");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int every = Math.max(1, Math.min(reader.getWidth(0), reader.getHeight(0)) / SIDE);
                ImageReadParam p = reader.getDefaultReadParam();
                p.setSourceSubsampling(every, every, 0, 0);
                BufferedImage image = reader.read(0, p);
                int[] pixels = image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
                return quantise(pixels);
            } finally {
                reader.dispose();
            }
        } catch (RuntimeException e) {
            throw new IOException("The picture is damaged", e);
        }
    }

    /** K-means in Oklab, seeded by picking the colour farthest from those already chosen, so the same picture always gives the same result. */
    public static List<Swatch> quantise(int[] argb) {
        int step = Math.max(1, argb.length / 20000);
        List<double[]> points = new ArrayList<>();
        for (int i = 0; i < argb.length; i += step) {
            if (argb[i] >>> 24 >= 128) {
                points.add(lab(argb[i]));
            }
        }
        if (points.isEmpty()) {
            return List.of();
        }
        double[] mean = new double[3];
        for (double[] p : points) {
            for (int c = 0; c < 3; c++) {
                mean[c] += p[c] / points.size();
            }
        }
        List<double[]> centres = new ArrayList<>(List.of(mean));
        double[] nearest = new double[points.size()];
        java.util.Arrays.fill(nearest, Double.MAX_VALUE);
        while (centres.size() < CLUSTERS) {
            double[] last = centres.getLast();
            int far = 0;
            for (int i = 0; i < nearest.length; i++) {
                nearest[i] = Math.min(nearest[i], distance(points.get(i), last));
                far = nearest[i] > nearest[far] ? i : far;
            }
            if (nearest[far] < 1.0E-4) {
                break;
            }
            centres.add(points.get(far).clone());
        }
        int[] counts = new int[centres.size()];
        for (int round = 0; round < ROUNDS; round++) {
            double[][] sums = new double[centres.size()][3];
            counts = new int[centres.size()];
            for (double[] p : points) {
                int best = 0;
                for (int k = 1; k < centres.size(); k++) {
                    best = distance(p, centres.get(k)) < distance(p, centres.get(best)) ? k : best;
                }
                counts[best]++;
                for (int c = 0; c < 3; c++) {
                    sums[best][c] += p[c];
                }
            }
            for (int k = 0; k < counts.length; k++) {
                if (counts[k] > 0) {
                    centres.set(k, new double[] {sums[k][0] / counts[k], sums[k][1] / counts[k], sums[k][2] / counts[k]});
                }
            }
        }
        List<Swatch> out = new ArrayList<>();
        for (int k = 0; k < counts.length; k++) {
            if (counts[k] > 0) {
                double[] c = centres.get(k);
                out.add(new Swatch(Colors.fromOklch(c[0], Math.hypot(c[1], c[2]), Math.atan2(c[2], c[1])), counts[k] / (double) points.size()));
            }
        }
        out.sort(Comparator.comparingDouble(Swatch::share).reversed());
        return out;
    }

    private static double[] lab(int argb) {
        double[] lch = Colors.toOklch(argb);
        return new double[] {lch[0], lch[1] * Math.cos(lch[2]), lch[1] * Math.sin(lch[2])};
    }

    private static double distance(double[] a, double[] b) {
        double l = a[0] - b[0], x = a[1] - b[1], y = a[2] - b[2];
        return l * l * 0.6 + (x * x + y * y) * 2.5;
    }

    /** Quiet surfaces in the picture's prevailing hue, accents from its liveliest colours, every text colour checked against what it sits on. */
    public static Theme build(String name, List<Swatch> swatches, boolean dark) {
        if (swatches.isEmpty()) {
            throw new IllegalArgumentException("no colours");
        }
        List<double[]> lively = new ArrayList<>(swatches.stream()
            .sorted(Comparator.comparingDouble((Swatch s) -> -appeal(s))).map(s -> Colors.toOklch(s.color())).toList());
        double[] first = lively.getFirst();
        double chroma = first[1] < 0.02 ? 0.02 : Math.clamp(first[1], 0.07, 0.15);
        double hue = first[2];
        double second = apart(lively, hue, Double.NaN, hue + 0.7);
        double third = apart(lively, hue, second, hue - 1.0);
        double[] ground = Colors.toOklch(swatches.getFirst().color());
        double tintHue = ground[1] < 0.02 ? hue : ground[2];
        double tint = Math.min(0.022, Math.max(ground[1], first[1]) * 0.35);

        int base = Colors.fromOklch(dark ? 0.17 : 0.965, dark ? tint : tint * 0.4, tintHue);
        int end = Colors.fromOklch(dark ? 0.145 : 0.945, dark ? tint * 1.3 : tint * 0.7, hue);
        int surface = Colors.fromOklch(dark ? 0.21 : 0.99, dark ? tint : tint * 0.2, tintHue);
        int high = Colors.fromOklch(dark ? 0.25 : 0.94, dark ? tint * 1.1 : tint * 0.6, tintHue);
        int highest = Colors.fromOklch(dark ? 0.29 : 0.91, dark ? tint * 1.2 : tint * 0.8, tintHue);
        int text = legible(dark ? 0.94 : 0.22, tint * 0.6, tintHue, highest, 7.0, dark);
        int dim = legible(dark ? 0.76 : 0.42, tint, tintHue, highest, 4.5, dark);
        int primary = legible(dark ? 0.80 : 0.48, chroma, hue, base, 4.5, dark);
        int container = Colors.fromOklch(dark ? 0.36 : 0.90, chroma * 0.6, hue);
        int secondary = legible(dark ? 0.80 : 0.46, chroma * 0.85, second, base, 4.5, dark);
        int tertiary = legible(dark ? 0.82 : 0.46, chroma * 0.75, third, base, 4.5, dark);
        Theme d = dark ? Theme.AURORA_DARK : Theme.AURORA_LIGHT;
        return new Theme("picture", name, dark, base, surface, high, highest, text, dim, Colors.mix(dim, base, 0.45F),
            Colors.fromOklch(dark ? 0.40 : 0.78, tint * 1.5, tintHue), primary, Colors.readableOn(primary), container,
            legible(dark ? 0.92 : 0.30, chroma * 0.4, hue, container, 4.5, dark), secondary, tertiary,
            legible(d.success(), base, dark), legible(d.warning(), base, dark), legible(d.error(), base, dark), d.shadow(),
            d.glassPanel(), d.glassCard(), d.glassPopup(), d.glassTooltip(), end);
    }

    /** Colourful and neither too dark nor too pale, with some regard for how much of the picture it covers. */
    private static double appeal(Swatch s) {
        double[] lch = Colors.toOklch(s.color());
        double middle = 1.0 - Math.min(1.0, Math.abs(lch[0] - 0.65) * 1.6);
        return lch[1] * (0.35 + middle) * Math.pow(Math.max(s.share(), 0.002), 0.25);
    }

    private static double apart(List<double[]> lively, double hue, double other, double fallback) {
        for (double[] c : lively) {
            if (c[1] > 0.045 && turn(c[2], hue) > 0.5 && (Double.isNaN(other) || turn(c[2], other) > 0.5)) {
                return c[2];
            }
        }
        return fallback;
    }

    private static double turn(double a, double b) {
        return Math.abs(Math.atan2(Math.sin(a - b), Math.cos(a - b)));
    }

    private static int legible(int color, int on, boolean dark) {
        double[] lch = Colors.toOklch(color);
        return legible(lch[0], lch[1], lch[2], on, 4.5, dark);
    }

    /** Moves lightness away from the background until the contrast is reached. */
    private static int legible(double lightness, double chroma, double hue, int on, double contrast, boolean lighter) {
        double l = lightness;
        int c = Colors.fromOklch(l, chroma, hue);
        while (Colors.contrast(c, on) < contrast && l > 0.0 && l < 1.0) {
            l = Math.clamp(l + (lighter ? 0.01 : -0.01), 0.0, 1.0);
            c = Colors.fromOklch(l, chroma, hue);
        }
        return c;
    }
}
