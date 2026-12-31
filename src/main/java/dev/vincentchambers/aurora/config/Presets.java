package dev.vincentchambers.aurora.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Quality levels. A preset only touches settings that cost performance; colours and layout stay as they are. */
public final class Presets {
    public static final String CUSTOM = "custom";

    public record Settings(boolean blur, float blurStrength, boolean shadows, float grain, boolean parallax, String auroras, int auroraQuality, boolean grade, float bloom, float menuDetail, float ambience) {
    }

    private record Entry(String name, Settings settings) {
    }

    private static final Map<String, Entry> ALL = new LinkedHashMap<>();

    static {
        register("potato", "Potato", new Settings(false, 1.0F, false, 0.0F, false, "off", 8, false, 0.0F, 0.5F, 0.25F));
        register("performance", "Performance", new Settings(true, 0.6F, false, 0.0F, false, "natural", 12, false, 0.0F, 0.5F, 0.5F));
        register("balanced", "Balanced", new Settings(true, 1.0F, true, 0.35F, true, "natural", 20, true, 0.0F, 0.75F, 1.0F));
        register("high", "High", new Settings(true, 1.0F, true, 0.35F, true, "natural", 32, true, 0.35F, 1.0F, 1.0F));
        register("ultra", "Ultra", new Settings(true, 1.15F, true, 0.35F, true, "frequent", 48, true, 0.40F, 1.25F, 1.25F));
        register("cinematic", "Cinematic", new Settings(true, 1.3F, true, 0.45F, true, "cinematic", 64, true, 0.50F, 1.5F, 1.5F));
        register("experimental", "Experimental", new Settings(true, 1.3F, true, 0.35F, true, "cinematic", 64, true, 0.55F, 2.0F, 2.0F));
        register("rtx4090", "RTX 4090", new Settings(true, 1.15F, true, 0.35F, true, "natural", 64, true, 0.40F, 1.5F, 1.25F));
    }

    private Presets() {
    }

    public static void register(String id, String name, Settings settings) {
        ALL.put(id, new Entry(name, settings));
    }

    public static List<String> ids() {
        return List.copyOf(ALL.keySet());
    }

    public static String name(String id) {
        Entry e = ALL.get(id);
        return e == null ? "Custom" : e.name;
    }

    public static void apply(String id) {
        Entry e = ALL.get(id);
        if (e == null) {
            return;
        }
        AuroraConfig c = AuroraConfig.get();
        Settings s = e.settings;
        c.glass.blur = s.blur;
        c.glass.strength = s.blurStrength;
        c.glass.shadows = s.shadows;
        c.glass.grain = s.grain;
        c.motion.parallax = s.parallax;
        c.world.auroras = s.auroras;
        c.world.auroraQuality = s.auroraQuality;
        c.world.grade = s.grade;
        c.world.bloom = s.bloom;
        c.menu.detail = s.menuDetail;
        c.world.ambienceDensity = s.ambience;
        c.general.preset = id;
    }

    /** The preset whose values are all in effect, or {@link #CUSTOM}. */
    public static String current() {
        AuroraConfig c = AuroraConfig.get();
        Settings now = new Settings(c.glass.blur, c.glass.strength, c.glass.shadows, c.glass.grain, c.motion.parallax, c.world.auroras, c.world.auroraQuality, c.world.grade, c.world.bloom, c.menu.detail, c.world.ambienceDensity);
        Entry chosen = ALL.get(c.general.preset);
        if (chosen != null && chosen.settings.equals(now)) {
            return c.general.preset;
        }
        return ALL.entrySet().stream().filter(e -> e.getValue().settings.equals(now)).map(Map.Entry::getKey).findFirst().orElse(CUSTOM);
    }
}
