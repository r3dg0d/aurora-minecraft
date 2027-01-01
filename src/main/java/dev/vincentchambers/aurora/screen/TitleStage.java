package dev.vincentchambers.aurora.screen;

import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Spring;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.skin.ButtonStyle;
import dev.vincentchambers.aurora.skin.MenuLooks;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import dev.vincentchambers.aurora.ui.PlaceButton;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;

/**
 * Arranges and dresses the main menu. Every button is the game's own or another mod's; layouts only decide where each
 * one stands. Content keeps to a comfortable frame in the middle of very wide windows.
 */
public final class TitleStage {
    private static final int COLUMN = 176;
    private static final int FRAME = 760;

    private final Screen screen;
    private final Consumer<AbstractWidget> add;
    private final List<AbstractWidget> flow = new ArrayList<>();
    private final List<PlaceButton> places = new ArrayList<>();
    private final Tween recentIn = new Tween(0.0F);
    private final Tween arrive = new Tween(0.0F);
    private final Spring markerY = new Spring(0.0F, 620.0F, 0.86F);
    private final Spring markerX = new Spring(0.0F, 620.0F, 0.86F);
    private final Tween markerIn = new Tween(0.0F);
    private @Nullable AbstractWidget marked;
    private @Nullable Supplier<PlayerSkin> skin;
    private boolean arranged;
    private String layout = "aurora";
    private int x;
    private int y;
    private int w;
    private int h;
    private int recentX;
    private int recentY;
    private int recentW;
    private int recentH;
    private int frameLeft;
    private int frameRight;

    public TitleStage(Screen screen, Consumer<AbstractWidget> add) {
        this.screen = screen;
        this.add = add;
        this.arrive.to(1.0F, 900.0F, Easing.EMPHASIZED_DECEL);
        if (AuroraConfig.get().menu.recent) {
            RecentPlaces.refresh(Minecraft.getInstance());
        }
    }

    /** Laid out on first draw rather than in init, so buttons added by other mods after init are included. */
    private void arrange() {
        this.arranged = true;
        this.layout = AuroraConfig.get().menu.layout;
        int width = this.screen.width, height = this.screen.height;
        int margin = Math.max(14, Math.min(width / 16, 60));
        int frame = Math.min(width - margin * 2, Math.max(FRAME, width * 3 / 5));
        this.frameLeft = (width - frame) / 2;
        this.frameRight = this.frameLeft + frame;
        for (GuiEventListener child : this.screen.children()) {
            if (child instanceof PlainTextButton credits) {
                credits.setX(width - credits.getWidth() - 8);
                credits.setY(height - 14);
            } else if (child instanceof AbstractButton button && !(child instanceof PlaceButton)) {
                this.flow.add(button);
            }
        }
        switch (this.layout) {
            case "minimal" -> this.minimal(height);
            case "cinematic" -> this.cinematic(width, height);
            case "classic" -> this.classic(width, height);
            case "desktop" -> this.desktop(width, height);
            default -> this.standard(height);
        }
    }

    private void column(int left, int inner, int top, int limit) {
        this.w = inner;
        this.h = MenuFlow.arrange(this.flow, left, 0, inner, true);
        this.x = left;
        this.y = Math.min(top - this.h / 2, limit - this.h);
        this.flow.forEach(b -> b.setY(b.getY() + this.y));
    }

    private void standard(int height) {
        this.column(this.frameLeft + 10, COLUMN, height / 2 + 34, height - 30);
        this.y = Math.max(this.y, 72);
        int shift = this.y - this.flow.stream().mapToInt(AbstractWidget::getY).min().orElse(this.y);
        this.flow.forEach(b -> b.setY(b.getY() + shift));
    }

    private void minimal(int height) {
        this.column(this.frameLeft + 8, 172, height, height - 34);
        for (AbstractWidget b : this.flow) {
            MenuLooks.Look look = MenuLooks.of(MenuFlow.key(b.getMessage()));
            if (b.getWidth() > 60) {
                ButtonStyle.apply(b, look == null ? null : look.icon(), ButtonStyle.Kind.QUIET, true);
            }
        }
    }

    private void classic(int width, int height) {
        this.column(width / 2 - 100, 200, height / 2 + 36, height - 30);
    }

    /** One bar of choices along the bottom; the picture keeps the rest. */
    private void cinematic(int width, int height) {
        int gap = 4, limit = Math.min(this.frameRight - this.frameLeft, 640);
        List<AbstractWidget> icons = this.flow.stream().filter(b -> b.getWidth() <= 30).toList();
        int total = -gap;
        for (AbstractWidget b : this.flow) {
            MenuLooks.Look look = MenuLooks.of(MenuFlow.key(b.getMessage()));
            boolean icon = icons.contains(b);
            if (!icon) {
                ButtonStyle.apply(b, look == null ? null : look.icon(), look == null || look.kind() != ButtonStyle.Kind.PRIMARY ? ButtonStyle.Kind.QUIET : look.kind(), look != null);
            }
            b.setWidth(icon ? 24 : Math.round(Draw.width(Draw.styled(b.getMessage(), Draw.Type.LABEL))) + (look == null ? 18 : 36));
            b.setHeight(24);
            total += b.getWidth() + gap;
        }
        if (total > limit) { // too many for words: known ones become icons, the rest keep their names
            total = this.toIcons(24, gap, true);
        }
        this.row(width, height - 58, gap, total, 24);
    }

    /** Icons in a dock, a bar along the top. */
    private void desktop(int width, int height) {
        int total = this.toIcons(30, 5, false);
        this.row(width, height - 48, 5, total, 30);
    }

    private int toIcons(int size, int gap, boolean keepPrimary) {
        int total = -gap;
        for (AbstractWidget b : this.flow) {
            MenuLooks.Look look = MenuLooks.of(MenuFlow.key(b.getMessage()));
            boolean own = b.getWidth() <= 30;
            if (keepPrimary && look != null && look.kind() == ButtonStyle.Kind.PRIMARY) {
                total += b.getWidth() + gap;
                continue;
            }
            if (!own) {
                ButtonStyle.applyIcon(b, look == null ? Icons.EXTENSION : look.icon(), look != null && look.kind() == ButtonStyle.Kind.PRIMARY ? ButtonStyle.Kind.PRIMARY : ButtonStyle.Kind.QUIET);
                b.setTooltip(Tooltip.create(b.getMessage()));
            }
            b.setWidth(size);
            b.setHeight(size);
            total += size + gap;
        }
        return total;
    }

    private void row(int width, int top, int gap, int total, int height) {
        this.x = (width - total) / 2;
        this.y = top;
        this.w = total;
        this.h = height;
        int cursor = this.x;
        for (AbstractWidget b : this.flow) {
            b.setX(cursor);
            b.setY(top);
            cursor += b.getWidth() + gap;
        }
    }

    private void placeRecent() {
        if (!AuroraConfig.get().menu.recent || this.layout.equals("minimal") || !this.places.isEmpty() || this.recentH > 0) {
            return;
        }
        int width = this.screen.width, height = this.screen.height;
        this.recentW = Math.min(190, width - this.x - this.w - 60);
        boolean side = !this.layout.equals("cinematic") && !this.layout.equals("desktop");
        int right = this.frameRight - 10;
        if (!side) {
            this.recentW = 190;
        } else if (this.recentW < 140 || this.layout.equals("classic") && right - this.recentW < this.x + this.w + 30) {
            return;
        }
        int floor = side ? height - 34 : this.y - 22, room = floor - 96;
        int most = Math.clamp(room / (PlaceButton.HEIGHT + 4), 0, 5);
        int servers = Math.min(2, Math.max(0, most - 1));
        List<RecentPlaces.Place> list = RecentPlaces.places(Minecraft.getInstance(), this.screen, Math.max(1, Math.min(3, most - servers)), servers);
        if (most == 0 || list.isEmpty()) {
            return;
        }
        this.recentH = 20 + list.size() * (PlaceButton.HEIGHT + 4) - 4;
        this.recentX = right - this.recentW;
        this.recentY = floor - this.recentH;
        int cursor = this.recentY + 20;
        for (RecentPlaces.Place p : list) {
            PlaceButton b = new PlaceButton(this.recentX, cursor, this.recentW, p);
            this.places.add(b);
            this.add.accept(b);
            cursor += PlaceButton.HEIGHT + 4;
        }
        this.recentIn.to(1.0F, 420.0F, Easing.EMPHASIZED_DECEL);
    }

    private static int ink() {
        return Draw.theme().dark() ? Draw.theme().text() : 0xFFFFFFFF;
    }

    /** Everything beneath the buttons. */
    public void draw(GuiGraphicsExtractor g, String version) {
        if (!this.arranged) {
            this.arrange();
        }
        if (!Transitions.extractingLeaving() && RecentPlaces.arrived() || this.recentIn.target() == 0.0F && !AuroraConfig.get().menu.recent) {
            this.placeRecent();
        }
        Theme t = Draw.theme();
        int width = this.screen.width, height = this.screen.height;
        int soft = Colors.alpha(ink(), 0.74F);
        float in = this.arrive.value(), slide = Motion.spatial() ? (1.0F - in) * 10.0F : 0.0F;
        // Quiet edges keep small print readable over snow and bright skies.
        Draw.gradientV(g, 0, height - 46, width, 46, 0, 0x00000000, 0x90000000);
        if (!this.layout.equals("desktop")) {
            Draw.gradientV(g, 0, 0, width, 70, 0, 0x66000000, 0x00000000);
        }
        switch (this.layout) {
            case "minimal" -> {
                Draw.gradientH(g, 0, 0, Math.min(width * 0.5F, 420), height, 0, Colors.alpha(t.base(), 0.55F), Colors.alpha(t.base(), 0.0F));
                this.brand(g, this.x, this.y - 48 - slide, false);
                this.clock(g, this.frameRight, 24, soft, false);
            }
            case "cinematic" -> {
                Draw.gradientV(g, 0, height - 150, width, 150, 0, Colors.alpha(t.base(), 0.0F), Colors.alpha(t.base(), 0.62F));
                this.brand(g, width * 0.5F, Math.max(26, height * 0.20F) - slide, true);
                Draw.panel(g, this.x - 7, this.y - 7, this.w + 14, this.h + 14, 14);
            }
            case "classic" -> {
                this.brand(g, width * 0.5F, this.y - 62 - slide, true);
                Draw.panel(g, this.x - 10, this.y - 10, this.w + 20, this.h + 20, 14);
            }
            case "desktop" -> {
                Draw.glass(g, 0, 0, width, 20, 0, t.base(), t.glassCard());
                this.profile(g, 8, 2, false);
                LocalDateTime now = LocalDateTime.now();
                Draw.textCentered(g, Draw.styled(time(now) + "   " + now.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())), Draw.Type.LABEL), width * 0.5F, 6, t.text());
                Draw.textRight(g, Draw.styled(version, Draw.Type.CAPTION), width - 10, 6.5F, t.textDim());
                this.brand(g, this.frameLeft + 6, 44 - slide, false);
                Draw.panel(g, this.x - 7, this.y - 7, this.w + 14, this.h + 14, 16);
            }
            default -> {
                this.brand(g, this.x, this.y - 58 - slide, false);
                Draw.panel(g, this.x - 10, this.y - 10, this.w + 20, this.h + 20, 14);
                this.clock(g, this.frameRight - 10, 30, soft, true);
                this.profile(g, 8, 6, true);
            }
        }
        if (!this.layout.equals("desktop")) {
            Draw.text(g, version, Draw.Type.CAPTION, 8, height - 14, soft);
        }
        if (!this.places.isEmpty()) {
            float a = this.recentIn.value();
            Draw.withAlpha(a, () -> {
                Draw.panel(g, this.recentX - 8, this.recentY - 8, this.recentW + 16, this.recentH + 16, 14);
                Draw.text(g, Draw.styled(Component.translatable("aurora.menu.continue"), Draw.Type.LABEL), this.recentX + 3, this.recentY + 2, t.text());
            });
            this.places.forEach(b -> b.setAlpha(a));
        }
        this.marker(g, t);
    }

    /** A slim light that glides to whichever button the player is considering. */
    private void marker(GuiGraphicsExtractor g, Theme t) {
        AbstractWidget target = null;
        for (AbstractWidget b : this.flow) {
            if (b.isHovered() || b.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard()) {
                target = b;
            }
        }
        if (target != null) {
            if (this.marked == null || this.markerIn.value() < 0.05F) {
                this.markerX.snap(target.getX());
                this.markerY.snap(target.getY());
            }
            this.marked = target;
        }
        float a = this.markerIn.to(target != null ? 1.0F : 0.0F, target != null ? 120.0F : 220.0F, Easing.EFFECTS).value();
        if (this.marked == null || a < 0.01F) {
            return;
        }
        float mx = this.markerX.to(this.marked.getX()).value(), my = this.markerY.to(this.marked.getY()).value();
        boolean row = this.layout.equals("cinematic") || this.layout.equals("desktop");
        int color = Colors.alpha(t.accentText(), a);
        if (row) {
            float bar = Math.min(18, this.marked.getWidth() * 0.5F);
            Draw.fill(g, mx + (this.marked.getWidth() - bar) * 0.5F, this.y + this.h + 2.5F, bar, 2, 1, color);
        } else {
            Draw.fill(g, mx - 6.5F, my + this.marked.getHeight() * 0.5F - 6, 2, 12, 1, color);
        }
    }

    private void brand(GuiGraphicsExtractor g, float left, float top, boolean centred) {
        Theme t = Draw.theme();
        float energy = 0.55F + 0.45F * this.markerIn.value();
        Component name = Draw.styled("Minecraft", Draw.Type.DISPLAY);
        float wide = Draw.width(name), start = centred ? left - wide * 0.5F : left + 1;
        Draw.withAlpha(this.arrive.value(), () -> {
            Draw.text(g, name, start, top + 12, ink());
            Draw.ribbon(g, start - 14, top - 17, wide + 28, 34, energy, Colors.mix(t.tertiary(), 0xFFFFFFFF, 0.15F), Colors.mix(t.primary(), 0xFFFFFFFF, 0.1F));
        });
    }

    private static String time(LocalDateTime now) {
        return now.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(Locale.getDefault()));
    }

    private void clock(GuiGraphicsExtractor g, float right, float top, int soft, boolean large) {
        if (!AuroraConfig.get().menu.clock || this.screen.width < 420) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        // The moon and bright curtains pass behind the clock.
        float shadeW = large ? 104 : 84;
        Draw.shadow(g, right - shadeW, top + 2, shadeW, large ? 32 : 20, 12, 22, 0.55F);
        Draw.textRight(g, Draw.styled(time(now), large ? Draw.Type.DISPLAY : Draw.Type.HEADING), right, top, ink());
        Draw.textRight(g, Draw.styled(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())), Draw.Type.LABEL), right - 1, top + (large ? 26 : 14), soft);
    }

    private void profile(GuiGraphicsExtractor g, int left, int top, boolean pill) {
        Minecraft mc = Minecraft.getInstance();
        Theme t = Draw.theme();
        if (this.skin == null) {
            this.skin = mc.getSkinManager().createLookup(mc.getGameProfile(), false);
        }
        Component name = Draw.styled(mc.getUser().getName(), Draw.Type.LABEL);
        if (pill) {
            Draw.glass(g, left, top, Draw.width(name) + 32, 20, 10, t.base(), t.glassCard());
            Draw.outline(g, left, top, Draw.width(name) + 32, 20, 10);
        }
        int size = 12, fx = left + (pill ? 6 : 0), fy = top + (pill ? 4 : 2);
        PlayerFaceExtractor.extractRenderState(g, this.skin.get(), fx, fy, size);
        Draw.text(g, name, fx + size + 6, top + (pill ? 6 : 4), pill ? t.text() : t.text());
    }

}
