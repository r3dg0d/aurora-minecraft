package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.compat.ShaderPacks;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.world.AuroraNights;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/** Aurora borealis in the overworld sky. Drawn with the sky, so terrain, clouds and fog cover it naturally. */
public final class SkyAurora {
    private static @Nullable TextureTarget texture;
    private static boolean visible;
    private static float level;
    private static long lastFrame;

    private SkyAurora() {
    }

    /** Paints this frame's aurora into its own half-resolution texture. Must run outside any render pass. */
    public static void prepare(SkyRenderState sky, CameraRenderState camera) {
        visible = false;
        AuroraConfig.World cfg = AuroraConfig.get().world;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel world = mc.level;
        if (!Aurora.enabled() || world == null || sky.skybox != DimensionType.Skybox.OVERWORLD || ShaderPacks.active()) {
            return;
        }
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (now - lastFrame) / 1.0E9F);
        lastFrame = now;
        long clock = world.getDefaultClockTime();
        boolean cold = world.getBiome(camera.blockPos).value().coldEnoughToSnow(camera.blockPos, world.getSeaLevel());
        float target = AuroraNights.strength(cfg.auroras, AuroraNights.night(clock), cold) * AuroraNights.envelope(clock)
            * Math.clamp(sky.starBrightness * 2.4F, 0.0F, 1.0F) * sky.rainBrightness;
        level += (target - level) * (1.0F - (float) Math.exp(-dt * 0.9F));
        if (Math.abs(target - level) < 0.002F) {
            level = target;
        }
        float strength = level * cfg.auroraIntensity;
        if (strength < 0.01F) {
            return;
        }
        Matrix4f toWorld = new Matrix4f(camera.projectionMatrix).mul(camera.viewRotationMatrix).invert();
        Matrix4f palette = palette(cfg.auroraPalette);
        float time = cfg.auroraMotion ? Motion.enabled() ? now / 1_000_000L % 7_200_000L / 1000.0F : 0.0F : 40.0F;
        RenderTarget screen = Gpu.screen();
        int w = Math.max(1, screen.width / 2);
        int h = Math.max(1, screen.height / 2);
        if (texture == null || texture.width != w || texture.height != h) {
            if (texture != null) {
                texture.destroyBuffers();
            }
            texture = Gpu.target("sky aurora", w, h);
        }
        Gpu.fullscreen("AURORA borealis", AuroraPipelines.SKY_AURORA, texture, toWorld,
            new Vector4f(time, strength, AdaptiveQuality.auroraSamples(Math.clamp(cfg.auroraQuality, 8, 64)), 0.0F), new Vector3f(), palette, p -> {
            });
        visible = true;
    }

    /** Adds the prepared aurora to the sky: into {@code pass}, or into a pass of its own when null. */
    public static void composite(@Nullable RenderPass pass) {
        if (!visible) {
            return;
        }
        var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(), new Vector4f(1.0F), new Vector3f(), new Matrix4f());
        if (pass == null) {
            Gpu.worldPass("AURORA borealis", AuroraPipelines.SKY_AURORA_COMPOSITE, transforms, p -> Gpu.bind(p, "InSampler", texture.getColorTextureView()));
        } else {
            Gpu.draw(pass, AuroraPipelines.SKY_AURORA_COMPOSITE, transforms, p -> Gpu.bind(p, "InSampler", texture.getColorTextureView()));
        }
    }

    private static Matrix4f palette(String name) {
        return switch (name) {
            case "theme" -> themed(Draw.theme());
            case "emerald" -> colors(0x35F58C, 0x1FD6A0, 0x2D9BD0);
            case "violet" -> colors(0x5BE0E8, 0x7C6CF5, 0xC04BE0);
            case "rose" -> colors(0xFF7AA8, 0xD060D8, 0x6E5CF0);
            case "ice" -> colors(0xA8F4FF, 0x64B8FF, 0x5A78F0);
            default -> natural();
        };
    }

    private static Matrix4f colors(int hem, int middle, int top) {
        return new Matrix4f(rgb(hem), rgb(middle), rgb(top), new Vector4f());
    }

    /** Oxygen green at the hem, turning teal and violet with altitude. */
    private static Matrix4f natural() {
        return new Matrix4f(new Vector4f(0.16F, 0.95F, 0.52F, 1), new Vector4f(0.14F, 0.62F, 0.80F, 1), new Vector4f(0.52F, 0.24F, 0.86F, 1), new Vector4f());
    }

    private static Matrix4f themed(Theme t) {
        return new Matrix4f(rgb(t.tertiary()), rgb(t.primary()), rgb(t.secondary()), new Vector4f());
    }

    private static Vector4f rgb(int c) {
        return new Vector4f((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, 1.0F);
    }
}
