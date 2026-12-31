package dev.vincentchambers.auroradev;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.config.Presets;
import dev.vincentchambers.aurora.hud.HudEditorScreen;
import dev.vincentchambers.aurora.settings.SettingsScreen;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;

/** Driver commands that need AURORA itself. Kept apart so the driver can also measure the game without it. */
final class Skin {
    private Skin() {
    }

    static void set(String key, String value) throws ReflectiveOperationException {
        String[] path = key.split("\\.");
        Object section = AuroraConfig.class.getField(path[0]).get(AuroraConfig.get());
        Field f = section.getClass().getField(path[1]);
        Class<?> type = f.getType();
        f.set(section, type == boolean.class ? (Object) Boolean.valueOf(value) : type == float.class ? (Object) Float.valueOf(value)
            : type == int.class ? (Object) Integer.valueOf(value) : value);
        Aurora.applyConfig();
    }

    static void preset(String id) {
        Presets.apply(id);
        Aurora.applyConfig();
    }

    static void settings(Minecraft mc) {
        mc.gui.setScreen(new SettingsScreen(mc.gui.screen()));
    }

    static void hudEditor(Minecraft mc) {
        mc.gui.setScreen(new HudEditorScreen(null));
    }

    static void photo(Minecraft mc) {
        mc.gui.setScreen(new dev.vincentchambers.aurora.photo.PhotoScreen(null));
    }

    static void themeEditor(Minecraft mc) {
        mc.gui.setScreen(new dev.vincentchambers.aurora.theme.editor.ThemeEditorScreen(mc.gui.screen()));
    }
}
