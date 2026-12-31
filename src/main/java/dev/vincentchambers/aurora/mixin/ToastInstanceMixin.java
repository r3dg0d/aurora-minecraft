package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Easing;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Same timing and queueing as the game; only the slide's curve changes. */
@Mixin(targets = "net.minecraft.client.gui.components.toasts.ToastManager$ToastInstance")
abstract class ToastInstanceMixin {
    @ModifyExpressionValue(method = "extractRenderState",
        at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/gui/components/toasts/ToastManager$ToastInstance;visiblePortion:F"))
    private float aurora$ease(float portion) {
        return Aurora.enabled() ? Easing.EMPHASIZED_DECEL.apply((float) Math.sqrt(portion)) : portion;
    }
}
