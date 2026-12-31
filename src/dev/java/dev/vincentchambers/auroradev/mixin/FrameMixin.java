package dev.vincentchambers.auroradev.mixin;

import dev.vincentchambers.auroradev.Driver;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class FrameMixin {
    @Inject(method = "renderFrame", at = @At("TAIL"))
    private void auroradev$frame(boolean advance, CallbackInfo ci) {
        Driver.frame((Minecraft) (Object) this);
    }
}
