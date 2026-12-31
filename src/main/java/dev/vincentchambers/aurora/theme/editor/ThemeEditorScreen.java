package dev.vincentchambers.aurora.theme.editor;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.config.ConfigIO;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.desktop.MaterialColorsAdapter;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.OwnSurface;
import dev.vincentchambers.aurora.settings.Folders;
import dev.vincentchambers.aurora.skin.ButtonStyle;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.PictureTheme;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.theme.Themes;
import dev.vincentchambers.aurora.ui.ChipGrid;
import dev.vincentchambers.aurora.ui.IconButton;
import dev.vincentchambers.aurora.ui.Icons;
import dev.vincentchambers.aurora.ui.Letters;
import dev.vincentchambers.aurora.ui.SwitchRow;
import dev.vincentchambers.aurora.ui.ValueSlider;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/** Edits a theme with the whole interface as its preview. Nothing is stored until it is saved. */
public final class ThemeEditorScreen extends Screen implements OwnSurface {
    private static final int LEFT = 196;
    private static final int MIDDLE = 172;
    private static final int PAD = 14;
    private static final DoubleFunction<String> PERCENT = v -> Math.round(v * 100) + "%";
    private static final String[][] GROUPS = {
        {"panels", "base", "base_end", "surface", "surface_high", "surface_highest", "outline", "shadow"},
        {"text", "text", "text_dim", "text_disabled"},
        {"accents", "primary", "on_primary", "primary_container", "on_primary_container", "secondary", "tertiary"},
        {"status", "success", "warning", "error"}
    };

    private enum Tab {
        COLOURS, GLASS, PICTURE
    }

    private record Picture(Path file, String name, List<PictureTheme.Swatch> swatches, boolean failed) {
    }

    /** A draft and the theme file it belongs to; empty for one that has not been saved. */
    private record Step(ThemeDraft draft, String target) {
    }

    private final @Nullable Screen parent;
    private final ThemeDraft.Style before = ThemeDraft.Style.current();
    private final Deque<Step> undo = new ArrayDeque<>();
    private final Deque<Step> redo = new ArrayDeque<>();
    private final List<AbstractWidget> rows = new ArrayList<>();
    private final Tween marker = new Tween(0.0F);
    private final Tween demo = new Tween(0.0F);
    private final Tween notice = new Tween(0.0F);
    private ThemeDraft draft;
    private ThemeDraft saved;
    private String target;
    private Tab tab = Tab.COLOURS;
    private String role = "primary";
    private boolean dark;
    private List<Picture> pictures = List.of();
    private @Nullable Picture used;
    private EditBox name;
    private EditBox hex;
    private ColorPicker picker;
    private IconButton undoButton;
    private IconButton redoButton;
    private boolean filling;
    private double leaveUntil;
    private String message = "";
    private double messageUntil;
    private float scroll;
    private float scrollTarget;
    private int x;
    private int y;
    private int w;
    private int h;

    public ThemeEditorScreen(@Nullable Screen parent) {
        super(Component.translatable("aurora.theme_editor.title"));
        this.parent = parent;
        Theme source = Themes.source();
        boolean own = Themes.isUserTheme(AuroraConfig.get().theme.id);
        this.target = own ? AuroraConfig.get().theme.id : "";
        this.draft = new ThemeDraft(source, this.before);
        if (!own) {
            this.draft = this.draft.named(copyName(source.name()));
        }
        this.saved = this.draft;
        this.dark = source.dark();
    }

    private static Component tr(String key, Object... args) {
        return Component.translatable("aurora.theme_editor." + key, args);
    }

    private static String copyName(String name) {
        String stem = name.replaceFirst(" copy( \\d+)?$", "") + " copy";
        String out = stem;
        for (int i = 2; Themes.isUserTheme(fileId(out)); i++) {
            out = stem + " " + i;
        }
        return out;
    }

    private static String fileId(String name) {
        String id = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_-]+", "_").replaceAll("^_+|_+$", "");
        return id.isEmpty() ? "theme" : id;
    }

    // ---- state --------------------------------------------------------------------------------------------------

    private void remember() {
        this.undo.push(new Step(this.draft, this.target));
        if (this.undo.size() > 100) {
            this.undo.removeLast();
        }
        this.redo.clear();
    }

    private void show(ThemeDraft next) {
        this.draft = next;
        next.style().apply();
        Motion.configure(AuroraConfig.get().motion.enabled, AuroraConfig.get().motion.reduced, next.style().speed());
        Themes.preview(next.theme());
        this.sync();
    }

    private void step(Deque<Step> from, Deque<Step> to) {
        if (!from.isEmpty()) {
            to.push(new Step(this.draft, this.target));
            Step s = from.pop();
            this.target = s.target;
            this.used = null;
            this.show(s.draft);
        }
    }

    /** Writes the draft into the fields without the fields writing back. */
    private void sync() {
        this.filling = true;
        int c = this.draft.theme().colors().get(this.role);
        if (!this.hex.isFocused()) {
            this.hex.setValue(Colors.format(c));
        }
        if (!this.name.isFocused()) {
            this.name.setValue(this.draft.theme().name());
        }
        this.picker.show(c);
        this.hex.setTextColor(Draw.theme().text());
        this.name.setTextColor(Draw.theme().text());
        this.filling = false;
        this.undoButton.active = !this.undo.isEmpty();
        this.redoButton.active = !this.redo.isEmpty();
    }

    private void color(int argb) {
        this.show(this.draft.withColor(this.role, argb));
    }

    private void typed(String text) {
        if (this.filling) {
            return;
        }
        String t = text.strip().startsWith("#") ? text.strip() : "#" + text.strip();
        if (t.matches("#[0-9a-fA-F]{6}") && Colors.parse(t) != this.draft.theme().colors().get(this.role)) {
            this.remember();
            this.color(Colors.parse(t));
        }
    }

    private void tell(String key, Object... args) {
        this.message = tr(key, args).getString();
        this.messageUntil = Clock.now() + 3.0;
    }

    // ---- files --------------------------------------------------------------------------------------------------

    private void save() {
        String title = this.draft.theme().name().strip();
        String id = fileId(title);
        // Renaming saves a second theme; a name that belongs to another theme is never written over.
        if (!id.equals(this.target) && (Themes.isUserTheme(id) || Files.exists(Themes.directory().resolve(id + ".json")) || Themes.ids().contains(id))) {
            this.tell("taken", title);
            return;
        }
        try {
            ConfigIO.writeAtomically(Themes.directory().resolve(id + ".json"), this.draft.toText());
        } catch (IOException e) {
            Aurora.LOGGER.warn("Could not save the theme", e);
            this.tell("failed");
            return;
        }
        if (this.target.isEmpty()) {
            for (Deque<Step> steps : List.of(this.undo, this.redo)) {
                List<Step> named = steps.stream().map(s -> s.target.isEmpty() ? new Step(s.draft, id) : s).toList();
                steps.clear();
                steps.addAll(named);
            }
        }
        this.target = id;
        this.saved = this.draft;
        AuroraConfig.get().theme.id = id;
        AuroraConfig.get().theme.accent = "";
        ConfigIO.save();
        Themes.reload();
        this.tell("saved", title);
    }

    private void duplicate() {
        this.remember();
        this.target = "";
        this.show(this.draft.named(copyName(this.draft.theme().name())));
        this.saved = null;
        this.tell("duplicated", this.draft.theme().name());
    }

    private void export() {
        try {
            Path file = ConfigIO.directory().resolve("exports").resolve(fileId(this.draft.theme().name()) + ".json");
            ConfigIO.writeAtomically(file, this.draft.toText());
            this.tell("exported", "exports/" + file.getFileName());
        } catch (IOException e) {
            Aurora.LOGGER.warn("Could not export the theme", e);
            this.tell("failed");
        }
    }

    private void copy() {
        this.minecraft.keyboardHandler.setClipboard(this.draft.toText());
        this.tell("copied");
    }

    private void take(String text) {
        try {
            ThemeDraft next = ThemeDraft.parse(text, this.draft.style());
            this.remember();
            this.target = "";
            this.dark = next.theme().dark();
            this.show(next.named(Themes.isUserTheme(fileId(next.theme().name())) ? copyName(next.theme().name()) : next.theme().name()));
            this.tell("imported", this.draft.theme().name());
        } catch (RuntimeException e) {
            this.tell("not_theme");
        }
    }

    @Override
    public void onFilesDrop(List<Path> files) {
        Path file = files.getFirst();
        if (PictureTheme.readable(file)) {
            this.open(Tab.PICTURE);
            this.analyse(List.of(file), true);
            return;
        }
        try {
            this.take(Files.size(file) > 64 * 1024 ? "" : Files.readString(file));
        } catch (IOException e) {
            this.tell("not_theme");
        }
    }

    // ---- pictures -----------------------------------------------------------------------------------------------

    private static Path wallpapers() {
        return ConfigIO.directory().resolve("wallpapers");
    }

    private void openWallpapers() {
        try {
            Files.createDirectories(wallpapers());
            Folders.open(wallpapers());
        } catch (IOException e) {
            Aurora.LOGGER.warn("Could not open the pictures folder", e);
        }
    }

    private void scan() {
        List<Path> files = new ArrayList<>();
        Themes.desktopFile().flatMap(MaterialColorsAdapter::wallpaper).filter(PictureTheme::readable).ifPresent(files::add);
        if (Files.isDirectory(wallpapers())) {
            try (Stream<Path> found = Files.list(wallpapers())) {
                found.filter(p -> Files.isRegularFile(p) && PictureTheme.readable(p)).sorted().limit(64).forEach(files::add);
            } catch (IOException e) {
                Aurora.LOGGER.warn("Could not list pictures", e);
            }
        }
        this.pictures = List.of();
        this.analyse(files, false);
    }

    /** Reads colours off the game thread; rows appear as they are ready. */
    private void analyse(List<Path> files, boolean apply) {
        Path desktop = Themes.desktopFile().flatMap(MaterialColorsAdapter::wallpaper).orElse(null);
        for (Path file : files) {
            String label = file.equals(desktop) ? tr("desktop").getString() : file.getFileName().toString();
            Util.backgroundExecutor().execute(() -> {
                List<PictureTheme.Swatch> found = List.of();
                try {
                    found = PictureTheme.read(file);
                } catch (IOException | LinkageError e) {
                    Aurora.LOGGER.warn("Could not read a picture: {}", e.getMessage());
                }
                Picture picture = new Picture(file, label, found, found.isEmpty());
                this.minecraft.execute(() -> {
                    if (this.minecraft.gui.screen() != this) {
                        return;
                    }
                    List<Picture> next = new ArrayList<>(this.pictures);
                    next.removeIf(p -> p.file.equals(file));
                    next.add(picture);
                    next.sort((a, b) -> a.file.equals(desktop) ? -1 : b.file.equals(desktop) ? 1 : a.name.compareToIgnoreCase(b.name));
                    this.pictures = next;
                    if (apply && !picture.failed) {
                        this.use(picture);
                    }
                    if (this.tab == Tab.PICTURE) {
                        this.fill();
                    }
                });
            });
        }
    }

    private void use(Picture p) {
        if (p.failed) {
            this.tell("unreadable");
            return;
        }
        this.used = p;
        this.remember();
        Theme built = PictureTheme.build(this.draft.theme().name(), p.swatches, this.dark);
        Theme now = this.draft.theme();
        this.show(new ThemeDraft(built, this.draft.style()).withGlass("panel", now.glassPanel()).withGlass("card", now.glassCard())
            .withGlass("popup", now.glassPopup()).withGlass("tooltip", now.glassTooltip()));
    }

    // ---- layout -------------------------------------------------------------------------------------------------

    @Override
    protected void init() {
        this.w = Math.min(this.width - 24, 720);
        this.h = Math.min(this.height - 24, 400);
        this.x = (this.width - this.w) / 2;
        this.y = (this.height - this.h) / 2;
        this.rows.clear();
        String[] icons = {Icons.UNDO, Icons.REDO, Icons.ADD, Icons.DOWNLOAD, Icons.COPY, Icons.UPLOAD, Icons.SAVE, Icons.CLOSE};
        String[] keys = {"undo", "redo", "duplicate", "import", "copy", "export", "save", "close"};
        Runnable[] actions = {() -> this.step(this.undo, this.redo), () -> this.step(this.redo, this.undo), this::duplicate,
            () -> this.take(this.minecraft.keyboardHandler.getClipboard()), this::copy, this::export, this::save, this::onClose};
        IconButton[] made = new IconButton[icons.length];
        for (int i = 0; i < icons.length; i++) {
            made[i] = this.addRenderableWidget(new IconButton(this.x + this.w - PAD - 20 - (icons.length - 1 - i) * 24, this.y + 12, 20, icons[i], tr(keys[i]), actions[i]));
        }
        this.undoButton = made[0];
        this.redoButton = made[1];
        this.name = this.field(this.x + PAD + 108, this.y + 18, Math.max(60, Math.min(150, this.w - 346)), "name", 32);
        this.name.setResponder(v -> {
            if (!this.filling && !v.isBlank()) {
                this.draft = this.draft.named(v.strip());
            }
        });
        for (Tab t : Tab.values()) {
            this.addRenderableWidget(new TabButton(t, this.x + PAD + 2 + t.ordinal() * 64, this.y + 44));
        }
        int mx = this.x + PAD + LEFT + 16;
        this.picker = this.addRenderableWidget(new ColorPicker(mx, this.y + 66, MIDDLE, Math.min(170, this.h - 150), this::remember, this::color));
        this.hex = this.field(mx + 38, this.picker.getY() + this.picker.getHeight() + 17, 60, "hex", 7);
        this.hex.setResponder(this::typed);
        this.open(this.tab);
        this.show(this.draft);
    }

    private EditBox field(int fx, int fy, int fw, String key, int max) {
        EditBox box = new EditBox(this.font, fx, fy, fw, 12, tr(key));
        box.setBordered(false);
        box.setMaxLength(max);
        return this.addRenderableWidget(box);
    }

    private void open(Tab t) {
        this.tab = t;
        this.picker.shown(t == Tab.COLOURS);
        this.hex.setVisible(t == Tab.COLOURS);
        this.scroll = this.scrollTarget = 0;
        if (t == Tab.PICTURE) {
            this.scan();
        }
        this.fill();
    }

    private void fill() {
        this.rows.forEach(this::removeWidget);
        this.rows.clear();
        switch (this.tab) {
            case COLOURS -> {
                for (String[] group : GROUPS) {
                    this.row(new Heading(tr("group." + group[0])));
                    for (int i = 1; i < group.length; i++) {
                        this.row(new RoleRow(group[i]));
                    }
                }
            }
            case GLASS -> {
                this.row(new Heading(tr("group.opacity")));
                this.glass("panel", Theme::glassPanel);
                this.glass("card", Theme::glassCard);
                this.glass("popup", Theme::glassPopup);
                this.glass("tooltip", Theme::glassTooltip);
                this.row(new Heading(tr("group.shape")));
                this.toggle("blur", ThemeDraft.Style::blur, (s, v) -> new ThemeDraft.Style(v, s.strength(), s.radius(), s.edge(), s.shadows(), s.grain(), s.speed()));
                this.number("strength", 0.25F, 2.0F, ThemeDraft.Style::strength, (s, v) -> new ThemeDraft.Style(s.blur(), v, s.radius(), s.edge(), s.shadows(), s.grain(), s.speed()), PERCENT);
                this.number("radius", 0.0F, 1.5F, ThemeDraft.Style::radius, (s, v) -> new ThemeDraft.Style(s.blur(), s.strength(), v, s.edge(), s.shadows(), s.grain(), s.speed()), PERCENT);
                this.toggle("edge", ThemeDraft.Style::edge, (s, v) -> new ThemeDraft.Style(s.blur(), s.strength(), s.radius(), v, s.shadows(), s.grain(), s.speed()));
                this.toggle("shadows", ThemeDraft.Style::shadows, (s, v) -> new ThemeDraft.Style(s.blur(), s.strength(), s.radius(), s.edge(), v, s.grain(), s.speed()));
                this.number("grain", 0.0F, 1.0F, ThemeDraft.Style::grain, (s, v) -> new ThemeDraft.Style(s.blur(), s.strength(), s.radius(), s.edge(), s.shadows(), v, s.speed()), PERCENT);
                this.row(new Heading(tr("group.feel")));
                this.number("speed", 0.5F, 2.0F, ThemeDraft.Style::speed, (s, v) -> new ThemeDraft.Style(s.blur(), s.strength(), s.radius(), s.edge(), s.shadows(), s.grain(), v),
                    v -> String.format(Locale.ROOT, "%.2f×", v));
                this.row(new SwitchRow(LEFT - 8, tr("font"), () -> AuroraConfig.get().general.font, v -> {
                    AuroraConfig.get().general.font = v;
                    ConfigIO.save();
                    this.minecraft.reloadResourcePacks();
                }));
            }
            case PICTURE -> {
                this.row(new ChipGrid<>(LEFT - 8, 2, tr("shade"), List.of(true, false), () -> this.dark, v -> {
                    this.dark = v;
                    if (this.used != null) {
                        this.use(this.used);
                    }
                }, v -> tr(v ? "dark" : "light")));
                for (Picture p : this.pictures) {
                    this.row(new PictureRow(p));
                }
                this.row(new FolderRow());
            }
        }
        this.place();
    }

    private void glass(String part, Function<Theme, Float> get) {
        this.row(new ValueSlider(LEFT - 8, tr("glass." + part), () -> get.apply(this.draft.theme()), v -> this.show(this.draft.withGlass(part, v)), 0.1F, 1.0F, 0.01F,
            get.apply(this.saved == null ? this.draft.theme() : this.saved.theme()), PERCENT)).onGrab(this::remember);
    }

    private void number(String key, float min, float max, Function<ThemeDraft.Style, Float> get, BiFunction<ThemeDraft.Style, Float, ThemeDraft.Style> with, DoubleFunction<String> format) {
        Consumer<Float> set = v -> this.show(this.draft.withStyle(with.apply(this.draft.style(), v)));
        this.row(new ValueSlider(LEFT - 8, tr(key), () -> get.apply(this.draft.style()), set, min, max, 0.05F, key.equals("grain") ? 0.35F : 1.0F, format)).onGrab(this::remember);
    }

    private void toggle(String key, Function<ThemeDraft.Style, Boolean> get, BiFunction<ThemeDraft.Style, Boolean, ThemeDraft.Style> with) {
        this.row(new SwitchRow(LEFT - 8, tr(key), () -> get.apply(this.draft.style()), v -> {
            this.remember();
            this.show(this.draft.withStyle(with.apply(this.draft.style(), v)));
        }));
    }

    private <T extends AbstractWidget> T row(T r) {
        this.rows.add(this.addWidget(r));
        return r;
    }

    private int listTop() {
        return this.y + 72;
    }

    private int listBottom() {
        return this.y + this.h - 12;
    }

    private int content() {
        return this.rows.stream().mapToInt(r -> r.getHeight() + 2).sum();
    }

    private void place() {
        float max = Math.max(0, this.content() - (this.listBottom() - this.listTop()));
        this.scrollTarget = Math.clamp(this.scrollTarget, 0.0F, max);
        this.scroll += (this.scrollTarget - this.scroll) * (1.0F - (float) Math.exp(-Clock.delta() * 22.0F));
        int cursor = this.listTop() - Math.round(this.scroll);
        for (AbstractWidget r : this.rows) {
            r.setX(this.x + PAD);
            r.setY(cursor);
            cursor += r.getHeight() + 2;
        }
    }

    // ---- input --------------------------------------------------------------------------------------------------

    @Override
    public java.util.Optional<GuiEventListener> getChildAt(double mx, double my) {
        return super.getChildAt(mx, my).filter(c -> !this.rows.contains(c) || my >= this.listTop() && my < this.listBottom());
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        this.scrollTarget -= (float) sy * 34.0F;
        return true;
    }

    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        super.setFocused(focused);
        if (focused instanceof AbstractWidget r && this.rows.contains(r) && this.minecraft.getLastInputType().isKeyboard()) {
            this.scrollTarget += Math.min(0, r.getY() - this.listTop()) + Math.max(0, r.getY() + r.getHeight() - this.listBottom());
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.hasControlDown() && !(this.getFocused() instanceof EditBox)) {
            if (Letters.is(event, 'z') && !event.hasShiftDown()) {
                this.step(this.undo, this.redo);
                return true;
            }
            if (Letters.is(event, 'y') || Letters.is(event, 'z')) {
                this.step(this.redo, this.undo);
                return true;
            }
        }
        if (event.hasControlDown() && Letters.is(event, 's')) {
            this.save();
            return true;
        }
        return super.keyPressed(event);
    }

    // ---- drawing ------------------------------------------------------------------------------------------------

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        this.place();
        Draw.panel(g, this.x, this.y, this.w, this.h, 16);
        Draw.text(g, Draw.styled(this.title, Draw.Type.HEADING), this.x + PAD + 2, this.y + 17, t.text());
        Widgets.field(g, this.name.getX() - 8, this.y + 12, this.name.getWidth() + 14, 20, this.name.isFocused() ? 1 : 0, true);
        Draw.fill(g, this.x + PAD, this.y + 42, LEFT - 2, 22, 8, Widgets.veil(0.06F));
        float m = this.marker.to(this.tab.ordinal(), 220.0F, Easing.EMPHASIZED_DECEL).value();
        Draw.fill(g, this.x + PAD + 2 + m * 64, this.y + 44, 62, 18, 6.5F, t.primary());
        if (this.tab == Tab.COLOURS) {
            this.drawPickerParts(g);
        }
        super.extractRenderState(g/*+mouse*/);
        g.enableScissor(this.x + PAD - 4, this.listTop() - 1, this.x + PAD + LEFT + 2, this.listBottom());
        for (AbstractWidget r : this.rows) {
            if (r.getY() < this.listBottom() && r.getY() + r.getHeight() > this.listTop()) {
                r.extractRenderState(g/*+mouse*/);
            }
        }
        g.disableScissor();
        float view = this.listBottom() - this.listTop(), total = this.content();
        if (total > view) {
            float bar = view * view / total;
            Draw.fill(g, this.x + PAD + LEFT - 2, this.listTop() + (view - bar) * this.scroll / (total - view), 2.5F, bar, 1.25F, Widgets.veil(0.25F));
        }
        int px = this.x + PAD + LEFT + 16 + (this.tab == Tab.COLOURS ? MIDDLE + 18 : 0);
        int pw = this.x + this.w - PAD - px;
        if (pw >= 170) {
            this.drawPreview(g, px, this.y + 44, pw, this.h - 58);
        }
        float told = this.notice.to(Clock.now() < this.messageUntil ? 1.0F : 0.0F, 200.0F, Easing.EFFECTS).value();
        if (told > 0.01F) {
            g.nextStratum();
            Component c = Draw.styled(this.message, Draw.Type.BODY);
            float cw = Draw.width(c) + 24;
            Draw.withAlpha(told, () -> {
                Draw.popup(g, (this.width - cw) * 0.5F, this.y + this.h - 34, cw, 20, 10);
                Draw.textCentered(g, c, this.width * 0.5F, this.y + this.h - 28, t.text());
            });
        }
    }

    private void drawPickerParts(GuiGraphicsExtractor g) {
        Theme t = Draw.theme();
        Theme edited = this.draft.theme();
        int mx = this.picker.getX();
        Draw.text(g, Draw.styled(tr("role." + this.role), Draw.Type.LABEL), mx + 1, this.y + 50, t.text());
        int fy = this.hex.getY() - 6;
        int c = edited.colors().get(this.role);
        Draw.fill(g, mx, fy, 22, 20, 6, c);
        Draw.stroke(g, mx, fy, 22, 20, 6, 0.5F, Colors.alpha(t.text(), 0.25F));
        Widgets.field(g, mx + 30, fy, 76, 20, this.hex.isFocused() ? 1 : 0, true);
        int against = switch (this.role) {
            case "on_primary" -> edited.primary();
            case "primary" -> edited.base();
            case "on_primary_container" -> edited.primaryContainer();
            case "text", "text_dim", "secondary", "tertiary", "success", "warning", "error" -> edited.base();
            default -> 0;
        };
        if (against != 0) {
            double ratio = Colors.contrast(c, against);
            boolean good = ratio >= 4.5;
            Draw.icon(g, good ? Icons.CHECK : Icons.WARNING, Draw.Type.ICON_SMALL, mx + 118, fy + 10, good ? t.success() : t.warning());
            Draw.text(g, Draw.styled(String.format(Locale.ROOT, "%.1f:1", ratio), Draw.Type.CAPTION), mx + 126, fy + 6, t.text());
            Draw.textFitted(g, Draw.styled(tr(good ? "contrast.good" : "contrast.low"), Draw.Type.CAPTION), mx + 1, fy + 28, MIDDLE, t.textDim());
        }
        if (this.role.startsWith("base")) {
            Draw.gradientV(g, mx + 114, fy, 58, 20, 6, edited.base(), edited.baseEnd());
            Draw.stroke(g, mx + 114, fy, 58, 20, 6, 0.5F, Colors.alpha(t.text(), 0.25F));
            Draw.textFitted(g, Draw.styled(tr("gradient"), Draw.Type.CAPTION), mx + 1, fy + 28, MIDDLE, t.textDim());
        }
    }

    /** The interface's own controls, so what is seen here is what the game will show. */
    private void drawPreview(GuiGraphicsExtractor g, int px, int py, int pw, int ph) {
        Theme t = Draw.theme();
        boolean flip = (long) (Clock.now() / 1.8) % 2 == 0;
        float on = this.demo.to(flip ? 1.0F : 0.0F, 320.0F, Easing.EMPHASIZED_DECEL).value();
        Draw.panel(g, px, py, pw, ph, 14);
        float x0 = px + 14, w0 = pw - 28, cy = py + 14;
        Draw.text(g, Draw.styled(tr("preview.title"), Draw.Type.HEADING), x0, cy, t.text());
        Draw.text(g, Draw.styled(tr("preview.text"), Draw.Type.BODY), x0, cy + 16, t.textDim());
        Draw.text(g, Draw.styled(tr("preview.off"), Draw.Type.CAPTION), x0, cy + 29, t.textDisabled());
        cy += 46;
        ButtonStyle.Kind[] kinds = {ButtonStyle.Kind.PRIMARY, ButtonStyle.Kind.STANDARD, ButtonStyle.Kind.DANGER};
        String[] names = {"preview.primary", "preview.standard", "preview.danger"};
        float bw = (w0 - 12) / 3;
        for (int i = 0; i < 3; i++) {
            float hover = kinds[i] == ButtonStyle.Kind.DANGER ? on : 0.0F;
            Widgets.button(g, x0 + i * (bw + 6), cy, bw, 20, kinds[i], true, hover, 0, false, 1);
            Draw.textCentered(g, Draw.styled(tr(names[i]), Draw.Type.BODY), x0 + i * (bw + 6) + bw / 2, cy + 6, Widgets.buttonText(kinds[i], true, hover));
        }
        cy += 30;
        Widgets.slider(g, x0, cy, w0 - 58, 14, 0.25F + 0.5F * on, true, 0, false, 1);
        Widgets.toggle(g, x0 + w0 - 50, cy + 1, on, true, 0);
        Widgets.checkbox(g, x0 + w0 - 14, cy, 14, true, 0, 1);
        cy += 24;
        for (int i = 0; i < 9 && (i + 1) * 20 <= w0; i++) {
            Widgets.slot(g, x0 + i * 20, cy, 20);
        }
        Widgets.slotHighlight(g, x0 + 20 + 40 * on, cy, 20, 1);
        cy += 30;
        if (cy + 40 < py + ph) {
            Draw.card(g, x0, cy, w0, 30, 8);
            Draw.fill(g, x0 + 7, cy + 7, 16, 16, 5, t.primaryContainer());
            Draw.icon(g, Icons.STAR, Draw.Type.ICON_SMALL, x0 + 15, cy + 15, t.onPrimaryContainer());
            Draw.textFitted(g, Draw.styled(tr("preview.card"), Draw.Type.LABEL), x0 + 30, cy + 5, w0 - 36, t.text());
            Draw.textFitted(g, Draw.styled(tr("preview.accent"), Draw.Type.CAPTION), x0 + 30, cy + 17, w0 - 36, t.accentText());
            cy += 40;
        }
        int[] colors = {t.success(), t.warning(), t.error(), t.secondary(), t.tertiary()};
        String[] states = {"role.success", "role.warning", "role.error", "role.secondary", "role.tertiary"};
        float sx = x0;
        for (int i = 0; i < colors.length && cy + 16 < py + ph; i++) {
            Component c = Draw.styled(tr(states[i]), Draw.Type.CAPTION);
            float cw = Draw.width(c) + 18;
            if (sx + cw > x0 + w0) {
                sx = x0;
                cy += 18;
            }
            Draw.fill(g, sx, cy, cw, 15, 7.5F, Colors.alpha(colors[i], 0.16F));
            Draw.fill(g, sx + 6, cy + 5, 5, 5, 2.5F, colors[i]);
            Draw.text(g, c, sx + 14, cy + 4, colors[i]);
            sx += cw + 5;
        }
        cy += 26;
        if (cy + 34 < py + ph) {
            Draw.popup(g, x0, cy, w0, 26, 8);
            Draw.textFitted(g, Draw.styled(tr("preview.popup"), Draw.Type.BODY), x0 + 10, cy + 9, w0 - 20, t.text());
            cy += 36;
        }
        if (cy + 26 < py + ph) {
            Widgets.field(g, x0, cy, w0, 18, on, true);
            Draw.text(g, Draw.styled(tr("preview.field"), Draw.Type.BODY), x0 + 8, cy + 5, t.textDim());
        }
    }

    // ---- life cycle ---------------------------------------------------------------------------------------------

    private boolean dirty() {
        return this.saved == null || !this.saved.toText().equals(this.draft.toText());
    }

    @Override
    public void onClose() {
        if (this.dirty() && Clock.now() > this.leaveUntil) {
            this.leaveUntil = Clock.now() + 3.0;
            this.tell("unsaved");
            return;
        }
        this.minecraft.gui.setScreen(this.parent);
    }

    @Override
    public void removed() {
        Themes.preview(null);
        // Style belongs to the settings; only a save makes it stay.
        (this.saved != null && AuroraConfig.get().theme.id.equals(this.target) && !this.target.isEmpty() ? this.saved.style() : this.before).apply();
        ConfigIO.save();
        Aurora.applyConfig();
    }

    // ---- rows ---------------------------------------------------------------------------------------------------

    private static final class Heading extends AbstractWidget {
        Heading(Component text) {
            super(0, 0, LEFT - 8, 14, text);
            this.active = false;
        }

        @Override
        protected void extractWidgetRenderState(GuiGraphicsExtractor g/*+mouse*/) {
            Draw.text(g, Draw.styled(this.getMessage(), Draw.Type.CAPTION), this.getX() + 2, this.getY() + 4, Draw.theme().textDim());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    private abstract class Row extends AbstractButton {
        private final Tween hover = new Tween(0.0F);

        Row(int height, Component label) {
            super(0, 0, LEFT - 8, height, label);
        }

        abstract boolean chosen();

        abstract void draw(GuiGraphicsExtractor g, float x, float cy, int color);

        @Override
        protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
            float over = this.hover.to(this.isHovered() ? 1.0F : 0.0F, 110.0F, Easing.EFFECTS).value();
            Theme t = Draw.theme();
            if (this.chosen()) {
                Draw.fill(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 6, Colors.alpha(t.primary(), 0.22F));
            } else if (over > 0.01F) {
                Draw.fill(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 6, Widgets.veil(0.08F * over));
            }
            if (this.isFocused() && ThemeEditorScreen.this.minecraft.getLastInputType().isKeyboard()) {
                Draw.stroke(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 6, 1, t.accentText());
            }
            this.draw(g, this.getX() + 6, this.getY() + this.getHeight() * 0.5F, this.chosen() ? t.text() : Colors.mix(t.textDim(), t.text(), 0.4F + 0.6F * over));
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }

    private final class RoleRow extends Row {
        private final String id;

        RoleRow(String id) {
            super(18, tr("role." + id));
            this.id = id;
        }

        @Override
        boolean chosen() {
            return this.id.equals(ThemeEditorScreen.this.role);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            ThemeEditorScreen.this.role = this.id;
            ThemeEditorScreen.this.hex.setFocused(false);
            ThemeEditorScreen.this.sync();
        }

        @Override
        void draw(GuiGraphicsExtractor g, float x, float cy, int color) {
            int c = ThemeEditorScreen.this.draft.theme().colors().get(this.id);
            Draw.fill(g, x, cy - 5.5F, 11, 11, 5.5F, c);
            Draw.stroke(g, x, cy - 5.5F, 11, 11, 5.5F, 0.5F, Colors.alpha(Draw.theme().text(), 0.3F));
            Draw.text(g, Draw.styled(this.getMessage(), Draw.Type.BODY), x + 18, cy - 4, color);
            Draw.textRight(g, Draw.styled(Colors.format(c), Draw.Type.CAPTION), x + this.getWidth() - 13, cy - 3.5F, Draw.theme().textDim());
        }
    }

    private final class PictureRow extends Row {
        private final Picture picture;

        PictureRow(Picture picture) {
            super(38, Component.literal(picture.name));
            this.picture = picture;
        }

        @Override
        boolean chosen() {
            return ThemeEditorScreen.this.used != null && ThemeEditorScreen.this.used.file.equals(this.picture.file);
        }

        @Override
        public void onPress(InputWithModifiers input) {
            ThemeEditorScreen.this.use(this.picture);
        }

        @Override
        void draw(GuiGraphicsExtractor g, float x, float cy, int color) {
            Theme t = Draw.theme();
            float room = this.getWidth() - 12;
            Draw.textFitted(g, Draw.styled(this.getMessage(), Draw.Type.BODY), x + 1, cy - 13, room, color);
            if (this.picture.failed) {
                Draw.text(g, Draw.styled(tr("unreadable"), Draw.Type.CAPTION), x + 1, cy + 3, t.warning());
                return;
            }
            double sum = this.picture.swatches.stream().mapToDouble(s -> Math.sqrt(s.share())).sum();
            float sx = x;
            for (PictureTheme.Swatch s : this.picture.swatches) {
                float sw = (float) (Math.sqrt(s.share()) / sum) * room;
                Draw.fill(g, sx, cy + 2, Math.max(1.0F, sw - 1.5F), 10, 3, s.color());
                sx += sw;
            }
        }
    }

    private final class FolderRow extends Row {
        FolderRow() {
            super(34, tr("wallpapers"));
        }

        @Override
        boolean chosen() {
            return false;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            ThemeEditorScreen.this.openWallpapers();
        }

        @Override
        void draw(GuiGraphicsExtractor g, float x, float cy, int color) {
            Draw.icon(g, Icons.FOLDER, Draw.Type.ICON, x + 8, cy, Draw.theme().accentText());
            Draw.text(g, Draw.styled(this.getMessage(), Draw.Type.BODY), x + 22, cy - 9, color);
            Draw.textFitted(g, Draw.styled(tr("wallpapers.desc"), Draw.Type.CAPTION), x + 22, cy + 2, this.getWidth() - 34, Draw.theme().textDim());
        }
    }

    private final class TabButton extends AbstractButton {
        private final Tab value;

        TabButton(Tab value, int x, int y) {
            super(x, y, 62, 18, tr("tab." + value.name().toLowerCase(Locale.ROOT)));
            this.value = value;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            ThemeEditorScreen.this.open(this.value);
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
            Theme t = Draw.theme();
            boolean on = ThemeEditorScreen.this.tab == this.value;
            Draw.textCentered(g, Draw.styled(this.getMessage(), Draw.Type.BODY), this.getX() + 31, this.getY() + 5, on ? t.onPrimary() : this.isHovered() ? t.text() : t.textDim());
            if (this.isFocused() && ThemeEditorScreen.this.minecraft.getLastInputType().isKeyboard()) {
                Draw.stroke(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), 6.5F, 1, t.text());
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
