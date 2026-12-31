package dev.vincentchambers.aurora.screen;

import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The blurred, dimmed world behind screens. One value for the whole game, so moving between screens never flashes. */
public final class Backdrop {
    private static final Tween PROGRESS = new Tween(0.0F);
    private static final Tween DIM = new Tween(0.3F);
    private static boolean drawn;

    private Backdrop() {
    }

    static void beginFrame() {
        drawn = false;
    }

    /** Requested by the current screen from its own background pass. */
    static void show(GuiGraphicsExtractor g, float extraDim) {
        if (!drawn) {
            drawn = true;
            PROGRESS.to(1.0F, 240.0F, Easing.EFFECTS);
            DIM.to(Math.min(0.9F, AuroraConfig.get().glass.dim + extraDim), 200.0F, Easing.STANDARD);
            draw(g);
        }
    }

    /** Lets the backdrop dissolve once nothing asks for it any more. */
    static void endFrame(GuiGraphicsExtractor g) {
        if (!drawn) {
            PROGRESS.to(0.0F, 190.0F, Easing.STANDARD);
            if (PROGRESS.value() > 0.0F) {
                draw(g);
            }
        }
    }

    static void clear() {
        PROGRESS.snap(0.0F);
    }

    private static void draw(GuiGraphicsExtractor g) {
        g.pose().pushMatrix();
        g.pose().identity();
        Draw.backdrop(g, PROGRESS.value(), DIM.value());
        g.pose().popMatrix();
    }
}
