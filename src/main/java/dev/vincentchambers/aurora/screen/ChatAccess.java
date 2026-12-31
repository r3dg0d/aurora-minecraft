package dev.vincentchambers.aurora.screen;

import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.jspecify.annotations.Nullable;

/** What the chat screen may ask of the message list. */
public interface ChatAccess {
    @Nullable GuiMessage aurora$messageAt(double x, double y);

    void aurora$search(@Nullable String text);
}
