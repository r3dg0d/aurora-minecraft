package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.render.MenuSky;
import dev.vincentchambers.aurora.screen.Transitions;
import dev.vincentchambers.aurora.skin.ContainerSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
abstract class ScreenMixin {
    @Shadow
    @Final
    protected Minecraft minecraft;

    @Inject(method = "extractBackground", at = @At("HEAD"))
    private void aurora$beginBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
        ContainerSkin.begin((Object) this instanceof ContainerSkin.SkinnedScreen s ? s : null);
    }

    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void aurora$panorama(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (Aurora.enabled() && MenuSky.selected()) {
            Transitions.menuSky(g);
            ci.cancel();
        }
    }

    @Inject(method = "extractBlurredBackground", at = @At("HEAD"), cancellable = true)
    private void aurora$blur(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (Aurora.enabled()) {
            Transitions.backdrop(g, 0.08F);
            ci.cancel();
        }
    }

    @Inject(method = "extractMenuBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIII)V", at = @At("HEAD"), cancellable = true)
    private void aurora$menuTexture(GuiGraphicsExtractor g, int x, int y, int w, int h, CallbackInfo ci) {
        if (Aurora.enabled()) {
            ci.cancel();
        }
    }

    @Inject(method = "extractTransparentBackground", at = @At("HEAD"), cancellable = true)
    private void aurora$dim(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (Aurora.enabled()) {
            Transitions.backdrop(g, -0.05F);
            ci.cancel();
        }
    }
}
