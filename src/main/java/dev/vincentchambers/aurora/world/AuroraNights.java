package dev.vincentchambers.aurora.world;

/** Decides which nights have an aurora and how strong it is. Depends only on the world clock, so every visit to a night looks the same. */
public final class AuroraNights {
    private AuroraNights() {
    }

    /** Fraction of nights with an aurora, in ordinary and in snowy country. */
    static float chance(String mode, boolean cold) {
        return switch (mode) {
            case "rare" -> cold ? 0.20F : 0.06F;
            case "natural" -> cold ? 0.70F : 0.22F;
            case "frequent" -> cold ? 0.95F : 0.60F;
            case "always", "cinematic" -> 1.0F;
            default -> 0.0F;
        };
    }

    /** Peak strength of night {@code night}, 0 when nothing appears. */
    public static float strength(String mode, long night, boolean cold) {
        float roll = hash(night * 2654435761L + 17);
        if (roll >= chance(mode, cold)) {
            return 0.0F;
        }
        if ("cinematic".equals(mode)) {
            return 1.25F;
        }
        return 0.55F + 0.45F * hash(night * 6364136223L + 91);
    }

    /** Rises after dusk, peaks around midnight and thins out before dawn. {@code time} is 0..24000 with 18000 at midnight. */
    public static float envelope(long time) {
        float fromMidnight = Math.abs(Math.floorMod(time, 24000L) - 18000L) / 5000.0F;
        float t = Math.clamp((1.12F - fromMidnight) / 0.62F, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    /** Night number that stays constant from noon to noon. */
    public static long night(long clock) {
        return Math.floorDiv(clock - 6000L, 24000L);
    }

    static float hash(long v) {
        long h = v * 0x9E3779B97F4A7C15L;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return (h >>> 40) / (float) (1L << 24);
    }
}
