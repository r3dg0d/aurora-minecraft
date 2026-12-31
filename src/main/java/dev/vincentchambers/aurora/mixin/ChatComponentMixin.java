package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.core.Easing;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.core.Tween;
import dev.vincentchambers.aurora.hud.HudLayout;
import dev.vincentchambers.aurora.hud.HudRenderer;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.ChatAccess;
import dev.vincentchambers.aurora.screen.ChatLog;
import dev.vincentchambers.aurora.screen.ChatStage;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import dev.vincentchambers.aurora.ui.Pointer;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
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
abstract class ChatComponentMixin implements ChatAccess {
    @Shadow
    @Final
    private List<GuiMessage.Line> trimmedMessages;
    @Shadow
    private int chatScrollbarPos;
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private Predicate<GuiMessage> visibleMessageFilter;
    @Unique
    private @Nullable Predicate<GuiMessage> aurora$filter;

    @Shadow
    public abstract void setVisibleMessageFilter(Predicate<GuiMessage> filter);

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
        if (!ChatStage.rebuilding() && before > 0) {
            ChatStage.unread++;
        }
        if (!ChatStage.rebuilding() && this.chatScrollbarPos == before) {
            int added = newest == null ? this.trimmedMessages.size() : Math.max(0, this.trimmedMessages.indexOf(newest));
            this.aurora$push(added * this.getLineHeight());
        }
    }

    @Inject(method = "addMessageToQueue", at = @At("HEAD"))
    private void aurora$note(GuiMessage message, CallbackInfo ci) {
        ChatLog.added(message);
    }

    @Override
    public @Nullable GuiMessage aurora$messageAt(double x, double y) {
        AuroraConfig.Placement p = HudLayout.placement("chat");
        double up = (this.minecraft.getWindow().getGuiScaledHeight() - 40 + p.y - y) / this.getScale() + this.aurora$shift.value();
        int row = (int) Math.floor(up / this.getLineHeight()), index = row + this.chatScrollbarPos;
        return up < 0 || row >= this.getLinesPerPage() || index >= this.trimmedMessages.size() || x < ChatStage.left || x > ChatStage.right ? null : this.trimmedMessages.get(index).parent();
    }

    @Override
    public void aurora$search(@Nullable String text) {
        if (this.aurora$filter == null) {
            if (text == null) {
                return;
            }
            this.aurora$filter = this.visibleMessageFilter;
        }
        Predicate<GuiMessage> usual = this.aurora$filter;
        if (text == null) {
            this.aurora$filter = null;
            this.setVisibleMessageFilter(usual);
        } else {
            String wanted = text.toLowerCase(Locale.ROOT);
            this.setVisibleMessageFilter(m -> usual.test(m) && m.content().getString().toLowerCase(Locale.ROOT).contains(wanted));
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
        float width = this.getWidth() + (12.0F + ChatLog.gutter()) * scale;
        AuroraConfig.Placement place = HudLayout.placement("chat");
        if (!place.visible && !aurora$foreground) {
            return;
        }
        float full = this.getLinesPerPage() * this.getLineHeight() * scale;
        // The panel is as tall as its content, easing as lines arrive, up to one page.
        float content = Math.min(full, Math.max(3, this.trimmedMessages.size()) * this.getLineHeight() * scale);
        float page = this.aurora$height.to(content, 180.0F, Easing.EMPHASIZED_DECEL).value();
        if (aurora$foreground) {
            float h = page + 10.0F;
            float grow = Motion.spatial() ? 0.86F + 0.14F * open : 1.0F;
            float py = bottom + 5.0F - h * grow, ph = h * grow;
            ChatStage.left = 4.0F + place.x;
            ChatStage.top = py + place.y;
            ChatStage.right = width + 10.0F + place.x;
            ChatStage.bottom = bottom + 5.0F + place.y;
            g.pose().pushMatrix();
            g.pose().translate(place.x, place.y);
            Draw.withAlpha(open * AuroraConfig.get().chat.opacity, () -> {
                switch (AuroraConfig.get().chat.style) {
                    case "inir" -> Draw.panel(g, 4.0F, py, width + 6.0F, ph, 10);
                    case "terminal" -> {
                        Draw.fill(g, 4.0F, py, width + 6.0F, ph, 3, 0xE805080A);
                        Draw.stroke(g, 4.0F, py, width + 6.0F, ph, 3, 0.5F, Colors.alpha(Draw.theme().success(), 0.35F));
                    }
                    default -> {
                    }
                }
            });
            g.pose().popMatrix();
        }
        HudLayout.record("chat", 5.0F, bottom - Math.min(page, 60.0F), Math.min(width, 200.0F), Math.min(page, 60.0F));
        ChatStage.scrolled = aurora$foreground && this.chatScrollbarPos > 0;
        if (this.chatScrollbarPos == 0) {
            ChatStage.unread = 0;
        }
        int top = (int) Math.floor(bottom - full - 1.0F);
        g.pose().pushMatrix();
        g.pose().translate(place.x, place.y);
        g.enableScissor(0, top, (int) Math.ceil(width) + 14, bottom + (int) Math.ceil(10 * scale));
        g.pose().pushMatrix();
        g.pose().translate(5.0F, 0.0F);
        aurora$canvas = g;
        ChatLog.beginPass();
        try {
            original.call(g, font, ticks/*+xy*/, mode, insertions);
        } finally {
            aurora$canvas = null;
        }
        g.pose().popMatrix();
        g.disableScissor();
        g.pose().popMatrix();
        if (aurora$foreground) {
            this.aurora$badges(g, open);
        }
        aurora$foreground = false;
    }

    @Unique
    private void aurora$badges(GuiGraphicsExtractor g, float open) {
        Theme t = Draw.theme();
        float right = ChatStage.right, bottom = ChatStage.bottom;
        if (ChatStage.scrolled) {
            boolean hot = ChatStage.onReturn(Pointer.preciseX(), Pointer.preciseY());
            Draw.withAlpha(open, () -> {
                Draw.fill(g, right - 57, bottom - 20, 52, 15, 7.5F, hot ? Colors.mix(t.primary(), 0xFFFFFFFF, 0.12F) : t.primary());
                Component label = ChatStage.unread > 0 ? Component.translatable("aurora.chat.new", ChatStage.unread) : Component.translatable("aurora.chat.latest");
                Draw.icon(g, Icons.CHEVRON_DOWN, Draw.Type.ICON_SMALL, right - 48, bottom - 12.5F, t.onPrimary());
                Draw.textFitted(g, Draw.styled(label, Draw.Type.LABEL), right - 41, bottom - 16.5F, 33, t.onPrimary());
            });
        }
        float copied = 1.0F - (float) Math.clamp((Clock.now() - ChatStage.copiedAt - 0.9) / 0.25, 0.0, 1.0);
        if (copied > 0.01F) {
            Component label = Draw.styled(Component.translatable("aurora.chat.copied"), Draw.Type.LABEL);
            float w = Draw.width(label) + 26;
            Draw.withAlpha(copied * open, () -> {
                Draw.popup(g, right - w - 6, ChatStage.top + 5, w, 15, 7.5F);
                Draw.icon(g, Icons.CHECK, Draw.Type.ICON_SMALL, right - w + 4, ChatStage.top + 12.5F, t.success());
                Draw.text(g, label, right - w + 12, ChatStage.top + 8.5F, t.text());
            });
        }
    }

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;updatePose(Ljava/util/function/Consumer;)V"))
    private void aurora$shifted(ChatComponent.ChatGraphicsAccess access, Consumer<Matrix3x2f> pose, Operation<Void> original) {
        if (!aurora$on()) {
            original.call(access, pose);
            return;
        }
        // Applied through the shared pose so link hit-testing moves with the text. When drawing, the surface has already
        // been moved to the player's chosen place; a hit test has to be told about it here.
        float shift = this.aurora$shift.value();
        AuroraConfig.Placement place = HudLayout.placement("chat");
        float scale = (float) this.getScale();
        float dx = ChatLog.gutter() + (aurora$canvas == null ? (5.0F + place.x) / scale : 0.0F), dy = shift + (aurora$canvas == null ? place.y / scale : 0.0F);
        original.call(access, pose.andThen(m -> m.translate(dx, dy)));
    }

    /** Per-line black boxes become whatever the chosen style puts behind, and beside, a line. */
    @WrapOperation(method = "lambda$extractRenderState$1", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"), require = 1)
    private static void aurora$lineFill(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, int color, Operation<Void> original,
        int a, int b, ChatComponent.ChatGraphicsAccess same, int c, float d, GuiMessage.Line line, int index, float alpha) {
        GuiGraphicsExtractor g = aurora$canvas;
        if (!aurora$on()) {
            original.call(access, x0, y0, x1, y1, color);
        } else if (g != null) {
            ChatComponentMixin self = (ChatComponentMixin) (Object) Minecraft.getInstance().gui.hud.getChat();
            int at = index + self.chatScrollbarPos;
            if (at < self.trimmedMessages.size() && self.trimmedMessages.get(at) == line) {
                ChatLog.line(g, self.trimmedMessages, at, x0, y0, x1, y1, alpha, (color >>> 24) / 255.0F, aurora$foreground);
            }
        }
    }

    @WrapOperation(method = "extractRenderState(Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;IILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;)V",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/ChatComponent$ChatGraphicsAccess;fill(IIIII)V"))
    private void aurora$extraFill(ChatComponent.ChatGraphicsAccess access, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
        if (!aurora$on()) {
            original.call(access, x0, y0, x1, y1, color);
        } else if (aurora$foreground) {
            if (x1 - x0 <= 3) { // scrollbar
                original.call(access, x0, y0, x1, y1, Colors.alpha(Draw.theme().text(), 0.35F));
            }
        } else {
            original.call(access, x0, y0, x1, y1, Colors.alpha(Draw.theme().base(), (color >>> 24) / 255.0F));
        }
    }

    @Inject(method = "resetChatScroll", at = @At("HEAD"))
    private void aurora$reset(CallbackInfo ci) {
        if (this.chatScrollbarPos > 0) {
            this.aurora$push(this.chatScrollbarPos * this.getLineHeight());
        }
    }
}
