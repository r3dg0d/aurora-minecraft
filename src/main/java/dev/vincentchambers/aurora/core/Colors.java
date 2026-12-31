package dev.vincentchambers.aurora.core;

/** ARGB helpers and seed-colour palette derivation (OKLCH, so lightness steps look even across hues). */
public final class Colors {
    private Colors() {
    }

    public static int parse(String hex) {
        String s = hex.trim();
        if (!s.matches("#([0-9a-fA-F]{6}|[0-9a-fA-F]{8})")) {
            throw new IllegalArgumentException("Expected #RRGGBB or #AARRGGBB, got: " + hex);
        }
        long v = Long.parseLong(s.substring(1), 16);
        return (int) (s.length() == 7 ? v | 0xFF000000L : v);
    }

    public static String format(int argb) {
        return (argb >>> 24) == 0xFF ? String.format("#%06x", argb & 0xFFFFFF) : String.format("#%08x", argb);
    }

    public static int alpha(int argb, float alpha) {
        return Math.round(Math.clamp(alpha, 0.0F, 1.0F) * 255.0F) << 24 | argb & 0xFFFFFF;
    }

    public static int multiplyAlpha(int argb, float factor) {
        return Math.round((argb >>> 24) * Math.clamp(factor, 0.0F, 1.0F)) << 24 | argb & 0xFFFFFF;
    }

    public static int mix(int a, int b, float t) {
        float k = Math.clamp(t, 0.0F, 1.0F);
        int out = 0;
        for (int shift = 0; shift <= 24; shift += 8) {
            float ca = a >>> shift & 0xFF;
            float cb = b >>> shift & 0xFF;
            out |= Math.round(ca + (cb - ca) * k) << shift;
        }
        return out;
    }

    /** WCAG relative luminance. */
    public static double luminance(int argb) {
        return 0.2126 * linear(argb >> 16 & 0xFF) + 0.7152 * linear(argb >> 8 & 0xFF) + 0.0722 * linear(argb & 0xFF);
    }

    public static double contrast(int a, int b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /** Black or white, whichever reads better on {@code background}. */
    public static int readableOn(int background) {
        return contrast(background, 0xFF000000) >= contrast(background, 0xFFFFFFFF) ? 0xFF000000 : 0xFFFFFFFF;
    }

    /** {lightness 0..1, chroma, hue in radians} */
    public static double[] toOklch(int argb) {
        double r = linear(argb >> 16 & 0xFF);
        double g = linear(argb >> 8 & 0xFF);
        double b = linear(argb & 0xFF);
        double l = Math.cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b);
        double m = Math.cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b);
        double s = Math.cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b);
        double lab = 1.9779984951 * l - 2.428592205 * m + 0.4505937099 * s;
        double labB = 0.0259040371 * l + 0.7827717662 * m - 0.808675766 * s;
        return new double[] {0.2104542553 * l + 0.793617785 * m - 0.0040720468 * s, Math.hypot(lab, labB), Math.atan2(labB, lab)};
    }

    public static int fromOklch(double lightness, double chroma, double hue) {
        double c = chroma;
        for (int i = 0; i < 24; i++) {
            double[] rgb = oklchToLinear(lightness, c, hue);
            if (inGamut(rgb)) {
                break;
            }
            c *= 0.9;
        }
        double[] rgb = oklchToLinear(lightness, c, hue);
        return 0xFF000000 | encode(rgb[0]) << 16 | encode(rgb[1]) << 8 | encode(rgb[2]);
    }

    private static boolean inGamut(double[] rgb) {
        for (double v : rgb) {
            if (v < -0.0005 || v > 1.0005) {
                return false;
            }
        }
        return true;
    }

    private static double[] oklchToLinear(double lightness, double chroma, double hue) {
        double a = chroma * Math.cos(hue);
        double b = chroma * Math.sin(hue);
        double l = Math.pow(lightness + 0.3963377774 * a + 0.2158037573 * b, 3);
        double m = Math.pow(lightness - 0.1055613458 * a - 0.0638541728 * b, 3);
        double s = Math.pow(lightness - 0.0894841775 * a - 1.291485548 * b, 3);
        return new double[] {
            4.0767416621 * l - 3.3077115913 * m + 0.2309699292 * s,
            -1.2684380046 * l + 2.6097574011 * m - 0.3413193965 * s,
            -0.0041960863 * l - 0.7034186147 * m + 1.707614701 * s
        };
    }

    private static double linear(int channel) {
        double c = channel / 255.0;
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int encode(double v) {
        double c = Math.clamp(v, 0.0, 1.0);
        return (int) Math.round((c <= 0.0031308 ? c * 12.92 : 1.055 * Math.pow(c, 1.0 / 2.4) - 0.055) * 255.0);
    }
}
