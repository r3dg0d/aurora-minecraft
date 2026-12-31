package dev.vincentchambers.aurora.photo;

import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.render.PhotoCapture;
import dev.vincentchambers.aurora.render.PhotoLens;
import dev.vincentchambers.aurora.screen.OwnSurface;
import dev.vincentchambers.aurora.screen.Transitions;
import dev.vincentchambers.aurora.settings.Folders;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.ChipGrid;
import dev.vincentchambers.aurora.ui.IconButton;
import dev.vincentchambers.aurora.ui.Icons;
import dev.vincentchambers.aurora.ui.Letters;
import dev.vincentchambers.aurora.ui.SwitchRow;
import dev.vincentchambers.aurora.ui.ValueSlider;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.Supplier;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Viewfinder: the live picture, a panel of lens, colour and frame controls, and a dock with the shutter. */
public final class PhotoScreen extends Screen implements OwnSurface {
    private static final int PANEL = 196;
    private static final int PAD = 12;
    private static final int DOCK = 34;
    private static final DoubleFunction<String> SIGNED = v -> String.format(Locale.ROOT, "%+d", Math.round(v * 100)).replace("+0", "0");
    private static final DoubleFunction<String> PERCENT = v -> Math.round(v * 100) + "%";
    private static final double NEAR = Math.log(0.5);
    private static final double FAR = Math.log(256.0);

    private enum Tab {
        LENS(Icons.CAMERA), COLOUR(Icons.PALETTE), FRAME(Icons.GRID);

        final String icon;

        Tab(String icon) {
            this.icon = icon;
        }
    }

    private enum Guide {
        NONE, THIRDS, GOLDEN, CENTRE
    }

    private static Tab tab = Tab.LENS;
    private static Guide guide = Guide.NONE;
    private static boolean freeze = true;
    private static int enlarge = 1;

    private final @Nullable Screen parent;
    private final List<AbstractWidget> rows = new ArrayList<>();
    private final List<AbstractWidget> chrome = new ArrayList<>();
    private final Set<KeyMapping> held = new HashSet<>();
    private final Tween interfaceIn = new Tween(1.0F);
    private final Tween marker = new Tween(tab.ordinal());
    private final Tween flash = new Tween(0.0F);
    private final Tween notice = new Tween(0.0F);
    private final Tween reticle = new Tween(0.0F);
    private final double opened = Clock.now();
    private boolean interfaceHidden;
    private double hiddenAt;
    private String message = "";
    private double messageUntil;
    private float reticleX;
    private float reticleY;
    private boolean aiming;
    private boolean aimed;
    private double travel;
    private boolean taking;
    private float scroll;
    private float scrollTarget;
    private int panelHeight;

    public PhotoScreen(@Nullable Screen parent) {
        super(Component.translatable("aurora.photo.title"));
        this.parent = parent;
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("aurora.photo." + key, args);
    }

    // ---- layout -------------------------------------------------------------------------------------------------

    @Override
    protected void init() {
        PhotoMode.begin(this.minecraft);
        enlarge = Math.min(enlarge, PhotoCapture.scales(this.minecraft.getWindow()).getLast());
        this.chrome.clear();
        for (Tab t : Tab.values()) {
            this.chrome.add(this.addWidget(new TabButton(t, this.panelX() + PAD + t.ordinal() * 58, this.panelY() + PAD)));
        }
        int y = this.dockY() + (DOCK - 20) / 2;
        int cx = this.width / 2;
        this.button(cx - 100, y, Icons.CLOSE, "done", this::onClose);
        this.button(cx - 76, y, Icons.RESET, "reset", this::reset);
        this.chrome.add(this.addWidget(new CompareButton(cx - 52, y)));
        this.chrome.add(this.addWidget(new Shutter(cx - 15, this.dockY() + DOCK / 2 - 15)));
        this.chrome.add(this.addWidget(new SizeButton(cx + 32, y)));
        this.button(cx + 80, y, Icons.HIDDEN, "hide", () -> this.hideInterface(true));
        this.button(cx + 56, y, Icons.FOLDER, "folder", () -> Folders.open(PhotoCapture.folder(this.minecraft)));
        this.fill();
    }

    private void button(int x, int y, String icon, String key, Runnable action) {
        this.chrome.add(this.addWidget(new IconButton(x, y, 20, icon, tr(key), action)));
    }

    private int panelX() {
        return this.width - PANEL - 10;
    }

    private int panelY() {
        return 10;
    }

    private int dockY() {
        return this.height - DOCK - 10;
    }

    private void fill() {
        this.rows.forEach(this::removeWidget);
        this.rows.clear();
        this.setFocused(null);
        this.scroll = this.scrollTarget = 0;
        PhotoLook l = PhotoMode.look();
        int w = PANEL - PAD * 2;
        switch (tab) {
            case LENS -> {
                this.slider("fov", () -> PhotoMode.fov, v -> PhotoMode.fov = v, PhotoMode.minFov(this.minecraft), PhotoMode.MAX_FOV, 1.0F,
                    Math.clamp(this.minecraft.options.fov().get(), 30, 110), v -> Math.round(v) + "°", true);
                this.slider("roll", () -> PhotoMode.roll, v -> PhotoMode.roll = v, -45.0F, 45.0F, 0.5F, 0.0F, v -> String.format(Locale.ROOT, "%.1f°", v), true);
                this.slider("aperture", () -> l.aperture, v -> l.aperture = v, 0.0F, 1.0F, 0.01F, 0.0F,
                    v -> v <= 0.0 ? tr("off").getString() : String.format(Locale.ROOT, "f/%.1f", PhotoLook.stop((float) v)), PhotoLens.available());
                this.slider("focus", () -> (float) ((Math.log(l.focus) - NEAR) / (FAR - NEAR)), v -> l.focus = (float) Math.exp(NEAR + v * (FAR - NEAR)), 0.0F, 1.0F, 0.002F,
                    (float) ((Math.log(8.0) - NEAR) / (FAR - NEAR)), v -> distance((float) Math.exp(NEAR + v * (FAR - NEAR))), PhotoLens.available());
                boolean free = PhotoMode.free(this.minecraft);
                this.row(new SwitchRow(w, tr("smooth"), () -> PhotoMode.smooth, v -> PhotoMode.smooth = v)).active = free;
                SwitchRow still = this.row(new SwitchRow(w, tr("freeze"), () -> freeze && PhotoMode.alone(this.minecraft), v -> freeze = v));
                still.active = PhotoMode.alone(this.minecraft);
                if (!still.active) {
                    still.setTooltip(Tooltip.create(tr("freeze.server")));
                }
            }
            case COLOUR -> {
                this.row(new ChipGrid<>(w, 4, tr("grading"), List.of(Grading.values()), () -> l.grading, l::grade, v -> tr("grading." + v.id()), v -> v.lights, v -> v.shadows));
                boolean on = PhotoLens.available();
                this.slider("exposure", () -> l.exposure, v -> l.exposure = v, -2.0F, 2.0F, 0.05F, 0.0F, v -> String.format(Locale.ROOT, "%+.2f", v).replace("+0.00", "0"), on);
                this.slider("contrast", () -> l.contrast, v -> l.contrast = v, -1.0F, 1.0F, 0.02F, 0.0F, SIGNED, on);
                this.slider("saturation", () -> l.saturation, v -> l.saturation = v, -1.0F, 1.0F, 0.02F, 0.0F, SIGNED, on);
                this.slider("temperature", () -> l.temperature, v -> l.temperature = v, -1.0F, 1.0F, 0.02F, 0.0F, SIGNED, on);
                this.slider("bloom", () -> l.bloom, v -> l.bloom = v, 0.0F, 1.0F, 0.02F, 0.0F, PERCENT, on);
                this.slider("vignette", () -> l.vignette, v -> l.vignette = v, 0.0F, 1.0F, 0.02F, 0.0F, PERCENT, on);
                this.slider("grain", () -> l.grain, v -> l.grain = v, 0.0F, 1.0F, 0.02F, 0.0F, PERCENT, on);
            }
            case FRAME -> {
                this.row(new Heading(w, tr("frame")));
                this.row(new ChipGrid<>(w, 4, tr("frame"), List.of(PhotoLook.Frame.values()), () -> l.frame, v -> l.frame = v,
                    v -> v == PhotoLook.Frame.FULL ? tr("frame.full") : Component.literal(v.label)));
                this.row(new SwitchRow(w, tr("letterbox"), () -> l.letterbox, v -> l.letterbox = v)).setTooltip(Tooltip.create(tr("letterbox.desc")));
                this.row(new Heading(w, tr("guide")));
                this.row(new ChipGrid<>(w, 4, tr("guide"), List.of(Guide.values()), () -> guide, v -> guide = v, v -> tr("guide." + v.name().toLowerCase(Locale.ROOT))));
                this.row(new Heading(w, tr("size")));
                List<Integer> sizes = PhotoCapture.scales(this.minecraft.getWindow());
                this.row(new ChipGrid<>(w, sizes.size(), tr("size"), sizes, () -> enlarge, v -> enlarge = v, v -> Component.literal(v + "×")));
            }
        }
        this.place();
    }

    private <T extends AbstractWidget> T row(T w) {
        this.rows.add(this.addWidget(w));
        return w;
    }

    private void slider(String key, Supplier<Float> get, Consumer<Float> set, float min, float max, float step, float neutral, DoubleFunction<String> format, boolean active) {
        this.row(new ValueSlider(PANEL - PAD * 2, tr(key), get, set, min, max, step, neutral, format)).active = active;
    }

    private static String distance(float d) {
        return d >= 250.0F ? "∞" : String.format(Locale.ROOT, d < 10.0F ? "%.1f" : "%.0f", d);
    }

    private int listTop() {
        return this.panelY() + PAD + 28;
    }

    private void place() {
        int total = 0;
        for (AbstractWidget r : this.rows) {
            total += r.getHeight() + 3;
        }
        int footer = tab == Tab.LENS || tab == Tab.FRAME ? 26 : 4;
        int room = this.dockY() - 8 - this.listTop() - footer - 4;
        // On wide windows the panel stands beside the dock and may use the full height.
        if (this.panelX() > this.width / 2 + 120) {
            room = this.height - 10 - this.listTop() - footer - 4;
        }
        int view = Math.min(total, room);
        this.panelHeight = this.listTop() - this.panelY() + view + footer;
        this.scrollTarget = Math.clamp(this.scrollTarget, 0, Math.max(0, total - view));
        this.scroll += (this.scrollTarget - this.scroll) * (1.0F - (float) Math.exp(-Clock.delta() * 22.0F));
        int y = this.listTop() - Math.round(this.scroll);
        for (AbstractWidget r : this.rows) {
            r.setX(this.panelX() + PAD);
            r.setY(y);
            y += r.getHeight() + 3;
        }
        this.listBottom = this.listTop() + view;
    }

    private int listBottom;

    // ---- actions ------------------------------------------------------------------------------------------------

    private void reset() {
        PhotoLook l = PhotoMode.look();
        l.grade(Grading.NEUTRAL);
        l.aperture = 0.0F;
        l.focus = 8.0F;
        l.frame = PhotoLook.Frame.FULL;
        l.letterbox = false;
        guide = Guide.NONE;
        PhotoMode.fov = Math.clamp(this.minecraft.options.fov().get(), 30, 110);
        PhotoMode.resetCamera();
    }

    /** Also what the game's own screenshot key does while this screen is open. */
    public void take() {
        if (this.taking) {
            return;
        }
        this.taking = true;
        this.flash.snap(1.0F);
        PhotoMode.compare(false);
        PhotoCapture.take(this.minecraft, enlarge, r -> {
            this.taking = false;
            this.message = r.file() == null ? tr("failed").getString() : tr("saved", r.width() + " × " + r.height()).getString();
            this.messageUntil = Clock.now() + 3.5;
        });
    }

    private void hideInterface(boolean hide) {
        this.interfaceHidden = hide;
        this.hiddenAt = Clock.now();
        this.setFocused(null);
    }

    // ---- input --------------------------------------------------------------------------------------------------

    private boolean overInterface(double x, double y) {
        return !this.interfaceHidden && (x >= this.panelX() && y >= this.panelY() && y < this.panelY() + this.panelHeight && x < this.panelX() + PANEL
            || y >= this.dockY() && y < this.dockY() + DOCK && Math.abs(x - this.width * 0.5) < 112);
    }

    @Override
    public java.util.Optional<GuiEventListener> getChildAt(double mx, double my) {
        if (this.interfaceHidden) {
            return java.util.Optional.empty();
        }
        return super.getChildAt(mx, my).filter(c -> !this.rows.contains(c) || my >= this.listTop() && my < this.listBottom);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick) || this.overInterface(event.x(), event.y())) {
            return true;
        }
        this.setFocused(null);
        this.aiming = true;
        this.aimed = false;
        this.travel = 0.0;
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.aiming) {
            return super.mouseDragged(event, dx, dy);
        }
        this.travel += Math.abs(dx) + Math.abs(dy);
        if (this.travel > 2.0 && PhotoMode.free(this.minecraft)) {
            this.aimed = true;
            float k = 1080.0F / this.height;
            PhotoMode.turn((float) dx * k, (float) dy * k);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.aiming) {
            this.aiming = false;
            if (!this.aimed && this.travel <= 2.0 && PhotoMode.look().aperture > 0.0F) {
                PhotoMode.look().focus = Math.max(0.5F, PhotoMode.distanceAt(this.minecraft, (float) event.x() / this.width, (float) event.y() / this.height));
                this.reticleX = (float) event.x();
                this.reticleY = (float) event.y();
                this.reticle.snap(1.0F);
                this.reticle.to(0.0F, 1100.0F, Easing.EMPHASIZED_ACCEL);
            }
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        if (this.overInterface(mx, my)) {
            this.scrollTarget -= (float) sy * 28.0F;
        } else {
            PhotoMode.fov = Math.clamp(PhotoMode.fov - (float) sy * 2.0F, PhotoMode.minFov(this.minecraft), PhotoMode.MAX_FOV);
        }
        return true;
    }

    private @Nullable KeyMapping movement(KeyEvent event) {
        var o = this.minecraft.options;
        for (KeyMapping k : List.of(o.keyUp, o.keyDown, o.keyLeft, o.keyRight, o.keyJump, o.keyShift, o.keySprint)) {
            if (k.matches(event)) {
                return k;
            }
        }
        return null;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (Letters.is(event, 'h') && !event.hasControlDown()) {
            this.hideInterface(!this.interfaceHidden);
            return true;
        }
        if (this.interfaceHidden && event.isEscape()) {
            this.hideInterface(false);
            return true;
        }
        if (Letters.is(event, 'c') && !event.hasControlDown()) {
            PhotoMode.compare(true);
            return true;
        }
        KeyMapping move = this.movement(event);
        if (move != null && PhotoMode.free(this.minecraft) && !(this.getFocused() != null && event.isSelection() && this.minecraft.getLastInputType().isKeyboard())) {
            this.held.add(move);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (Letters.is(event, 'c')) {
            PhotoMode.compare(false);
        }
        KeyMapping move = this.movement(event);
        if (move != null) {
            this.held.remove(move);
        }
        return super.keyReleased(event);
    }

    private float axis(KeyMapping plus, KeyMapping minus) {
        return (this.held.contains(plus) ? 1.0F : 0.0F) - (this.held.contains(minus) ? 1.0F : 0.0F);
    }

    // ---- picture ------------------------------------------------------------------------------------------------

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*+mouse*/) {
        // The picture is the background.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        if (!Transitions.extractingLeaving() && PhotoCapture.scale() == 1) {
            var o = this.minecraft.options;
            if (!this.minecraft.isWindowActive()) {
                this.held.clear();
            }
            PhotoMode.frame(this.minecraft, Clock.delta(), this.axis(o.keyRight, o.keyLeft), this.axis(o.keyJump, o.keyShift), this.axis(o.keyUp, o.keyDown), this.held.contains(o.keySprint));
            this.place();
        }
        this.frameLines(g);
        if (this.reticle.value() > 0.01F) {
            this.drawReticle(g);
        }
        float shown = this.interfaceIn.to(this.interfaceHidden ? 0.0F : 1.0F, 180.0F, Easing.EFFECTS).value();
        g.nextStratum();
        if (shown > 0.01F) {
            Draw.withAlpha(shown, () -> {
                this.drawPanel(g/*+mouse*/);
                this.drawDock(g/*+mouse*/);
                this.drawHint(g);
            });
        }
        if (this.interfaceHidden && Clock.now() - this.hiddenAt < 2.5) {
            this.chip(g, tr("hidden").getString(), this.height - 30, Math.clamp((float) (2.5 - (Clock.now() - this.hiddenAt)) * 3.0F, 0.0F, 1.0F));
        }
        float told = this.notice.to(Clock.now() < this.messageUntil ? 1.0F : 0.0F, 200.0F, Easing.EFFECTS).value();
        if (told > 0.01F) {
            this.chip(g, this.message, 14, told);
        }
        float light = this.flash.to(0.0F, 420.0F, Easing.EFFECTS).value();
        if (light > 0.01F) {
            Draw.fill(g, 0, 0, this.width, this.height, 0, Colors.alpha(0xFFFFFFFF, light * 0.5F));
        }
    }

    private void chip(GuiGraphicsExtractor g, String text, float y, float alpha) {
        Component c = Draw.styled(text, Draw.Type.BODY);
        float w = Draw.width(c) + 24;
        Draw.withAlpha(alpha, () -> {
            Draw.popup(g, (this.width - w) * 0.5F, y, w, 20, 10);
            Draw.textCentered(g, c, this.width * 0.5F, y + 6, Draw.theme().text());
        });
    }

    private void frameLines(GuiGraphicsExtractor g) {
        PhotoLook l = PhotoMode.look();
        float[] in = l.inside(this.width, this.height);
        float w = this.width * in[0], h = this.height * in[1];
        float x = (this.width - w) * 0.5F, y = (this.height - h) * 0.5F;
        if (l.frame != PhotoLook.Frame.FULL && !l.letterbox) {
            int shade = 0x9E000000;
            Draw.fill(g, 0, 0, this.width, y, 0, shade);
            Draw.fill(g, 0, y + h, this.width, y, 0, shade);
            Draw.fill(g, 0, y, x, h, 0, shade);
            Draw.fill(g, x + w, y, x, h, 0, shade);
            this.line(g, x, y, w, 0.5F, 0.55F);
            this.line(g, x, y + h - 0.5F, w, 0.5F, 0.55F);
            this.line(g, x, y, 0.5F, h, 0.55F);
            this.line(g, x + w - 0.5F, y, 0.5F, h, 0.55F);
        }
        float[] at = switch (guide) {
            case NONE -> new float[0];
            case THIRDS -> new float[] {1 / 3.0F, 2 / 3.0F};
            case GOLDEN -> new float[] {0.381966F, 0.618034F};
            case CENTRE -> new float[] {0.5F};
        };
        for (float a : at) {
            this.line(g, x + w * a - 0.25F, y, 0.5F, h, 0.42F);
            this.line(g, x, y + h * a - 0.25F, w, 0.5F, 0.42F);
        }
    }

    /** White with a faint dark edge, readable over snow and night alike. */
    private void line(GuiGraphicsExtractor g, float x, float y, float w, float h, float alpha) {
        Draw.fill(g, x - 0.5F, y - 0.5F, w + 1, h + 1, 0, Colors.alpha(0xFF000000, alpha * 0.35F));
        Draw.fill(g, x, y, w, h, 0, Colors.alpha(0xFFFFFFFF, alpha));
    }

    private void drawReticle(GuiGraphicsExtractor g) {
        float v = this.reticle.value();
        float r = 11.0F + 5.0F * Math.max(0.0F, v - 0.9F) * 10.0F;
        float a = Math.min(1.0F, v * 1.6F);
        for (int i = 0; i < 4; i++) {
            float sx = (i & 1) == 0 ? -1 : 1, sy = i < 2 ? -1 : 1;
            float cx = this.reticleX + sx * r, cy = this.reticleY + sy * r;
            this.line(g, sx < 0 ? cx : cx - 5, cy - 0.5F, 5, 1, a);
            this.line(g, cx - 0.5F, sy < 0 ? cy : cy - 5, 1, 5, a);
        }
    }

    private void drawPanel(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        int x = this.panelX(), y = this.panelY();
        Draw.panel(g, x, y, PANEL, this.panelHeight, 14);
        Draw.fill(g, x + PAD, y + PAD, PANEL - PAD * 2, 20, 7, Widgets.veil(0.06F));
        float m = this.marker.to(tab.ordinal(), 220.0F, Easing.EMPHASIZED_DECEL).value();
        Draw.fill(g, x + PAD + m * 58, y + PAD, 56, 20, 7, t.primary());
        g.enableScissor(x + 4, this.listTop() - 2, x + PANEL - 2, this.listBottom + 1);
        for (AbstractWidget r : this.rows) {
            if (r.getY() < this.listBottom && r.getY() + r.getHeight() > this.listTop()) {
                r.extractRenderState(g/*+mouse*/);
            }
        }
        g.disableScissor();
        String foot = switch (tab) {
            case LENS -> tr(PhotoMode.look().aperture > 0.0F ? "hint.focus" : "hint.aperture").getString();
            case FRAME -> {
                float[] in = PhotoMode.look().letterbox ? new float[] {1, 1} : PhotoMode.look().inside(this.minecraft.getWindow().getWidth(), this.minecraft.getWindow().getHeight());
                yield tr("hint.size", Math.round(this.minecraft.getWindow().getWidth() * in[0] * enlarge), Math.round(this.minecraft.getWindow().getHeight() * in[1] * enlarge)).getString();
            }
            case COLOUR -> "";
        };
        if (!foot.isEmpty()) {
            Draw.fill(g, x + PAD, this.listBottom + 2, PANEL - PAD * 2, 0.5F, 0, Widgets.veil(0.12F));
            Draw.textFitted(g, Draw.styled(foot, Draw.Type.CAPTION), x + PAD + 1, this.listBottom + 9, PANEL - PAD * 2 - 2, t.textDim());
        }
    }

    private void drawDock(GuiGraphicsExtractor g/*+mouse*/) {
        Draw.panel(g, this.width * 0.5F - 112, this.dockY(), 224, DOCK, DOCK * 0.5F);
        for (AbstractWidget c : this.chrome) {
            c.extractRenderState(g/*+mouse*/);
        }
    }

    private void drawHint(GuiGraphicsExtractor g) {
        float age = (float) (Clock.now() - this.opened);
        float a = Math.clamp((7.0F - age) * 2.0F, 0.0F, 1.0F);
        if (a > 0.0F) {
            var o = this.minecraft.options;
            Component text = PhotoMode.free(this.minecraft)
                ? tr("hint.free", o.keyUp.getTranslatedKeyMessage(), o.keyLeft.getTranslatedKeyMessage(), o.keyDown.getTranslatedKeyMessage(), o.keyRight.getTranslatedKeyMessage())
                : tr("hint.server");
            this.chip(g, text.getString(), this.dockY() - 28, a);
        }
    }

    // ---- life cycle ---------------------------------------------------------------------------------------------

    @Override
    public void tick() {
        var player = this.minecraft.player;
        // Being hit matters more than the picture.
        if (player == null || player.isDeadOrDying() || player.hurtTime > 0 && player.hurtTime == player.hurtDuration && !PhotoMode.alone(this.minecraft)) {
            this.minecraft.gui.setScreen(null);
        }
    }

    /** The game only honours this in a world of one's own, exactly as for its pause menu. */
    @Override
    public boolean isPauseScreen() {
        return freeze;
    }

    @Override
    public void removed() {
        PhotoMode.end(this.minecraft);
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    // ---- controls -----------------------------------------------------------------------------------------------

    private static final class Heading extends AbstractWidget {
        Heading(int width, Component text) {
            super(0, 0, width, 11, text);
            this.active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g/*+mouse*/) {
            Draw.text(g, Draw.styled(this.getMessage(), Draw.Type.CAPTION), this.getX() + 1, this.getY() + 1, Draw.theme().textDim());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    private final class TabButton extends AbstractButton {
        private final Tab value;

        TabButton(Tab value, int x, int y) {
            super(x, y, 56, 20, tr("tab." + value.name().toLowerCase(Locale.ROOT)));
            this.value = value;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            tab = this.value;
            PhotoScreen.this.fill();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
            Theme t = Draw.theme();
            boolean on = tab == this.value;
            int c = on ? t.onPrimary() : this.isHovered() ? t.text() : t.textDim();
            Component label = Draw.styled(this.getMessage(), Draw.Type.BODY);
            float w = Draw.width(label) + 13;
            float x = this.getX() + (this.getWidth() - w) * 0.5F;
            Draw.icon(g, this.value.icon, Draw.Type.ICON_SMALL, x + 4, this.getY() + 10, c);
            Draw.text(g, label, x + 12, this.getY() + 6, c);
            if (this.isFocused() && PhotoScreen.this.minecraft.getLastInputType().isKeyboard()) {
                Draw.stroke(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 7, 1, t.text());
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    /** Shows the untouched picture for as long as it is held. */
    private static final class CompareButton extends AbstractButton {
        CompareButton(int x, int y) {
            super(x, y, 20, 20, tr("compare"));
            this.setTooltip(Tooltip.create(tr("compare")));
        }

        @Override
        public void onPress(InputWithModifiers input) {
        }

        @Override
        public void onClick(MouseButtonEvent event, boolean doubleClick) {
            PhotoMode.compare(true);
        }

        @Override
        public void onRelease(MouseButtonEvent event) {
            PhotoMode.compare(false);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
            this.extractDefaultSprite(g);
            Draw.icon(g, Icons.LAYERS, PhotoMode.comparing() ? Draw.Type.ICON_FILLED : Draw.Type.ICON, this.getX() + 10, this.getY() + 10, PhotoMode.comparing() ? Draw.theme().accentText() : Draw.theme().text());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private final class SizeButton extends AbstractButton {
        SizeButton(int x, int y) {
            super(x, y, 20, 20, tr("size"));
            this.setTooltip(Tooltip.create(tr("size")));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            List<Integer> sizes = PhotoCapture.scales(PhotoScreen.this.minecraft.getWindow());
            enlarge = sizes.get((sizes.indexOf(enlarge) + 1) % sizes.size());
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
            this.extractDefaultSprite(g);
            Draw.textCentered(g, Draw.styled(enlarge + "×", Draw.Type.BODY), this.getX() + 10, this.getY() + 6, enlarge > 1 ? Draw.theme().accentText() : Draw.theme().text());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private final class Shutter extends AbstractButton {
        private final Tween hover = new Tween(0.0F);

        Shutter(int x, int y) {
            super(x, y, 30, 30, tr("take"));
            this.setTooltip(Tooltip.create(tr("take.key", PhotoScreen.this.minecraft.options.keyScreenshot.getTranslatedKeyMessage())));
        }

        @Override
        public void onPress(InputWithModifiers input) {
            PhotoScreen.this.take();
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
            Theme t = Draw.theme();
            float over = this.hover.to(this.isHovered() ? 1.0F : 0.0F, 130.0F, Easing.EFFECTS).value();
            float cx = this.getX() + 15, cy = this.getY() + 15;
            Draw.ring(g, cx - 13, cy - 13, 26, 1.75F, 1.0F, t.text());
            float d = 19.0F + 1.5F * over - (PhotoScreen.this.taking ? 4.0F : 0.0F);
            Draw.fill(g, cx - d / 2, cy - d / 2, d, d, d / 2 / Math.max(0.01F, Draw.radius(1.0F)), Colors.mix(t.text(), t.primary(), over));
            if (this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
                Draw.ring(g, cx - 16, cy - 16, 32, 1.0F, 1.0F, t.accentText());
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
