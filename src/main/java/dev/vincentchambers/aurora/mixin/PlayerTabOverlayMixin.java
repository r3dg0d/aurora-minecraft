package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.hud.HudRenderer;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.Widgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(PlayerTabOverlay.class)
abstract class PlayerTabOverlayMixin {
    //#if MC >= 26.4
    @WrapOperation(method = "extractContents", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    //#else
    //$$ @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    //#endif
    private void aurora$glass(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!HudRenderer.active()) {
            original.call(g, x0, y0, x1, y1, color);
        } else if (color == Integer.MIN_VALUE) {
            Draw.glass(g, x0 - 3, y0 - 1, x1 - x0 + 6, y1 - y0 + 2, 6, Draw.theme().base(), Draw.theme().glassPopup());
        } else {
            Draw.fill(g, x0, y0, x1 - x0, y1 - y0, 2.5F, Widgets.veil(0.07F));
        }
    }
}
