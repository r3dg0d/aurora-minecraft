package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.skin.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSliderButton.class)
abstract class AbstractSliderButtonMixin extends AbstractWidget.WithInactiveMessage {
    @Shadow
    protected double value;
    @Unique
    private final Tween aurora$hover = new Tween(0.0F);

    AbstractSliderButtonMixin(int x, int y, int w, int h, Component message) {
        super(x, y, w, h, message);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"), cancellable = true)
    private void aurora$slider(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (!Aurora.enabled()) {
            return;
        }
        boolean lit = this.isActive() && this.isHovered();
        float hover = this.aurora$hover.to(lit ? 1.0F : 0.0F, lit ? 95.0F : 130.0F, Easing.EFFECTS).value();
        boolean ring = this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
        Widgets.slider(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), (float) this.value, this.active, hover, ring, this.alpha);
        this.extractScrollingStringOverContents(g.textRendererForWidget(this, GuiGraphicsExtractor.HoveredTextEffects.NONE), this.getMessage(), 6);
        this.handleCursor(g);
        ci.cancel();
    }
}
