package dev.vincentchambers.aurora.screen;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.ui.Sounds;
import dev.vincentchambers.aurora.render.MenuSky;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;
import org.jspecify.annotations.Nullable;

/**
 * Screen enter and leave motion. The game switches screens immediately; everything here is presentation. A departing
 * screen is redrawn for a few frames without input, and only if it is one whose drawing is known to be side-effect free.
 */
public final class Transitions {
    private static final Tween ENTER = new Tween(1.0F);
    private static final Tween LEAVE = new Tween(0.0F);
    /** Covers the first moments of a world or dimension, then clears like eyes adjusting. */
    private static final Tween VEIL = new Tween(0.0F);
    private static @Nullable Screen leaving;
    private static @Nullable Screen current;
    private static @Nullable Screen pendingFrom;
    private static boolean extractingLeaving;
    private static boolean inScreen;
    private static boolean leavingDrawn;

    private Transitions() {
    }

    public static boolean extractingLeaving() {
        return extractingLeaving;
    }

    /** True while screen content is being extracted; text drops its shadow there. */
    public static boolean inScreen() {
        return inScreen;
    }

    public static void leavingFrom(@Nullable Screen from) {
        pendingFrom = from;
    }

    public static void arrivedAt(@Nullable Screen to) {
        Screen from = pendingFrom;
        pendingFrom = null;
        if (!Aurora.enabled() || from == to) {
            return;
        }
        if (to == null && from != null && isPassage(from)) {
            VEIL.snap(1.0F);
            VEIL.to(0.0F, 850.0F, Easing.EFFECTS);
        }
        if ((from == null || to == null) && !(from instanceof ChatScreen) && !(to instanceof ChatScreen)) {
            Sounds.screen(to != null);
        }
        if (to != null && !(to instanceof ChatScreen)) {
            ENTER.snap(0.0F);
            ENTER.to(1.0F, enterMillis(to), Easing.EMPHASIZED_DECEL);
        } else {
            ENTER.snap(1.0F);
        }
        leaving = from != null && canReplay(from) && Motion.enabled() ? from : null;
        if (leaving != null) {
            LEAVE.snap(1.0F);
            LEAVE.to(0.0F, from instanceof AbstractContainerScreen<?> ? 170.0F : 150.0F, Easing.STANDARD);
        }
    }

    private static float enterMillis(Screen s) {
        return s instanceof AbstractContainerScreen<?> ? 230.0F : s instanceof net.minecraft.client.gui.screens.PauseScreen ? 280.0F : 250.0F;
    }

    private static boolean isPassage(Screen s) {
        String name = s.getClass().getName();
        return name.contains("LevelLoading") || name.contains("ReceivingLevel") || name.contains("Progress");
    }

    private static boolean canReplay(Screen s) {
        String name = s.getClass().getName();
        if (s instanceof ChatScreen || name.contains("Loading") || name.contains("Connect") || name.contains("Progress") || name.contains("Receiving")
            || name.contains("Message") || name.contains("Death") || name.contains("Win") || name.contains("Sign") || name.contains("Realms")) {
            return false;
        }
        return name.startsWith("net.minecraft.client.gui.screens.") || name.startsWith("dev.vincentchambers.aurora.");
    }

    public static void beginFrame() {
        Backdrop.beginFrame();
        RecentPlaces.frame();
        leavingDrawn = false;
        current = null;
    }

    public static void extractScreen(Screen screen, GuiGraphicsExtractor g, Runnable original) {
        current = screen;
        inScreen = true;
        float t = ENTER.value();
        try {
            if (t >= 0.999F) {
                original.run();
            } else {
                g.pose().pushMatrix();
                g.pose().mul(matrix(t, screen.width, screen.height, true));
                Draw.withAlpha(Math.min(1.0F, t * 1.15F), original);
                g.pose().popMatrix();
            }
        } finally {
            inScreen = false;
        }
    }

    /** After the current screen (if any) and before toasts. */
    public static void endFrame(GuiGraphicsExtractor g) {
        Backdrop.endFrame(g);
        drawLeaving(g);
        float veil = VEIL.value();
        if (veil > 0.004F) {
            Draw.fill(g, 0, 0, g.guiWidth(), g.guiHeight(), 0, Colors.alpha(Draw.theme().base(), veil));
        }
    }

    /** Background of the current screen has been laid down; the departing one belongs right on top of it. */
    static void backgroundReady(GuiGraphicsExtractor g) {
        if (!extractingLeaving && current != null) {
            drawLeaving(g);
        }
    }

    private static void drawLeaving(GuiGraphicsExtractor g) {
        if (leaving == null || leavingDrawn) {
            return;
        }
        leavingDrawn = true;
        float t = LEAVE.value();
        Minecraft mc = Minecraft.getInstance();
        if (t <= 0.004F || leaving == mc.gui.screen() || leaving instanceof AbstractContainerScreen<?> && mc.player == null) {
            leaving = null;
            return;
        }
        Screen screen = leaving;
        float saved = Draw.resetAlpha();
        boolean wasInScreen = inScreen;
        extractingLeaving = true;
        inScreen = true;
        g.pose().pushMatrix();
        g.pose().identity();
        g.pose().mul(matrix(t, screen.width, screen.height, false));
        try {
            GuiGraphicsExtractor quiet = new GuiGraphicsExtractor(mc, ((dev.vincentchambers.aurora.render.GuiGraphicsAccess) g).aurora$renderState(), -1000, -1000);
            quiet.pose().set(g.pose());
            Draw.withAlpha(t * t, () -> {
                screen.extractBackground(quiet/*+away*/);
                quiet.nextStratum();
                screen.extractRenderState(quiet/*+away*/);
            });
        } catch (RuntimeException e) {
            Aurora.LOGGER.debug("Skipping leave animation for {}", screen.getClass().getName(), e);
            leaving = null;
        } finally {
            g.pose().popMatrix();
            g.nextStratum();
            extractingLeaving = false;
            inScreen = wasInScreen;
            Draw.restoreAlpha(saved);
        }
    }

    /** Uniform scale about the screen centre plus a small lift. Identity when at rest. */
    private static Matrix3x2f matrix(float t, float w, float h, boolean entering) {
        Matrix3x2f m = new Matrix3x2f();
        if (!Motion.spatial()) {
            return m;
        }
        float scale = entering ? 0.97F + 0.03F * t : 0.98F + 0.02F * t;
        float lift = entering ? (1.0F - t) * 6.0F : (1.0F - t) * 3.0F;
        return m.translate(w * 0.5F, h * 0.5F + lift).scale(scale).translate(-w * 0.5F, -h * 0.5F);
    }

    /** Maps a window-space GUI coordinate to where the animated screen thinks it is, so hits match pixels mid-animation. */
    public static double untransform(double value, boolean vertical) {
        Screen s = Minecraft.getInstance().gui.screen();
        float t = ENTER.value();
        if (s == null || t >= 0.999F || !Motion.spatial()) {
            return value;
        }
        Vector2f p = matrix(t, s.width, s.height, true).invert().transformPosition(vertical ? new Vector2f(0, (float) value) : new Vector2f((float) value, 0));
        return vertical ? p.y : p.x;
    }

    // ---- replacements for the vanilla screen backgrounds ----

    public static void menuSky(GuiGraphicsExtractor g) {
        if (!extractingLeaving) {
            MenuSky.request();
            backgroundReady(g);
        }
    }

    public static void backdrop(GuiGraphicsExtractor g, float extraDim) {
        if (!extractingLeaving) {
            Backdrop.show(g, extraDim);
            backgroundReady(g);
        }
    }
}
