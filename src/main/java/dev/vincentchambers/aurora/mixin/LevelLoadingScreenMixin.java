package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Lays the theme's dark tone over the portal pictures shown between dimensions. */
@Mixin(LevelLoadingScreen.class)
abstract class LevelLoadingScreenMixin {
    @Shadow
    private LevelLoadingScreen.Reason reason;

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void aurora$calm(GuiGraphicsExtractor g/*+mouse*/, CallbackInfo ci) {
        if (Aurora.enabled() && this.reason != LevelLoadingScreen.Reason.OTHER) {
            Draw.fill(g, 0, 0, g.guiWidth(), g.guiHeight(), 0, Colors.alpha(Draw.theme().base(), 0.80F));
        }
    }
}
