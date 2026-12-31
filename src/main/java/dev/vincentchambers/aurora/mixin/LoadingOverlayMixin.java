package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LoadingOverlay.class)
abstract class LoadingOverlayMixin {
    @Shadow
    private float currentProgress;

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Ljava/util/function/IntSupplier;getAsInt()I"))
    private int aurora$background(int brand) {
        if (!Aurora.enabled()) {
            return brand;
        }
        Theme t = Draw.theme();
        return Colors.mix(t.dark() ? t.base() : 0xFF1B2230, t.primary(), 0.06F);
    }

    @Inject(method = "extractProgressBar", at = @At("HEAD"), cancellable = true)
    private void aurora$bar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float fade, CallbackInfo ci) {
        if (!Aurora.enabled()) {
            return;
        }
        Theme t = Draw.theme();
        float w = Math.min(220.0F, x1 - x0);
        float x = (x0 + x1 - w) * 0.5F;
        float y = (y0 + y1) * 0.5F - 1.5F;
        Draw.withAlpha(Easing.STANDARD.apply(Math.clamp(fade, 0.0F, 1.0F)), () -> {
            Draw.fill(g, x, y, w, 3, 1.5F, Colors.alpha(0xFFFFFFFF, 0.12F));
            Draw.fill(g, x, y, Math.max(3, w * this.currentProgress), 3, 1.5F, t.primary());
        });
        ci.cancel();
    }
}
