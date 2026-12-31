package dev.vincentchambers.aurora.render;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.screen.Transitions;
import dev.vincentchambers.aurora.ui.Pointer;

import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.theme.Themes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;

/** AURORA's drawing vocabulary. Coordinates are GUI units and may be fractional; edges stay anti-aliased at any scale. */
public final class Draw {
    /** Text roles. Sizes are GUI units; glyphs are rasterised at the exact physical size. */
    public enum Type {
        CAPTION("caption"), BODY("body"), LABEL("label"), HEADING("heading"), DISPLAY("display"), ICON("icons"), ICON_FILLED("icons_filled"),
        ICON_LARGE("icons_large"), ICON_SMALL("icons_small"), TITLE("title");

        private final Style style;

        Type(String font) {
            this.style = Style.EMPTY.withFont(new FontDescription.Resource(Identifier.fromNamespaceAndPath(Aurora.MOD_ID, font)));
        }

        public Style style() {
            return this.style;
        }
    }

    /** Implemented on queued item icons, which remember the group opacity they were submitted under. */
    public interface FadedItem {
        float aurora$alpha();
    }

    /** Group opacity applied to everything drawn through this class, vanilla text and item icons. */
    private static float groupAlpha = 1.0F;

    private Draw() {
    }

    public static float groupAlpha() {
        return groupAlpha;
    }

    public static void withAlpha(float alpha, Runnable body) {
        float previous = groupAlpha;
        groupAlpha = previous * Math.clamp(alpha, 0.0F, 1.0F);
        try {
            if (groupAlpha > 0.004F) {
                body.run();
            }
        } finally {
            groupAlpha = previous;
        }
    }

    /** Isolates a nested scene from the opacity of the one being drawn. Pair with {@link #restoreAlpha}. */
    public static float resetAlpha() {
        float previous = groupAlpha;
        groupAlpha = 1.0F;
        return previous;
    }

    public static void restoreAlpha(float previous) {
        groupAlpha = previous;
    }

    /** Applies the group opacity to a colour headed for a vanilla draw call. */
    public static int faded(int color) {
        return fade(color);
    }

    public static Theme theme() {
        return Themes.active();
    }

    public static float radius(float r) {
        return r * AuroraConfig.get().glass.radius;
    }

    // ---- shapes -------------------------------------------------------------------------------------------------

    public static void fill(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int color) {
        int r = corner(radius(radius));
        submit(g, ShapeRenderState.FILL, 0, 0, x, y, w, h, 0.5F, r | r << 8, r | r << 8, color, color, color, color);
    }

    /** Radii are top-left, top-right, bottom-right, bottom-left. */
    public static void fill(GuiGraphicsExtractor g, float x, float y, float w, float h, float tl, float tr, float br, float bl, int color) {
        submit(g, ShapeRenderState.FILL, 0, 0, x, y, w, h, 0.5F, corner(radius(tl)) | corner(radius(tr)) << 8,
            corner(radius(br)) | corner(radius(bl)) << 8, color, color, color, color);
    }

    public static void gradientV(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int top, int bottom) {
        int r = corner(radius(radius));
        submit(g, ShapeRenderState.FILL, 0, 0, x, y, w, h, 0.0F, r | r << 8, r | r << 8, top, top, bottom, bottom);
    }

    public static void gradientH(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int left, int right) {
        int r = corner(radius(radius));
        submit(g, ShapeRenderState.FILL, 0, 0, x, y, w, h, 0.0F, r | r << 8, r | r << 8, left, right, right, left);
    }

    public static void stroke(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float width, int color) {
        int r = corner(radius(radius));
        submit(g, ShapeRenderState.STROKE, 0, width, x, y, w, h, 0.5F, r | r << 8, r | r << 8, color, color, color, color);
    }

    public static void shadow(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float softness, float opacity) {
        if (!AuroraConfig.get().glass.shadows) {
            return;
        }
        int r = corner(radius(radius));
        int c = Colors.alpha(theme().shadow(), opacity);
        submit(g, ShapeRenderState.SHADOW, 0, softness, x, y, w, h, softness, r | r << 8, r | r << 8, c, c, c, c);
    }

    /** Ring centred in a {@code size} square; {@code progress} runs clockwise from twelve o'clock. */
    public static void ring(GuiGraphicsExtractor g, float x, float y, float size, float thickness, float progress, int color) {
        submit(g, ShapeRenderState.RING, Math.clamp(progress, 0.0F, 1.0F), thickness, x, y, size, size, 0.5F, 0, 0, color, color, color, color);
    }

    // ---- glass --------------------------------------------------------------------------------------------------

    /** Frosted surface: blurred scene, tinted. Falls back to a solid surface when transparency is off. */
    public static void glass(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, int tint, float tintOpacity) {
        AuroraConfig.Glass cfg = AuroraConfig.get().glass;
        if (!cfg.transparency) {
            fill(g, x, y, w, h, radius, Colors.alpha(tint, 1.0F));
            stroke(g, x, y, w, h, radius, 0.5F, Colors.alpha(theme().outline(), 0.8F));
        } else if (!BlurEngine.available()) {
            fill(g, x, y, w, h, radius, Colors.alpha(tint, Math.min(1.0F, tintOpacity + 0.25F)));
        } else {
            BlurEngine.request();
            int r = corner(radius(radius));
            int c = Colors.alpha(tint, tintOpacity);
            int end = tint == theme().base() ? Colors.alpha(theme().baseEnd(), tintOpacity) : c;
            int param = bits(cfg.grain, 63) | bits(cfg.highlight ? cfg.shine : 0.0F, 63) << 6 | bits(cfg.refraction, 63) << 12 | bits(cfg.clarity, 31) << 18;
            submitRaw(g, AuroraPipelines.GLASS, ShapeRenderState.GLASS, groupAlpha, param, x, y, w, h, 0.5F, r | r << 8, r | r << 8, c, c, end, end);
        }
    }

    /** The standard floating panel. */
    public static void panel(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius) {
        shadow(g, x, y + 2.0F, w, h, radius, 10.0F, 0.42F);
        glass(g, x, y, w, h, radius, theme().base(), theme().glassPanel());
        outline(g, x, y, w, h, radius);
        spotlight(g, x, y, w, h, radius, 0.10F);
    }

    /** The thin translucent border of a floating surface. */
    public static void outline(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius) {
        float strength = AuroraConfig.get().glass.border;
        if (strength > 0.01F) {
            stroke(g, x, y, w, h, radius, 0.5F, Colors.alpha(theme().dark() ? 0xFFFFFFFF : theme().shadow(), 0.17F * strength));
        }
    }

    /** Light that follows the pointer across a surface. */
    public static void spotlight(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float strength) {
        if (!AuroraConfig.get().glass.spotlight || !Motion.enabled() || !Transitions.inScreen() || Transitions.extractingLeaving()) {
            return;
        }
        light(g, x, y, w, h, radius, (float) Pointer.preciseX(), (float) Pointer.preciseY(), 95.0F, Colors.alpha(Colors.mix(theme().primary(), 0xFFFFFFFF, 0.35F), strength));
    }

    /** Pool of light around (lx, ly), clipped to the rounded box. */
    public static void light(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float lx, float ly, float reach, int color) {
        float cx = 0.25F + (lx - x) / w * 0.5F;
        float cy = 0.25F + (ly - y) / h * 0.5F;
        if (lx < x - reach || ly < y - reach || lx > x + w + reach || ly > y + h + reach || cx < 0 || cy < 0 || cx > 1 || cy > 1) {
            return;
        }
        int r = corner(radius(radius));
        submit(g, ShapeRenderState.LIGHT, cx, Math.round(cy * 1000.0F) + Math.min(reach, 500.0F) / 512.0F, x, y, w, h, 0.5F, r | r << 8, r | r << 8, color, color, color, color);
    }

    /** AURORA's own mark: a flowing three-strand ribbon. {@code energy} 0..1 is how far it swings. */
    public static void ribbon(GuiGraphicsExtractor g, float x, float y, float w, float h, float energy, int left, int right) {
        float phase = Motion.spatial() ? (float) (Clock.now() * 1.5 % 1256.6370614) : 1.0F;
        submit(g, ShapeRenderState.WAVE, Math.clamp(energy, 0.0F, 1.0F), phase, x, y, w, h, 0.0F, 0, 0, left, right, right, left);
    }

    /** Shade inside a recessed surface. */
    public static void inset(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius, float depth, float opacity) {
        int r = corner(radius(radius));
        int c = Colors.alpha(theme().shadow(), opacity);
        submit(g, ShapeRenderState.INSET, 0, depth, x, y, w, h, 0.5F, r | r << 8, r | r << 8, c, c, c, c);
    }

    private static int bits(float v, int max) {
        return Math.round(Math.clamp(v, 0.0F, 1.0F) * max);
    }

    public static void popup(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius) {
        shadow(g, x, y + 1.0F, w, h, radius, 6.0F, 0.45F);
        glass(g, x, y, w, h, radius, theme().surface(), theme().glassPopup());
        outline(g, x, y, w, h, radius);
    }

    /** A grouped area inside a panel. */
    public static void card(GuiGraphicsExtractor g, float x, float y, float w, float h, float radius) {
        fill(g, x, y, w, h, radius, Colors.alpha(theme().dark() ? 0xFFFFFFFF : theme().shadow(), theme().dark() ? 0.045F : 0.05F));
    }

    /** Full-window blur and dim. {@code progress} 0..1 is the transition. */
    public static void backdrop(GuiGraphicsExtractor g, float progress, float dim) {
        if (progress <= 0.002F) {
            return;
        }
        int tint = theme().dark() ? theme().base() : Colors.mix(theme().base(), 0xFF000000, 0.35F);
        if (!BlurEngine.available()) {
            fill(g, 0, 0, g.guiWidth(), g.guiHeight(), 0, Colors.alpha(tint, Math.min(0.85F, dim + 0.25F) * progress));
            return;
        }
        BlurEngine.request();
        int c = Colors.alpha(tint, dim);
        submitRaw(g, AuroraPipelines.GLASS, ShapeRenderState.BACKDROP, progress, 0, 0, 0, g.guiWidth(), g.guiHeight(), 0, 0, 0, c, c, c, c);
    }

    private static void submit(GuiGraphicsExtractor g, int mode, float amount, float param, float x, float y, float w, float h, float expand,
        int radiiTop, int radiiBottom, int c0, int c1, int c2, int c3) {
        submitRaw(g, AuroraPipelines.SHAPE, mode, amount, param, x, y, w, h, expand, radiiTop, radiiBottom,
            fade(c0), fade(c1), fade(c2), fade(c3));
    }

    private static void submitRaw(GuiGraphicsExtractor g, net.minecraft.client.gui.GuiPipeline pipeline, int mode, float amount, float param,
        float x, float y, float w, float h, float expand, int radiiTop, int radiiBottom, int c0, int c1, int c2, int c3) {
        if (w <= 0.0F || h <= 0.0F || groupAlpha <= 0.004F) {
            return;
        }
        GuiGraphicsAccess access = (GuiGraphicsAccess) g;
        ScreenRectangle scissor = access.aurora$scissor();
        Matrix3x2f pose = new Matrix3x2f(g.pose());
        ScreenRectangle bounds = ShapeRenderState.bounds(pose, x, y, w, h, expand, scissor);
        if (bounds != null) {
            access.aurora$renderState().addGuiElement(new ShapeRenderState(pipeline, pose, mode, amount, param, x, y, w, h, expand,
                radiiTop, radiiBottom, c0, c1, c2, c3, scissor, bounds));
        }
    }

    private static int corner(float r) {
        return Math.clamp(Math.round(r * 4.0F), 0, 255);
    }

    private static int fade(int color) {
        return groupAlpha >= 0.999F ? color : Colors.multiplyAlpha(color, groupAlpha);
    }

    // ---- text ---------------------------------------------------------------------------------------------------

    public static MutableComponent styled(String text, Type type) {
        return Component.literal(text).withStyle(type.style);
    }

    public static Component styled(Component text, Type type) {
        return text.copy().withStyle(s -> type.style.applyTo(s));
    }

    public static float width(Component text) {
        return font().getSplitter().stringWidth(text);
    }

    public static float width(String text, Type type) {
        return width(styled(text, type));
    }

    /** Top of the 9-unit line box at {@code y}. The origin is snapped to a physical pixel to keep glyphs sharp. */
    public static void text(GuiGraphicsExtractor g, Component text, float x, float y, int color) {
        float scale = Math.max(1, Minecraft.getInstance().getWindow().getGuiScale());
        float sx = Math.round(x * scale) / scale;
        float sy = Math.round(y * scale) / scale;
        int ix = (int) Math.floor(sx);
        int iy = (int) Math.floor(sy);
        g.pose().pushMatrix();
        g.pose().translate(sx - ix, sy - iy);
        g.text(font(), text, ix, iy, color, false);
        g.pose().popMatrix();
    }

    public static void text(GuiGraphicsExtractor g, String text, Type type, float x, float y, int color) {
        text(g, styled(text, type), x, y, color);
    }

    public static void textCentered(GuiGraphicsExtractor g, Component text, float cx, float y, int color) {
        text(g, text, cx - width(text) * 0.5F, y, color);
    }

    public static void textRight(GuiGraphicsExtractor g, Component text, float right, float y, int color) {
        text(g, text, right - width(text), y, color);
    }

    /** Truncates with an ellipsis to fit {@code maxWidth}. */
    public static void textFitted(GuiGraphicsExtractor g, Component text, float x, float y, float maxWidth, int color) {
        if (width(text) <= maxWidth) {
            text(g, text, x, y, color);
            return;
        }
        Style style = text.getStyle();
        FormattedText head = font().substrByWidth(text, Math.max(0, (int) (maxWidth - width(Component.literal("…").withStyle(style)))));
        //#if MC >= 26.4
        String cut = head.getString(4096);
        //#else
        //$$ String cut = head.getString();
        //#endif
        text(g, Component.literal(cut.stripTrailing() + "…").withStyle(style), x, y, color);
    }

    /** Icon glyph centred on a point. */
    public static void icon(GuiGraphicsExtractor g, String icon, Type type, float cx, float cy, int color) {
        Component c = styled(icon, type);
        text(g, c, cx - width(c) * 0.5F, cy - 4.0F, color);
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    public static @Nullable ScreenRectangle scissor(GuiGraphicsExtractor g) {
        return ((GuiGraphicsAccess) g).aurora$scissor();
    }
}
