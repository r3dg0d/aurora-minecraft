package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.MenuFlow;
import dev.vincentchambers.aurora.settings.SettingsScreen;
import dev.vincentchambers.aurora.skin.ButtonStyle;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.IconButton;
import dev.vincentchambers.aurora.ui.Icons;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.PlainTextButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** New layout and drawing around the game's own title screen: every button, including ones other mods add, is the original. */
@Mixin(TitleScreen.class)
abstract class TitleScreenMixin extends Screen {
    @Shadow
    private boolean fading;
    @Unique
    private static final int aurora$WIDTH = 176;
    @Unique
    private int aurora$x;
    @Unique
    private int aurora$y;
    @Unique
    private int aurora$h;
    @Unique
    private boolean aurora$laidOut;

    TitleScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private static boolean aurora$on() {
        return Aurora.enabled() && AuroraConfig.get().menu.custom;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void aurora$init(CallbackInfo ci) {
        this.aurora$laidOut = false;
        if (aurora$on()) {
            this.fading = false; // the sky has its own fade and buttons must be usable at once
            this.fadeWidgets(1.0F);
            this.addRenderableWidget(new IconButton(0, 0, 20, Icons.PALETTE, Component.translatable("aurora.settings.title"),
                () -> this.minecraft.gui.setScreen(new SettingsScreen(this))));
        }
    }

    /** Laid out on first draw rather than in init, so buttons added by other mods after init are included. */
    @Unique
    private void aurora$layout() {
        List<AbstractWidget> flow = new ArrayList<>();
        for (GuiEventListener child : this.children()) {
            if (child instanceof PlainTextButton credits) {
                credits.setX(this.width - credits.getWidth() - 8);
                credits.setY(this.height - 16);
            } else if (child instanceof AbstractButton button) {
                flow.add(button);
            }
        }
        this.aurora$x = Math.max(16, Math.min(this.width / 14, 84));
        int inner = this.aurora$x + 10;
        this.aurora$h = MenuFlow.arrange(flow, inner, 0, aurora$WIDTH, true);
        int top = Math.max(58, (this.height - this.aurora$h - 58) / 2 + 58);
        this.aurora$y = Math.min(top, Math.max(20, this.height - this.aurora$h - 30));
        for (AbstractWidget w : flow) {
            w.setY(w.getY() + this.aurora$y);
        }
        this.aurora$laidOut = true;
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void aurora$draw(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (!aurora$on()) {
            return;
        }
        ci.cancel();
        if (!this.aurora$laidOut) {
            this.aurora$layout();
        }
        Theme t = Draw.theme();
        //#if MC >= 26.4
        this.extractPanorama(g);
        //#else
        //$$ this.extractPanorama(g, 0.0F);
        //#endif
        g.nextStratum();
        int x = this.aurora$x;
        int y = this.aurora$y;
        Draw.panel(g, x, y - 10, aurora$WIDTH + 20, this.aurora$h + 20, 14);
        int ink = t.dark() ? t.text() : 0xFFFFFFFF;
        int soft = Colors.alpha(ink, 0.72F);
        Draw.text(g, "Minecraft", Draw.Type.DISPLAY, x + 1, y - 45, ink);
        //#if MC >= 26.4
        super.extractRenderState(g);
        //#else
        //$$ super.extractRenderState(g, dev.vincentchambers.aurora.ui.Pointer.x(), dev.vincentchambers.aurora.ui.Pointer.y(), 0.0F);
        //#endif

        String version = SharedConstants.getCurrentVersion().name() + (this.minecraft.isDemo() ? " Demo" : "")
            + (Minecraft.checkModStatus().shouldReportAsModified() ? I18n.get("menu.modded") : "");
        Draw.text(g, version, Draw.Type.CAPTION, x + 2, this.height - 16, soft);
        if (AuroraConfig.get().menu.clock && this.width >= 420) {
            LocalDateTime now = LocalDateTime.now();
            Locale locale = Locale.getDefault();
            float right = this.width - 26;
            Draw.textRight(g, Draw.styled(now.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale)), Draw.Type.DISPLAY), right, 42, ink);
            Draw.textRight(g, Draw.styled(now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", locale)), Draw.Type.LABEL), right - 1, 68, soft);
        }
    }
}
