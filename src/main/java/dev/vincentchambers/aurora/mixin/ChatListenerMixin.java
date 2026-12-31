package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.GameProfile;
import dev.vincentchambers.aurora.screen.ChatLog;
import java.time.Instant;
import net.minecraft.client.multiplayer.chat.ChatListener;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.PlayerChatMessage;
import org.spongepowered.asm.mixin.Mixin;

/** Notes who is speaking while the game adds their message, so the list can show a face beside it. */
@Mixin(ChatListener.class)
abstract class ChatListenerMixin {
    @WrapMethod(method = "showMessageToPlayer")
    private boolean aurora$speaking(ChatType.Bound type, PlayerChatMessage message, Component text, GameProfile sender, boolean onlySecure, Instant received, Operation<Boolean> original) {
        ChatLog.speaking(sender);
        try {
            return original.call(type, message, text, sender, onlySecure, received);
        } finally {
            ChatLog.speaking(null);
        }
    }
}
