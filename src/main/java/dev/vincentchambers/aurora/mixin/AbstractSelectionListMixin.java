package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.Widgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.layouts.LayoutElement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractSelectionList.class)
abstract class AbstractSelectionListMixin {
    @Inject(method = "extractSelection", at = @At("HEAD"), cancellable = true)
    private void aurora$selection(GuiGraphicsExtractor g, @Coerce LayoutElement entry, int outline, CallbackInfo ci) {
        if (!Aurora.enabled()) {
            return;
        }
        boolean selected = ((AbstractSelectionList<?>) (Object) this).getSelected() == (Object) entry;
        int fill = selected ? Colors.alpha(Draw.theme().primary(), 0.22F) : Widgets.veil(0.06F);
        Draw.fill(g, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), 6, fill);
        if (selected && outline == -1) {
            Draw.stroke(g, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), 6, 1, Draw.theme().accentText());
        }
        ci.cancel();
    }
}
