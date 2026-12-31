package dev.vincentchambers.aurora.settings;

import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.function.Supplier;

/** One row in the settings screen. {@code key} is a translation key; its ".desc" sibling holds the explanation. */
public sealed interface Setting {
    String key();

    record Toggle(String key, BooleanSupplier get, Consumer<Boolean> set, boolean fallback) implements Setting {
    }

    record Slider(String key, Supplier<Float> get, Consumer<Float> set, float fallback, float min, float max, float step, DoubleFunction<String> format) implements Setting {
    }

    record Choice(String key, Supplier<String> get, Consumer<String> set, String fallback, Supplier<List<String>> values, Function<String, String> label) implements Setting {
    }

    /** Colour as {@code #RRGGBB}, or empty for "whatever the theme says". */
    record Accent(String key, Supplier<String> get, Consumer<String> set) implements Setting {
    }

    record Action(String key, String icon, Runnable run) implements Setting {
    }

    record Header(String key) implements Setting {
    }
}
