package dev.vincentchambers.aurora.ui;

import net.minecraft.client.Minecraft;

/** Mouse position in GUI units. */
public final class Pointer {
    private Pointer() {
    }

    public static int x() {
        Minecraft mc = Minecraft.getInstance();
        return (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
    }

    public static int y() {
        Minecraft mc = Minecraft.getInstance();
        return (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
    }
}
