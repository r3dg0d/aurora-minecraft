package dev.vincentchambers.aurora.theme.editor;

import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Hsv;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Saturation and brightness as a square, hue as a strip below it. Arrow keys move in the square, with Shift along the hue. */
final class ColorPicker extends AbstractWidget {
    private static final int STRIP = 12;
    private static final int GAP = 9;

    private final Runnable grabbed;
    private final IntConsumer picked;
    private Hsv color = new Hsv(0, 0, 0);
    private int part;

    ColorPicker(int x, int y, int width, int height, Runnable grabbed, IntConsumer picked) {
        super(x, y, width, height, Component.translatable("aurora.theme_editor.picker"));
        this.grabbed = grabbed;
        this.picked = picked;
    }

    void shown(boolean on) {
        this.visible = on;
    }

    void show(int argb) {
        if ((this.color.argb() & 0xFFFFFF) != (argb & 0xFFFFFF)) {
            Hsv next = Hsv.of(argb);
            this.color = next.saturation() == 0.0F ? new Hsv(this.color.hue(), 0.0F, next.value()) : next;
        }
    }

    private float square() {
        return this.getHeight() - STRIP - GAP;
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        float x = this.getX(), y = this.getY(), w = this.getWidth(), h = this.square();
        int pure = new Hsv(this.color.hue(), 1, 1).argb();
        Draw.gradientH(g, x, y, w, h, 6, 0xFFFFFFFF, pure);
        Draw.gradientV(g, x, y, w, h, 6, 0x00000000, 0xFF000000);
        Draw.stroke(g, x, y, w, h, 6, 0.5F, Colors.alpha(t.text(), 0.22F));
        float px = x + this.color.saturation() * w, py = y + (1 - this.color.value()) * h;
        this.knob(g, Math.clamp(px, x + 3, x + w - 3), Math.clamp(py, y + 3, y + h - 3), this.color.argb());
        float sy = y + h + GAP;
        float r = STRIP * 0.5F;
        for (int i = 0; i < 6; i++) {
            int a = new Hsv(i / 6.0F, 1, 1).argb(), b = new Hsv((i + 1) / 6.0F, 1, 1).argb();
            float sx = x + r + (w - 2 * r) * i / 6.0F;
            Draw.gradientH(g, sx, sy, (w - 2 * r) / 6.0F + (i < 5 ? 0.75F : 0.0F), STRIP, 0, a, b);
        }
        Draw.fill(g, x, sy, r + 0.5F, STRIP, r, 0, 0, r, 0xFFFF0000);
        Draw.fill(g, x + w - r - 0.5F, sy, r + 0.5F, STRIP, 0, r, r, 0, 0xFFFF0000);
        this.knob(g, x + r + this.color.hue() * (w - 2 * r), sy + r, pure);
        if (this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            Draw.stroke(g, x - 2, y - 2, w + 4, this.getHeight() + 4, 8, 1, t.accentText());
        }
    }

    private void knob(GuiGraphicsExtractor g, float cx, float cy, int c) {
        Draw.ring(g, cx - 5.75F, cy - 5.75F, 11.5F, 1.0F, 1.0F, 0x66000000);
        Draw.ring(g, cx - 5, cy - 5, 10, 1.5F, 1.0F, 0xFFFFFFFF);
        Draw.ring(g, cx - 3.5F, cy - 3.5F, 7, 3.5F, 1.0F, c);
    }

    private void pick(double mx, double my) {
        float w = this.getWidth();
        if (this.part == 1) {
            this.set(this.color.hue(), (float) (mx - this.getX()) / w, 1 - (float) (my - this.getY()) / this.square());
        } else if (this.part == 2) {
            this.set((float) (mx - this.getX() - STRIP * 0.5F) / (w - STRIP), this.color.saturation(), this.color.value());
        }
    }

    private void set(float h, float s, float v) {
        this.color = new Hsv(Math.clamp(h, 0.0F, 0.9999F), Math.clamp(s, 0.0F, 1.0F), Math.clamp(v, 0.0F, 1.0F));
        this.picked.accept(this.color.argb());
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        this.part = event.y() < this.getY() + this.square() ? 1 : event.y() >= this.getY() + this.square() + GAP - 2 ? 2 : 0;
        if (this.part != 0) {
            this.grabbed.run();
            this.pick(event.x(), event.y());
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        this.pick(event.x(), event.y());
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        this.part = 0;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        float dx = event.isRight() ? 0.02F : event.isLeft() ? -0.02F : 0;
        float dy = event.isUp() ? 0.02F : event.isDown() ? -0.02F : 0;
        if (dx == 0 && dy == 0) {
            return false;
        }
        this.grabbed.run();
        if (event.hasShiftDown()) {
            this.set((this.color.hue() + dx + dy + 1.0F) % 1.0F, this.color.saturation(), this.color.value());
        } else {
            this.set(this.color.hue(), this.color.saturation() + dx, this.color.value() + dy);
        }
        return true;
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.empty().append(this.getMessage()).append(" ").append(Colors.format(this.color.argb())));
    }
}
