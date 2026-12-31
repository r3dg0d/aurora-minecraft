package dev.vincentchambers.aurora.theme;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import dev.vincentchambers.aurora.core.Colors;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

class ThemeTest {
    private static double luminance(int c) {
        double[] v = new double[3];
        for (int i = 0; i < 3; i++) {
            double s = (c >> 16 - 8 * i & 255) / 255.0;
            v[i] = s <= 0.04045 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    private static double contrast(int a, int b) {
        double x = luminance(a), y = luminance(b);
        return (Math.max(x, y) + 0.05) / (Math.min(x, y) + 0.05);
    }

    @Test
    void shippedThemesAreReadable() {
        for (Theme t : List.of(Theme.AURORA_DARK, Theme.AURORA_LIGHT, Theme.OLED, Theme.HIGH_CONTRAST)) {
            assertTrue(contrast(t.text(), t.surface()) >= 7.0, t.id() + " text");
            assertTrue(contrast(t.textDim(), t.surface()) >= 4.5, t.id() + " dim text");
            assertTrue(contrast(t.onPrimary(), t.primary()) >= 4.5, t.id() + " button text");
        }
    }

    @Test
    void jsonRoundTrip() {
        assertEquals(Theme.OLED.toJson(), Theme.fromJson("oled", Theme.OLED.toJson()).toJson());
    }

    @Test
    void anyAccentStaysReadable() {
        for (int seed : new int[] {0xFF0000FF, 0xFFFFFF00, 0xFF101010, 0xFFFF0000, 0xFFFFFFFF}) {
            Theme t = Theme.AURORA_DARK.withAccent(seed);
            assertTrue(contrast(t.onPrimary(), t.primary()) >= 4.5, Colors.format(seed));
        }
    }

    /** Every translation key named in the source exists in the English file. */
    @Test
    void translationsAreComplete() throws Exception {
        var lang = JsonParser.parseString(Files.readString(Path.of(System.getProperty("aurora.sources"), "resources/assets/aurora/lang/en_us.json"))).getAsJsonObject();
        String model = Files.readString(Path.of(System.getProperty("aurora.sources"), "java/dev/vincentchambers/aurora/settings/SettingsModel.java"));
        var m = Pattern.compile("(?:new Setting\\.\\w+|choice)\\(\"(\\w+)\"").matcher(model);
        int n = 0;
        while (m.find()) {
            assertTrue(lang.has("aurora.setting." + m.group(1)) && lang.has("aurora.setting." + m.group(1) + ".desc"), m.group(1));
            n++;
        }
        assertTrue(n > 35);
        var c = Pattern.compile("new Category\\(\"(\\w+)\"").matcher(model);
        while (c.find()) {
            assertTrue(lang.has("aurora.category." + c.group(1)), c.group(1));
        }
    }
}
