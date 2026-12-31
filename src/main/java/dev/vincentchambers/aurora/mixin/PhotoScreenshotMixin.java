package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.photo.PhotoScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screenshot.class)
abstract class PhotoScreenshotMixin {
    /** The screenshot key takes a proper photo, without the panel, while Photo Mode is open. */
    //#if MC >= 26.2
    @Inject(method = "grab(Lnet/minecraft/client/Minecraft;Z)V", at = @At("HEAD"), cancellable = true)
    //#else
    //$$ @Inject(method = "grab(Ljava/io/File;Lcom/mojang/blaze3d/pipeline/RenderTarget;Ljava/util/function/Consumer;)V", at = @At("HEAD"), cancellable = true)
    //#endif
    private static void aurora$photo(CallbackInfo ci) {
        if (Minecraft.getInstance().gui.screen() instanceof PhotoScreen photo) {
            photo.take();
            ci.cancel();
        }
    }
}
