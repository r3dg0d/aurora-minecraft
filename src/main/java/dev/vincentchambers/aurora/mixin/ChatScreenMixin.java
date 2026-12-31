package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.ChatAccess;
import dev.vincentchambers.aurora.screen.ChatStage;
import dev.vincentchambers.aurora.theme.Theme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin extends Screen {
    @Shadow
    protected EditBox input;

    ChatScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void aurora$opened(CallbackInfo ci) {
        ChatStage.opened();
        if (Aurora.enabled() && AuroraConfig.get().chat.custom) {
            this.input.setX(13);
            this.input.setY(this.height - 19);
            this.input.setWidth(this.width - 26);
        }
    }

    @Unique
    private @Nullable EditBox aurora$search;

    @Unique
    private static ChatAccess aurora$list() {
        return (ChatAccess) Minecraft.getInstance().gui.hud.getChat();
    }

    @Unique
    private static boolean aurora$isF(KeyEvent event) {
        //#if MC >= 26.3
        return event.keycode() == 'f';
        //#else
        //$$ return event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_F;
        //#endif
    }

    @Unique
    private void aurora$toggleSearch() {
        if (this.aurora$search != null) {
            this.removeWidget(this.aurora$search);
            this.aurora$search = null;
            aurora$list().aurora$search(null);
            this.setFocused(this.input);
            return;
        }
        this.aurora$search = new EditBox(this.font, 8, 0, 150, 16, Component.translatable("aurora.chat.search"));
        this.aurora$search.setHint(Component.translatable("aurora.chat.search"));
        this.aurora$search.setResponder(text -> aurora$list().aurora$search(text));
        this.addRenderableWidget(this.aurora$search);
        this.input.setFocused(false);
        this.setFocused(this.aurora$search);
    }

    /** Ctrl+F looks through the messages already received. */
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void aurora$keys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!Aurora.enabled() || !AuroraConfig.get().chat.custom) {
            return;
        }
        if (event.hasControlDown() && aurora$isF(event)) {
            this.aurora$toggleSearch();
            cir.setReturnValue(true);
        } else if (this.aurora$search != null && this.getFocused() == this.aurora$search) {
            if (event.isEscape() || event.isConfirmation()) {
                this.aurora$toggleSearch();
            } else {
                this.aurora$search.keyPressed(event);
            }
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void aurora$clicks(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        if (!Aurora.enabled() || !AuroraConfig.get().chat.custom) {
            return;
        }
        if (event.button() == 0 && ChatStage.onReturn(event.x(), event.y())) {
            this.minecraft.gui.hud.getChat().resetChatScroll();
            cir.setReturnValue(true);
        } else if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            GuiMessage message = aurora$list().aurora$messageAt(event.x(), event.y());
            if (message != null) {
                this.minecraft.keyboardHandler.setClipboard(message.content().getString());
                ChatStage.copiedAt = Clock.now();
                cir.setReturnValue(true);
            }
        }
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void aurora$closed(CallbackInfo ci) {
        aurora$list().aurora$search(null);
        ChatStage.closed();
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void aurora$inputBar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!Aurora.enabled() || !AuroraConfig.get().chat.custom) {
            original.call(g, x0, y0, x1, y1, color);
            return;
        }
        Theme t = Draw.theme();
        if (this.aurora$search != null) {
            this.aurora$search.setX(Math.round(ChatStage.left) + 2);
            this.aurora$search.setY(Math.round(ChatStage.top) - 20);
        }
        String style = AuroraConfig.get().chat.style;
        float r = style.equals("terminal") || style.equals("classic") ? 3 : 10;
        float open = ChatStage.open();
        float slide = Motion.spatial() ? (1.0F - open) * 8.0F : 0.0F;
        float y = this.height - 25 + slide;
        Draw.withAlpha(open, () -> {
            if (r < 10) {
                Draw.fill(g, 4, y, this.width - 8, 20, r, 0xE805080A);
            } else {
                Draw.panel(g, 4, y, this.width - 8, 20, r);
            }
            Draw.stroke(g, 4, y, this.width - 8, 20, r, 0.75F, Colors.alpha(this.input.getValue().startsWith("/") ? t.tertiary() : t.accentText(), 0.55F));
        });
    }
}
