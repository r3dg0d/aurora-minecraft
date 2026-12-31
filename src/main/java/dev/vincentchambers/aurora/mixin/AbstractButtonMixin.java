package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.ButtonStyle;
import dev.vincentchambers.aurora.skin.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractButton.class)
abstract class AbstractButtonMixin extends AbstractWidget.WithInactiveMessage implements ButtonStyle.Styled {
    @Unique
    private final Tween aurora$hover = new Tween(0.0F);
    @Unique
    private final Tween aurora$press = new Tween(0.0F);
    @Unique
    private ButtonStyle aurora$style = ButtonStyle.DEFAULT;
    @Unique
    private @Nullable GuiGraphicsExtractor aurora$graphics;

    AbstractButtonMixin(int x, int y, int w, int h, Component message) {
        super(x, y, w, h, message);
    }

    @Override
    public void aurora$style(ButtonStyle style) {
        this.aurora$style = style;
    }

    @Override
    public ButtonStyle aurora$style() {
        return this.aurora$style;
    }

    @Inject(method = "onClick", at = @At("HEAD"))
    private void aurora$pressed(MouseButtonEvent event, boolean doubleClick, CallbackInfo ci) {
        this.aurora$press.snap(1.0F);
        this.aurora$press.to(0.0F, 170.0F, Easing.EMPHASIZED_DECEL);
    }

    @Inject(method = "extractDefaultSprite", at = @At("HEAD"), cancellable = true)
    private void aurora$surface(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (!Aurora.enabled()) {
            return;
        }
        boolean lit = this.isActive() && this.isHovered();
        float hover = this.aurora$hover.to(lit ? 1.0F : 0.0F, lit ? 95.0F : 130.0F, Easing.EFFECTS).value();
        boolean ring = this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
        Widgets.button(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), this.aurora$style.kind(), this.active, hover, this.aurora$press.value(), ring, this.alpha);
        this.aurora$graphics = g;
        ci.cancel();
    }

    @Inject(method = "extractDefaultLabel", at = @At("HEAD"), cancellable = true)
    private void aurora$label(ActiveTextCollector output, CallbackInfo ci) {
        GuiGraphicsExtractor g = this.aurora$graphics;
        this.aurora$graphics = null;
        ButtonStyle style = this.aurora$style;
        if (!Aurora.enabled() || g == null || style == ButtonStyle.DEFAULT) {
            return;
        }
        int color = Widgets.buttonText(style.kind(), this.active, this.aurora$hover.value());
        Component label = Draw.styled(this.getMessage(), Draw.Type.LABEL);
        float cy = this.getY() + this.getHeight() * 0.5F;
        Draw.withAlpha(this.alpha, () -> {
            if (style.iconOnly()) {
                Draw.icon(g, style.icon(), style.kind() == ButtonStyle.Kind.PRIMARY ? Draw.Type.ICON_FILLED : this.getHeight() >= 28 ? Draw.Type.ICON_LARGE : Draw.Type.ICON, this.getX() + this.getWidth() * 0.5F, cy, color);
                return;
            }
            float left = this.getX() + 8.0F;
            float room = this.getWidth() - 14.0F;
            if (style.icon() != null) {
                Draw.icon(g, style.icon(), style.kind() == ButtonStyle.Kind.PRIMARY ? Draw.Type.ICON_FILLED : Draw.Type.ICON, left + 5.5F, cy, color);
                left += 18.0F;
                room -= 18.0F;
            }
            if (style.leading()) {
                Draw.textFitted(g, label, left, cy - 4.0F, room, color);
            } else {
                float w = Math.min(room, Draw.width(label));
                Draw.textFitted(g, label, left + (room - w) * 0.5F, cy - 4.0F, room, color);
            }
        });
        ci.cancel();
    }
}
