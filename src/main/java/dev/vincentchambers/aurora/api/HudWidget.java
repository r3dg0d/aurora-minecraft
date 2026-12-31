package dev.vincentchambers.aurora.api;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** A HUD element that players can place, scale and hide. Draw at (0, 0); AURORA positions it. */
public interface HudWidget {
    /** Unique id, such as {@code "mymod:compass"}. */
    String id();

    /** Name shown in the editor. */
    String name();

    float width(Minecraft minecraft);

    float height(Minecraft minecraft);

    void draw(GuiGraphicsExtractor graphics, Minecraft minecraft);
}
