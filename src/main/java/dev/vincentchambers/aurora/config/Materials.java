package dev.vincentchambers.aurora.config;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Named glass recipes. Choosing one writes its values; changing any of them afterwards makes the material "custom". */
public final class Materials {
    public static final String CUSTOM = "custom";

    private record Recipe(boolean transparency, float strength, float opacity, float grain, float shine, float refraction, float clarity, float border) {
    }

    private static final Map<String, Recipe> ALL = new LinkedHashMap<>();

    static {
        ALL.put("inir", new Recipe(true, 1.0F, 1.0F, 0.35F, 0.75F, 0.0F, 0.0F, 0.45F));
        ALL.put("frosted", new Recipe(true, 1.6F, 0.70F, 0.60F, 0.85F, 0.0F, 0.0F, 0.6F));
        ALL.put("liquid", new Recipe(true, 0.6F, 0.62F, 0.0F, 1.0F, 0.85F, 0.55F, 0.3F));
        ALL.put("crystal", new Recipe(true, 0.35F, 0.48F, 0.0F, 1.0F, 0.40F, 0.9F, 0.8F));
        ALL.put("smoked", new Recipe(true, 1.2F, 1.28F, 0.45F, 0.45F, 0.0F, 0.0F, 0.3F));
        ALL.put("oled", new Recipe(true, 1.0F, 1.5F, 0.0F, 0.35F, 0.0F, 0.0F, 0.75F));
        ALL.put("solid", new Recipe(false, 1.0F, 1.0F, 0.0F, 0.5F, 0.0F, 0.0F, 0.6F));
    }

    private Materials() {
    }

    public static List<String> ids() {
        return List.copyOf(ALL.keySet());
    }

    public static void apply(String id) {
        Recipe r = ALL.get(id);
        if (r == null) {
            return;
        }
        AuroraConfig.Glass g = AuroraConfig.get().glass;
        g.transparency = r.transparency;
        g.strength = r.strength;
        g.opacity = r.opacity;
        g.grain = r.grain;
        g.shine = r.shine;
        g.refraction = r.refraction;
        g.clarity = r.clarity;
        g.border = r.border;
    }

    public static String current() {
        AuroraConfig.Glass g = AuroraConfig.get().glass;
        Recipe now = new Recipe(g.transparency, g.strength, g.opacity, g.grain, g.shine, g.refraction, g.clarity, g.border);
        return ALL.entrySet().stream().filter(e -> e.getValue().equals(now)).map(Map.Entry::getKey).findFirst().orElse(CUSTOM);
    }
}
