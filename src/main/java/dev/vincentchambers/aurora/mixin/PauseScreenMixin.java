package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.photo.PhotoScreen;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.MenuFlow;
import dev.vincentchambers.aurora.settings.SettingsScreen;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.IconButton;
import dev.vincentchambers.aurora.ui.Icons;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PauseScreen.class)
abstract class PauseScreenMixin extends Screen {
    @Shadow
    @Final
    private boolean showPauseMenu;
    @Unique
    private static final int aurora$WIDTH = 212;
    @Unique
    private static final int aurora$HEADER = 36;
    @Unique
    private int aurora$x;
    @Unique
    private int aurora$y;
    @Unique
    private int aurora$h;
    @Unique
    private boolean aurora$laidOut;

    PauseScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private boolean aurora$on() {
        return this.showPauseMenu && Aurora.enabled() && AuroraConfig.get().menu.customPause;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void aurora$init(CallbackInfo ci) {
        this.aurora$laidOut = false;
        if (this.aurora$on()) {
            List.copyOf(this.children()).stream().filter(StringWidget.class::isInstance).forEach(this::removeWidget);
            this.addRenderableWidget(new IconButton(0, 0, 20, Icons.PALETTE, Component.translatable("aurora.settings.title"),
                () -> this.minecraft.gui.setScreen(new SettingsScreen(this))));
            this.addRenderableWidget(new IconButton(0, 0, 20, Icons.CAMERA, Component.translatable("aurora.photo.title"),
                () -> this.minecraft.gui.setScreen(new PhotoScreen(this))));
        }
    }

    @Unique
    private void aurora$layout() {
        List<AbstractWidget> flow = new ArrayList<>();
        for (GuiEventListener child : this.children()) {
            if (child instanceof AbstractButton button) {
                flow.add(button);
            }
        }
        this.aurora$x = (this.width - aurora$WIDTH) / 2;
        int body = MenuFlow.arrange(flow, this.aurora$x, 0, aurora$WIDTH, false);
        this.aurora$h = body + aurora$HEADER;
        this.aurora$y = Math.max(14, (this.height - this.aurora$h) / 2);
        for (AbstractWidget w : flow) {
            w.setY(w.getY() + this.aurora$y + aurora$HEADER);
        }
        this.aurora$laidOut = true;
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void aurora$draw(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (!this.aurora$on()) {
            return;
        }
        if (!this.aurora$laidOut) {
            this.aurora$layout();
        }
        Theme t = Draw.theme();
        int x = this.aurora$x;
        int y = this.aurora$y;
        Draw.panel(g, x - 12, y - 12, aurora$WIDTH + 24, this.aurora$h + 24, 16);
        Draw.text(g, this.aurora$place(), Draw.Type.HEADING, x + 1, y + 1, t.text());
        Draw.text(g, this.aurora$detail(), Draw.Type.CAPTION, x + 1, y + 15, t.textDim());
        if (this.minecraft.level != null) {
            long day = this.minecraft.level.getDefaultClockTime();
            int minutes = (int) ((day % 24000L + 6000L) % 24000L * 60L / 1000L);
            Component clock = Draw.styled(String.format("%02d:%02d", minutes / 60, minutes % 60), Draw.Type.HEADING);
            Draw.textRight(g, clock, x + aurora$WIDTH - 1, y + 1, t.text());
            Draw.textRight(g, Draw.styled(Component.translatable("aurora.pause.day", day / 24000L + 1), Draw.Type.CAPTION), x + aurora$WIDTH - 1, y + 15, t.textDim());
        }
    }

    /** World name in single player. Servers show their list name only; addresses never appear on screen. */
    @Unique
    private String aurora$place() {
        if (this.minecraft.getSingleplayerServer() != null) {
            return this.minecraft.getSingleplayerServer().getWorldData().getLevelName();
        }
        ServerData server = this.minecraft.getCurrentServer();
        return server != null && server.name != null ? server.name : Component.translatable("menu.multiplayer").getString();
    }

    @Unique
    private String aurora$detail() {
        if (this.minecraft.player == null) {
            return "";
        }
        var pos = this.minecraft.player.blockPosition();
        return pos.getX() + ", " + pos.getY() + ", " + pos.getZ();
    }
}
