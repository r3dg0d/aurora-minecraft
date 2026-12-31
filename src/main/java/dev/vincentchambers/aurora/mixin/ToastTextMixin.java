package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.render.Draw;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import net.minecraft.client.gui.components.toasts.RecipeToast;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.TutorialToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Recipe and tutorial toasts were lettered for a light card; AURORA's are dark glass. */
@Mixin({RecipeToast.class, TutorialToast.class, AdvancementToast.class, SystemToast.class})
abstract class ToastTextMixin {
    @ModifyConstant(method = "extractRenderState", constant = @Constant(intValue = -16777216), require = 0)
    private int aurora$body(int color) {
        return Aurora.enabled() ? Draw.theme().text() : color;
    }

    @ModifyConstant(method = "extractRenderState", constant = {@Constant(intValue = -11534256), @Constant(intValue = -256)}, require = 0)
    private int aurora$title(int color) {
        return Aurora.enabled() ? Draw.theme().accentText() : color;
    }

    @ModifyConstant(method = "<init>*", constant = @Constant(intValue = -11534256), require = 0)
    private static int aurora$tutorialTitle(int color) {
        return Aurora.enabled() ? Draw.theme().accentText() : color;
    }
}
