package dev.vincentchambers.aurora.skin;

import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Spring;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.jspecify.annotations.Nullable;

/**
 * Purely visual life for container slots: a lift under the pointer, a small pop when contents change, and a ghost that
 * travels from the slot an item left to the slot it reached. It only watches what slots already show. Clicks, contents
 * and hit areas are the game's own, and the real item is always drawn where it really is.
 */
public final class SlotFx {
    private static final class State {
        ItemStack stack = ItemStack.EMPTY;
        int count;
        float x;
        float y;
        final Tween hover = new Tween(0.0F);
        final Spring pop = new Spring(0.0F, 520.0F, 0.62F);
    }

    private record Flight(ItemStack stack, float x0, float y0, State to, double start) {
    }

    private static final int MOST = 24;
    private static final float TRAVEL = 0.17F;
    private static final List<State> STATES = new ArrayList<>();
    private static final List<State> LOST = new ArrayList<>();
    private static final List<ItemStack> LOST_STACKS = new ArrayList<>();
    private static final List<State> GAINED = new ArrayList<>();
    private static final List<Flight> FLIGHTS = new ArrayList<>();
    private static @Nullable AbstractContainerMenu menu;
    private static double lastSeen;
    private static float scale = 1.0F;

    private SlotFx() {
    }

    private static State state(int index) {
        while (STATES.size() <= index) {
            STATES.add(new State());
        }
        return STATES.get(index);
    }

    /** Before a slot is drawn, in whatever coordinates the slot itself uses. */
    public static void begin(GuiGraphicsExtractor g, Slot slot, float x, float y, boolean hovered) {
        AbstractContainerMenu current = Minecraft.getInstance().player == null ? null : Minecraft.getInstance().player.containerMenu;
        boolean fresh = current != menu || Clock.now() - lastSeen > 0.25;
        if (fresh) {
            STATES.clear();
            FLIGHTS.clear();
            menu = current;
        }
        lastSeen = Clock.now();
        ItemStack now = slot.getItem();
        boolean known = slot.index < STATES.size();
        State s = state(slot.index);
        if (known && AuroraConfig.get().inventory.motion) {
            boolean same = ItemStack.isSameItemSameComponents(s.stack, now);
            if (!s.stack.isEmpty() && (!same || now.getCount() < s.count)) {
                LOST.add(s);
                LOST_STACKS.add(s.stack);
            }
            if (!now.isEmpty() && (!same || now.getCount() > s.count)) {
                GAINED.add(s);
            }
        }
        if (s.count != now.getCount() || !ItemStack.isSameItemSameComponents(s.stack, now)) {
            s.stack = now.copy();
            s.count = now.getCount();
        }
        s.x = x;
        s.y = y;
        boolean lift = hovered && !now.isEmpty();
        float over = s.hover.to(lift ? 1.0F : 0.0F, lift ? 90.0F : 150.0F, Easing.EMPHASIZED_DECEL).value();
        scale = Motion.spatial() && AuroraConfig.get().inventory.motion ? 1.0F + 0.10F * over + 0.22F * s.pop.value() : 1.0F;
        if (AuroraConfig.get().inventory.rarity && !now.isEmpty()) {
            accent(g, now.getRarity(), x, y);
        }
    }

    public static void end() {
        scale = 1.0F;
    }

    /** Scale for the item being drawn right now. */
    public static float scale() {
        return scale;
    }

    /** After every slot is drawn: pair what left with what arrived, then draw what is still on its way. */
    public static void finish(GuiGraphicsExtractor g) {
        if (!GAINED.isEmpty() && GAINED.size() <= MOST) {
            boolean alone = GAINED.size() <= 3;
            for (State to : GAINED) {
                int from = -1;
                for (int i = 0; i < LOST.size(); i++) {
                    if (LOST.get(i) != to && ItemStack.isSameItemSameComponents(LOST_STACKS.get(i), to.stack)) {
                        from = i;
                        break;
                    }
                }
                if (from >= 0 && Motion.spatial()) {
                    FLIGHTS.add(new Flight(to.stack.copyWithCount(1), LOST.get(from).x, LOST.get(from).y, to, Clock.now()));
                } else if (alone) {
                    pop(to);
                }
            }
        }
        LOST.clear();
        LOST_STACKS.clear();
        GAINED.clear();
        FLIGHTS.removeIf(f -> {
            float t = (float) (Clock.now() - f.start) * Motion.speed() / TRAVEL;
            if (t >= 1.0F) {
                pop(f.to);
                return true;
            }
            float e = Easing.STANDARD.apply(t);
            float arc = (float) Math.sin(e * Math.PI) * Math.min(14.0F, Math.abs(f.to.x - f.x0) * 0.12F);
            g.pose().pushMatrix();
            g.pose().translate(f.x0 + (f.to.x - f.x0) * e, f.y0 + (f.to.y - f.y0) * e - arc);
            Draw.withAlpha(0.85F, () -> g.fakeItem(f.stack, 0, 0));
            g.pose().popMatrix();
            return false;
        });
    }

    private static void pop(State s) {
        s.pop.snap(1.0F);
        s.pop.to(0.0F);
    }

    public static int color(Rarity rarity) {
        return rarity == Rarity.UNCOMMON ? 0xFFF3DE6D : rarity == Rarity.RARE ? 0xFF6FDDF2 : rarity == Rarity.EPIC ? 0xFFD98BFF : 0;
    }

    /** A breath of the rarity colour rising from the bottom of the slot. */
    public static void accent(GuiGraphicsExtractor g, Rarity rarity, float x, float y) {
        int c = color(rarity);
        if (c != 0) {
            Draw.gradientV(g, x, y + 6, 16, 10, 2.5F, Colors.alpha(c, 0.0F), Colors.alpha(c, 0.24F));
            Draw.fill(g, x + 5, y + 15.25F, 6, 0.75F, 0.35F, Colors.alpha(c, 0.9F));
        }
    }

    public static void bar(GuiGraphicsExtractor g, ItemStack stack, int x, int y) {
        float w = 13.0F * Math.clamp(stack.getBarWidth() / 13.0F, 0.0F, 1.0F);
        Draw.fill(g, x + 1.5F, y + 13.25F, 13, 1.75F, 0.875F, 0xB0000000);
        Draw.fill(g, x + 1.5F, y + 13.25F, Math.max(1.75F, w), 1.75F, 0.875F, 0xFF000000 | stack.getBarColor());
    }
}
