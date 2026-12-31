package dev.vincentchambers.aurora.screen;

import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;

/** Open/close state of the chat surface, shared by the message list and the input bar. */
public final class ChatStage {
    private static final Tween OPEN = new Tween(0.0F);
    private static boolean rebuilding;
    /** Messages that arrived while the reader was further up. */
    public static int unread;
    public static double copiedAt = -10.0;
    /** The open panel, in screen units. */
    public static float left;
    public static float top;
    public static float right;
    public static float bottom;
    public static boolean scrolled;

    /** The button that returns to the newest message. */
    public static boolean onReturn(double x, double y) {
        return scrolled && x >= right - 58 && x < right - 4 && y >= bottom - 21 && y < bottom - 4;
    }

    private ChatStage() {
    }

    public static void opened() {
        OPEN.to(1.0F, 210.0F, Easing.EMPHASIZED_DECEL);
    }

    public static void closed() {
        unread = 0;
        OPEN.to(0.0F, 160.0F, Easing.STANDARD);
    }

    public static float open() {
        return OPEN.value();
    }

    /** History is being re-wrapped; those lines are not new arrivals. */
    public static boolean rebuilding() {
        return rebuilding;
    }

    public static void rebuilding(boolean value) {
        rebuilding = value;
    }
}
