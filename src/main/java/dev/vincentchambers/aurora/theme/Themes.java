package dev.vincentchambers.aurora.theme;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.config.ConfigIO;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.desktop.MaterialColorsAdapter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

/** Theme registry and resolution. {@link #active()} is a field read; files are only touched by {@link #poll()}. */
public final class Themes {
    public static final String DESKTOP = "desktop";
    private static final double POLL_SECONDS = 1.0;
    private static final Map<String, Theme> REGISTERED = new LinkedHashMap<>();
    private static final Map<String, Theme> USER = new LinkedHashMap<>();
    private static final Map<String, Source> SOURCES = new LinkedHashMap<>();
    private static Theme sourced;
    private static Theme active = Theme.AURORA_DARK;
    /** The theme before the glass opacity setting is applied to it. */
    private static Theme source = Theme.AURORA_DARK;
    private static Theme preview;
    private static double nextPoll;
    private static Path watched;
    private static FileTime watchedTime;

    private record Source(String name, Supplier<Theme> theme) {
    }

    static {
        for (Theme t : List.of(Theme.AURORA_DARK, Theme.AURORA_LIGHT, Theme.OLED, Theme.HIGH_CONTRAST)) {
            REGISTERED.put(t.id(), t);
        }
    }

    private Themes() {
    }

    public static Theme active() {
        return preview != null ? preview : active;
    }

    /** Shows a theme that is being edited everywhere, without selecting or saving it. Null ends the preview. */
    public static void preview(Theme theme) {
        preview = theme == null ? null : theme.withGlassScale(AuroraConfig.get().glass.opacity);
    }

    public static Theme source() {
        return source;
    }

    public static boolean isUserTheme(String id) {
        return USER.containsKey(id);
    }

    /** Extension point; see {@code AuroraApi}. */
    public static void register(Theme theme) {
        REGISTERED.put(theme.id(), theme);
    }

    /** Live source supplied by an extension; see {@code AuroraApi}. */
    public static void registerSource(String id, String name, Supplier<Theme> source) {
        SOURCES.put(id, new Source(name, source));
    }

    public static List<String> ids() {
        List<String> ids = new ArrayList<>(REGISTERED.keySet());
        ids.addAll(USER.keySet());
        ids.addAll(SOURCES.keySet());
        if (desktopFile().isPresent()) {
            ids.add(DESKTOP);
        }
        return ids;
    }

    public static String displayName(String id) {
        if (DESKTOP.equals(id)) {
            return "Match desktop";
        }
        if (SOURCES.containsKey(id)) {
            return SOURCES.get(id).name;
        }
        Theme t = REGISTERED.getOrDefault(id, USER.get(id));
        return t == null ? id : t.name();
    }

    public static Optional<Path> desktopFile() {
        return MaterialColorsAdapter.locate(System.getenv(), AuroraConfig.get().theme.desktopFile);
    }

    public static Path directory() {
        return ConfigIO.directory().resolve("themes");
    }

    public static void reload() {
        USER.clear();
        if (Files.isDirectory(directory())) {
            try (Stream<Path> files = Files.list(directory())) {
                files.filter(p -> p.toString().endsWith(".json")).sorted().forEach(p -> {
                    String id = p.getFileName().toString().replaceFirst("\\.json$", "");
                    try {
                        USER.put(id, Theme.fromJson(id, JsonParser.parseString(Files.readString(p)).getAsJsonObject()));
                    } catch (IOException | RuntimeException e) {
                        Aurora.LOGGER.warn("Ignoring theme {}: {}", p.getFileName(), e.getMessage());
                    }
                });
            } catch (IOException e) {
                Aurora.LOGGER.warn("Could not list themes", e);
            }
        }
        resolve();
    }

    /** Rebuilds the active theme from configuration. */
    public static void resolve() {
        AuroraConfig.ThemeSection cfg = AuroraConfig.get().theme;
        Theme base = null;
        watched = null;
        watchedTime = null;
        if (DESKTOP.equals(cfg.id)) {
            Optional<Path> file = desktopFile();
            if (file.isPresent()) {
                try {
                    watched = file.get();
                    watchedTime = Files.getLastModifiedTime(watched);
                    base = MaterialColorsAdapter.read(watched);
                } catch (IOException e) {
                    // Mid-write or malformed: keep what is on screen and look again on the next change.
                    Aurora.LOGGER.warn("Desktop theme unreadable: {}", e.getMessage());
                    base = DESKTOP.equals(active.id()) ? active : null;
                }
            }
        } else if (SOURCES.containsKey(cfg.id)) {
            sourced = SOURCES.get(cfg.id).theme.get();
            base = sourced;
        } else {
            base = REGISTERED.getOrDefault(cfg.id, USER.get(cfg.id));
            Path file = directory().resolve(cfg.id + ".json");
            if (USER.containsKey(cfg.id)) {
                watched = file;
                try {
                    watchedTime = Files.getLastModifiedTime(file);
                } catch (IOException e) {
                    watched = null;
                }
            }
        }
        if (base == null) {
            base = Theme.AURORA_DARK;
        }
        if (!cfg.accent.isBlank()) {
            try {
                base = base.withAccent(Colors.parse(cfg.accent));
            } catch (IllegalArgumentException e) {
                Aurora.LOGGER.warn("Ignoring accent: {}", e.getMessage());
            }
        }
        source = base;
        active = base.withGlassScale(AuroraConfig.get().glass.opacity);
    }

    /** Cheap live reload: one stat per second on the file in use, none when no file backs the theme. */
    public static void poll(double now) {
        if (now < nextPoll) {
            return;
        }
        nextPoll = now + POLL_SECONDS;
        Source source = SOURCES.get(AuroraConfig.get().theme.id);
        if (source != null && !Objects.equals(source.theme.get(), sourced)) {
            resolve();
            return;
        }
        if (watched == null) {
            return;
        }
        try {
            FileTime t = Files.getLastModifiedTime(watched);
            if (!t.equals(watchedTime)) {
                if (DESKTOP.equals(AuroraConfig.get().theme.id)) {
                    resolve();
                } else {
                    reload();
                }
            }
        } catch (IOException e) {
            // Replaced atomically by its writer; it will be back.
        }
    }

    public static Path export(Theme theme, String name) throws IOException {
        String safe = name.toLowerCase().replaceAll("[^a-z0-9_-]+", "_");
        Path out = directory().resolve(safe + ".json");
        ConfigIO.writeAtomically(out, new GsonBuilder().setPrettyPrinting().create().toJson(theme.toJson()));
        return out;
    }
}
