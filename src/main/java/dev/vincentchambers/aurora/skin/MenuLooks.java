package dev.vincentchambers.aurora.skin;

import dev.vincentchambers.aurora.ui.Icons;
import java.util.HashMap;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** Icon and emphasis of known main and pause menu buttons, by translation key. */
public final class MenuLooks {
    public record Look(String icon, ButtonStyle.Kind kind) {
    }

    private static final Map<String, Look> LOOKS = new HashMap<>();

    static {
        put(ButtonStyle.Kind.PRIMARY, Icons.PLAY, "menu.singleplayer", "menu.playdemo", "menu.returnToGame");
        put(ButtonStyle.Kind.STANDARD, Icons.GLOBE, "menu.multiplayer");
        put(ButtonStyle.Kind.STANDARD, Icons.CLOUD, "menu.online");
        put(ButtonStyle.Kind.STANDARD, Icons.SETTINGS, "menu.options");
        put(ButtonStyle.Kind.STANDARD, Icons.LANDSCAPE, "options.worldOptions.button");
        put(ButtonStyle.Kind.STANDARD, Icons.TROPHY, "gui.advancements");
        put(ButtonStyle.Kind.STANDARD, Icons.CHART, "gui.stats");
        put(ButtonStyle.Kind.STANDARD, Icons.LAN, "menu.shareToLan");
        put(ButtonStyle.Kind.STANDARD, Icons.EXTENSION, "modmenu.title");
        put(ButtonStyle.Kind.DANGER, Icons.POWER, "menu.quit");
        put(ButtonStyle.Kind.DANGER, Icons.LOGOUT, "menu.returnToMenu", "menu.disconnect");
    }

    private MenuLooks() {
    }

    private static void put(ButtonStyle.Kind kind, String icon, String... keys) {
        for (String key : keys) {
            LOOKS.put(key, new Look(icon, kind));
        }
    }

    public static void register(String key, String icon, boolean primary) {
        LOOKS.put(key, new Look(icon, primary ? ButtonStyle.Kind.PRIMARY : ButtonStyle.Kind.STANDARD));
    }

    public static @Nullable Look of(String key) {
        return LOOKS.get(key);
    }
}
