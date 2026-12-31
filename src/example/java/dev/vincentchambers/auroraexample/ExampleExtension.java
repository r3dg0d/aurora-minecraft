package dev.vincentchambers.auroraexample;

import dev.vincentchambers.aurora.api.AuroraApi;
import dev.vincentchambers.aurora.api.AuroraPlugin;
import dev.vincentchambers.aurora.api.HudWidget;
import dev.vincentchambers.aurora.config.Presets;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A complete extension: one theme, one live theme source, one widget, one preset and one menu button look. */
public final class ExampleExtension implements AuroraPlugin {
    /** Moss: the default dark surfaces with every accent derived from one green. */
    private static final Theme MOSS = rename(Theme.AURORA_DARK.withAccent(0xFF9BC47A), "example_moss", "Moss");
    private static final Theme DUSK = rename(Theme.AURORA_DARK.withAccent(0xFFE8A06B), "example_daylight", "Daylight");

    @Override
    public void register(AuroraApi api) {
        api.registerTheme(MOSS);

        // A live source is asked for its palette about once a second. This one follows the time of day in the world.
        api.registerThemeSource("example_daylight", "Follow daylight", () -> {
            Minecraft mc = Minecraft.getInstance();
            return mc.level != null && mc.level.getDefaultClockTime() % 24000L > 12000L ? DUSK : MOSS;
        });

        api.registerHudWidget(new Biome());

        // Blur on at 1x with shadows, light grain, no parallax, rare auroras at 20 samples, colour grading with faint bloom.
        api.registerPreset("example_calm", "Calm", new Presets.Settings(true, 1.0F, true, 0.35F, false, "rare", 20, true, 0.15F, 1.0F, 1.0F));

        // Buttons are matched by translation key, so this also works for buttons another mod adds.
        api.registerMenuButton("menu.shareToLan", Icons.WIFI, false);
    }

    private static final class Biome implements HudWidget {
        @Override
        public String id() {
            return "aurora_example:biome";
        }

        @Override
        public String name() {
            return "Biome";
        }

        @Override
        public float width(Minecraft mc) {
            return Draw.width(Draw.styled(this.text(mc), Draw.Type.LABEL)) + 14.0F;
        }

        @Override
        public float height(Minecraft mc) {
            return 15.0F;
        }

        @Override
        public void draw(GuiGraphicsExtractor g, Minecraft mc) {
            Theme t = Draw.theme();
            Draw.glass(g, 0, 0, this.width(mc), this.height(mc), 6, t.surface(), t.glassPopup());
            Draw.text(g, this.text(mc), Draw.Type.LABEL, 7, 3.5F, t.text());
        }

        private String text(Minecraft mc) {
            if (mc.level == null || mc.player == null) {
                return "Biome";
            }
            return mc.level.getBiome(mc.player.blockPosition()).unwrapKey()
                .map(key -> net.minecraft.network.chat.Component.translatable(key.identifier().toLanguageKey("biome")).getString())
                .orElse("Unknown");
        }
    }

    private static Theme rename(Theme t, String id, String name) {
        return new Theme(id, name, t.dark(), t.base(), t.surface(), t.surfaceHigh(), t.surfaceHighest(), t.text(), t.textDim(), t.textDisabled(),
            t.outline(), t.primary(), t.onPrimary(), t.primaryContainer(), t.onPrimaryContainer(), t.secondary(), t.tertiary(), t.success(),
            t.warning(), t.error(), t.shadow(), t.glassPanel(), t.glassCard(), t.glassPopup(), t.glassTooltip());
    }
}
