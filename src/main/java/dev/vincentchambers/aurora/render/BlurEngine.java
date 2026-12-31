package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPassLayouts;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * One dual-filter blur pyramid per frame, shared by every glass surface. It is captured after the scene and before
 * any interface geometry, so glass never blurs text, items or other panels, and it costs nothing when no glass is shown.
 */
public final class BlurEngine {
    private static final int LEVELS = 4;
    private static final TextureTarget[] DOWN = new TextureTarget[LEVELS];
    private static TextureTarget narrow;
    private static TextureTarget mid;
    private static TextureTarget wide;
    private static TextureSetup textures = TextureSetup.noTexture();
    private static int width;
    private static int height;
    private static boolean requested;
    private static boolean failed;

    private BlurEngine() {
    }

    public static boolean available() {
        return AuroraConfig.get().glass.blur && !failed;
    }

    static void request() {
        requested = true;
    }

    static TextureSetup textures() {
        return textures;
    }

    /** Called once by the GUI renderer before meshes are built. */
    public static void capture(RenderTarget scene) {
        if (!requested) {
            return;
        }
        requested = false;
        try {
            allocate(scene.width, scene.height);
            float strength = Math.clamp(AuroraConfig.get().glass.strength, 0.25F, 2.0F);
            float offset = 0.55F + 0.5F * strength;
            GpuTextureView source = scene.getColorTextureView();
            for (TextureTarget level : DOWN) {
                pass(AuroraPipelines.BLUR_DOWN, source, level, offset);
                source = level.getColorTextureView();
            }
            pass(AuroraPipelines.BLUR_UP, DOWN[1].getColorTextureView(), narrow, offset);
            pass(AuroraPipelines.BLUR_UP, DOWN[3].getColorTextureView(), mid, offset);
            pass(AuroraPipelines.BLUR_UP, mid.getColorTextureView(), wide, offset);
        } catch (RuntimeException e) {
            failed = true;
            Aurora.LOGGER.error("Blur is unavailable on this system, falling back to solid surfaces", e);
        }
    }

    private static void allocate(int w, int h) {
        if (w == width && h == height && wide != null) {
            return;
        }
        release();
        for (int i = 0; i < LEVELS; i++) {
            DOWN[i] = target("down" + i, w >> i + 1, h >> i + 1);
        }
        narrow = target("narrow", w >> 1, h >> 1);
        mid = target("mid", w >> 3, h >> 3);
        wide = target("wide", w >> 2, h >> 2);
        width = w;
        height = h;
        GpuSampler linear = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
        textures = TextureSetup.doubleTexture(wide.getColorTextureView(), linear, narrow.getColorTextureView(), linear);
    }

    private static TextureTarget target(String name, int w, int h) {
        return new TextureTarget("aurora blur " + name, Math.max(1, w), Math.max(1, h), GpuFormat.RGBA8_UNORM, null);
    }

    private static void release() {
        for (int i = 0; i < LEVELS; i++) {
            if (DOWN[i] != null) {
                DOWN[i].destroyBuffers();
                DOWN[i] = null;
            }
        }
        if (wide != null) {
            narrow.destroyBuffers();
            mid.destroyBuffers();
            wide.destroyBuffers();
            wide = null;
        }
    }

    private static void pass(RenderPipeline pipeline, GpuTextureView source, RenderTarget destination, float offset) {
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(offset, 0.0F, 0.0F, 0.0F));
        try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder()
            .createRenderPass(() -> "AURORA blur", RenderPassLayouts.COLOR_ONLY, destination.getColorTextureView())) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(pipeline, pass.activeSubpass()));
            RenderSystem.bindDefaultUniforms(pass);
            pass.setUniform("DynamicTransforms", transforms);
            pass.setUniform("InSampler", source, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
            pass.draw(3, 1, 0, 0);
        }
    }
}
