package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessageTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Plain system messages keep their marker, only quieter. Trust markers (not secure, modified, error) stay at full strength. */
@Mixin(targets = "net.minecraft.client.gui.components.ChatComponent$1")
abstract class ChatTagMixin {
    @WrapOperation(method = "accept", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;handleTag(IIIIFLnet/minecraft/client/multiplayer/chat/GuiMessageTag;)V"))
    private void aurora$tag(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, float alpha, GuiMessageTag tag, Operation<Void> original) {
        boolean plain = tag == GuiMessageTag.system() || tag == GuiMessageTag.systemSinglePlayer();
        original.call(access, x0, y0, x1, y1, plain && Aurora.enabled() && AuroraConfig.get().chat.custom ? alpha * 0.28F : alpha, tag);
    }
}
