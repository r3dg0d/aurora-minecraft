package dev.vincentchambers.aurora.config;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigTest {
    @TempDir
    Path dir;

    @BeforeEach
    void fresh() {
        ConfigIO.init(this.dir);
    }

    @Test
    void savesAndLoads() {
        AuroraConfig.get().glass.strength = 1.5F;
        AuroraConfig.Placement p = new AuroraConfig.Placement();
        p.x = 12;
        AuroraConfig.get().hud.layout.put("hotbar", p);
        ConfigIO.save();
        ConfigIO.init(this.dir);
        assertEquals(1.5F, AuroraConfig.get().glass.strength);
        assertEquals(12, AuroraConfig.get().hud.layout.get("hotbar").x);
    }

    @Test
    void oneBadValueKeepsTheRest() throws Exception {
        Files.writeString(this.dir.resolve("config.json"), "{\"glass\":{\"strength\":\"wide\",\"dim\":0.5,\"new\":1},\"motion\":{\"speed\":99}}");
        ConfigIO.init(this.dir);
        assertEquals(1.0F, AuroraConfig.get().glass.strength);
        assertEquals(0.5F, AuroraConfig.get().glass.dim);
        assertEquals(4.0F, AuroraConfig.get().motion.speed);
    }

    @Test
    void brokenFileIsKeptAside() throws Exception {
        Files.writeString(this.dir.resolve("config.json"), "{ not json");
        ConfigIO.init(this.dir);
        assertTrue(AuroraConfig.get().general.enabled);
        assertEquals("{ not json", Files.readString(this.dir.resolve("config.broken.json")));
    }

    @Test
    void importRejectsGarbage() {
        AuroraConfig.get().glass.dim = 0.6F;
        assertFalse(ConfigIO.importText("hello"));
        assertEquals(0.6F, AuroraConfig.get().glass.dim);
        assertTrue(ConfigIO.importText("{\"glass\":{\"dim\":0.1}}"));
        assertEquals(0.1F, AuroraConfig.get().glass.dim);
    }

    @Test
    void profilesKeepTheirOwnValues() {
        AuroraConfig.get().glass.dim = 0.2F;
        ConfigIO.switchProfile("building");
        AuroraConfig.get().glass.dim = 0.7F;
        ConfigIO.switchProfile("default");
        assertEquals(0.2F, AuroraConfig.get().glass.dim);
        ConfigIO.switchProfile("building");
        assertEquals(0.7F, AuroraConfig.get().glass.dim);
        ConfigIO.switchProfile("../escape");
        assertEquals("building", AuroraConfig.get().general.profile);
    }

    @Test
    void presetsRoundTrip() {
        for (String id : Presets.ids()) {
            Presets.apply(id);
            assertEquals(id, Presets.current());
        }
        AuroraConfig.get().world.auroraQuality = 9;
        assertEquals(Presets.CUSTOM, Presets.current());
    }

    @Test
    void defaultsAreTheHighPreset() {
        assertEquals("high", Presets.current());
    }
}
