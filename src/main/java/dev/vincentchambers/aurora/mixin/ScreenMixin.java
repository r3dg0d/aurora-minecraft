package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.render.MenuSky;
import dev.vincentchambers.aurora.screen.OwnSurface;
import dev.vincentchambers.aurora.screen.Sheet;
import dev.vincentchambers.aurora.screen.Transitions;
import dev.vincentchambers.aurora.skin.ContainerSkin;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
    private void aurora$beginBackground(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        ContainerSkin.begin((Object) this instanceof ContainerSkin.SkinnedScreen s ? s : null);
    }

    @Inject(method = "extractBackground", at = @At("TAIL"))
    private void aurora$sheet(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        Screen self = (Screen) (Object) this;
        if (Aurora.enabled() && !(self instanceof ContainerSkin.SkinnedScreen) && !(self instanceof OwnSurface) && !(self instanceof AbstractContainerScreen<?>)
            && !(self instanceof ChatScreen) && !(self instanceof TitleScreen) && !(self instanceof PauseScreen)) {
            Sheet.draw(g, self.children(), self.width, self.height);
        }
    }

    @Inject(method = "extractPanorama", at = @At("HEAD"), cancellable = true)
    private void aurora$panorama(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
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
