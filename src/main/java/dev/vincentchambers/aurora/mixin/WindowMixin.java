package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.platform.Window;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Window.class)
abstract class WindowMixin {
    @Shadow
    private int framebufferHeight;

    /** "Auto" normally means "as large as fits". On a desktop-density layout it means about 480 units of height. */
    @ModifyReturnValue(method = "calculateScale", at = @At("RETURN"))
    private int aurora$density(int vanilla, int requested, boolean unicode) {
        if (requested != 0 || !Aurora.enabled() || !AuroraConfig.get().general.desktopDensity) {
            return vanilla;
        }
        int scale = Math.max(1, Math.min(vanilla, Math.round(this.framebufferHeight / 480.0F)));
        return unicode && scale % 2 != 0 ? Math.min(vanilla, scale + 1) : scale;
    }
}
