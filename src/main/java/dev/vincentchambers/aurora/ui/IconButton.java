package dev.vincentchambers.aurora.ui;

import dev.vincentchambers.aurora.render.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Square glyph button with a tooltip and spoken label. */
public final class IconButton extends AbstractButton {
    private final String icon;
    private final Runnable action;

    public IconButton(int x, int y, int size, String icon, Component label, Runnable action) {
        super(x, y, size, size, label);
        this.icon = icon;
        this.action = action;
        this.setTooltip(Tooltip.create(label));
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.action.run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
        this.extractDefaultSprite(g);
        Draw.icon(g, this.icon, Draw.Type.ICON, this.getX() + this.getWidth() * 0.5F, this.getY() + this.getHeight() * 0.5F, this.active ? Draw.theme().text() : Draw.theme().textDisabled());
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
