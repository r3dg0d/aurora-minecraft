package dev.vincentchambers.aurora.api;

import dev.vincentchambers.aurora.config.Presets;
import dev.vincentchambers.aurora.hud.HudWidgets;
import dev.vincentchambers.aurora.skin.MenuLooks;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.theme.Themes;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/** Everything an extension can add. All methods must be called during {@link AuroraPlugin#register}. */
public final class AuroraApi {
    /** Bumped when a method here changes incompatibly. */
    public static final int VERSION = 1;

    /** Adds a theme to the picker. Ids follow the rules of theme files: lower case letters, digits, dashes and underscores. */
    public void registerTheme(Theme theme) {
        Themes.register(theme);
    }

    /**
     * Adds a live theme source, for desktops other than those AURORA reads itself. The supplier is polled about once a
     * second on the render thread; return {@code null} while no palette is available.
     */
    public void registerThemeSource(String id, String name, Supplier<@Nullable Theme> source) {
        Themes.registerSource(id, name, source);
    }

    /** Adds a movable HUD widget. It starts hidden; players switch it on in the HUD editor. */
    public void registerHudWidget(HudWidget widget) {
        HudWidgets.register(widget);
    }

    /** Chooses icon and emphasis for a main or pause menu button, matched by its translation key. */
    public void registerMenuButton(String translationKey, String icon, boolean primary) {
        MenuLooks.register(translationKey, icon, primary);
    }

    /** Adds a quality preset. */
    public void registerPreset(String id, String name, Presets.Settings settings) {
        Presets.register(id, name, settings);
    }
}
