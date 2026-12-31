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
    //#if MC >= 26.4
    @Inject(method = "prepare", at = @At("HEAD")) // it returns early when nothing changed
    private void aurora$prepare(SkyRenderState state, CallbackInfo ci) {
        SkyAurora.prepare(state, Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState);
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void aurora$borealis(SkyRenderState state, RenderPass pass, Vector4f fog, CallbackInfo ci) {
        SkyAurora.composite(pass);
    }
    //#else
    //#if MC >= 26.3
    //$$ @Inject(method = "render", at = @At("TAIL"))
    //#else
    //$$ @Inject(method = "renderSunMoonAndStars", at = @At("TAIL"))
    //#endif
    //$$ private void aurora$borealis(CallbackInfo ci) {
    //$$     var state = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState;
    //$$     SkyAurora.prepare(state.skyRenderState, state.cameraRenderState);
    //$$     SkyAurora.composite(null);
    //$$ }
    //#endif
}
