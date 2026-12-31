package dev.vincentchambers.aurora.core;

/** Easing curves. Named curves mirror the Material 3 motion tokens used by the reference desktop. */
@FunctionalInterface
public interface Easing {
    float apply(float t);

    Easing LINEAR = t -> t;
    /** Incoming panels: fast start, long settle. */
    Easing EMPHASIZED_DECEL = cubicBezier(0.05F, 0.7F, 0.1F, 1.0F);
    /** Outgoing panels. */
    Easing EMPHASIZED_ACCEL = cubicBezier(0.3F, 0.0F, 0.8F, 0.15F);
    /** Navigation between equals. */
    Easing STANDARD = cubicBezier(0.2F, 0.0F, 0.0F, 1.0F);
    /** Colour and opacity state changes; never overshoots. */
    Easing EFFECTS = cubicBezier(0.34F, 0.8F, 0.34F, 1.0F);

    static Easing cubicBezier(float x1, float y1, float x2, float y2) {
        return t -> {
            if (t <= 0.0F) {
                return 0.0F;
            }
            if (t >= 1.0F) {
                return 1.0F;
            }
            float lo = 0.0F;
            float hi = 1.0F;
            float s = t;
            for (int i = 0; i < 8; i++) {
                float err = bezier(s, x1, x2) - t;
                if (Math.abs(err) < 1.0E-5F) {
                    return bezier(s, y1, y2);
                }
                if (err > 0.0F) {
                    hi = s;
                } else {
                    lo = s;
                }
                float slope = slope(s, x1, x2);
                float next = slope > 1.0E-4F ? s - err / slope : Float.NaN;
                s = next > lo && next < hi ? next : (lo + hi) * 0.5F;
            }
            return bezier(s, y1, y2);
        };
    }

    private static float bezier(float s, float a, float b) {
        float inv = 1.0F - s;
        return 3.0F * inv * inv * s * a + 3.0F * inv * s * s * b + s * s * s;
    }

    private static float slope(float s, float a, float b) {
        float inv = 1.0F - s;
        return 3.0F * inv * inv * a + 6.0F * inv * s * (b - a) + 3.0F * s * s * (1.0F - b);
    }
}
