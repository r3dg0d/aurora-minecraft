package dev.vincentchambers.aurora.settings;

import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.OwnSurface;
import dev.vincentchambers.aurora.skin.ButtonStyle;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Two-pane settings: categories left, live-applied rows right. Search looks through every category. */
public final class SettingsScreen extends Screen implements OwnSurface {
    private static final int NAV = 118;
    private static int category;

    private final @Nullable Screen parent;
    private final List<SettingsModel.Category> categories = SettingsModel.categories();
    private final List<SettingRow> rows = new ArrayList<>();
    private final Tween appear = new Tween(1.0F);
    private final Tween marker = new Tween(category);
    private EditBox search;
    private String query = "";
    private boolean dirty;
    private float scroll;
    private float scrollTarget;
    private int x;
    private int y;
    private int w;
    private int h;

    public SettingsScreen(@Nullable Screen parent) {
        super(Component.translatable("aurora.settings.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        this.w = Math.min(this.width - 24, 560);
        this.h = Math.min(this.height - 24, 340);
        this.x = (this.width - this.w) / 2;
        this.y = (this.height - this.h) / 2;
        this.search = new EditBox(this.font, this.x + 30, this.y + 41, NAV - 24, 12, Component.translatable("aurora.settings.search"));
        this.search.setBordered(false);
        this.search.setHint(Component.translatable("aurora.settings.search"));
        this.search.setValue(this.query);
        this.search.setResponder(q -> {
            this.query = q;
            this.rebuildRows();
        });
        this.addRenderableWidget(this.search);
        for (int i = 0; i < this.categories.size(); i++) {
            this.addRenderableWidget(new NavButton(i, this.x + 10, this.y + 60 + i * 23));
        }
        this.rebuildRows();
    }

    private void rebuildRows() {
        this.rows.forEach(this::removeWidget);
        this.rows.clear();
        String q = this.query.strip().toLowerCase(Locale.ROOT);
        for (int i = 0; i < this.categories.size(); i++) {
            if (q.isEmpty() && i != category) {
                continue;
            }
            for (Setting s : this.categories.get(i).settings()) {
                boolean match = q.isEmpty() || !(s instanceof Setting.Header)
                    && (SettingsModel.name(s).getString() + " " + SettingsModel.description(s).getString()).toLowerCase(Locale.ROOT).contains(q);
                if (match) {
                    this.rows.add(this.addWidget(new SettingRow(s, this.w - NAV - 34, this::changed)));
                }
            }
        }
        this.scroll = 0;
        this.scrollTarget = 0;
        this.appear.snap(0.0F);
        this.appear.to(1.0F, 200.0F, Easing.EMPHASIZED_DECEL);
        this.placeRows();
    }

    private void changed() {
        this.dirty = true;
        dev.vincentchambers.aurora.Aurora.applyConfig();
    }

    private int listTop() {
        return this.y + 38;
    }

    private int listBottom() {
        return this.y + this.h - 10;
    }

    private float contentHeight() {
        float total = 0;
        for (SettingRow r : this.rows) {
            total += r.getHeight();
        }
        return total;
    }

    private float maxScroll() {
        return Math.max(0, this.contentHeight() - (this.listBottom() - this.listTop()));
    }

    private void placeRows() {
        int cursor = this.listTop() - Math.round(this.scroll);
        for (SettingRow r : this.rows) {
            r.setX(this.x + NAV + 22);
            r.setY(cursor);
            cursor += r.getHeight();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        this.scrollTarget = Math.clamp(this.scrollTarget, 0.0F, this.maxScroll());
        this.scroll += (this.scrollTarget - this.scroll) * (1.0F - (float) Math.exp(-Clock.delta() * 22.0F));
        if (Math.abs(this.scrollTarget - this.scroll) < 0.3F) {
            this.scroll = this.scrollTarget;
        }
        this.placeRows();
        Draw.panel(g, this.x, this.y, this.w, this.h, 16);
        Draw.text(g, Draw.styled(this.title, Draw.Type.HEADING), this.x + 16, this.y + 15, t.text());
        Widgets.field(g, this.x + 10, this.y + 36, NAV, 18, this.search.isFocused() ? 1.0F : 0.0F, true);
        Draw.icon(g, Icons.SEARCH, Draw.Type.ICON_SMALL, this.x + 21, this.y + 45, t.textDim());
        float m = this.marker.to(category, 200.0F, Easing.EMPHASIZED_DECEL).value();
        if (this.query.isBlank()) {
            Draw.fill(g, this.x + 10, this.y + 60 + m * 23, NAV, 21, 7, t.primary());
        }
        String heading = this.query.isBlank() ? "aurora.category." + this.categories.get(category).id() : "aurora.settings.results";
        Draw.text(g, Draw.styled(Component.translatable(heading), Draw.Type.HEADING), this.x + NAV + 25, this.y + 15, t.text());
        super.extractRenderState(g/*+mouse*/);

        int left = this.x + NAV + 20;
        g.enableScissor(left, this.listTop(), this.x + this.w - 6, this.listBottom());
        float a = this.appear.value();
        g.pose().pushMatrix();
        g.pose().translate(0, dev.vincentchambers.aurora.core.Motion.spatial() ? (1 - a) * 5 : 0);
        Draw.withAlpha(a, () -> {
            for (SettingRow r : this.rows) {
                if (r.getY() < this.listBottom() && r.getY() + r.getHeight() > this.listTop()) {
                    r.extractRenderState(g/*+mouse*/);
                }
            }
        });
        g.pose().popMatrix();
        g.disableScissor();
        if (this.rows.isEmpty()) {
            Draw.textCentered(g, Draw.styled(Component.translatable("aurora.settings.nothing"), Draw.Type.BODY), (left + this.x + this.w) * 0.5F, this.y + this.h * 0.5F, t.textDim());
        }
        float max = this.maxScroll();
        if (max > 0) {
            float view = this.listBottom() - this.listTop();
            float bar = Math.max(16, view * view / (view + max));
            Draw.fill(g, this.x + this.w - 7, this.listTop() + (view - bar) * this.scroll / max, 2.5F, bar, 1.25F, Widgets.veil(0.28F));
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        this.scrollTarget = Math.clamp(this.scrollTarget - (float) sy * 34.0F, 0.0F, this.maxScroll());
        return true;
    }

    /** Rows scrolled out of view must not catch clicks meant for what covers them. */
    @Override
    public java.util.Optional<GuiEventListener> getChildAt(double mx, double my) {
        return super.getChildAt(mx, my).filter(c -> !(c instanceof SettingRow) || my >= this.listTop() && my < this.listBottom());
    }

    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        super.setFocused(focused);
        if (focused instanceof SettingRow r && this.minecraft.getLastInputType().isKeyboard()) {
            if (r.getY() < this.listTop()) {
                this.scrollTarget -= this.listTop() - r.getY();
            } else if (r.getY() + r.getHeight() > this.listBottom()) {
                this.scrollTarget += r.getY() + r.getHeight() - this.listBottom();
            }
        }
    }

    @Override
    public void removed() {
        if (this.dirty) {
            this.dirty = false;
            SettingsModel.commit();
        }
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    private final class NavButton extends AbstractButton {
        private final int index;
        private final Tween hover = new Tween(0.0F);

        NavButton(int index, int x, int y) {
            super(x, y, NAV, 21, Component.translatable("aurora.category." + SettingsScreen.this.categories.get(index).id()));
            this.index = index;
        }

        @Override
        public void onPress(InputWithModifiers input) {
            category = this.index;
            if (!SettingsScreen.this.query.isEmpty()) {
                SettingsScreen.this.search.setValue("");
            } else {
                SettingsScreen.this.rebuildRows();
            }
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
            Theme t = Draw.theme();
            boolean selected = this.index == category && SettingsScreen.this.query.isBlank();
            float over = this.hover.to(this.isHovered() ? 1.0F : 0.0F, 110.0F, Easing.EFFECTS).value();
            if (!selected) {
                Widgets.button(g, this.getX(), this.getY(), this.getWidth(), this.getHeight(), ButtonStyle.Kind.QUIET, true, over, 0, false, 1.0F);
            }
            if (this.isFocused() && SettingsScreen.this.minecraft.getLastInputType().isKeyboard()) {
                Draw.stroke(g, this.getX() - 1, this.getY() - 1, this.getWidth() + 2, this.getHeight() + 2, 8, 1, t.accentText());
            }
            int c = selected ? t.onPrimary() : Widgets.buttonText(ButtonStyle.Kind.QUIET, true, over);
            Draw.icon(g, SettingsScreen.this.categories.get(this.index).icon(), selected ? Draw.Type.ICON_FILLED : Draw.Type.ICON, this.getX() + 13, this.getY() + 10.5F, c);
            Draw.text(g, Draw.styled(this.getMessage(), Draw.Type.LABEL), this.getX() + 25, this.getY() + 6.5F, c);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            this.defaultButtonNarrationText(output);
        }
    }
}
