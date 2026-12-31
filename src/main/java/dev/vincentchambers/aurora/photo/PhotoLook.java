package dev.vincentchambers.aurora.photo;

/** What the lens does to the picture. Kept while the game runs, so a series of photos can share one look. */
public final class PhotoLook {
    /** Exposure in stops; the others run from -1 or 0 to 1, where 0 changes nothing. */
    public float exposure;
    public float contrast;
    public float saturation;
    public float temperature;
    public float bloom;
    public float vignette;
    public float grain;
    /** 0 is a pinhole with everything sharp, 1 is wide open. */
    public float aperture;
    /** Blocks from the camera. */
    public float focus = 8.0F;
    public Grading grading = Grading.NEUTRAL;
    public Frame frame = Frame.FULL;
    /** Black bars inside the picture instead of cutting the picture to the frame. */
    public boolean letterbox;

    /** Picture shapes. Width over height, or 0 for the window's own. */
    public enum Frame {
        FULL("", 0.0F), WIDE("2.39:1", 2.39F), CINEMA("1.85:1", 1.85F), SCREEN("16:9", 16.0F / 9.0F), PHOTO("3:2", 1.5F), SQUARE("1:1", 1.0F), PORTRAIT("4:5", 0.8F), PHONE("9:16", 9.0F / 16.0F);

        public final String label;
        public final float aspect;

        Frame(String label, float aspect) {
            this.label = label;
            this.aspect = aspect;
        }
    }

    void grade(Grading g) {
        this.grading = g;
        this.exposure = g.exposure;
        this.contrast = g.contrast;
        this.saturation = g.saturation;
        this.temperature = g.temperature;
        this.bloom = g.bloom;
        this.vignette = g.vignette;
        this.grain = g.grain;
    }

    public boolean graded() {
        return this.grading != Grading.NEUTRAL || this.exposure != 0.0F || this.contrast != 0.0F || this.saturation != 0.0F || this.temperature != 0.0F
            || this.bloom > 0.0F || this.vignette > 0.0F || this.grain > 0.0F || this.bars();
    }

    public boolean bars() {
        return this.letterbox && this.frame != Frame.FULL;
    }

    /** f-number of the aperture setting, f/16 to f/1.2. */
    public float stop() {
        return stop(this.aperture);
    }

    static float stop(float aperture) {
        return (float) (16.0 * Math.pow(1.2 / 16.0, aperture));
    }

    /** Fractions of a {@code w} by {@code h} picture that lie inside the frame. */
    public float[] inside(float w, float h) {
        return fit(this.frame.aspect, w / h);
    }

    static float[] fit(float wanted, float actual) {
        if (wanted <= 0.0F) {
            return new float[] {1.0F, 1.0F};
        }
        return wanted > actual ? new float[] {1.0F, actual / wanted} : new float[] {wanted / actual, 1.0F};
    }
}
