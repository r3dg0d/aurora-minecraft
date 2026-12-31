package dev.vincentchambers.aurora.core;

/**
 * One monotonic timestamp per rendered frame. Everything animated reads this, so a frame is internally
 * consistent and nothing depends on the 20 TPS game loop.
 */
public final class Clock {
    /** A stall longer than this (world load, alt-tab) is not replayed as one giant step. */
    private static final double MAX_STEP = 0.1;
    private static long last;
    private static double now;
    private static double delta;

    private Clock() {
    }

    public static void beginFrame(long nanos) {
        delta = last == 0L ? 0.0 : Math.clamp((nanos - last) * 1.0E-9, 0.0, MAX_STEP);
        last = nanos;
        now += delta;
    }

    /** Seconds of animation time. */
    public static double now() {
        return now;
    }

    public static float delta() {
        return (float) delta;
    }
}
