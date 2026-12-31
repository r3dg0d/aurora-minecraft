package dev.vincentchambers.aurora.ui;

import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** A few choices, all visible at once. Arrow keys step through them. */
public final class ChipGrid<T> extends AbstractWidget {
    private static final int GAP = 4;
    private static final int LINE = 18;
    private static final int SWATCH = 34;

    private final List<T> values;
    private final int columns;
    private final Supplier<T> get;
    private final Consumer<T> set;
    private final Function<T, Component> label;
    private final @Nullable ToIntFunction<T> top;
    private final @Nullable ToIntFunction<T> bottom;

    public ChipGrid(int width, int columns, Component name, List<T> values, Supplier<T> get, Consumer<T> set, Function<T, Component> label) {
        this(width, columns, name, values, get, set, label, null, null);
    }

    /** With colours, each chip shows a small gradient above its name. */
    public ChipGrid(int width, int columns, Component name, List<T> values, Supplier<T> get, Consumer<T> set, Function<T, Component> label,
        @Nullable ToIntFunction<T> top, @Nullable ToIntFunction<T> bottom) {
        super(0, 0, width, Math.ceilDiv(values.size(), columns) * ((top == null ? LINE : SWATCH) + GAP), name);
        this.values = values;
        this.columns = columns;
        this.get = get;
        this.set = set;
        this.label = label;
        this.top = top;
        this.bottom = bottom;
    }

    private int line() {
        return this.top == null ? LINE : SWATCH;
    }

    private float cell() {
        return (this.getWidth() - GAP * (this.columns - 1)) / (float) this.columns;
    }

    private int at(double mx, double my) {
        int column = (int) ((mx - this.getX()) / (this.cell() + GAP));
        int i = (int) ((my - this.getY()) / (this.line() + GAP)) * this.columns + column;
        return mx >= this.getX() && column < this.columns && i >= 0 && i < this.values.size() ? i : -1;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        int hot = this.isHovered() ? this.at(Pointer.x(), Pointer.y()) : -1;
        T current = this.get.get();
        float w = this.cell(), h = this.line();
        for (int i = 0; i < this.values.size(); i++) {
            T v = this.values.get(i);
            float x = this.getX() + i % this.columns * (w + GAP);
            float y = this.getY() + i / this.columns * (h + GAP);
            boolean on = v.equals(current);
            Component text = Draw.styled(this.label.apply(v), Draw.Type.CAPTION);
            if (this.top == null || this.bottom == null) {
                Draw.fill(g, x, y, w, h, 5, on ? t.primary() : Widgets.veil(i == hot ? 0.15F : 0.075F));
                Draw.textCentered(g, text, x + w * 0.5F, y + 5, !this.active ? t.textDisabled() : on ? t.onPrimary() : t.text());
            } else {
                Draw.gradientH(g, x, y, w, h - 12, 5, this.bottom.applyAsInt(v), this.top.applyAsInt(v));
                Draw.stroke(g, x, y, w, h - 12, 5, on ? 1.25F : 0.5F, on ? t.text() : Colors.alpha(t.text(), i == hot ? 0.5F : 0.14F));
                Draw.textCentered(g, text, x + w * 0.5F, y + h - 9, on ? t.text() : t.textDim());
            }
        }
        if (this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            Draw.stroke(g, this.getX() - 3, this.getY() - 3, this.getWidth() + 6, this.getHeight() + 2, 7, 1, t.accentText());
        }
        this.handleCursor(g);
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        int i = this.at(event.x(), event.y());
        if (i >= 0) {
            this.set.accept(this.values.get(i));
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int by = event.isRight() ? 1 : event.isLeft() ? -1 : 0;
        if (by == 0 || !this.isActive()) {
            return false;
        }
        this.set.accept(this.values.get(Math.floorMod(this.values.indexOf(this.get.get()) + by, this.values.size())));
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.empty().append(this.getMessage()).append(" ").append(this.label.apply(this.get.get())));
    }
}
