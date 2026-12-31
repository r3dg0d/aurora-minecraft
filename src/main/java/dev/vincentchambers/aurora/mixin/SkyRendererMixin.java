package dev.vincentchambers.aurora.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import dev.vincentchambers.aurora.render.SkyAurora;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
    @Inject(method = "render", at = @At("TAIL"))
    private void aurora$borealis(SkyRenderState state, RenderPass pass, Vector4f fog, CallbackInfo ci) {
        SkyAurora.render(state, pass, Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
    }
}
