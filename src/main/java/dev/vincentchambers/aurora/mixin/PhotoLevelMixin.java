package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.render.PhotoLens;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class PhotoLevelMixin {
    /** The world's depth is wiped for the hand right after this. */
    //#if MC >= 26.2
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;render", shift = At.Shift.AFTER))
    //#else
    //$$ @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/LevelRenderer;renderLevel", shift = At.Shift.AFTER))
    //#endif
    private void aurora$depth(CallbackInfo ci) {
        PhotoLens.keepDepth();
    }
}
