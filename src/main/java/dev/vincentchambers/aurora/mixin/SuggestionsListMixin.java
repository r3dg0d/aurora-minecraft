package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.client.gui.components.CommandSuggestions$SuggestionsList")
abstract class SuggestionsListMixin {
    @Shadow
    @Final
    private Rect2i rect;
    @Shadow
    @Final
    private List<?> suggestionList;
    @Shadow
    private int offset;
    @Shadow
    private int current;
    @Unique
    private final Tween aurora$row = new Tween(0.0F);

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void aurora$panel(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (!Aurora.enabled()) {
            return;
        }
        Theme t = Draw.theme();
        int x = this.rect.getX() - 4, y = this.rect.getY() - 3, w = this.rect.getWidth() + 8, h = this.rect.getHeight() + 6;
        Draw.popup(g, x, y, w, h, 8);
        int visible = this.rect.getHeight() / 12;
        int target = this.current - this.offset;
        if (target >= 0 && target < visible) {
            float row = this.aurora$row.to(target, 95.0F, Easing.EMPHASIZED_DECEL).value();
            Draw.fill(g, x + 2, this.rect.getY() + Math.clamp(row, 0.0F, visible - 1.0F) * 12.0F, w - 4, 12, 5, Colors.alpha(t.primary(), 0.34F));
        }
        int total = this.suggestionList.size();
        if (total > visible) {
            float track = this.rect.getHeight();
            float bar = Math.max(6.0F, track * visible / total);
            Draw.fill(g, x + w - 3.0F, this.rect.getY() + (track - bar) * this.offset / (total - visible), 1.5F, bar, 0.75F, Colors.alpha(t.text(), 0.35F));
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void aurora$noBoxes(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!Aurora.enabled()) {
            original.call(g, x0, y0, x1, y1, color);
        }
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Ljava/lang/String;III)V"))
    private void aurora$text(GuiGraphicsExtractor g, Font font, String text, int x, int y, int color, Operation<Void> original) {
        original.call(g, font, text, x, y, !Aurora.enabled() ? color : color == -256 ? Draw.theme().text() : Draw.theme().textDim());
    }
}
