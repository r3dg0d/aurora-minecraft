package dev.vincentchambers.aurora.core;

/**
 * Interruptible value animation. Retargeting always continues from the value on screen, and a partial
 * reversal takes proportionally less time, so rapid open/close never jumps or drags.
 */
public final class Tween {
    private float from;
    private float to;
    private double start;
    private float duration;
    private Easing easing = Easing.LINEAR;

    public Tween(float initial) {
        this.from = initial;
        this.to = initial;
    }

    public float value() {
        if (this.duration <= 0.0F) {
            return this.to;
        }
        float t = (float) ((Clock.now() - this.start) / this.duration);
        return t >= 1.0F ? this.to : this.from + (this.to - this.from) * this.easing.apply(t);
    }

    public float target() {
        return this.to;
    }

    public boolean settled() {
        return this.duration <= 0.0F || Clock.now() - this.start >= this.duration;
    }

    public void snap(float value) {
        this.from = value;
        this.to = value;
        this.duration = 0.0F;
    }

    /** Animates towards {@code target} over a range of 1.0 in {@code millis}. No-op when already heading there. */
    public Tween to(float target, float millis, Easing curve) {
        if (target == this.to) {
            return this;
        }
        float current = this.value();
        float seconds = Motion.scale(millis) / 1000.0F * Math.min(1.0F, Math.abs(target - current));
        this.from = current;
        this.to = target;
        this.start = Clock.now();
        this.duration = seconds;
        this.easing = curve;
        return this;
    }
}
