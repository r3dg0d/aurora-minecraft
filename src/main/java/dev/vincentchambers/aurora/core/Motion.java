package dev.vincentchambers.aurora.core;

/** Global motion policy. Set from configuration and vanilla accessibility options. */
public final class Motion {
    private static float speed = 1.0F;
    private static boolean enabled = true;
    private static boolean reduced;

    private Motion() {
    }

    public static void configure(boolean animate, boolean reduceMotion, float speedMultiplier) {
        enabled = animate;
        reduced = reduceMotion;
        speed = Math.clamp(speedMultiplier, 0.25F, 4.0F);
    }

    /** Duration in ms after user preferences. Zero means "jump to the end state". */
    public static float scale(float millis) {
        return enabled ? millis / speed : 0.0F;
    }

    /** Whether things may travel or scale. Under reduced motion only opacity and colour animate. */
    public static boolean spatial() {
        return enabled && !reduced;
    }

    public static boolean enabled() {
        return enabled;
    }

    public static float speed() {
        return speed;
    }
}
