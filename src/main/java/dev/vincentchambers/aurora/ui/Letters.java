package dev.vincentchambers.aurora.ui;

import net.minecraft.client.input.KeyEvent;

/** Letter shortcuts, by what the key types where the game knows it and by position before 26.3. */
public final class Letters {
    private Letters() {
    }

    public static boolean is(KeyEvent event, char letter) {
        //#if MC >= 26.3
        return event.keycode() == letter;
        //#else
        //$$ return event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_A + letter - 'a';
        //#endif
    }
}
