package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.theme.Theme;
import net.minecraft.client.Minecraft;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** Procedural night landscape behind the menus: aurora curtains, block-built ridgelines and still water in theme colours. */
public final class MenuSky {
    private static final Tween FADE = new Tween(0.0F);
    private static boolean requested;
    private static float parallaxX;
    private static float parallaxY;

    private MenuSky() {
    }

    public static boolean selected() {
        return "aurora".equals(AuroraConfig.get().menu.background) || MenuScene.selected();
    }

    public static void request() {
        requested = true;
        if (MenuScene.selected() && MenuScene.changing()) {
            if (FADE.to(0.0F, 260.0F, Easing.STANDARD).value() > 0.02F) {
                return;
            }
            MenuScene.adopt();
        }
        FADE.to(1.0F, 900.0F, Easing.STANDARD);
    }

    public static void render(RenderTarget target) {
        if (!requested) {
            FADE.snap(0.0F);
            MenuScene.free();
            return;
        }
        requested = false;
        Minecraft mc = Minecraft.getInstance();
        boolean move = Motion.spatial() && AuroraConfig.get().motion.parallax;
        float px = move ? (float) (mc.mouseHandler.getScaledXPos(mc.getWindow()) / Math.max(1, mc.getWindow().getGuiScaledWidth()) - 0.5) * 2.0F : 0.0F;
        float py = move ? (float) (mc.mouseHandler.getScaledYPos(mc.getWindow()) / Math.max(1, mc.getWindow().getGuiScaledHeight()) - 0.5) * -2.0F : 0.0F;
        float follow = 1.0F - (float) Math.exp(-Clock.delta() * 3.5F);
        parallaxX += (Math.clamp(px, -1.0F, 1.0F) - parallaxX) * follow;
        parallaxY += (Math.clamp(py, -1.0F, 1.0F) - parallaxY) * follow;
        Theme t = Draw.theme();
        float time = Motion.spatial() ? (float) (Clock.now() % 3600.0) + 40.0F : 40.0F;
        Matrix4f palette = new Matrix4f(rgb(t.primary()), rgb(t.secondary()), rgb(t.tertiary()), rgb(base(t)));
        if (MenuScene.selected()) {
            MenuScene.render(target, time, FADE.value(), parallaxX, parallaxY, palette, t);
            return;
        }
        Gpu.fullscreen("AURORA menu sky", AuroraPipelines.MENU_SKY, target, new Matrix4f(), new Vector4f(time, FADE.value(), t.dark() ? 0.85F : 0.5F, 0.0F),
            new Vector3f(parallaxX, parallaxY, 0.0F), palette, p -> {
            });
    }

    /** A pure black theme still needs some night in the sky. */
    private static int base(Theme t) {
        return dev.vincentchambers.aurora.core.Colors.mix(t.dark() ? t.base() : 0xFF6F86A8, t.primary(), t.dark() ? 0.12F : 0.1F);
    }

    private static Vector4f rgb(int c) {
        return new Vector4f((c >> 16 & 255) / 255.0F, (c >> 8 & 255) / 255.0F, (c & 255) / 255.0F, 1.0F);
    }
}
