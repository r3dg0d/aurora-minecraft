package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.photo.PhotoLook;
import dev.vincentchambers.aurora.photo.PhotoMode;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Photo Mode's lens and darkroom: depth of field from the world's depth buffer, then bloom, exposure and colour. */
public final class PhotoLens {
    /** Widest blur, in pixels of a 1080 line picture. */
    private static final float MAX_BLUR = 26.0F;
    private static final int GLOW = 5;

    private static TextureTarget frame;
    private static final TextureTarget[] DOWN = new TextureTarget[GLOW];
    private static final TextureTarget[] UP = new TextureTarget[GLOW - 1];
    private static boolean depthReady;
    private static float depthScale;
    private static float depthShift;
    private static boolean failed;

    private PhotoLens() {
    }

    public static boolean available() {
        return !failed;
    }

    /** Called once the world is drawn and before the game clears its depth. */
    public static void keepDepth() {
        depthReady = false;
        if (failed || !PhotoMode.active() || PhotoMode.look().aperture <= 0.0F) {
            return;
        }
        try {
            RenderTarget scene = Gpu.screen();
            allocate(scene);
            frame.copyDepthFrom(scene);
            Matrix4f projection = Minecraft.getInstance().gameRenderer.gameRenderState().levelRenderState.cameraRenderState.projectionMatrix;
            depthScale = projection.m22();
            depthShift = projection.m32();
            depthReady = true;
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    public static void render(RenderTarget scene) {
        if (!PhotoMode.active()) {
            free();
            return;
        }
        PhotoLook look = PhotoMode.look();
        if (failed || PhotoMode.comparing()) {
            return;
        }
        try {
            float unit = scene.height / 1080.0F;
            if (depthReady && look.aperture > 0.0F) {
                depthReady = false;
                copy(scene);
                // Thin lens: blur grows with the difference of inverse distances, with the opening and with focal length.
                float lens = 126.0F / look.stop() / (float) Math.max(0.35, Math.tan(Math.toRadians(PhotoMode.lens(70.0F) * 0.5)) / 0.7);
                Vector4f optics = new Vector4f(lens * unit, 1.0F / look.focus, depthScale, depthShift);
                Vector3f limits = new Vector3f(MAX_BLUR * unit, Gpu.zeroToOne() ? 1.0F : 0.0F, 1.35F * unit);
                Gpu.fullscreen("AURORA focus", AuroraPipelines.PHOTO_FOCUS, scene, new Matrix4f(), optics, limits, new Matrix4f(), p -> {
                    Gpu.bind(p, "Sampler0", frame.getColorTextureView());
                    Gpu.bindSharp(p, "Sampler1", frame.getDepthTextureView());
                });
            }
            if (look.graded()) {
                grade(scene, look, unit);
            }
        } catch (RuntimeException e) {
            fail(e);
        }
    }

    private static void grade(RenderTarget scene, PhotoLook look, float unit) {
        copy(scene);
        if (look.bloom > 0.0F) {
            filter(AuroraPipelines.BLOOM_BRIGHT, frame.getColorTextureView(), DOWN[0]);
            for (int i = 1; i < GLOW; i++) {
                filter(AuroraPipelines.BLUR_DOWN, DOWN[i - 1].getColorTextureView(), DOWN[i]);
            }
            for (int i = GLOW - 2; i >= 0; i--) {
                filter(AuroraPipelines.BLUR_UP, (i == GLOW - 2 ? DOWN[GLOW - 1] : UP[i + 1]).getColorTextureView(), UP[i]);
            }
        }
        float[] inside = look.inside(scene.width, scene.height);
        Matrix4f colour = new Matrix4f(
            channel(look.grading.shadows, 16), channel(look.grading.shadows, 8), channel(look.grading.shadows, 0), look.grading.fade,
            channel(look.grading.lights, 16), channel(look.grading.lights, 8), channel(look.grading.lights, 0), look.grading.tone,
            look.exposure, look.contrast, look.saturation, look.temperature,
            look.bloom, look.vignette, look.grain, unit);
        Gpu.fullscreen("AURORA darkroom", AuroraPipelines.PHOTO_GRADE, scene, new Matrix4f(), new Vector4f(inside[0], inside[1], look.bars() ? 1.0F : 0.0F, 0.0F),
            new Vector3f(), colour, p -> {
                Gpu.bind(p, "Sampler0", frame.getColorTextureView());
                Gpu.bind(p, "Sampler1", UP[0].getColorTextureView());
            });
    }

    private static float channel(int color, int shift) {
        return (color >> shift & 0xFF) / 255.0F;
    }

    private static void copy(RenderTarget scene) {
        allocate(scene);
        RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(scene.getColorTexture(), frame.getColorTexture(), 0, 0, 0, 0, 0, scene.width, scene.height);
    }

    private static void allocate(RenderTarget scene) {
        if (frame != null && frame.width == scene.width && frame.height == scene.height) {
            return;
        }
        free();
        frame = Gpu.targetWithDepth("photo", scene);
        // The glow is made at one size whatever the picture's resolution, so a large capture blooms like the preview.
        int h = Math.min(scene.height / 4, 300);
        int w = Math.round((float) scene.width * h / scene.height);
        for (int i = 0; i < GLOW; i++) {
            DOWN[i] = Gpu.target("photo glow" + i, w >> i, h >> i);
            if (i < GLOW - 1) {
                UP[i] = Gpu.target("photo bloom" + i, w >> i, h >> i);
            }
        }
    }

    private static void free() {
        if (frame == null) {
            return;
        }
        frame.destroyBuffers();
        frame = null;
        for (TextureTarget t : DOWN) {
            t.destroyBuffers();
        }
        for (TextureTarget t : UP) {
            t.destroyBuffers();
        }
    }

    private static void filter(RenderPipeline pipeline, GpuTextureView source, RenderTarget destination) {
        Gpu.fullscreen("AURORA photo bloom", pipeline, destination, new Vector4f(1.0F, 0.0F, 0.0F, 0.0F), p -> Gpu.bind(p, "InSampler", source));
    }

    private static void fail(RuntimeException e) {
        failed = true;
        Aurora.LOGGER.error("Photo effects are unavailable on this system", e);
    }
}
