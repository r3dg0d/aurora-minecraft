package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.compat.ShaderPacks;
import dev.vincentchambers.aurora.config.AuroraConfig;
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
            Gpu.fullscreen("AURORA grade", AuroraPipelines.GRADE, scene, new Vector4f(glow ? cfg.bloom : 0.0F, cfg.contrast, cfg.vibrance, cfg.vignette), p -> {
                Gpu.bind(p, "Sampler0", copy.getColorTextureView());
                Gpu.bind(p, "Sampler1", bloom.getColorTextureView());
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
        copy = Gpu.target("grade copy", w, h);
        // An enlarged photo keeps the window's glow size, so it looks like what was on screen.
        int by = 4 * PhotoCapture.scale();
        for (int i = 0; i < LEVELS.length; i++) {
            LEVELS[i] = Gpu.target("grade bright" + i, w / by >> i, h / by >> i);
        }
        bloomMid = Gpu.target("grade mid", w / by >> 1, h / by >> 1);
        bloom = Gpu.target("grade bloom", w / by, h / by);
    }

    private static void filter(RenderPipeline pipeline, GpuTextureView source, RenderTarget destination) {
        Gpu.fullscreen("AURORA bloom", pipeline, destination, new Vector4f(1.0F, 0.0F, 0.0F, 0.0F), p -> Gpu.bind(p, "InSampler", source));
    }
}
