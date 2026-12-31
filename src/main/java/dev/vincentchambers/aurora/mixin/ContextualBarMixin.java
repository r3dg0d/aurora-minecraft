package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.hud.HudRenderer;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ContextualBar.class)
interface ContextualBarMixin {
    /** The level sits on the bar itself, where it cannot run into health or hunger. */
    @Inject(method = "extractExperienceLevel", at = @At("HEAD"), cancellable = true)
    private static void aurora$level(GuiGraphicsExtractor g, Font font, int level, CallbackInfo ci) {
        if (!HudRenderer.active()) {
            return;
        }
        ci.cancel();
        Theme t = Draw.theme();
        Component label = Draw.styled(Integer.toString(level), Draw.Type.CAPTION);
        float w = Math.max(13.0F, Draw.width(label) + 7.0F);
        float cx = g.guiWidth() * 0.5F;
        float y = g.guiHeight() - 31.5F;
        Draw.fill(g, cx - w * 0.5F, y, w, 9.5F, 4.75F, Colors.alpha(t.surface(), 0.94F));
        Draw.stroke(g, cx - w * 0.5F, y, w, 9.5F, 4.75F, 0.5F, Colors.alpha(t.success(), 0.45F));
        Draw.textCentered(g, label, cx, y + 1.0F, t.success());
    }
}
