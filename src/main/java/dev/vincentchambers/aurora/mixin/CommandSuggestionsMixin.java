package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.render.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommandSuggestions.class)
abstract class CommandSuggestionsMixin {
    /** AURORA's input bar is taller, so everything stacked on it starts higher. */
    @ModifyExpressionValue(method = "*", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD, target = "Lnet/minecraft/client/gui/screens/Screen;height:I"))
    private int aurora$raise(int height) {
        return Aurora.enabled() && AuroraConfig.get().chat.custom ? height - 14 : height;
    }

    @WrapOperation(method = "extractUsage", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void aurora$usage(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (Aurora.enabled()) {
            Draw.glass(g, x0 - 3, y0, x1 - x0 + 6, y1 - y0, 4, Draw.theme().surface(), Draw.theme().glassPopup());
        } else {
            original.call(g, x0, y0, x1, y1, color);
        }
    }
}
