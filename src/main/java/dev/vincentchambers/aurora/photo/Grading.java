package dev.vincentchambers.aurora.photo;

import java.util.Locale;

/** Colour grading presets. Each one is a set of slider positions plus a split tone, so everything stays adjustable afterwards. */
public enum Grading {
    NEUTRAL(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0xFF808080, 0xFF808080),
    VIVID(0.05F, 0.22F, 0.28F, 0.05F, 0.15F, 0.10F, 0.0F, 0.0F, 0.10F, 0xFF3F6FA8, 0xFFE8C48A),
    GOLDEN(0.10F, 0.10F, 0.08F, 0.42F, 0.30F, 0.18F, 0.0F, 0.02F, 0.24F, 0xFF6B4A6E, 0xFFFFC46B),
    FILM(0.0F, 0.18F, -0.12F, 0.10F, 0.12F, 0.22F, 0.22F, 0.05F, 0.26F, 0xFF2F6E78, 0xFFE9B47C),
    MOONLIT(-0.20F, 0.16F, -0.18F, -0.45F, 0.22F, 0.28F, 0.06F, 0.0F, 0.26F, 0xFF23407A, 0xFFA9CCFF),
    DREAM(0.18F, -0.12F, 0.05F, 0.10F, 0.62F, 0.0F, 0.0F, 0.05F, 0.22F, 0xFF7B6BC0, 0xFFFFC9D8),
    FADED(0.05F, -0.16F, -0.30F, 0.12F, 0.0F, 0.12F, 0.16F, 0.12F, 0.20F, 0xFF4F6A72, 0xFFEAD9B8),
    NOIR(0.05F, 0.42F, -1.0F, 0.0F, 0.12F, 0.34F, 0.30F, 0.0F, 0.0F, 0xFF20242C, 0xFFE6E8EC);

    final float exposure;
    final float contrast;
    final float saturation;
    final float temperature;
    final float bloom;
    final float vignette;
    final float grain;
    public final float fade;
    public final float tone;
    /** Tints of the split tone; they double as the two halves of the preset's swatch. */
    public final int shadows;
    public final int lights;

    Grading(float exposure, float contrast, float saturation, float temperature, float bloom, float vignette, float grain, float fade, float tone, int shadows, int lights) {
        this.exposure = exposure;
        this.contrast = contrast;
        this.saturation = saturation;
        this.temperature = temperature;
        this.bloom = bloom;
        this.vignette = vignette;
        this.grain = grain;
        this.fade = fade;
        this.tone = tone;
        this.shadows = shadows;
        this.lights = lights;
    }

    String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }
}
