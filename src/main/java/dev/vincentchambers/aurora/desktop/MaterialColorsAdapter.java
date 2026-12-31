package dev.vincentchambers.aurora.desktop;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.theme.Theme;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Read-only bridge to a Quickshell/matugen style {@code colors.json} (flat Material 3 roles, hex values).
 * It opens that one file, reads colours, and never runs or writes anything.
 */
public final class MaterialColorsAdapter {
    private static final long MAX_BYTES = 256 * 1024;

    private MaterialColorsAdapter() {
    }

    public static Optional<Path> locate(Map<String, String> env, String override) {
        if (override != null && !override.isBlank()) {
            Path p = Path.of(override);
            return Files.isRegularFile(p) ? Optional.of(p) : Optional.empty();
        }
        String home = env.getOrDefault("HOME", "");
        if (home.isEmpty()) {
            return Optional.empty();
        }
        Path state = Path.of(env.getOrDefault("XDG_STATE_HOME", home + "/.local/state"));
        Path cache = Path.of(env.getOrDefault("XDG_CACHE_HOME", home + "/.cache"));
        return List.of(state.resolve("quickshell/user/generated/colors.json"), cache.resolve("matugen/colors.json"))
            .stream().filter(Files::isRegularFile).findFirst();
    }

    public static Theme read(Path file) throws IOException {
        if (Files.size(file) > MAX_BYTES) {
            throw new IOException("Theme file is unexpectedly large: " + Files.size(file) + " bytes");
        }
        try {
            return parse(JsonParser.parseString(Files.readString(file)).getAsJsonObject());
        } catch (RuntimeException e) {
            throw new IOException("Not a Material colour file", e);
        }
    }

    /** The picture behind the desktop, when the palette or the note its generator leaves beside it names one. Only the path is read here. */
    public static Optional<Path> wallpaper(Path palette) {
        try {
            Path note = palette.resolveSibling("wallpaper").resolve("path.txt");
            if (Files.isRegularFile(note) && Files.size(note) < 8192) {
                return picture(Files.readString(note).strip());
            }
            if (Files.size(palette) <= MAX_BYTES) {
                JsonObject c = JsonParser.parseString(Files.readString(palette)).getAsJsonObject();
                for (String key : List.of("wallpaper", "image")) {
                    if (c.has(key) && c.get(key).isJsonPrimitive()) {
                        return picture(c.get(key).getAsString());
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            // No usable note: there is simply no desktop picture to offer.
        }
        return Optional.empty();
    }

    private static Optional<Path> picture(String path) {
        Path p = path.isEmpty() ? null : Path.of(path.replaceFirst("^file://", ""));
        return p != null && p.isAbsolute() && Files.isRegularFile(p) ? Optional.of(p) : Optional.empty();
    }

    static Theme parse(JsonObject c) {
        int base = color(c, "surface", 0);
        int text = color(c, "on_surface", 0);
        if (base == 0 || text == 0) {
            throw new IllegalArgumentException("missing surface/on_surface");
        }
        boolean dark = Colors.luminance(base) < Colors.luminance(text);
        Theme d = dark ? Theme.AURORA_DARK : Theme.AURORA_LIGHT;
        int dim = color(c, "on_surface_variant", d.textDim());
        int primary = color(c, "primary", d.primary());
        return new Theme("desktop", "Desktop", dark, base,
            color(c, "surface_container", d.surface()), color(c, "surface_container_high", d.surfaceHigh()),
            color(c, "surface_container_highest", d.surfaceHighest()), text, dim, Colors.mix(dim, base, 0.45F),
            color(c, "outline", d.outline()), primary, color(c, "on_primary", Colors.readableOn(primary)),
            color(c, "primary_container", d.primaryContainer()), color(c, "on_primary_container", d.onPrimaryContainer()),
            color(c, "secondary", d.secondary()), color(c, "tertiary", d.tertiary()), color(c, "success", d.success()),
            color(c, "warning", d.warning()), color(c, "error", d.error()), color(c, "shadow", d.shadow()),
            0.62F, 0.48F, 0.58F, 0.65F);
    }

    private static int color(JsonObject c, String key, int fallback) {
        return c.has(key) ? Colors.parse(c.get(key).getAsString()) : fallback;
    }
}
