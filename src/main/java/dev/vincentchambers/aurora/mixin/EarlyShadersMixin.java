package dev.vincentchambers.aurora.mixin;

//#if MC < 26.3
//$$ import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//$$ import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//$$ import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
//$$ import com.mojang.blaze3d.pipeline.RenderPipeline;
//$$ import com.mojang.blaze3d.shaders.ShaderSource;
//$$ import com.mojang.blaze3d.systems.GpuDevice;
//$$ import dev.vincentchambers.aurora.render.AuroraPipelines;
//$$ import net.minecraft.client.renderer.GameRenderer;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.injection.At;

//$$ /** The loading bar draws before resource packs exist, and these versions only compile named pipelines that early. */
//$$ @Mixin(GameRenderer.class)
//$$ abstract class EarlyShadersMixin {
//$$     @WrapOperation(method = "preloadUiShader", at = @At(value = "INVOKE", ordinal = 0,
//$$         target = "Lcom/mojang/blaze3d/systems/GpuDevice;precompilePipeline(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lcom/mojang/blaze3d/shaders/ShaderSource;)Lcom/mojang/blaze3d/pipeline/CompiledRenderPipeline;"))
//$$     private CompiledRenderPipeline aurora$early(GpuDevice device, RenderPipeline pipeline, ShaderSource source, Operation<CompiledRenderPipeline> original) {
//$$         original.call(device, AuroraPipelines.loadingBar(), source);
//$$         return original.call(device, pipeline, source);
//$$     }
//$$ }
//#endif
