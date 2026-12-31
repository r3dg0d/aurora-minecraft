package dev.vincentchambers.aurora.core;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class MotionTest {
    private long now = 5_000_000_000L;

    @BeforeEach
    void start() {
        Motion.configure(true, false, 1.0F);
        Clock.beginFrame(this.now);
    }

    private void advance(int millis) {
        for (int i = 0; i < millis; i += 5) {
            this.now += 5_000_000L;
            Clock.beginFrame(this.now);
        }
    }

    @Test
    void curvesStartAtZeroEndAtOne() {
        for (Easing e : new Easing[] {Easing.LINEAR, Easing.STANDARD, Easing.EMPHASIZED_DECEL, Easing.EMPHASIZED_ACCEL, Easing.EFFECTS}) {
            assertEquals(0.0F, e.apply(0.0F), 1.0E-3F);
            assertEquals(1.0F, e.apply(1.0F), 1.0E-3F);
        }
    }

    @Test
    void tweenArrivesOnTime() {
        Tween t = new Tween(0.0F);
        t.to(1.0F, 200.0F, Easing.LINEAR);
        this.advance(100);
        assertEquals(0.5F, t.value(), 0.03F);
        this.advance(110);
        assertEquals(1.0F, t.value());
    }

    @Test
    void reversalContinuesFromWhereItIs() {
        Tween t = new Tween(0.0F);
        t.to(1.0F, 200.0F, Easing.LINEAR);
        this.advance(100);
        float before = t.value();
        t.to(0.0F, 200.0F, Easing.LINEAR);
        assertEquals(before, t.value(), 1.0E-4F);
        this.advance(110);
        assertEquals(0.0F, t.value(), 1.0E-4F);
    }

    @Test
    void disabledMotionIsInstant() {
        Motion.configure(false, false, 1.0F);
        Tween t = new Tween(0.0F);
        t.to(1.0F, 200.0F, Easing.LINEAR);
        assertEquals(1.0F, t.value());
    }
}
