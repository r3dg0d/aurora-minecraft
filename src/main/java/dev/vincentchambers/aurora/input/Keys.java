package dev.vincentchambers.aurora.input;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.hud.HudEditorScreen;
import dev.vincentchambers.aurora.photo.PhotoMode;
import dev.vincentchambers.aurora.photo.PhotoScreen;
import dev.vincentchambers.aurora.settings.SettingsScreen;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

/** Shortcuts. All start unbound so they can never collide with another mod. */
public final class Keys {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(Aurora.MOD_ID, "main"));
    private static final KeyMapping SETTINGS = new KeyMapping("key.aurora.settings", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping HUD = new KeyMapping("key.aurora.hud_editor", InputConstants.UNKNOWN.getValue(), CATEGORY);
    private static final KeyMapping PHOTO = new KeyMapping("key.aurora.photo_mode", InputConstants.UNKNOWN.getValue(), CATEGORY);

    private Keys() {
    }

    public static void register() {
        KeyMappingHelper.registerKeyMapping(SETTINGS);
        KeyMappingHelper.registerKeyMapping(HUD);
        KeyMappingHelper.registerKeyMapping(PHOTO);
        ClientTickEvents.END_CLIENT_TICK.register(Keys::tick);
    }

    private static void tick(Minecraft mc) {
        PhotoMode.check(mc);
        while (PHOTO.consumeClick()) {
            if (mc.level != null) {
                mc.gui.setScreen(new PhotoScreen(null));
            }
        }
        while (SETTINGS.consumeClick()) {
            mc.gui.setScreen(new SettingsScreen(mc.gui.screen()));
        }
        while (HUD.consumeClick()) {
            if (mc.level != null) {
                mc.gui.setScreen(new HudEditorScreen(mc.gui.screen()));
            }
        }
    }
}
