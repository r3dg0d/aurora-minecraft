package dev.vincentchambers.aurora.theme;

import static org.junit.jupiter.api.Assertions.*;

import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Hsv;
import dev.vincentchambers.aurora.desktop.MaterialColorsAdapter;
import dev.vincentchambers.aurora.theme.editor.ThemeDraft;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PictureThemeTest {
    private static int[] picture(int... colors) {
        int[] out = new int[4000];
        Random r = new Random(4);
        for (int i = 0; i < out.length; i++) {
            int c = colors[i * colors.length / out.length];
            int n = r.nextInt(9) - 4;
            out[i] = 0xFF000000 | clamp((c >> 16 & 255) + n) << 16 | clamp((c >> 8 & 255) + n) << 8 | clamp((c & 255) + n);
        }
        return out;
    }

    private static int clamp(int v) {
        return Math.clamp(v, 0, 255);
    }

    private static double hueGap(int a, int b) {
        double d = Colors.toOklch(a)[2] - Colors.toOklch(b)[2];
        return Math.abs(Math.atan2(Math.sin(d), Math.cos(d)));
    }

    @Test
    void findsTheMainColoursInOrder() {
        List<PictureTheme.Swatch> s = PictureTheme.quantise(picture(0xFF102040, 0xFF102040, 0xFF102040, 0xFFE08030));
        assertEquals(1.0, s.stream().mapToDouble(PictureTheme.Swatch::share).sum(), 1.0E-6);
        assertTrue(hueGap(s.getFirst().color(), 0xFF102040) < 0.25);
        assertTrue(s.stream().anyMatch(x -> hueGap(x.color(), 0xFFE08030) < 0.1 && Colors.toOklch(x.color())[1] > 0.1));
        assertEquals(s, PictureTheme.quantise(picture(0xFF102040, 0xFF102040, 0xFF102040, 0xFFE08030)));
    }

    @Test
    void ignoresTransparentPixels() {
        assertTrue(PictureTheme.quantise(new int[100]).isEmpty());
    }

    @Test
    void everyPictureGivesAReadableTheme() {
        Random r = new Random(7);
        for (int run = 0; run < 60; run++) {
            int[] colors = r.ints(1 + r.nextInt(6)).map(c -> c | 0xFF000000).toArray();
            for (boolean dark : new boolean[] {true, false}) {
                Theme t = PictureTheme.build("x", PictureTheme.quantise(picture(colors)), dark);
                String at = Arrays.toString(colors) + dark;
                assertEquals(dark, t.dark());
                assertEquals(dark, Colors.luminance(t.base()) < 0.2, at);
                assertTrue(Colors.contrast(t.text(), t.surfaceHighest()) >= 7.0, at);
                assertTrue(Colors.contrast(t.textDim(), t.surfaceHighest()) >= 4.5, at);
                assertTrue(Colors.contrast(t.onPrimary(), t.primary()) >= 4.5, at);
                assertTrue(Colors.contrast(t.onPrimaryContainer(), t.primaryContainer()) >= 4.5, at);
                for (int c : new int[] {t.primary(), t.secondary(), t.tertiary(), t.success(), t.warning(), t.error()}) {
                    assertTrue(Colors.contrast(c, t.base()) >= 4.5, at);
                }
            }
        }
    }

    @Test
    void accentFollowsThePicture() {
        Theme t = PictureTheme.build("x", PictureTheme.quantise(picture(0xFF20242A, 0xFF20242A, 0xFFD06030)), true);
        assertTrue(hueGap(t.primary(), 0xFFD06030) < 0.3);
    }

    @Test
    void readsFilesAndNamedWallpapers(@TempDir Path dir) throws Exception {
        BufferedImage image = new BufferedImage(1600, 900, BufferedImage.TYPE_INT_RGB);
        for (int x = 0; x < 1600; x++) {
            for (int y = 0; y < 900; y++) {
                image.setRGB(x, y, x < 1100 ? 0x203A60 : 0xE0A050);
            }
        }
        Path file = dir.resolve("a picture.jpg");
        assertTrue(ImageIO.write(image, "jpg", file.toFile()));
        assertTrue(hueGap(PictureTheme.read(file).getFirst().color(), 0xFF203A60) < 0.2);
        Path broken = Files.writeString(dir.resolve("b.png"), "nothing");
        assertThrows(java.io.IOException.class, () -> PictureTheme.read(broken));

        Path colors = Files.writeString(dir.resolve("colors.json"), "{\"surface\":\"#101010\"}");
        assertTrue(MaterialColorsAdapter.wallpaper(colors).isEmpty());
        Files.createDirectory(dir.resolve("wallpaper"));
        Files.writeString(dir.resolve("wallpaper/path.txt"), file + "\n");
        assertEquals(file, MaterialColorsAdapter.wallpaper(colors).orElseThrow());
        Files.writeString(dir.resolve("wallpaper/path.txt"), "/no/such/file.png");
        assertTrue(MaterialColorsAdapter.wallpaper(colors).isEmpty());
    }

    @Test
    void draftSurvivesItsFile() {
        ThemeDraft.Style style = new ThemeDraft.Style(false, 1.5F, 0.4F, false, true, 0.1F, 1.25F);
        ThemeDraft d = new ThemeDraft(Theme.AURORA_LIGHT, style).named("My theme").withColor("primary", 0xFF336699).withColor("base_end", 0xFFEEDDCC).withGlass("panel", 0.5F);
        ThemeDraft back = ThemeDraft.parse(d.toText(), new ThemeDraft.Style(true, 1, 1, true, true, 0, 1));
        assertEquals(d.toText(), back.toText());
        assertEquals(style, back.style());
        assertEquals(0xFFEEDDCC, back.theme().baseEnd());
        assertThrows(RuntimeException.class, () -> ThemeDraft.parse("{\"a\":1}", style));
        assertThrows(RuntimeException.class, () -> ThemeDraft.parse("rm -rf", style));
        assertThrows(RuntimeException.class, () -> ThemeDraft.parse("{\"colors\":{\"primary\":\"red\"}}", style));
    }

    @Test
    void flatPanelsStayFlat() {
        ThemeDraft d = new ThemeDraft(Theme.AURORA_DARK, new ThemeDraft.Style(true, 1, 1, true, true, 0, 1)).withColor("base", 0xFF102030);
        assertEquals(0xFF102030, d.theme().baseEnd());
        assertEquals(0xFF000000, d.withColor("base_end", 0xFF000000).withColor("base", 0xFF111111).theme().baseEnd());
    }

    @Test
    void gradientStaysReadable() {
        ThemeDraft d = new ThemeDraft(Theme.AURORA_DARK, new ThemeDraft.Style(true, 1, 1, true, true, 0, 1)).withColor("base_end", 0xFF5BEA37);
        assertTrue(Colors.contrast(d.theme().text(), d.theme().baseEnd()) >= 4.5);
        assertNotEquals(d.theme().base(), d.theme().baseEnd());
        assertEquals(d.toText(), ThemeDraft.parse(d.toText(), d.style()).toText());
    }

    @Test
    void hsvRoundTrip() {
        Random r = new Random(3);
        for (int i = 0; i < 2000; i++) {
            int c = r.nextInt() | 0xFF000000;
            assertEquals(c, Hsv.of(c).argb());
        }
    }
}
