package dev.vincentchambers.aurora.skin;

import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

/** Hover state for things the game draws as bare sprites with no object to hang an animation on. Keyed by place. */
final class HoverCache {
    private static final class Entry {
        final Tween tween;
        double seen;

        Entry(float v) {
            this.tween = new Tween(v);
        }
    }

    private static final Long2ObjectOpenHashMap<Entry> ENTRIES = new Long2ObjectOpenHashMap<>();
    private static double lastSweep;

    private HoverCache() {
    }

    static float value(String kind, int x, int y, boolean hovered) {
        double now = Clock.now();
        if (now - lastSweep > 2.0) {
            lastSweep = now;
            ENTRIES.values().removeIf(e -> now - e.seen > 1.0);
        }
        long key = (long) kind.hashCode() << 32 ^ (long) (x & 0xFFFF) << 16 ^ y & 0xFFFF;
        Entry e = ENTRIES.get(key);
        if (e == null || now - e.seen > 0.25) {
            e = new Entry(0.0F);
            ENTRIES.put(key, e);
        }
        e.seen = now;
        return e.tween.to(hovered ? 1.0F : 0.0F, hovered ? 90.0F : 130.0F, Easing.EFFECTS).value();
    }
}
