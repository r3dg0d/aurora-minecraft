package dev.vincentchambers.aurora.render;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AdaptiveQualityTest {
    private static final float BUDGET = 1.0F / 60.0F;

    private static void run(double seconds, float frame) {
        for (double t = 0; t < seconds; t += frame) {
            AdaptiveQuality.step(frame, BUDGET);
        }
    }

    @BeforeEach
    void reset() {
        AdaptiveQuality.reset();
    }

    @Test
    void stepsDownAndRecovers() {
        run(10, 1.0F / 30.0F);
        assertEquals(AdaptiveQuality.LOWEST, AdaptiveQuality.level());
        run(200, 1.0F / 120.0F);
        assertEquals(0, AdaptiveQuality.level());
    }

    @Test
    void ignoresSingleHitches() {
        for (int i = 0; i < 50; i++) {
            AdaptiveQuality.step(0.1F, BUDGET);
            run(1.0, 1.0F / 120.0F);
        }
        AdaptiveQuality.step(3.0F, BUDGET);
        assertEquals(0, AdaptiveQuality.level());
    }

    @Test
    void capAtTargetCountsAsKeepingUp() {
        run(60, BUDGET);
        assertEquals(0, AdaptiveQuality.level());
    }
}
