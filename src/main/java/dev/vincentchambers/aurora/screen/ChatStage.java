package dev.vincentchambers.aurora.screen;

import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;

/** Open/close state of the chat surface, shared by the message list and the input bar. */
public final class ChatStage {
    private static final Tween OPEN = new Tween(0.0F);
    private static boolean rebuilding;

    private ChatStage() {
    }

    public static void opened() {
        OPEN.to(1.0F, 210.0F, Easing.EMPHASIZED_DECEL);
    }

    public static void closed() {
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
