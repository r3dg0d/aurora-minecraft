package dev.vincentchambers.aurora.hud;

import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.config.ConfigIO;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.OwnSurface;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.IconButton;
import dev.vincentchambers.aurora.ui.Icons;
import dev.vincentchambers.aurora.ui.Pointer;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Drag, scale, fade and hide HUD elements over the live game. Positions are kept as offsets from each element's own anchor. */
public final class HudEditorScreen extends Screen implements OwnSurface {
    private static final float SNAP = 4.0F;
    private static final int BAR = 28;

    private final @Nullable Screen parent;
    private final Deque<Map<String, AuroraConfig.Placement>> undo = new ArrayDeque<>();
    private final Deque<Map<String, AuroraConfig.Placement>> redo = new ArrayDeque<>();
    private @Nullable String selected;
    private boolean dragging;
    private boolean moved;
    private float grabX;
    private float grabY;
    private float guideX = Float.NaN;
    private float guideY = Float.NaN;

    public HudEditorScreen(@Nullable Screen parent) {
        super(Component.translatable("aurora.hud_editor.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        String[] icons = {Icons.UNDO, Icons.REDO, Icons.REMOVE, Icons.ADD, Icons.LAYERS, Icons.VISIBLE, Icons.RESET, Icons.DELETE, Icons.GRID, Icons.CHECK};
        String[] names = {"undo", "redo", "smaller", "larger", "opacity", "visible", "reset", "reset_all", "arrange", "done"};
        Runnable[] actions = {this::undo, this::redo, () -> this.scale(-0.1F), () -> this.scale(0.1F), this::cycleOpacity, this::toggleVisible,
            this::resetSelected, this::resetAll, this::arrange, this::onClose};
        int x = this.width / 2 - (icons.length * 24 - 4) / 2;
        for (int i = 0; i < icons.length; i++) {
            this.addRenderableWidget(new IconButton(x + i * 24, 14, 20, icons[i], Component.translatable("aurora.hud_editor." + names[i]), actions[i]));
        }
    }

    private static Map<String, AuroraConfig.Placement> layout() {
        return AuroraConfig.get().hud.layout;
    }

    private static Map<String, AuroraConfig.Placement> snapshot() {
        Map<String, AuroraConfig.Placement> copy = new LinkedHashMap<>();
        layout().forEach((k, v) -> copy.put(k, v.copy()));
        return copy;
    }

    private void remember() {
        this.undo.push(snapshot());
        if (this.undo.size() > 64) {
            this.undo.removeLast();
        }
        this.redo.clear();
    }

    private void undo() {
        this.swap(this.undo, this.redo);
    }

    private void redo() {
        this.swap(this.redo, this.undo);
    }

    private void swap(Deque<Map<String, AuroraConfig.Placement>> from, Deque<Map<String, AuroraConfig.Placement>> to) {
        if (!from.isEmpty()) {
            to.push(snapshot());
            layout().clear();
            layout().putAll(from.pop());
        }
    }

    private AuroraConfig.Placement edit(String id) {
        return layout().computeIfAbsent(id, k -> {
            AuroraConfig.Placement p = new AuroraConfig.Placement();
            p.visible = !HudWidgets.isWidget(id);
            return p;
        });
    }

    private void change(java.util.function.Consumer<AuroraConfig.Placement> edit) {
        if (this.selected != null) {
            this.remember();
            edit.accept(this.edit(this.selected));
        }
    }

    private void scale(float by) {
        this.change(p -> p.scale = Math.clamp(Math.round((p.scale + by) * 20.0F) / 20.0F, 0.5F, 2.0F));
    }

    private void cycleOpacity() {
        this.change(p -> p.opacity = p.opacity <= 0.3F ? 1.0F : Math.round((p.opacity - 0.25F) * 4.0F) / 4.0F);
    }

    private void toggleVisible() {
        this.change(p -> p.visible = !p.visible);
    }

    private void resetSelected() {
        if (this.selected != null) {
            this.remember();
            layout().remove(this.selected);
        }
    }

    private void resetAll() {
        this.remember();
        layout().clear();
    }

    private static final String[] ARRANGEMENTS = {"standard", "compact", "corner", "spread"};
    private int arrangement;
    private double arrangedAt = -10.0;

    /** Steps through ready-made arrangements of the main group. Information pills stay where they are; undo works as usual. */
    private void arrange() {
        this.remember();
        this.arrangement = (this.arrangement + 1) % ARRANGEMENTS.length;
        this.arrangedAt = Clock.now();
        String kind = ARRANGEMENTS[this.arrangement];
        List<String> group = List.of("hotbar", "experience", "health", "food", "armor", "air");
        group.forEach(layout()::remove);
        HudLayout.Bounds bar = HudLayout.known().get("hotbar");
        if (kind.equals("standard") || bar == null) {
            return;
        }
        float cx = bar.x() + bar.w() * 0.5F, floor = bar.y() + bar.h();
        for (String id : group) {
            HudLayout.Bounds b = HudLayout.known().get(id);
            if (b == null) {
                continue;
            }
            AuroraConfig.Placement p = this.edit(id);
            switch (kind) {
                case "compact" -> {
                    p.scale = 0.8F;
                    p.x = (cx + (b.x() - cx) * 0.8F) - b.x();
                    p.y = (floor + (b.y() - floor) * 0.8F) - b.y();
                }
                case "corner" -> p.x = 8.0F - bar.x();
                default -> {
                    boolean left = id.equals("health") || id.equals("armor"), right = id.equals("food") || id.equals("air");
                    p.x = left ? 8.0F - b.x() : right ? this.width - 8.0F - b.w() - b.x() : 0.0F;
                    p.y = left || right ? this.height - 8.0F - b.h() - (id.equals("armor") || id.equals("air") ? 12.0F : 0.0F) - b.y() : 0.0F;
                }
            }
        }
    }

    private static HudLayout.Bounds placed(String id) {
        HudLayout.Bounds b = HudLayout.known().get(id);
        AuroraConfig.Placement p = HudLayout.placement(id);
        return new HudLayout.Bounds(b.x() + p.x, b.y() + p.y, b.w() * p.scale, b.h() * p.scale);
    }

    private static boolean shown(String id) {
        AuroraConfig.Placement p = layout().get(id);
        return p == null ? !HudWidgets.isWidget(id) : p.visible;
    }

    private @Nullable String at(double mx, double my) {
        String best = null;
        float area = Float.MAX_VALUE;
        for (String id : HudLayout.known().keySet()) {
            HudLayout.Bounds b = placed(id);
            if (mx >= b.x() - 2 && my >= b.y() - 2 && mx < b.x() + b.w() + 2 && my < b.y() + b.h() + 2 && b.w() * b.h() < area) {
                best = id;
                area = b.w() * b.h();
            }
        }
        return best;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        this.selected = this.at(event.x(), event.y());
        if (this.selected != null) {
            HudLayout.Bounds b = placed(this.selected);
            this.grabX = (float) event.x() - b.x();
            this.grabY = (float) event.y() - b.y();
            this.dragging = true;
            this.moved = false;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (!this.dragging || this.selected == null) {
            return super.mouseDragged(event, dx, dy);
        }
        if (!this.moved) {
            this.remember();
            this.moved = true;
        }
        HudLayout.Bounds home = HudLayout.known().get(this.selected);
        HudLayout.Bounds now = placed(this.selected);
        float x = this.snapX((float) event.x() - this.grabX, now.w(), event.hasAltDown());
        float y = this.snapY((float) event.y() - this.grabY, now.h(), event.hasAltDown());
        AuroraConfig.Placement p = this.edit(this.selected);
        p.x = Math.clamp(x, 0.0F, Math.max(0.0F, this.width - now.w())) - home.x();
        p.y = Math.clamp(y, 0.0F, Math.max(0.0F, this.height - now.h())) - home.y();
        return true;
    }

    private float snapX(float x, float w, boolean free) {
        this.guideX = Float.NaN;
        return free ? x : this.snap(x, w, this.width, true);
    }

    private float snapY(float y, float h, boolean free) {
        this.guideY = Float.NaN;
        return free ? y : this.snap(y, h, this.height, false);
    }

    /** Screen edges and centre first, then the edges of other elements. */
    private float snap(float at, float size, float room, boolean horizontal) {
        float best = SNAP;
        float result = at;
        float guide = Float.NaN;
        List<Float> lines = new ArrayList<>(List.of(6.0F, room * 0.5F, room - 6.0F));
        for (String id : HudLayout.known().keySet()) {
            if (!id.equals(this.selected) && shown(id)) {
                HudLayout.Bounds b = placed(id);
                lines.add(horizontal ? b.x() : b.y());
                lines.add(horizontal ? b.x() + b.w() : b.y() + b.h());
            }
        }
        for (float line : lines) {
            for (float anchor : new float[] {0.0F, 0.5F, 1.0F}) {
                float d = Math.abs(at + size * anchor - line);
                if (d < best) {
                    best = d;
                    result = line - size * anchor;
                    guide = line;
                }
            }
        }
        if (horizontal) {
            this.guideX = guide;
        } else {
            this.guideY = guide;
        }
        return result;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.dragging = false;
        this.guideX = Float.NaN;
        this.guideY = Float.NaN;
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        String under = this.at(mx, my);
        if (under != null) {
            this.selected = under;
            this.scale(sy > 0 ? 0.05F : -0.05F);
        }
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.selected != null && !(this.getFocused() instanceof IconButton)) {
            float step = event.hasShiftDown() ? 10.0F : 1.0F;
            float dx = event.isLeft() ? -step : event.isRight() ? step : 0.0F;
            float dy = event.isUp() ? -step : event.isDown() ? step : 0.0F;
            if (dx != 0.0F || dy != 0.0F) {
                this.change(p -> {
                    p.x += dx;
                    p.y += dy;
                });
                return true;
            }
        }
        if (event.hasControlDown() && isZ(event)) {
            if (event.hasShiftDown()) {
                this.redo();
            } else {
                this.undo();
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g/*+mouse*/) {
        // The live world and HUD stay in full view.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        HudWidgets.draw(g, this.minecraft, true);
        String hovered = this.dragging ? this.selected : this.at(Pointer.x(), Pointer.y());
        for (String id : HudLayout.known().keySet()) {
            HudLayout.Bounds b = placed(id);
            boolean on = id.equals(this.selected);
            boolean visible = shown(id);
            int c = on ? t.accentText() : Colors.alpha(t.text(), id.equals(hovered) ? 0.65F : visible ? 0.28F : 0.14F);
            if (on) {
                Draw.fill(g, b.x() - 2, b.y() - 2, b.w() + 4, b.h() + 4, 4, Colors.alpha(t.primary(), 0.12F));
            }
            Draw.stroke(g, b.x() - 2, b.y() - 2, b.w() + 4, b.h() + 4, 4, on ? 1.0F : 0.5F, c);
            if (!visible) {
                Draw.icon(g, Icons.HIDDEN, Draw.Type.ICON_SMALL, b.x() + b.w() + 7, b.y() + b.h() * 0.5F, t.textDim());
            }
        }
        if (!Float.isNaN(this.guideX)) {
            Draw.fill(g, this.guideX - 0.25F, 0, 0.5F, this.height, 0, t.accentText());
        }
        if (!Float.isNaN(this.guideY)) {
            Draw.fill(g, 0, this.guideY - 0.25F, this.width, 0.5F, 0, t.accentText());
        }
        g.nextStratum();
        float w = 10 * 24 + 12;
        Draw.panel(g, (this.width - w) * 0.5F, 8, w, BAR + 20, 12);
        Component label = Draw.styled(Clock.now() - this.arrangedAt < 2.0 ? Component.translatable("aurora.hud_editor.arrange." + ARRANGEMENTS[this.arrangement])
            : this.selected == null ? Component.translatable("aurora.hud_editor.hint") : this.describe(this.selected), Draw.Type.CAPTION);
        Draw.textCentered(g, label, this.width * 0.5F, 41, t.textDim());
        super.extractRenderState(g/*+mouse*/);
    }

    private static boolean isZ(KeyEvent event) {
        //#if MC >= 26.3
        return event.keycode() == 'z';
        //#else
        //$$ return event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_Z;
        //#endif
    }

    private Component describe(String id) {
        AuroraConfig.Placement p = HudLayout.placement(id);
        return Component.literal(HudWidgets.name(id) + "  ·  " + Math.round(p.scale * 100) + "%  ·  " + Math.round(p.opacity * 100) + "%");
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        ConfigIO.save();
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }
}
