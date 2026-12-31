package dev.vincentchambers.aurora.skin;

import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Control surfaces shared by AURORA's own screens and the vanilla ones it restyles. */
public final class Widgets {
    public static final float RADIUS = 6.0F;

    private Widgets() {
    }

    /** White or black veil, whichever raises a control above the glass in the active theme. */
    public static int veil(float opacity) {
        return Colors.alpha(Draw.theme().dark() ? 0xFFFFFFFF : Draw.theme().shadow(), opacity);
    }

    public static float radius(float h) {
        return Math.min(RADIUS, h * 0.5F);
    }

    public static void button(GuiGraphicsExtractor g, float x, float y, float w, float h, ButtonStyle.Kind kind, boolean active, float hover, float press,
        boolean focused, float alpha) {
        Theme t = Draw.theme();
        float inset = press * 0.6F;
        float px = x + inset, py = y + inset, pw = w - inset * 2, ph = h - inset * 2;
        float r = radius(h);
        Draw.withAlpha(alpha, () -> {
            switch (kind) {
                case PRIMARY -> {
                    int c = active ? Colors.mix(t.primary(), t.dark() ? 0xFFFFFFFF : 0xFF000000, 0.12F * hover) : veil(0.05F);
                    Draw.fill(g, px, py, pw, ph, r, c);
                }
                case DANGER -> Draw.fill(g, px, py, pw, ph, r, active ? Colors.mix(veil(0.07F), Colors.alpha(t.error(), 0.32F), hover) : veil(0.03F));
                case QUIET -> {
                    if (hover > 0.01F) {
                        Draw.fill(g, px, py, pw, ph, r, veil(0.11F * hover));
                    }
                }
                case STANDARD -> Draw.fill(g, px, py, pw, ph, r, veil(active ? 0.075F + 0.075F * hover - 0.03F * press : 0.03F));
            }
            if (focused) {
                Draw.stroke(g, x - 1.0F, y - 1.0F, w + 2.0F, h + 2.0F, r + 1.0F, 1.0F, t.accentText());
            }
        });
    }

    public static int buttonText(ButtonStyle.Kind kind, boolean active, float hover) {
        Theme t = Draw.theme();
        if (!active) {
            return t.textDisabled();
        }
        return switch (kind) {
            case PRIMARY -> t.onPrimary();
            case DANGER -> Colors.mix(t.text(), t.error(), hover * 0.6F);
            case QUIET -> Colors.mix(t.textDim(), t.text(), hover);
            case STANDARD -> t.text();
        };
    }

    /** Filled track in the desktop's slider idiom: value as area, slim handle at the boundary. */
    public static void slider(GuiGraphicsExtractor g, float x, float y, float w, float h, float value, boolean active, float hover, boolean focused, float alpha) {
        Theme t = Draw.theme();
        float r = radius(h);
        float edge = x + 4.0F + value * (w - 8.0F);
        Draw.withAlpha(alpha, () -> {
            Draw.fill(g, x, y, w, h, r, veil(active ? 0.06F + 0.03F * hover : 0.03F));
            float fw = edge - x;
            if (fw > 1.0F) {
                float right = Math.min(2.0F, fw * 0.5F);
                Draw.fill(g, x, y, fw, h, r, right, right, r, Colors.alpha(active ? t.primary() : t.textDisabled(), 0.42F + 0.14F * hover));
            }
            float grow = 1.0F * hover;
            Draw.fill(g, edge - 1.25F, y + 3.0F - grow, 2.5F, h - 6.0F + 2 * grow, 1.25F, active ? Colors.alpha(t.text(), 0.45F + 0.55F * hover) : t.textDisabled());
            if (focused) {
                Draw.stroke(g, x - 1.0F, y - 1.0F, w + 2.0F, h + 2.0F, r + 1.0F, 1.0F, t.accentText());
            }
        });
    }

    /** {@code on} is the animated 0..1 state. */
    public static void toggle(GuiGraphicsExtractor g, float x, float y, float on, boolean active, float hover) {
        Theme t = Draw.theme();
        int track = Colors.mix(veil(0.14F + 0.05F * hover), active ? t.primary() : t.textDisabled(), on);
        Draw.fill(g, x, y, 22.0F, 12.0F, 6.0F, track);
        float d = 6.0F + 2.0F * on;
        float cx = x + 6.0F + 10.0F * on;
        Draw.fill(g, cx - d * 0.5F, y + 6.0F - d * 0.5F, d, d, d * 0.5F, Colors.mix(t.textDim(), t.onPrimary(), on));
    }

    public static void checkbox(GuiGraphicsExtractor g, float x, float y, float size, boolean checked, float hover, float alpha) {
        Theme t = Draw.theme();
        Draw.withAlpha(alpha, () -> {
            float r = size * 0.28F;
            if (checked) {
                Draw.fill(g, x, y, size, size, r, Colors.mix(t.primary(), 0xFFFFFFFF, 0.1F * hover));
                Draw.icon(g, Icons.CHECK, Draw.Type.ICON_FILLED, x + size * 0.5F, y + size * 0.5F, t.onPrimary());
            } else {
                Draw.fill(g, x, y, size, size, r, veil(0.05F + 0.06F * hover));
                Draw.stroke(g, x, y, size, size, r, 0.75F, Colors.alpha(t.textDim(), 0.7F));
            }
        });
    }

    public static void field(GuiGraphicsExtractor g, float x, float y, float w, float h, float focus, boolean active) {
        Theme t = Draw.theme();
        float r = radius(h);
        Draw.fill(g, x, y, w, h, r, Colors.alpha(t.base(), active ? 0.42F : 0.22F));
        Draw.stroke(g, x, y, w, h, r, 0.5F + 0.5F * focus, Colors.mix(veil(0.14F), t.accentText(), focus));
    }

    public static void slot(GuiGraphicsExtractor g, float x, float y, float size) {
        Draw.fill(g, x + 0.5F, y + 0.5F, size - 1.0F, size - 1.0F, 3.5F, veil(0.085F));
        Draw.inset(g, x + 0.5F, y + 0.5F, size - 1.0F, size - 1.0F, 3.5F, 5.0F, Draw.theme().dark() ? 0.34F : 0.16F);
        Draw.fill(g, x + 4.0F, y + size - 1.0F, size - 8.0F, 0.5F, 0, veil(0.10F));
    }

    public static void slotHighlight(GuiGraphicsExtractor g, float x, float y, float size, float strength) {
        Theme t = Draw.theme();
        Draw.fill(g, x, y, size, size, 4.0F, Colors.alpha(t.primary(), 0.34F * strength));
        Draw.stroke(g, x, y, size, size, 4.0F, 0.75F, Colors.alpha(t.accentText(), 0.75F * strength));
    }
}
