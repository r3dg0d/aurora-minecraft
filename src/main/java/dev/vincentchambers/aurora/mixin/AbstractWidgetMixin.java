package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.ui.Sounds;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractWidget.class)
abstract class AbstractWidgetMixin {
    @Inject(method = "playButtonClickSound", at = @At("HEAD"), cancellable = true)
    private static void aurora$click(SoundManager manager, CallbackInfo ci) {
        if (Sounds.click(manager)) {
            ci.cancel();
        }
    }
}
