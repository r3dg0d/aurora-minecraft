package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.screen.RecentPlaces;
import dev.vincentchambers.aurora.screen.TitleStage;
import dev.vincentchambers.aurora.settings.SettingsScreen;
import dev.vincentchambers.aurora.ui.IconButton;
import dev.vincentchambers.aurora.ui.Icons;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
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
    private @Nullable TitleStage aurora$stage;

    TitleScreenMixin(Component title) {
        super(title);
    }

    @Unique
    private static boolean aurora$on() {
        return Aurora.enabled() && AuroraConfig.get().menu.custom;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void aurora$init(CallbackInfo ci) {
        this.aurora$stage = null;
        if (aurora$on()) {
            this.fading = false; // the sky has its own fade and buttons must be usable at once
            this.fadeWidgets(1.0F);
            this.addRenderableWidget(new IconButton(0, 0, 20, Icons.PALETTE, Component.translatable("aurora.settings.title"),
                () -> this.minecraft.gui.setScreen(new SettingsScreen(this))));
        }
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    private void aurora$draw(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (!aurora$on()) {
            return;
        }
        ci.cancel();
        if (this.aurora$stage == null) {
            this.aurora$stage = new TitleStage(this, this::addRenderableWidget);
        }
        //#if MC >= 26.4
        this.extractPanorama(g);
        //#else
        //$$ this.extractPanorama(g, 0.0F);
        //#endif
        g.nextStratum();
        this.aurora$stage.draw(g, SharedConstants.getCurrentVersion().name() + (this.minecraft.isDemo() ? " Demo" : "")
            + (Minecraft.checkModStatus().shouldReportAsModified() ? I18n.get("menu.modded") : ""));
        //#if MC >= 26.4
        super.extractRenderState(g);
        //#else
        //$$ super.extractRenderState(g, dev.vincentchambers.aurora.ui.Pointer.x(), dev.vincentchambers.aurora.ui.Pointer.y(), 0.0F);
        //#endif
    }

    @Inject(method = "removed", at = @At("TAIL"))
    private void aurora$left(CallbackInfo ci) {
        RecentPlaces.release();
    }
}
