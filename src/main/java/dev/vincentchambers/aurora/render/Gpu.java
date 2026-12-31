package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
//#if MC >= 26.2
import com.mojang.renderpearl.api.GpuFormat;
//#endif
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.function.Consumer;
//#if MC >= 26.4
import net.minecraft.client.renderer.RenderPassLayouts;
//#endif
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The few raw rendering calls AURORA makes, in one place because this is what changes between Minecraft versions. */
final class Gpu {
    //#if MC < 26.4
    //#if MC >= 26.2
    //$$ private static final java.util.Optional<org.joml.Vector4fc> NO_CLEAR = java.util.Optional.empty();
    //#else
    //$$ private static final java.util.OptionalInt NO_CLEAR = java.util.OptionalInt.empty();
    //#endif
    //#endif

    private Gpu() {
    }

    static RenderTarget screen() {
        return net.minecraft.client.Minecraft.getInstance().gameRenderer.mainRenderTarget();
    }

    static TextureTarget target(String name, int w, int h) {
        //#if MC >= 26.3
        return new TextureTarget("aurora " + name, Math.max(1, w), Math.max(1, h), GpuFormat.RGBA8_UNORM, null);
        //#else
        //#if MC >= 26.2
        //$$ return new TextureTarget("aurora " + name, Math.max(1, w), Math.max(1, h), false, GpuFormat.RGBA8_UNORM);
        //#else
        //$$ return new TextureTarget("aurora " + name, Math.max(1, w), Math.max(1, h), false);
        //#endif
        //#endif
    }

    /** Same size and formats as {@code like}, including a depth buffer that can be copied from it. */
    static TextureTarget targetWithDepth(String name, RenderTarget like) {
        //#if MC >= 26.3
        return new TextureTarget("aurora " + name, like.width, like.height, GpuFormat.RGBA8_UNORM, like.getDepthTexture().getFormat());
        //#else
        //#if MC >= 26.2
        //$$ return new TextureTarget("aurora " + name, like.width, like.height, true, GpuFormat.RGBA8_UNORM);
        //#else
        //$$ return new TextureTarget("aurora " + name, like.width, like.height, true);
        //#endif
        //#endif
    }

    /** Whether clip space depth runs from 0 to 1 rather than from -1 to 1. */
    static boolean zeroToOne() {
        //#if MC >= 26.2
        return RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        //#else
        //$$ return RenderSystem.getDevice().isZZeroToOne();
        //#endif
    }

    static int maxTexture() {
        //#if MC >= 26.2
        return RenderSystem.getDevice().getDeviceInfo().limits().maxTextureSize();
        //#else
        //$$ return RenderSystem.getDevice().getMaxTextureSize();
        //#endif
    }

    /** Runs a full-screen pipeline into {@code destination}. The four floats reach the shader as ColorModulator. */
    static void fullscreen(String label, RenderPipeline pipeline, RenderTarget destination, Matrix4f view, Vector4f parameters, Vector3f offset, Matrix4f palette,
        Consumer<RenderPass> inputs) {
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(view, parameters, offset, palette);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
            //#if MC >= 26.4
            .createRenderPass(() -> label, RenderPassLayouts.COLOR_ONLY, destination.getColorTextureView())) {
            //#else
            //$$ .createRenderPass(() -> label, destination.getColorTextureView(), NO_CLEAR)) {
            //#endif
            draw(pass, pipeline, transforms, inputs);
        }
    }

    static void fullscreen(String label, RenderPipeline pipeline, RenderTarget destination, Vector4f parameters, Consumer<RenderPass> inputs) {
        fullscreen(label, pipeline, destination, new Matrix4f(), parameters, new Vector3f(), new Matrix4f(), inputs);
    }

    static void draw(RenderPass pass, RenderPipeline pipeline, GpuBufferSlice transforms, Consumer<RenderPass> inputs) {
        //#if MC >= 26.4
        pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
        //#else
        //$$ setPipeline(pass, pipeline);
        //#endif
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", transforms);
        inputs.accept(pass);
        //#if MC >= 26.2
        pass.draw(3, 1, 0, 0);
        //#else
        //$$ pass.draw(0, 3);
        //#endif
    }

    /** Draws over the world colour with its depth attached. Only needed before 26.4, where the sky had no shared pass. */
    static void worldPass(String label, RenderPipeline pipeline, GpuBufferSlice transforms, Consumer<RenderPass> inputs) {
        //#if MC < 26.4
        //$$ RenderTarget world = screen();
        //$$ try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
        //$$     .createRenderPass(() -> label, world.getColorTextureView(), NO_CLEAR, world.getDepthTextureView(), java.util.OptionalDouble.empty())) {
        //$$     draw(pass, pipeline, transforms, inputs);
        //$$ }
        //#endif
    }

    //#if MC < 26.4
    //$$ private static void setPipeline(RenderPass pass, RenderPipeline pipeline) {
    //#if MC >= 26.3
    //$$     pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline));
    //#else
    //$$     pass.setPipeline(pipeline);
    //#endif
    //$$ }
    //#endif

    /** Binds a texture with smooth filtering. */
    static void bind(RenderPass pass, String name, GpuTextureView texture) {
        bind(pass, name, texture, FilterMode.LINEAR);
    }

    static void bindSharp(RenderPass pass, String name, GpuTextureView texture) {
        bind(pass, name, texture, FilterMode.NEAREST);
    }

    private static void bind(RenderPass pass, String name, GpuTextureView texture, FilterMode filter) {
        var sampler = RenderSystem.getSamplerCache().getClampToEdge(filter);
        //#if MC >= 26.3
        pass.setUniform(name, texture, sampler);
        //#else
        //$$ pass.bindTexture(name, texture, sampler);
        //#endif
    }
}
