package dev.vincentchambers.aurora.skin;

import org.jspecify.annotations.Nullable;

/** Optional presentation attached to a vanilla button. The button keeps its own behaviour, narration and focus rules. */
public record ButtonStyle(@Nullable String icon, Kind kind, boolean leading, boolean iconOnly) {
    public ButtonStyle(@Nullable String icon, Kind kind, boolean leading) {
        this(icon, kind, leading, false);
    }

    public enum Kind { STANDARD, PRIMARY, QUIET, DANGER }

    public static final ButtonStyle DEFAULT = new ButtonStyle(null, Kind.STANDARD, false);

    /** Implemented on every vanilla button. */
    public interface Styled {
        void aurora$style(ButtonStyle style);

        ButtonStyle aurora$style();
    }

    public static void applyIcon(Object button, String icon, Kind kind) {
        if (button instanceof Styled s) {
            s.aurora$style(new ButtonStyle(icon, kind, false, true));
        }
    }

    public static void apply(Object button, @Nullable String icon, Kind kind, boolean leading) {
        if (button instanceof Styled s) {
            s.aurora$style(new ButtonStyle(icon, kind, leading));
        }
    }
}
