package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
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

@Mixin(AbstractSelectionList.class)
abstract class AbstractSelectionListMixin {
    // Replaced where it is called, because lists of other mods override the method itself.
    @WrapOperation(method = "extractItem", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/AbstractSelectionList;extractSelection(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;I)V"))
    private void aurora$selection(AbstractSelectionList<?> list, GuiGraphicsExtractor g, @Coerce LayoutElement entry, int outline, Operation<Void> original) {
        if (!Aurora.enabled()) {
            original.call(list, g, entry, outline);
            return;
        }
        boolean selected = list.getSelected() == (Object) entry;
        int fill = selected ? Colors.alpha(Draw.theme().primary(), 0.22F) : Widgets.veil(0.06F);
        Draw.fill(g, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), 6, fill);
        if (selected && outline == -1) {
            Draw.stroke(g, entry.getX(), entry.getY(), entry.getWidth(), entry.getHeight(), 6, 1, Draw.theme().accentText());
        }
    }
}
