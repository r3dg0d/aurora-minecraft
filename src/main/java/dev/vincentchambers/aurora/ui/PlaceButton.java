package dev.vincentchambers.aurora.ui;

import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.RecentPlaces;
import dev.vincentchambers.aurora.skin.Widgets;
import dev.vincentchambers.aurora.theme.Theme;
import java.time.Duration;
import java.time.Instant;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** A world or server on the main menu: picture, name, and when it was last played. */
public final class PlaceButton extends AbstractButton {
    public static final int HEIGHT = 30;
    private final RecentPlaces.Place place;
    private final Tween hover = new Tween(0.0F);

    public PlaceButton(int x, int y, int width, RecentPlaces.Place place) {
        super(x, y, width, HEIGHT, Component.literal(place.name()));
        this.place = place;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        this.place.open().run();
    }

    @Override
    protected void extractContents(GuiGraphicsExtractor g/*+mouse*/) {
        Theme t = Draw.theme();
        boolean keyboard = this.isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
        boolean lit = this.isHovered() || keyboard;
        float over = this.hover.to(lit ? 1.0F : 0.0F, lit ? 110.0F : 170.0F, Easing.EFFECTS).value();
        float x = this.getX(), y = this.getY(), w = this.getWidth(), h = this.getHeight();
        Draw.fill(g, x, y, w, h, 7, Widgets.veil(0.035F + 0.07F * over));
        Draw.spotlight(g, x, y, w, h, 7, 0.16F * over);
        if (keyboard) {
            Draw.stroke(g, x - 1, y - 1, w + 2, h + 2, 8, 1, t.accentText());
        }
        int size = this.getHeight() - 8;
        if (this.place.icon() != null) {
            g.blit(this.place.icon(), this.getX() + 4, this.getY() + 4, this.getX() + 4 + size, this.getY() + 4 + size, 0, 1, 0, 1);
        } else {
            Draw.fill(g, x + 4, y + 4, size, size, 4, Colors.alpha(t.primary(), 0.16F));
            Draw.icon(g, this.place.world() ? Icons.LANDSCAPE : Icons.GLOBE, Draw.Type.ICON, x + 4 + size * 0.5F, y + 4 + size * 0.5F, t.accentText());
        }
        float left = x + size + 11, room = w - size - 30;
        Draw.textFitted(g, Draw.styled(this.getMessage(), Draw.Type.LABEL), left, y + 6, room, t.text());
        Draw.textFitted(g, Draw.styled(this.detail(), Draw.Type.CAPTION), left, y + 17, room, t.textDim());
        Draw.icon(g, Icons.PLAY, Draw.Type.ICON_FILLED, x + w - 11 + 1.5F * over, y + h * 0.5F, Colors.alpha(t.accentText(), 0.25F + 0.75F * over));
    }

    private Component detail() {
        if (!this.place.world()) {
            return Component.translatable("aurora.menu.server");
        }
        long minutes = Math.max(0, Duration.between(Instant.ofEpochMilli(this.place.lastPlayed()), Instant.now()).toMinutes());
        return minutes < 2 ? Component.translatable("aurora.menu.now")
            : minutes < 60 ? Component.translatable("aurora.menu.minutes", minutes)
            : minutes < 48 * 60 ? Component.translatable("aurora.menu.hours", minutes / 60)
            : Component.translatable("aurora.menu.days", minutes / 1440);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        this.defaultButtonNarrationText(output);
    }
}
