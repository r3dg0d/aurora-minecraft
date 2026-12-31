package dev.vincentchambers.aurora.ui;

import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Slider with its name and value above the track. The fill grows from the neutral position, which a double click restores. */
public final class ValueSlider extends AbstractWidget {
    public static final int HEIGHT = 25;

    private final Supplier<Float> get;
    private final Consumer<Float> set;
    private final float min;
    private final float max;
    private final float step;
    private final float neutral;
    private final DoubleFunction<String> format;
    private final Tween hover = new Tween(0.0F);
    private Runnable grabbed = () -> {
    };
    private boolean dragging;
    private double clicked = -1.0;

    public ValueSlider(int width, Component label, Supplier<Float> get, Consumer<Float> set, float min, float max, float step, float neutral, DoubleFunction<String> format) {
        super(0, 0, width, HEIGHT, label);
        this.get = get;
        this.set = set;
        this.min = min;
        this.max = max;
        this.step = step;
        this.neutral = neutral;
        this.format = format;
    }

    /** Runs before each change the user starts, for undo. */
    public ValueSlider onGrab(Runnable r) {
        this.grabbed = r;
        return this;
    }

    private float place(float v) {
        return Math.clamp((v - this.min) / (this.max - this.min), 0.0F, 1.0F);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        boolean lit = this.active && (this.isHovered() || this.dragging);
        float over = this.hover.to(lit ? 1.0F : 0.0F, 110.0F, Easing.EFFECTS).value();
        float x = this.getX(), y = this.getY(), w = this.getWidth();
        float value = this.get.get();
        boolean changed = Math.abs(value - this.neutral) > this.step * 0.25F;
        Component shown = Draw.styled(this.format.apply(value), Draw.Type.CAPTION);
        Draw.textFitted(g, Draw.styled(this.getMessage(), Draw.Type.BODY), x + 1, y + 1, w - Draw.width(shown) - 8, this.active ? t.text() : t.textDisabled());
        Draw.textRight(g, shown, x + w - 1, y + 1, !this.active ? t.textDisabled() : changed ? t.accentText() : t.textDim());
        float ty = y + 14.5F, th = 4.0F;
        float a = x + 3 + this.place(this.neutral) * (w - 6);
        float b = x + 3 + this.place(value) * (w - 6);
        Draw.fill(g, x, ty, w, th, 2, Widgets.veil(this.active ? 0.12F + 0.05F * over : 0.05F));
        if (this.active) {
            float from = a < x + 4 ? x : a;
            Draw.fill(g, Math.min(from, b), ty, Math.abs(b - from), th, 2, Colors.alpha(t.primary(), 0.75F + 0.2F * over));
            if (this.neutral > this.min && this.neutral < this.max) {
                Draw.fill(g, a - 0.5F, ty - 1.5F, 1, th + 3, 0.5F, Colors.alpha(t.textDim(), 0.6F));
            }
            float knob = 8.0F + 1.5F * over;
            Draw.fill(g, b - knob * 0.5F, ty + th * 0.5F - knob * 0.5F, knob, knob, knob * 0.5F, Colors.mix(t.primary(), t.dark() ? 0xFFFFFFFF : 0xFF000000, t.dark() ? 0.75F : 0.0F));
        }
        if (this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            Draw.stroke(g, x - 3, y - 2, w + 6, HEIGHT - 1, 5, 1, t.accentText());
        }
        this.handleCursor(g);
    }

    private void slide(double mx) {
        this.put(this.min + Math.clamp((float) (mx - this.getX() - 3) / (this.getWidth() - 6), 0.0F, 1.0F) * (this.max - this.min));
    }

    private void put(float v) {
        this.set.accept(Math.clamp(Math.round(v / this.step) * this.step, this.min, this.max));
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.grabbed.run();
        // The game counts two quick clicks anywhere as a double click.
        boolean again = doubleClick && Clock.now() - this.clicked < 0.4;
        this.clicked = Clock.now();
        if (again) {
            this.set.accept(this.neutral);
        } else if (event.y() >= this.getY() + 8) {
            this.dragging = true;
            this.slide(event.x());
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (this.dragging) {
            this.slide(event.x());
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        this.dragging = false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int by = event.isRight() ? 1 : event.isLeft() ? -1 : 0;
        if (by == 0 || !this.isActive()) {
            return false;
        }
        this.grabbed.run();
        this.put(this.get.get() + by * this.step * (event.hasShiftDown() ? 5 : 1));
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.empty().append(this.getMessage()).append(" ").append(this.format.apply(this.get.get())));
    }
}
