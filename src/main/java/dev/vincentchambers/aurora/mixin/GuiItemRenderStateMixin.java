package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.render.Draw;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(GuiItemRenderState.class)
abstract class GuiItemRenderStateMixin implements Draw.FadedItem {
    @Unique
    private final float aurora$alpha = Draw.groupAlpha();

    @Override
    public float aurora$alpha() {
        return this.aurora$alpha;
    }
}
