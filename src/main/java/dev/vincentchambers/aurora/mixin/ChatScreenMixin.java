package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.ChatStage;
import dev.vincentchambers.aurora.theme.Theme;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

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

    @Inject(method = "removed", at = @At("HEAD"))
    private void aurora$closed(CallbackInfo ci) {
        ChatStage.closed();
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"))
    private void aurora$inputBar(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!Aurora.enabled() || !AuroraConfig.get().chat.custom) {
            original.call(g, x0, y0, x1, y1, color);
            return;
        }
        Theme t = Draw.theme();
        float open = ChatStage.open();
        float slide = Motion.spatial() ? (1.0F - open) * 8.0F : 0.0F;
        float y = this.height - 25 + slide;
        Draw.withAlpha(open, () -> {
            Draw.panel(g, 4, y, this.width - 8, 20, 10);
            Draw.stroke(g, 4, y, this.width - 8, 20, 10, 0.75F, Colors.alpha(this.input.getValue().startsWith("/") ? t.tertiary() : t.accentText(), 0.55F));
        });
    }
}
