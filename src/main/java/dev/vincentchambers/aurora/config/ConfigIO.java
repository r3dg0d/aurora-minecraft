package dev.vincentchambers.aurora.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.vincentchambers.aurora.Aurora;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

/** Loading, validation, recovery and atomic persistence of {@link AuroraConfig}. */
public final class ConfigIO {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static Path directory;

    private ConfigIO() {
    }

    public static void init(Path dir) {
        directory = dir;
        AuroraConfig.set(load(dir.resolve("config.json")));
    }

    public static Path directory() {
        return directory;
    }

    static AuroraConfig load(Path file) {
        if (!Files.exists(file)) {
            return new AuroraConfig();
        }
        try {
            return parse(Files.readString(file), file);
        } catch (IOException | RuntimeException e) {
            Path backup = file.resolveSibling("config.broken.json");
            Aurora.LOGGER.warn("Config unreadable ({}); using defaults, original kept as {}", e.getMessage(), backup.getFileName());
            try {
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException copy) {
                Aurora.LOGGER.warn("Could not back up broken config", copy);
            }
            return new AuroraConfig();
        }
    }

    private static AuroraConfig parse(String text, Path file) throws IOException {
        JsonObject user = JsonParser.parseString(text).getAsJsonObject();
        int schema = user.has("schema") ? user.get("schema").getAsInt() : 0;
        if (schema > AuroraConfig.SCHEMA) {
            Files.copy(file, file.resolveSibling("config.v" + schema + ".json"), StandardCopyOption.REPLACE_EXISTING);
        }
        JsonObject merged = GSON.toJsonTree(new AuroraConfig()).getAsJsonObject();
        overlay(merged, user, "");
        AuroraConfig config = GSON.fromJson(merged, AuroraConfig.class);
        config.schema = AuroraConfig.SCHEMA;
        sanitize(config);
        return config;
    }

    /** Copies values whose type matches the default, so one bad entry cannot discard the rest of the file. */
    private static void overlay(JsonObject target, JsonObject source, String path) {
        for (Map.Entry<String, JsonElement> e : source.entrySet()) {
            JsonElement current = target.get(e.getKey());
            JsonElement value = e.getValue();
            String where = path + e.getKey();
            if (current == null) {
                if (path.equals("hud.layout.") && value.isJsonObject()) {
                    JsonObject placement = GSON.toJsonTree(new AuroraConfig.Placement()).getAsJsonObject();
                    overlay(placement, value.getAsJsonObject(), where + ".");
                    target.add(e.getKey(), placement);
                }
            } else if (current.isJsonObject() && value.isJsonObject()) {
                overlay(current.getAsJsonObject(), value.getAsJsonObject(), where + ".");
            } else if (current.isJsonPrimitive() && value.isJsonPrimitive()
                && current.getAsJsonPrimitive().isBoolean() == value.getAsJsonPrimitive().isBoolean()
                && current.getAsJsonPrimitive().isNumber() == value.getAsJsonPrimitive().isNumber()) {
                target.add(e.getKey(), value);
            } else {
                Aurora.LOGGER.warn("Ignoring config value of the wrong type: {}", where);
            }
        }
    }

    static void sanitize(AuroraConfig c) {
        c.glass.strength = clamp(c.glass.strength, 0.25F, 2.0F, 1.0F);
        c.glass.opacity = clamp(c.glass.opacity, 0.4F, 1.6F, 1.0F);
        c.glass.dim = clamp(c.glass.dim, 0.0F, 0.8F, 0.3F);
        c.glass.grain = clamp(c.glass.grain, 0.0F, 1.0F, 0.35F);
        c.glass.radius = clamp(c.glass.radius, 0.0F, 1.5F, 1.0F);
        c.motion.speed = clamp(c.motion.speed, 0.25F, 4.0F, 1.0F);
        c.world.auroraIntensity = clamp(c.world.auroraIntensity, 0.0F, 1.5F, 0.8F);
        c.world.auroraQuality = Math.clamp(c.world.auroraQuality, 8, 64);
        c.world.bloom = clamp(c.world.bloom, 0.0F, 1.0F, 0.35F);
        c.world.contrast = clamp(c.world.contrast, 0.0F, 1.0F, 0.25F);
        c.world.vibrance = clamp(c.world.vibrance, 0.0F, 1.0F, 0.2F);
        c.general.adaptiveTarget = Math.clamp(c.general.adaptiveTarget, 20, 360);
        c.world.vignette = clamp(c.world.vignette, 0.0F, 1.0F, 0.0F);
        c.sound.volume = clamp(c.sound.volume, 0.0F, 1.0F, 0.5F);
        c.hud.layout.values().forEach(p -> {
            p.scale = clamp(p.scale, 0.5F, 2.0F, 1.0F);
            p.opacity = clamp(p.opacity, 0.1F, 1.0F, 1.0F);
            p.x = clamp(p.x, -4096.0F, 4096.0F, 0.0F);
            p.y = clamp(p.y, -4096.0F, 4096.0F, 0.0F);
        });
    }

    private static float clamp(float v, float min, float max, float fallback) {
        return Float.isFinite(v) ? Math.clamp(v, min, max) : fallback;
    }

    public static void save() {
        try {
            writeAtomically(directory.resolve("config.json"), GSON.toJson(AuroraConfig.get()));
        } catch (IOException e) {
            Aurora.LOGGER.error("Could not save config", e);
        }
    }

    public static String exportText() {
        return GSON.toJson(AuroraConfig.get());
    }

    /** Replaces the running configuration. Unknown or mistyped entries are skipped, as when loading from disk. */
    public static boolean importText(String text) {
        try {
            AuroraConfig.set(parse(text, directory.resolve("config.json")));
            return true;
        } catch (IOException | RuntimeException e) {
            Aurora.LOGGER.warn("Nothing imported: {}", e.getMessage());
            return false;
        }
    }

    /** Stores the current values under the current profile, then loads the other one. A new profile starts as a copy. */
    public static void switchProfile(String id) {
        if (!id.matches("[a-z0-9_-]{1,32}")) {
            return;
        }
        String from = AuroraConfig.get().general.profile.matches("[a-z0-9_-]{1,32}") ? AuroraConfig.get().general.profile : "default";
        Path profiles = directory.resolve("profiles");
        try {
            writeAtomically(profiles.resolve(from + ".json"), exportText());
            Path target = profiles.resolve(id + ".json");
            if (Files.exists(target)) {
                importText(Files.readString(target));
            }
        } catch (IOException e) {
            Aurora.LOGGER.warn("Could not switch profile", e);
        }
        AuroraConfig.get().general.profile = id;
        save();
    }

    public static void writeAtomically(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".tmp");
        try {
            Files.writeString(tmp, content);
            try {
                Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);
        }
    }
}
