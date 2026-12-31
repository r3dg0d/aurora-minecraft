package dev.vincentchambers.aurora.theme;

import com.google.gson.JsonObject;
import dev.vincentchambers.aurora.core.Colors;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Every colour and glass weight the interface uses. Screens never hold literal colours; they ask the
 * active theme. Glass values are the opacity of the tint laid over the blurred backdrop.
 */
public record Theme(
    String id,
    String name,
    boolean dark,
    int base,
    int surface,
    int surfaceHigh,
    int surfaceHighest,
    int text,
    int textDim,
    int textDisabled,
    int outline,
    int primary,
    int onPrimary,
    int primaryContainer,
    int onPrimaryContainer,
    int secondary,
    int tertiary,
    int success,
    int warning,
    int error,
    int shadow,
    float glassPanel,
    float glassCard,
    float glassPopup,
    float glassTooltip,
    /** Lower end of the panel gradient. Equal to {@code base} for flat glass. */
    int baseEnd
) {
    public Theme {
        // The glass treats a surface as either dark or light, and text runs across all of it, so the far end may only go as far as both allow.
        int wanted = baseEnd;
        for (int i = 1; i <= 20 && (Colors.contrast(text, baseEnd) < 4.5 || bright(baseEnd) != bright(base)); i++) {
            baseEnd = i == 20 ? base : Colors.mix(wanted, base, i / 20.0F);
        }
    }

    private static boolean bright(int c) {
        return 0.2126F * (c >> 16 & 0xFF) + 0.7152F * (c >> 8 & 0xFF) + 0.0722F * (c & 0xFF) >= 127.5F;
    }

    public Theme(String id, String name, boolean dark, int base, int surface, int surfaceHigh, int surfaceHighest, int text, int textDim, int textDisabled, int outline,
        int primary, int onPrimary, int primaryContainer, int onPrimaryContainer, int secondary, int tertiary, int success, int warning, int error, int shadow,
        float glassPanel, float glassCard, float glassPopup, float glassTooltip) {
        this(id, name, dark, base, surface, surfaceHigh, surfaceHighest, text, textDim, textDisabled, outline, primary, onPrimary, primaryContainer, onPrimaryContainer,
            secondary, tertiary, success, warning, error, shadow, glassPanel, glassCard, glassPopup, glassTooltip, base);
    }

    public static final Theme AURORA_DARK = new Theme("aurora_dark", "Aurora", true,
        0xFF0B0E14, 0xFF121721, 0xFF191F2B, 0xFF222A38, 0xFFE5EAF4, 0xFFA7B1C5, 0xFF626D83, 0xFF3A4458,
        0xFF9EC8FF, 0xFF08111F, 0xFF23405F, 0xFFD3E5FF, 0xFFB9ACFF, 0xFF82D9D1, 0xFF8BD5A5, 0xFFF1C980, 0xFFF28B95, 0xFF000000,
        0.64F, 0.50F, 0.66F, 0.74F);
    public static final Theme AURORA_LIGHT = new Theme("aurora_light", "Aurora Light", false,
        0xFFF3F5FA, 0xFFFFFFFF, 0xFFE9EDF5, 0xFFDDE3EE, 0xFF161B26, 0xFF465068, 0xFF8C95A8, 0xFFB5BECF,
        0xFF2C63A8, 0xFFFFFFFF, 0xFFCFE1F8, 0xFF10315A, 0xFF5B4CA8, 0xFF0F766E, 0xFF1F7A45, 0xFF8A5A00, 0xFFB3323F, 0xFF1A2233,
        0.72F, 0.58F, 0.80F, 0.86F);
    public static final Theme OLED = new Theme("oled", "OLED", true,
        0xFF000000, 0xFF0A0A0C, 0xFF141417, 0xFF1F1F24, 0xFFF0F1F5, 0xFFA6A9B4, 0xFF5E616C, 0xFF33353D,
        0xFF9EC8FF, 0xFF000000, 0xFF1C334D, 0xFFD3E5FF, 0xFFB9ACFF, 0xFF82D9D1, 0xFF8BD5A5, 0xFFF1C980, 0xFFF28B95, 0xFF000000,
        0.78F, 0.60F, 0.80F, 0.84F);
    public static final Theme HIGH_CONTRAST = new Theme("high_contrast", "High Contrast", true,
        0xFF000000, 0xFF000000, 0xFF141414, 0xFF262626, 0xFFFFFFFF, 0xFFE6E6E6, 0xFFA0A0A0, 0xFFFFFFFF,
        0xFFFFD84D, 0xFF000000, 0xFF4D3F00, 0xFFFFF1B8, 0xFF7FE3FF, 0xFF9DFFB8, 0xFF7DFFA0, 0xFFFFD84D, 0xFFFF8A8A, 0xFF000000,
        0.96F, 0.92F, 0.97F, 0.98F);

    /** Same surfaces, accent family rebuilt from one colour. */
    public Theme withAccent(int seed) {
        double[] lch = Colors.toOklch(seed);
        double hue = lch[2];
        double chroma = Math.max(0.04, lch[1]);
        int accent = Colors.fromOklch(this.dark ? Math.clamp(lch[0], 0.55, 0.88) : Math.clamp(lch[0], 0.38, 0.55), chroma, hue);
        return new Theme(this.id, this.name, this.dark, this.base, this.surface, this.surfaceHigh, this.surfaceHighest, this.text, this.textDim,
            this.textDisabled, this.outline, accent, Colors.readableOn(accent),
            Colors.fromOklch(this.dark ? 0.36 : 0.9, chroma * 0.6, hue), Colors.fromOklch(this.dark ? 0.92 : 0.3, chroma * 0.4, hue),
            Colors.fromOklch(this.dark ? 0.80 : 0.45, chroma * 0.8, hue + 0.9), Colors.fromOklch(this.dark ? 0.82 : 0.45, chroma * 0.7, hue - 0.9),
            this.success, this.warning, this.error, this.shadow, this.glassPanel, this.glassCard, this.glassPopup, this.glassTooltip, this.baseEnd);
    }

    public Theme withGlassScale(float factor) {
        return new Theme(this.id, this.name, this.dark, this.base, this.surface, this.surfaceHigh, this.surfaceHighest, this.text, this.textDim,
            this.textDisabled, this.outline, this.primary, this.onPrimary, this.primaryContainer, this.onPrimaryContainer, this.secondary,
            this.tertiary, this.success, this.warning, this.error, this.shadow,
            unit(this.glassPanel * factor), unit(this.glassCard * factor), unit(this.glassPopup * factor), unit(this.glassTooltip * factor), this.baseEnd);
    }

    private static float unit(float v) {
        return Math.clamp(v, 0.0F, 1.0F);
    }

    /** Accent that stays legible as text on this theme's surfaces. */
    public int accentText() {
        return Colors.contrast(this.primary, this.base) >= 4.5 ? this.primary : this.secondary;
    }

    /** Every colour role by its file name, in reading order. */
    public Map<String, Integer> colors() {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("base", this.base);
        m.put("base_end", this.baseEnd);
        m.put("surface", this.surface);
        m.put("surface_high", this.surfaceHigh);
        m.put("surface_highest", this.surfaceHighest);
        m.put("text", this.text);
        m.put("text_dim", this.textDim);
        m.put("text_disabled", this.textDisabled);
        m.put("outline", this.outline);
        m.put("primary", this.primary);
        m.put("on_primary", this.onPrimary);
        m.put("primary_container", this.primaryContainer);
        m.put("on_primary_container", this.onPrimaryContainer);
        m.put("secondary", this.secondary);
        m.put("tertiary", this.tertiary);
        m.put("success", this.success);
        m.put("warning", this.warning);
        m.put("error", this.error);
        m.put("shadow", this.shadow);
        return m;
    }

    public JsonObject toJson() {
        JsonObject out = new JsonObject();
        out.addProperty("schema", 1);
        out.addProperty("name", this.name);
        out.addProperty("dark", this.dark);
        JsonObject c = new JsonObject();
        this.colors().forEach((k, v) -> c.addProperty(k, Colors.format(v)));
        out.add("colors", c);
        JsonObject g = new JsonObject();
        g.addProperty("panel", this.glassPanel);
        g.addProperty("card", this.glassCard);
        g.addProperty("popup", this.glassPopup);
        g.addProperty("tooltip", this.glassTooltip);
        out.add("glass", g);
        return out;
    }

    /** Missing keys inherit from the built-in dark or light theme, so partial themes are valid. */
    public static Theme fromJson(String id, JsonObject json) {
        boolean dark = !json.has("dark") || json.get("dark").getAsBoolean();
        Theme d = dark ? AURORA_DARK : AURORA_LIGHT;
        JsonObject c = json.has("colors") ? json.getAsJsonObject("colors") : new JsonObject();
        JsonObject g = json.has("glass") ? json.getAsJsonObject("glass") : new JsonObject();
        Map<String, Integer> v = d.colors();
        v.replaceAll((k, fallback) -> c.has(k) ? Integer.valueOf(Colors.parse(c.get(k).getAsString())) : fallback);
        if (!c.has("base_end")) {
            v.put("base_end", v.get("base"));
        }
        return new Theme(id, json.has("name") ? json.get("name").getAsString() : id, dark,
            v.get("base"), v.get("surface"), v.get("surface_high"), v.get("surface_highest"), v.get("text"), v.get("text_dim"), v.get("text_disabled"),
            v.get("outline"), v.get("primary"), v.get("on_primary"), v.get("primary_container"), v.get("on_primary_container"), v.get("secondary"),
            v.get("tertiary"), v.get("success"), v.get("warning"), v.get("error"), v.get("shadow"),
            glass(g, "panel", d.glassPanel), glass(g, "card", d.glassCard), glass(g, "popup", d.glassPopup), glass(g, "tooltip", d.glassTooltip), v.get("base_end"));
    }

    private static float glass(JsonObject g, String key, float fallback) {
        return g.has(key) ? unit(g.get(key).getAsFloat()) : fallback;
    }
}
