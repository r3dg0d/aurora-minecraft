package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.compat.ShaderPacks;
import dev.vincentchambers.aurora.config.AuroraConfig;
import java.util.function.Consumer;
import net.minecraft.client.renderer.RenderPassLayouts;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/** Bloom and colour treatment of the finished world image, before any interface is drawn over it. */
public final class WorldGrade {
    private static TextureTarget copy;
    private static final TextureTarget[] LEVELS = new TextureTarget[3];
    private static TextureTarget bloomMid;
    private static TextureTarget bloom;
    private static boolean failed;

    private WorldGrade() {
    }

    public static void render(RenderTarget scene) {
        AuroraConfig.World cfg = AuroraConfig.get().world;
        if (failed || !Aurora.enabled() || !cfg.grade || !AdaptiveQuality.grade() || ShaderPacks.active()) {
            return;
        }
        try {
            allocate(scene.width, scene.height);
            RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(scene.getColorTexture(), copy.getColorTexture(), 0, 0, 0, 0, 0, scene.width, scene.height);
            boolean glow = cfg.bloom > 0.01F && AdaptiveQuality.bloom();
            if (glow) {
                filter(AuroraPipelines.BLOOM_BRIGHT, copy.getColorTextureView(), LEVELS[0]);
                filter(AuroraPipelines.BLUR_DOWN, LEVELS[0].getColorTextureView(), LEVELS[1]);
                filter(AuroraPipelines.BLUR_DOWN, LEVELS[1].getColorTextureView(), LEVELS[2]);
                filter(AuroraPipelines.BLUR_UP, LEVELS[2].getColorTextureView(), bloomMid);
                filter(AuroraPipelines.BLUR_UP, bloomMid.getColorTextureView(), bloom);
            }
            var linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
            pass(AuroraPipelines.GRADE, scene, new Vector4f(glow ? cfg.bloom : 0.0F, cfg.contrast, cfg.vibrance, cfg.vignette), p -> {
                p.setUniform("Sampler0", copy.getColorTextureView(), linear);
                p.setUniform("Sampler1", bloom.getColorTextureView(), linear);
            });
        } catch (RuntimeException e) {
            failed = true;
            Aurora.LOGGER.error("World grading is unavailable on this system", e);
        }
    }

    private static void allocate(int w, int h) {
        if (copy != null && copy.width == w && copy.height == h) {
            return;
        }
        if (copy != null) {
            copy.destroyBuffers();
            bloomMid.destroyBuffers();
            bloom.destroyBuffers();
            for (TextureTarget t : LEVELS) {
                t.destroyBuffers();
            }
        }
        copy = target("copy", w, h);
        for (int i = 0; i < LEVELS.length; i++) {
            LEVELS[i] = target("bright" + i, w >> i + 2, h >> i + 2);
        }
        bloomMid = target("mid", w >> 3, h >> 3);
        bloom = target("bloom", w >> 2, h >> 2);
    }

    private static TextureTarget target(String name, int w, int h) {
        return new TextureTarget("aurora grade " + name, Math.max(1, w), Math.max(1, h), GpuFormat.RGBA8_UNORM, null);
    }

    private static void filter(RenderPipeline pipeline, GpuTextureView source, RenderTarget destination) {
        pass(pipeline, destination, new Vector4f(1.0F, 0.0F, 0.0F, 0.0F),
            p -> p.setUniform("InSampler", source, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)));
    }

    private static void pass(RenderPipeline pipeline, RenderTarget destination, Vector4f parameters, Consumer<RenderPass> inputs) {
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), parameters);
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
            .createRenderPass(() -> "AURORA grade", RenderPassLayouts.COLOR_ONLY, destination.getColorTextureView())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            inputs.accept(pass);
            pass.draw(3, 1, 0, 0);
        }
    }
}
