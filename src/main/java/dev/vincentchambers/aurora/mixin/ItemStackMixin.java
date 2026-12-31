package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.skin.Tooltips;
import java.util.Optional;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Boxes without a picture of their own show what they hold. */
@Mixin(ItemStack.class)
abstract class ItemStackMixin {
    @Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
    private void aurora$contents(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        if (cir.getReturnValue().isEmpty()) {
            Tooltips.Contents contents = Tooltips.preview((ItemStack) (Object) this);
            if (contents != null) {
                cir.setReturnValue(Optional.of(contents));
            }
        }
    }
}
