package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.theme.Theme;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * Landscapes made of real blocks, behind the menus. The terrain is generated once into a small column map; every frame
 * walks rays through it. Nothing is loaded from disk and no Minecraft texture is used.
 */
public final class MenuScene {
    /** Order is the scene number in the shaders. */
    public static final List<String> SCENES = List.of("valley", "forest", "city", "islands", "rain", "lake", "end");
    private static final int MAP = 1024;
    private static final float[] BEST_HOUR = {23.0F, 23.5F, 22.0F, 17.35F, 20.5F, 17.72F, 0.0F};

    private static @Nullable TextureTarget map;
    private static @Nullable TextureTarget coarse;
    private static @Nullable TextureTarget frame;
    private static final TextureTarget[] SOFT = new TextureTarget[3];
    private static @Nullable TextureTarget glow;
    private static int builtScene = -1;
    private static int builtSeason = -1;
    /** What is on screen; it lags behind the setting while the old scene fades out. */
    private static int shown = -1;

    private MenuScene() {
    }

    public static boolean selected() {
        return SCENES.contains(AuroraConfig.get().menu.background);
    }

    /** True while the chosen scene differs from the one on screen, which must first fade out. */
    static boolean changing() {
        return shown >= 0 && shown != SCENES.indexOf(AuroraConfig.get().menu.background);
    }

    static void adopt() {
        shown = SCENES.indexOf(AuroraConfig.get().menu.background);
    }

    /** 0 winter, 1 spring, 2 summer, 3 autumn, by the northern calendar unless chosen. */
    static int season() {
        return switch (AuroraConfig.get().menu.season) {
            case "winter" -> 0;
            case "spring" -> 1;
            case "summer" -> 2;
            case "autumn" -> 3;
            default -> LocalDate.now().getMonthValue() % 12 / 3;
        };
    }

    private static float hour(int scene) {
        return switch (AuroraConfig.get().menu.time) {
            case "clock" -> LocalTime.now().toSecondOfDay() / 3600.0F;
            case "day" -> 10.5F;
            case "sunset" -> 17.72F;
            case "night" -> 23.0F;
            default -> BEST_HOUR[scene];
        };
    }

    static void render(RenderTarget target, float time, float fade, float parallaxX, float parallaxY, Matrix4f palette, Theme theme) {
        if (shown < 0) {
            adopt();
        }
        AuroraConfig.Menu cfg = AuroraConfig.get().menu;
        int season = season();
        if (map == null) {
            map = Gpu.target("scene map", MAP, MAP);
            coarse = Gpu.target("scene map coarse", MAP / 16, MAP / 16);
        }
        if (builtScene != shown || builtSeason != season) {
            Gpu.fullscreen("AURORA scene map", AuroraPipelines.SCENE_MAP, map, new Vector4f(shown, season, 0.0F, 0.0F), p -> {
            });
            Gpu.fullscreen("AURORA scene map", AuroraPipelines.SCENE_COARSE, coarse, new Vector4f(), p -> Gpu.bind(p, "InSampler", map.getColorTextureView()));
            builtScene = shown;
            builtSeason = season;
        }
        float scale = Math.clamp(cfg.detail, 0.4F, 2.0F);
        int w = Math.max(1, Math.round(target.width * scale));
        int h = Math.max(1, Math.round(target.height * scale));
        if (frame == null || frame.width != w || frame.height != h) {
            allocate(w, h);
        }
        float budget = Math.clamp((scale - 0.5F) * 2.0F, 0.0F, 1.0F);
        int samples = Math.clamp(AuroraConfig.get().world.auroraQuality * 2 / 3, 8, 40);
        Matrix4f values = new Matrix4f().setColumn(0, new Vector4f(samples, budget, target.width / (float) target.height, h));
        Gpu.fullscreen("AURORA scene", AuroraPipelines.SCENE, frame, values, new Vector4f(time, shown, hour(shown), season),
            new Vector3f(parallaxX, parallaxY, theme.dark() ? 0.95F : 0.7F), palette, p -> {
                Gpu.bind(p, "Sampler0", map.getColorTextureView());
                Gpu.bind(p, "Sampler1", coarse.getColorTextureView());
            });
        RenderTarget source = frame;
        for (TextureTarget level : SOFT) {
            filter(AuroraPipelines.BLUR_DOWN, source, level);
            source = level;
        }
        filter(AuroraPipelines.BLUR_UP, source, glow);
        Gpu.fullscreen("AURORA scene lens", AuroraPipelines.SCENE_FINISH, target, new Matrix4f(), new Vector4f(time, fade, shown, season),
            new Vector3f(parallaxX, parallaxY, cfg.depthOfField ? 1.0F : 0.0F), palette, p -> {
                Gpu.bind(p, "Sampler0", frame.getColorTextureView());
                Gpu.bind(p, "Sampler1", glow.getColorTextureView());
            });
    }

    private static void filter(com.mojang.blaze3d.pipeline.RenderPipeline pipeline, RenderTarget source, RenderTarget destination) {
        Gpu.fullscreen("AURORA scene blur", pipeline, destination, new Vector4f(1.0F, 0.0F, 0.0F, 0.0F), p -> Gpu.bind(p, "InSampler", source.getColorTextureView()));
    }

    private static void allocate(int w, int h) {
        free();
        frame = Gpu.target("scene", w, h);
        for (int i = 0; i < SOFT.length; i++) {
            SOFT[i] = Gpu.target("scene soft" + i, w >> i + 1, h >> i + 1);
        }
        glow = Gpu.target("scene glow", w >> 2, h >> 2);
    }

    /** Window-sized buffers are only worth their memory while a menu shows them. */
    static void free() {
        if (frame != null) {
            frame.destroyBuffers();
            frame = null;
            glow.destroyBuffers();
            for (TextureTarget t : SOFT) {
                t.destroyBuffers();
            }
        }
    }
}
