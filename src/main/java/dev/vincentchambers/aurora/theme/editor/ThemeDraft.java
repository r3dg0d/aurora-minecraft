package dev.vincentchambers.aurora.theme.editor;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.theme.Theme;

/** One state of the theme editor: the colours, and the glass and motion settings that go with them. Files carry both. */
public record ThemeDraft(Theme theme, Style style) {
    private static final int MAX_TEXT = 64 * 1024;

    public record Style(boolean blur, float strength, float radius, boolean edge, boolean shadows, float grain, float speed) {
        static Style current() {
            AuroraConfig c = AuroraConfig.get();
            return new Style(c.glass.blur, c.glass.strength, c.glass.radius, c.glass.highlight, c.glass.shadows, c.glass.grain, c.motion.speed);
        }

        void apply() {
            AuroraConfig c = AuroraConfig.get();
            c.glass.blur = this.blur;
            c.glass.strength = this.strength;
            c.glass.radius = this.radius;
            c.glass.highlight = this.edge;
            c.glass.shadows = this.shadows;
            c.glass.grain = this.grain;
            c.motion.speed = this.speed;
        }
    }

    public ThemeDraft withColor(String role, int color) {
        JsonObject json = this.theme.toJson();
        JsonObject colors = json.getAsJsonObject("colors");
        // A flat panel stays flat when its colour changes.
        if (role.equals("base") && this.theme.baseEnd() == this.theme.base()) {
            colors.addProperty("base_end", Colors.format(color));
        }
        colors.addProperty(role, Colors.format(color));
        return new ThemeDraft(Theme.fromJson(this.theme.id(), json), this.style);
    }

    public ThemeDraft withGlass(String part, float opacity) {
        JsonObject json = this.theme.toJson();
        json.getAsJsonObject("glass").addProperty(part, opacity);
        return new ThemeDraft(Theme.fromJson(this.theme.id(), json), this.style);
    }

    public ThemeDraft named(String name) {
        JsonObject json = this.theme.toJson();
        json.addProperty("name", name);
        return new ThemeDraft(Theme.fromJson(this.theme.id(), json), this.style);
    }

    public ThemeDraft withStyle(Style s) {
        return new ThemeDraft(this.theme, s);
    }

    public String toText() {
        JsonObject json = this.theme.toJson();
        JsonObject s = new JsonObject();
        s.addProperty("blur", this.style.blur);
        s.addProperty("strength", this.style.strength);
        s.addProperty("radius", this.style.radius);
        s.addProperty("edge", this.style.edge);
        s.addProperty("shadows", this.style.shadows);
        s.addProperty("grain", this.style.grain);
        s.addProperty("speed", this.style.speed);
        json.add("style", s);
        return new GsonBuilder().setPrettyPrinting().create().toJson(json);
    }

    /** Reads a theme file. Only colours, numbers and switches are taken from it; anything else is ignored. */
    public static ThemeDraft parse(String text, Style fallback) {
        if (text.length() > MAX_TEXT) {
            throw new IllegalArgumentException("too long for a theme");
        }
        JsonObject json = JsonParser.parseString(text).getAsJsonObject();
        if (!json.has("colors") || !json.get("colors").isJsonObject()) {
            throw new IllegalArgumentException("not a theme");
        }
        Theme theme = Theme.fromJson("imported", json);
        String name = theme.name().replaceAll("\\p{Cntrl}|§", "").strip();
        JsonObject s = json.has("style") && json.get("style").isJsonObject() ? json.getAsJsonObject("style") : new JsonObject();
        Style style = new Style(flag(s, "blur", fallback.blur), number(s, "strength", fallback.strength, 0.25F, 2.0F), number(s, "radius", fallback.radius, 0.0F, 1.5F),
            flag(s, "edge", fallback.edge), flag(s, "shadows", fallback.shadows), number(s, "grain", fallback.grain, 0.0F, 1.0F), number(s, "speed", fallback.speed, 0.5F, 2.0F));
        return new ThemeDraft(theme, style).named(name.isEmpty() ? "Imported" : name.substring(0, Math.min(32, name.length())));
    }

    private static boolean flag(JsonObject s, String key, boolean fallback) {
        return s.has(key) ? s.get(key).getAsBoolean() : fallback;
    }

    private static float number(JsonObject s, String key, float fallback, float min, float max) {
        float v = s.has(key) ? s.get(key).getAsFloat() : fallback;
        return Float.isFinite(v) ? Math.clamp(v, min, max) : fallback;
    }
}
