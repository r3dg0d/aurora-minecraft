package dev.vincentchambers.aurora.mixin;

//#if MC >= 26.4
import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.skin.ContainerSkin;
import dev.vincentchambers.aurora.skin.SlotFx;
import dev.vincentchambers.aurora.skin.Widgets;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SlotWidget.class)
abstract class SlotWidgetMixin extends AbstractWidget {
    @Shadow
    @Final
    private Slot slot;
    @Unique
    private final Tween aurora$hover = new Tween(0.0F);

    SlotWidgetMixin(int x, int y, int w, int h, Component message) {
        super(x, y, w, h, message);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void aurora$slot(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (ContainerSkin.skinned() && this.slot.isActive()) {
            Widgets.slot(g, this.getX(), this.getY(), 18.0F);
            // The highlight itself is immediate (see SpriteSkin); this is only the afterglow on the way out.
            boolean lit = this.isHovered() && this.slot.isHighlightable();
            float glow = this.aurora$hover.to(lit ? 1.0F : 0.0F, lit ? 1.0F : 160.0F, Easing.STANDARD).value();
            if (!lit && glow > 0.01F) {
                Widgets.slotHighlight(g, this.getX(), this.getY(), 18.0F, glow * 0.6F);
            }
            SlotFx.begin(g, this.slot, this.getX() + 1, this.getY() + 1, lit);
        }
    }

    @Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
    private void aurora$drawn(CallbackInfo ci) {
        SlotFx.end();
    }
}
//#endif
