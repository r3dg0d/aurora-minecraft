package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.OwnSurface;
import dev.vincentchambers.aurora.skin.ContainerSkin;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The window frame is an opaque texture drawn over the tree; here the glass goes behind it instead. */
@Mixin(AdvancementsScreen.class)
abstract class AdvancementsScreenMixin implements OwnSurface {
    //#if MC >= 26.2
    @Shadow
    private int leftPos;
    @Shadow
    private int topPos;
    //#endif

    @Inject(method = "extractInside", at = @At("HEAD"))
    private void aurora$panel(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (Aurora.enabled()) {
            //#if MC >= 26.2
            int x = this.leftPos;
            int y = this.topPos;
            //#else
            //$$ int x = (g.guiWidth() - 252) / 2;
            //$$ int y = (g.guiHeight() - 140) / 2;
            //#endif
            ContainerSkin.window(g, x, y, 252, 140);
            Draw.fill(g, x + 9, y + 18, 234, 113, 6, dev.vincentchambers.aurora.core.Colors.alpha(Draw.theme().base(), 0.42F));
        }
    }

    @WrapOperation(method = "extractInside", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void aurora$noBlack(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!Aurora.enabled()) {
            original.call(g, x0, y0, x1, y1, color);
        }
    }

    @Inject(method = "extractWindow", at = @At("TAIL"))
    private void aurora$end(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        ContainerSkin.begin(null);
    }
}
