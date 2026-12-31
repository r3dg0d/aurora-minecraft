package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.render.BlurEngine;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.render.MenuSky;
import dev.vincentchambers.aurora.render.PhotoLens;
import dev.vincentchambers.aurora.render.WorldGrade;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.GuiItemAtlas;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiRenderer.class)
abstract class GuiRendererMixin {
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;prepare()V"))
    private void aurora$scene(CallbackInfo ci) {
        RenderTarget scene = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        if (Minecraft.getInstance().level != null) {
            WorldGrade.render(scene);
            PhotoLens.render(scene);
        }
        MenuSky.render(scene);
        BlurEngine.capture(scene);
    }

    @ModifyConstant(method = "submitBlitFromItemAtlas", constant = @Constant(intValue = -1))
    private int aurora$fadeItem(int white, GuiItemRenderState item, GuiItemAtlas.SlotView view) {
        int a = Math.round(((Draw.FadedItem) (Object) item).aurora$alpha() * 255.0F);
        return a * 0x01010101; // premultiplied
    }
}
