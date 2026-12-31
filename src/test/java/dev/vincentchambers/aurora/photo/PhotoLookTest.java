package dev.vincentchambers.aurora.photo;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class PhotoLookTest {
    @Test
    void framesFitInsideThePicture() {
        for (PhotoLook.Frame f : PhotoLook.Frame.values()) {
            for (float actual : new float[] {16 / 9.0F, 43 / 18.0F, 1.0F, 0.5F}) {
                float[] in = PhotoLook.fit(f.aspect, actual);
                assertTrue(in[0] <= 1.0F && in[1] <= 1.0F && Math.max(in[0], in[1]) == 1.0F);
                if (f.aspect > 0) {
                    assertEquals(f.aspect, actual * in[0] / in[1], 1.0E-3);
                }
            }
        }
    }

    @Test
    void apertureRunsFromSmallToWide() {
        assertEquals(16.0F, PhotoLook.stop(0.0F), 1.0E-3);
        assertEquals(1.2F, PhotoLook.stop(1.0F), 1.0E-3);
        assertTrue(PhotoLook.stop(0.3F) > PhotoLook.stop(0.6F));
    }
}
