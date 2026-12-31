package dev.vincentchambers.aurora.settings;

import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.ButtonStyle;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import dev.vincentchambers.aurora.ui.Pointer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Card row: name and explanation on the left, control on the right. The whole row is one focus stop. */
final class SettingRow extends AbstractWidget {
    static final int HEIGHT = 30;
    static final int HEADER_HEIGHT = 20;
    private static final int[] SWATCHES = {0xFF9EC8FF, 0xFF3174C2, 0xFF82D9D1, 0xFF8BD5A5, 0xFFF1C980, 0xFFF2A07B, 0xFFF28B95, 0xFFE6A5D8, 0xFFB9ACFF};

    final Setting setting;
    private final Runnable changed;
    private final Tween hover = new Tween(0.0F);
    private final Tween state;
    private boolean dragging;

    SettingRow(Setting setting, int width, Runnable changed) {
        super(0, 0, width, setting instanceof Setting.Header ? HEADER_HEIGHT : HEIGHT, SettingsModel.name(setting));
        this.setting = setting;
        this.changed = changed;
        this.active = !(setting instanceof Setting.Header);
        this.state = new Tween(setting instanceof Setting.Toggle t && t.get().getAsBoolean() ? 1.0F : 0.0F);
    }

    private float controlWidth() {
        return switch (this.setting) {
            case Setting.Toggle t -> 22;
            case Setting.Slider t -> 116;
            case Setting.Choice t -> 116;
            case Setting.Accent t -> (SWATCHES.length + 1) * 14 - 2;
            case Setting.Action t -> 16;
            case Setting.Header t -> 0;
        };
    }

    private float controlX() {
        return this.getX() + this.getWidth() - 10 - this.controlWidth();
    }

    private boolean resettable() {
        return SettingsModel.changed(this.setting);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        float x = this.getX(), y = this.getY(), w = this.getWidth(), h = this.getHeight(), cy = y + h * 0.5F;
        if (this.setting instanceof Setting.Header) {
            Draw.text(g, Draw.styled(this.getMessage(), Draw.Type.CAPTION), x + 3, y + 8, t.textDim());
            return;
        }
        boolean lit = this.isHovered() || this.dragging;
        float over = this.hover.to(lit ? 1.0F : 0.0F, lit ? 95.0F : 130.0F, Easing.EFFECTS).value();
        Draw.fill(g, x, y, w, h - 2, 8, Widgets.veil(0.045F + 0.035F * over));
        if (this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
            Draw.stroke(g, x, y, w, h - 2, 8, 1.0F, t.accentText());
        }
        float room = w - this.controlWidth() - 44;
        Draw.textFitted(g, Draw.styled(this.getMessage(), Draw.Type.LABEL), x + 10, y + 5, room, t.text());
        Draw.textFitted(g, Draw.styled(SettingsModel.description(this.setting), Draw.Type.CAPTION), x + 10, y + 16, room, t.textDim());
        cy -= 1.0F;
        float cx = this.controlX();
        if (this.resettable()) {
            boolean hot = this.isHovered() && this.overReset(Pointer.x());
            Draw.icon(g, Icons.RESET, Draw.Type.ICON_SMALL, cx - 12, cy, hot ? t.text() : Colors.alpha(t.textDim(), 0.7F));
        }
        switch (this.setting) {
            case Setting.Toggle s -> {
                boolean on = s.get().getAsBoolean();
                Widgets.toggle(g, cx, cy - 6, this.state.to(on ? 1.0F : 0.0F, 190.0F, Easing.EMPHASIZED_DECEL).value(), true, over);
            }
            case Setting.Slider s -> {
                float v = (s.get().get() - s.min()) / (s.max() - s.min());
                Widgets.slider(g, cx, cy - 7, 84, 14, v, true, over, false, 1.0F);
                Draw.textRight(g, Draw.styled(s.format().apply(s.get().get()), Draw.Type.CAPTION), cx + 116, cy - 4, t.text());
            }
            case Setting.Choice s -> {
                Widgets.button(g, cx, cy - 8, 116, 16, ButtonStyle.Kind.STANDARD, true, over, 0, false, 1.0F);
                Component label = Draw.styled(s.label().apply(s.get().get()), Draw.Type.BODY);
                Draw.textCentered(g, label, cx + 58, cy - 4, t.text());
                Draw.icon(g, Icons.BACK, Draw.Type.ICON_SMALL, cx + 9, cy, t.textDim());
                Draw.icon(g, Icons.FORWARD, Draw.Type.ICON_SMALL, cx + 107, cy, t.textDim());
            }
            case Setting.Accent s -> {
                String current = s.get().get();
                for (int i = 0; i <= SWATCHES.length; i++) {
                    float sx = cx + i * 14;
                    boolean selected = i == 0 ? current.isEmpty() : current.equalsIgnoreCase(Colors.format(SWATCHES[i - 1]));
                    if (i == 0) {
                        Draw.fill(g, sx, cy - 6, 12, 12, 6, Widgets.veil(0.12F));
                        Draw.icon(g, Icons.SPARKLE, Draw.Type.ICON_SMALL, sx + 6, cy, t.text());
                    } else {
                        Draw.fill(g, sx, cy - 6, 12, 12, 6, SWATCHES[i - 1]);
                    }
                    if (selected) {
                        Draw.stroke(g, sx - 1.5F, cy - 7.5F, 15, 15, 7.5F, 1.0F, t.text());
                    }
                }
            }
            case Setting.Action s -> Draw.icon(g, s.icon(), Draw.Type.ICON, cx + 8, cy, Colors.mix(t.textDim(), t.accentText(), over));
            case Setting.Header s -> {
            }
        }
        this.handleCursor(g);
    }

    private boolean overReset(double mx) {
        return mx >= this.controlX() - 19 && mx < this.controlX() - 5;
    }

    private void apply() {
        this.changed.run();
    }

    @Override
    public void onClick(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        if (this.resettable() && this.overReset(mx)) {
            SettingsModel.reset(this.setting);
            this.apply();
            return;
        }
        float cx = this.controlX();
        switch (this.setting) {
            case Setting.Slider s -> {
                if (mx >= cx - 3) {
                    this.dragging = true;
                    this.slide(s, mx);
                }
            }
            case Setting.Choice s -> this.cycle(s, mx >= cx && mx < cx + 40 ? -1 : 1);
            case Setting.Accent s -> {
                int i = (int) Math.floor((mx - cx + 1) / 14.0);
                if (i >= 0 && i <= SWATCHES.length) {
                    s.set().accept(i == 0 ? "" : Colors.format(SWATCHES[i - 1]));
                    this.apply();
                }
            }
            default -> this.activate();
        }
    }

    private void activate() {
        switch (this.setting) {
            case Setting.Toggle s -> {
                s.set().accept(!s.get().getAsBoolean());
                this.apply();
            }
            case Setting.Action s -> s.run().run();
            case Setting.Choice s -> this.cycle(s, 1);
            default -> {
            }
        }
    }

    private void cycle(Setting.Choice s, int by) {
        List<String> values = s.values().get();
        int i = values.indexOf(s.get().get());
        // A value outside the list, such as a preset that was changed by hand, steps to the nearest end.
        s.set().accept(values.get(i < 0 ? by > 0 ? 0 : values.size() - 1 : Math.floorMod(i + by, values.size())));
        this.apply();
    }

    private void slide(Setting.Slider s, double mx) {
        float raw = Math.clamp((float) (mx - this.controlX() - 4) / 76.0F, 0.0F, 1.0F);
        this.put(s, s.min() + raw * (s.max() - s.min()));
    }

    private void put(Setting.Slider s, float v) {
        float snapped = Math.clamp(Math.round(v / s.step()) * s.step(), s.min(), s.max());
        if (snapped != s.get().get()) {
            s.set().accept(snapped);
            this.apply();
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (this.dragging && this.setting instanceof Setting.Slider s) {
            this.slide(s, event.x());
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        this.dragging = false;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!this.isActive()) {
            return false;
        }
        int step = event.isRight() ? 1 : event.isLeft() ? -1 : 0;
        if (step != 0 && this.setting instanceof Setting.Slider s) {
            this.put(s, s.get().get() + step * s.step());
            return true;
        }
        if (step != 0 && this.setting instanceof Setting.Choice s) {
            this.cycle(s, step);
            return true;
        }
        if (event.isSelection()) {
            this.playDownSound(Minecraft.getInstance().getSoundManager());
            this.activate();
            return true;
        }
        return false;
    }

    private String spokenValue() {
        return switch (this.setting) {
            case Setting.Toggle s -> Component.translatable(s.get().getAsBoolean() ? "options.on" : "options.off").getString();
            case Setting.Slider s -> s.format().apply(s.get().get());
            case Setting.Choice s -> s.label().apply(s.get().get());
            case Setting.Accent s -> s.get().get();
            default -> "";
        };
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.empty().append(this.getMessage()).append(" ").append(this.spokenValue()));
        output.add(NarratedElementType.HINT, SettingsModel.description(this.setting));
    }
}
