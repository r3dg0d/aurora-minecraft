package dev.vincentchambers.aurora.render;

import dev.vincentchambers.aurora.config.AuroraConfig;

/**
 * Sheds the costlier world effects while the frame rate is below target, and brings them back once it has recovered.
 * Settings are never rewritten; this only scales what is drawn.
 */
public final class AdaptiveQuality {
    /** 0 = as configured; each step removes more. */
    static final int LOWEST = 3;
    private static final double FALL_AFTER = 1.5;
    private static final double FIRST_RETRY = 8.0;
    private static final double LONGEST_RETRY = 120.0;

    private static int level;
    private static double slowFor;
    private static double fastFor;
    private static double retry = FIRST_RETRY;

    private AdaptiveQuality() {
    }

    public static void frame(float seconds) {
        AuroraConfig.General cfg = AuroraConfig.get().general;
        if (!cfg.adaptive) {
            reset();
            return;
        }
        step(seconds, 1.0F / Math.max(20, cfg.adaptiveTarget));
    }

    static void reset() {
        level = 0;
        slowFor = 0;
        fastFor = 0;
        retry = FIRST_RETRY;
    }

    static void step(float seconds, float budget) {
        if (seconds <= 0.0F || seconds > 0.5F) {
            return; // a loading hitch says nothing about rendering cost
        }
        if (seconds > budget * 1.08F) {
            slowFor += seconds;
            fastFor = 0;
            if (slowFor > FALL_AFTER && level < LOWEST) {
                level++;
                slowFor = 0;
                // Falling again right after a retry means the retry was too early.
                retry = Math.min(LONGEST_RETRY, retry * 1.5);
            }
        } else {
            slowFor = Math.max(0.0, slowFor - seconds * 2.0);
            fastFor += seconds;
            if (fastFor > retry && level > 0) {
                level--;
                fastFor = 0;
            }
        }
    }

    public static int level() {
        return level;
    }

    public static int auroraSamples(int configured) {
        return Math.max(8, configured >> level);
    }

    public static boolean bloom() {
        return level < 2;
    }

    public static boolean grade() {
        return level < 3;
    }
}
