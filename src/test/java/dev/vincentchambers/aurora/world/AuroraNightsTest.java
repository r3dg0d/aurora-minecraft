package dev.vincentchambers.aurora.world;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class AuroraNightsTest {
    private static double share(String mode, boolean cold) {
        int seen = 0;
        for (int n = 0; n < 20_000; n++) {
            seen += AuroraNights.strength(mode, n, cold) > 0 ? 1 : 0;
        }
        return seen / 20_000.0;
    }

    @Test
    void frequencyMatchesMode() {
        assertEquals(0.0, share("off", true));
        assertEquals(0.06, share("rare", false), 0.01);
        assertEquals(0.22, share("natural", false), 0.015);
        assertEquals(0.70, share("natural", true), 0.015);
        assertEquals(1.0, share("always", false));
    }

    @Test
    void sameNightLooksTheSame() {
        assertEquals(AuroraNights.strength("frequent", 41, false), AuroraNights.strength("frequent", 41, false));
    }

    @Test
    void neverInDaylight() {
        assertEquals(0.0F, AuroraNights.envelope(6000));
        assertEquals(1.0F, AuroraNights.envelope(18000));
        assertEquals(0.0F, AuroraNights.envelope(0));
    }

    @Test
    void nightNumberHoldsFromDuskToDawn() {
        assertEquals(AuroraNights.night(24000 * 3 + 13000), AuroraNights.night(24000 * 4 + 500));
        assertNotEquals(AuroraNights.night(18000), AuroraNights.night(42000));
    }
}
