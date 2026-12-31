package dev.vincentchambers.aurora.render;

import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.jspecify.annotations.Nullable;

/** Implemented on the game's GUI extractor. */
public interface GuiGraphicsAccess {
    GuiRenderState aurora$renderState();

    @Nullable ScreenRectangle aurora$scissor();
}
