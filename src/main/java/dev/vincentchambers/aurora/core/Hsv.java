package dev.vincentchambers.aurora.core;

/** Hue, saturation and value, each 0..1. Used by the colour picker, where hue has to survive passing through grey. */
public record Hsv(float hue, float saturation, float value) {
    public static Hsv of(int argb) {
        float r = (argb >> 16 & 0xFF) / 255.0F, g = (argb >> 8 & 0xFF) / 255.0F, b = (argb & 0xFF) / 255.0F;
        float max = Math.max(r, Math.max(g, b)), span = max - Math.min(r, Math.min(g, b));
        float h = span == 0.0F ? 0.0F : max == r ? ((g - b) / span + 6.0F) % 6.0F : max == g ? (b - r) / span + 2.0F : (r - g) / span + 4.0F;
        return new Hsv(h / 6.0F, max == 0.0F ? 0.0F : span / max, max);
    }

    public int argb() {
        float h = this.hue * 6.0F;
        return 0xFF000000 | this.channel(h, 5.0F) << 16 | this.channel(h, 3.0F) << 8 | this.channel(h, 1.0F);
    }

    private int channel(float h, float n) {
        float k = (n + h) % 6.0F;
        return Math.round((this.value - this.value * this.saturation * Math.clamp(Math.min(k, 4.0F - k), 0.0F, 1.0F)) * 255.0F);
    }
}
