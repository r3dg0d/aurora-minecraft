package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.FocusableTextWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Message boxes ("Reading world data…") as a soft panel instead of a black box with a hard frame. */
@Mixin(FocusableTextWidget.class)
abstract class FocusableTextWidgetMixin {
    @WrapOperation(method = "extractWidgetRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void aurora$panel(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!Aurora.enabled()) {
            original.call(g, x0, y0, x1, y1, color);
            return;
        }
        float alpha = (color >>> 24) / 255.0F;
        boolean inside = (color & 0xFFFFFF) == 0;
        Draw.fill(g, x0, y0, x1 - x0, y1 - y0, inside ? 7.0F : 8.0F,
            inside ? Colors.alpha(Draw.theme().surface(), 0.80F * alpha) : Colors.alpha(Draw.theme().primary(), 0.22F * alpha));
    }
}
