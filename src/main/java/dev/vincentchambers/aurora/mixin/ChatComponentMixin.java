package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.hud.HudRenderer;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.ChatStage;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import org.joml.Matrix3x2f;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Chat keeps the game's own message, trust and visibility handling; this changes the surface behind it and how lines arrive. */
@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;
    @Shadow
    private int chatScrollbarPos;
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private double getScale() {
        throw new AssertionError();
    }

    @Shadow
    private int getWidth() {
        throw new AssertionError();
    }

    @Shadow
    public abstract int getLinesPerPage();

    @Shadow
    private int getLineHeight() {
        throw new AssertionError();
    }

    /** Vertical displacement of the message list in chat units, easing back to zero. */
    @Unique
    private final Tween aurora$shift = new Tween(0.0F);
    @Unique
    private final Tween aurora$height = new Tween(0.0F);
    @Unique
    private static boolean aurora$foreground;
    /** Set only while drawing; hit-testing passes run the same code without a surface. */
    @Unique
    private static @Nullable GuiGraphicsExtractor aurora$canvas;

    @Unique
    private static boolean aurora$on() {
        return Aurora.enabled() && AuroraConfig.get().chat.custom;
    }

    @Unique
    private void aurora$push(float units) {
        if (aurora$on() && AuroraConfig.get().chat.animateMessages && Motion.spatial()) {
            float from = Math.clamp(this.aurora$shift.value() + units, -90.0F, 90.0F);
            this.aurora$shift.snap(from);
            // Tween durations are per unit travelled, capped at one, so any distance settles in the same time.
            this.aurora$shift.to(0.0F, 210.0F, Easing.EMPHASIZED_DECEL);
        }
    }

    /** In a narrow window the message column reaches the vitals, so the whole list (and its clickable text) rests above them. */
    @ModifyVariable(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private int aurora$clearVitals(int height) {
        boolean meets = this.getWidth() + 12 > this.minecraft.getWindow().getGuiScaledWidth() / 2 - 91 - 24;
        return HudRenderer.active() && meets && this.minecraft.gui.screen() == null ? height - 16 : height;
    }

    @WrapMethod(method = "addMessageToDisplayQueue")
    private void aurora$arrive(GuiMessage message, Operation<Void> original) {
        int before = this.chatScrollbarPos;
        GuiMessage.Line newest = this.trimmedMessages.isEmpty() ? null : this.trimmedMessages.getFirst();
        original.call(message);
        if (!ChatStage.rebuilding() && this.chatScrollbarPos == before) {
            int added = newest == null ? this.trimmedMessages.size() : Math.max(0, this.trimmedMessages.indexOf(newest));
            this.aurora$push(added * this.getLineHeight());
        }
    }

    @WrapMethod(method = "refreshTrimmedMessages")
    private void aurora$rebuild(Operation<Void> original) {
        ChatStage.rebuilding(true);
        try {
            original.call();
        } finally {
            ChatStage.rebuilding(false);
        }
    }

    @WrapMethod(method = "scrollChat")
    private void aurora$scroll(int lines, Operation<Void> original) {
        int before = this.chatScrollbarPos;
        original.call(lines);
        this.aurora$push((before - this.chatScrollbarPos) * this.getLineHeight());
    }

    /** While easing after a scroll, a few lines beyond the page are visible at its edge. */
    @ModifyExpressionValue(method = "forEachLine", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent;getLinesPerPage()I"))
    private int aurora$overscan(int lines) {
        float shift = this.aurora$shift.value();
        return shift > 0.5F ? lines + (int) Math.ceil(shift / Math.max(1, this.getLineHeight())) : lines;
    }

    @WrapMethod(method = "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V")
    private void aurora$surface(GuiGraphicsExtractor g, Font font, int ticks/*+xy*/, ChatComponent.DisplayMode mode, boolean insertions, Operation<Void> original) {
        if (!aurora$on()) {
            original.call(g, font, ticks/*+xy*/, mode, insertions);
            return;
        }
        aurora$foreground = mode != ChatComponent.DisplayMode.BACKGROUND;
        float scale = (float) this.getScale();
        float open = ChatStage.open();
        int bottom = g.guiHeight() - 40;
        float width = this.getWidth() + 12.0F * scale;
        float full = this.getLinesPerPage() * this.getLineHeight() * scale;
        // The panel is as tall as its content, easing as lines arrive, up to one page.
        float content = Math.min(full, Math.max(3, this.trimmedMessages.size()) * this.getLineHeight() * scale);
        float page = this.aurora$height.to(content, 180.0F, Easing.EMPHASIZED_DECEL).value();
        if (aurora$foreground) {
            float h = page + 10.0F;
            float grow = Motion.spatial() ? 0.86F + 0.14F * open : 1.0F;
            Draw.withAlpha(open, () -> Draw.panel(g, 4.0F, bottom + 5.0F - h * grow, width + 6.0F, h * grow, 10));
        }
        int top = (int) Math.floor(bottom - full - 1.0F);
        g.enableScissor(0, top, (int) Math.ceil(width) + 14, bottom + (int) Math.ceil(10 * scale));
        g.pose().pushMatrix();
        g.pose().translate(5.0F, 0.0F);
        aurora$canvas = g;
        try {
            original.call(g, font, ticks/*+xy*/, mode, insertions);
        } finally {
            aurora$canvas = null;
        }
        g.pose().popMatrix();
        g.disableScissor();
        aurora$foreground = false;
    }

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;updatePose(Ljava/util/function/Consumer;)V"))
    private void aurora$shifted(ChatComponent.ChatGraphicsAccess access, Consumer<Matrix3x2f> pose, Operation<Void> original) {
        float shift = aurora$on() ? this.aurora$shift.value() : 0.0F;
        // Applied through the shared pose so link hit-testing moves with the text.
        original.call(access, shift == 0.0F ? pose : pose.andThen(m -> m.translate(0.0F, shift)));
    }

    /** Per-line black boxes: gone on the glass panel, soft in the world. */
    @WrapOperation(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"), require = 1)
    private static void aurora$lineFill(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!aurora$on()) {
            original.call(access, x0, y0, x1, y1, color);
        } else if (aurora$foreground) {
            if (x1 - x0 <= 3) { // scrollbar
                original.call(access, x0, y0, x1, y1, Colors.alpha(Draw.theme().text(), 0.35F));
            }
        } else {
            float a = (color >>> 24) / 255.0F;
            GuiGraphicsExtractor g = aurora$canvas;
            if (g != null) {
                Draw.gradientH(g, x0, y0, x1 - x0, y1 - y0, 0, Colors.alpha(Draw.theme().base(), a * 1.1F), Colors.alpha(Draw.theme().base(), a * 0.3F));
            } else {
                original.call(access, x0, y0, x1, y1, color);
            }
        }
    }

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
    private void aurora$extraFill(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        aurora$lineFill(access, x0, y0, x1, y1, color, original);
    }

    @Inject(method = "resetChatScroll", at = @At("HEAD"))
    private void aurora$reset(CallbackInfo ci) {
        if (this.chatScrollbarPos > 0) {
            this.aurora$push(this.chatScrollbarPos * this.getLineHeight());
        }
    }
}
