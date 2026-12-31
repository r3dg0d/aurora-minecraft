package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.Transitions;
import dev.vincentchambers.aurora.skin.ContainerSkin;
import net.minecraft.client.renderer.state.gui.GuiTextRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(GuiTextRenderState.class)
abstract class GuiTextRenderStateMixin {
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private static int aurora$color(int color) {
        return Draw.faded(ContainerSkin.label(color));
    }

    /** Screens sit on calm glass; the hard pixel shadow only muddies outline type there. */
    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static boolean aurora$shadow(boolean shadow) {
        return shadow && !(Aurora.enabled() && Transitions.inScreen());
    }
}
