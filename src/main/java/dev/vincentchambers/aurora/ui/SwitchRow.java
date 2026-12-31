package dev.vincentchambers.aurora.ui;

import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.Widgets;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** Name on the left, switch on the right; the whole row toggles. */
public final class SwitchRow extends AbstractButton {
    public static final int HEIGHT = 20;

    private final BooleanSupplier get;
    private final Consumer<Boolean> set;
    private final Tween hover = new Tween(0.0F);
    private final Tween state;

    public SwitchRow(int width, Component label, BooleanSupplier get, Consumer<Boolean> set) {
        super(0, 0, width, HEIGHT, label);
        this.get = get;
        this.set = set;
        this.state = new Tween(get.getAsBoolean() ? 1.0F : 0.0F);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.set.accept(!this.get.getAsBoolean());
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
        float over = this.hover.to(this.active && this.isHovered() ? 1.0F : 0.0F, 110.0F, Easing.EFFECTS).value();
        float on = this.state.to(this.get.getAsBoolean() ? 1.0F : 0.0F, 190.0F, Easing.EMPHASIZED_DECEL).value();
        Draw.textFitted(g, Draw.styled(this.getMessage(), Draw.Type.BODY), this.getX() + 1, this.getY() + 5.5F, this.getWidth() - 30, this.active ? Draw.theme().text() : Draw.theme().textDisabled());
        Widgets.toggle(g, this.getX() + this.getWidth() - 22, this.getY() + 4, on, this.active, over);
        if (this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            Draw.stroke(g, this.getX() - 3, this.getY(), this.getWidth() + 6, HEIGHT, 5, 1, Draw.theme().accentText());
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.empty().append(this.getMessage()).append(" ").append(Component.translatable(this.get.getAsBoolean() ? "options.on" : "options.off")));
    }
}
