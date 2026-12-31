package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.hud.HudEditorScreen;
import dev.vincentchambers.aurora.hud.HudLayout;
import dev.vincentchambers.aurora.hud.HudWidgets;
import dev.vincentchambers.aurora.render.Draw;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalIntRef;
import dev.vincentchambers.aurora.hud.HudRenderer;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.contextualbar.ContextualBar;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class HudMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Shadow
    private @Nullable Player getCameraPlayer() {
        throw new AssertionError();
    }

    @Shadow
    private void extractSlot(GuiGraphicsExtractor graphics, int x, int y/*+time*/, Player player, ItemStack stack, int seed) {
        throw new AssertionError();
    }

    @Shadow
    private @Nullable LivingEntity getPlayerVehicleWithHealth() {
        throw new AssertionError();
    }

    /** Hotbar, vitals and experience float slightly above the edge as one group. */
    @WrapMethod(method = "extractHotbarAndDecorations")
    private void aurora$float(GuiGraphicsExtractor g/*+delta*/, Operation<Void> original) {
        if (!HudRenderer.active()) {
            original.call(g/*+delta*/);
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate(0.0F, -HudRenderer.LIFT);
        Draw.withAlpha(HudRenderer.presence(this.getCameraPlayer(), this.minecraft.gui.screen() != null), () -> original.call(g/*+delta*/));
        g.pose().popMatrix();
    }

    @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
    private void aurora$hotbar(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        Player player = this.getCameraPlayer();
        if (!HudRenderer.active() || player == null) {
            return;
        }
        ItemStack offhand = player.getOffhandItem();
        boolean left = player.getMainArm().getOpposite() == HumanoidArm.LEFT;
        int cx = g.guiWidth() / 2;
        int y = g.guiHeight() - 19;
        boolean indicator = this.minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR && this.minecraft.player != null;
        float attack = indicator ? this.minecraft.player.getAttackStrengthScale(0.0F) : 1.0F;
        Rarity[] rarities = new Rarity[9];
        for (int i = 0; i < 9 && AuroraConfig.get().hud.rarity; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            rarities[i] = stack.isEmpty() ? null : stack.getRarity();
        }
        HudRenderer.hotbar(g, player.getInventory().getSelectedSlot(), !offhand.isEmpty() && left, !offhand.isEmpty() && !left, attack, i -> {
            if (i < 9) {
                this.extractSlot(g, cx - 88 + i * 20, y/*+time*/, player, player.getInventory().getItem(i), i + 1);
            } else if (!offhand.isEmpty()) {
                this.extractSlot(g, left ? cx - 117 : cx + 101, y/*+time*/, player, offhand, 10);
            }
        }, rarities);
        ci.cancel();
    }

    @Unique
    private static void aurora$experience(GuiGraphicsExtractor g, Runnable body) {
        if (HudRenderer.active()) {
            HudLayout.draw(g, "experience", g.guiWidth() / 2 - 91, g.guiHeight() - 29, 182, 5, body);
        } else {
            body.run();
        }
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractBackground"))
    private void aurora$barBack(ContextualBar bar, GuiGraphicsExtractor g/*+delta*/, Operation<Void> original) {
        aurora$experience(g, () -> original.call(bar, g/*+delta*/));
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractRenderState"))
    private void aurora$barFront(ContextualBar bar, GuiGraphicsExtractor g/*+delta*/, Operation<Void> original) {
        aurora$experience(g, () -> original.call(bar, g/*+delta*/));
    }

    @WrapOperation(method = "extractHotbarAndDecorations", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/contextualbar/ContextualBar;extractExperienceLevel"))
    private void aurora$barLevel(GuiGraphicsExtractor g, Font font, int level, Operation<Void> original) {
        aurora$experience(g, () -> original.call(g, font, level));
    }

    /** The name of the item just chosen, on its own small plate. */
    @WrapOperation(method = "extractSelectedItemName", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;textWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)V"))
    private void aurora$itemName(GuiGraphicsExtractor g, Font font, Component name, int x, int y, int width, int color, Operation<Void> original) {
        if (!HudRenderer.active()) {
            original.call(g, font, name, x, y, width, color);
            return;
        }
        Component label = Draw.styled(name, Draw.Type.LABEL);
        float w = Draw.width(label) + 14, left = (g.guiWidth() - w) * 0.5F;
        Draw.withAlpha((color >>> 24) / 255.0F, () -> {
            Draw.glass(g, left, y - 3.5F, w, 15, 7.5F, Draw.theme().base(), Draw.theme().glassCard());
            Draw.text(g, label, left + 7, y, 0xFF000000 | color);
        });
    }

    @Inject(method = "extractHearts", at = @At("HEAD"), cancellable = true)
    private void aurora$health(GuiGraphicsExtractor g, Player player, int x, int y, int rowHeight, int wave, float max, int health, int old, int absorption, boolean blink,
        CallbackInfo ci) {
        if (HudRenderer.bars()) {
            HudRenderer.health(g, player, x, y, absorption, blink);
            ci.cancel();
        }
    }

    @Inject(method = "extractFood", at = @At("HEAD"), cancellable = true)
    private void aurora$food(GuiGraphicsExtractor g, Player player, int y, int right, CallbackInfo ci) {
        if (HudRenderer.bars()) {
            HudRenderer.food(g, player, right, y);
            ci.cancel();
        }
    }

    @Inject(method = "extractArmor", at = @At("HEAD"), cancellable = true)
    private static void aurora$armor(GuiGraphicsExtractor g, Player player, int y, int rows, int rowHeight, int x, CallbackInfo ci) {
        if (HudRenderer.bars()) {
            HudRenderer.armor(g, player, x, y - 9);
            ci.cancel();
        }
    }

    @Inject(method = "extractVehicleHealth", at = @At("HEAD"), cancellable = true)
    private void aurora$vehicle(GuiGraphicsExtractor g, CallbackInfo ci) {
        LivingEntity vehicle = HudRenderer.bars() ? this.getPlayerVehicleWithHealth() : null;
        if (vehicle != null) {
            HudRenderer.vehicle(g, vehicle, g.guiWidth() / 2 + 91, g.guiHeight() - 39);
            ci.cancel();
        }
    }

    // The bubbles' own code keeps running for its popping sounds; only what it draws is replaced.
    @WrapOperation(method = "extractAirBubbles", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;getAirBubbleYLine(II)I"))
    private int aurora$air(Hud self, int hearts, int line, Operation<Integer> original, GuiGraphicsExtractor g, Player player) {
        if (HudRenderer.bars()) {
            HudRenderer.air(g, player, g.guiWidth() / 2 + 91, g.guiHeight() - 49);
        }
        return original.call(self, hearts, line);
    }

    @WrapWithCondition(method = "extractAirBubbles", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIII)V"))
    private boolean aurora$bubbles(GuiGraphicsExtractor g, GuiPipeline pipeline, Identifier sprite, int x, int y, int w, int h) {
        return !HudRenderer.bars();
    }

    @WrapMethod(method = "extractEffects")
    private void aurora$effects(GuiGraphicsExtractor g/*+delta*/, Operation<Void> original) {
        if (HudRenderer.active()) {
            g.pose().pushMatrix();
            g.pose().translate(-3.0F, 3.0F);
            HudLayout.draw(g, "effects", g.guiWidth() - 100, 1, 99, 50, () -> original.call(g/*+delta*/));
            g.pose().popMatrix();
        } else {
            original.call(g/*+delta*/);
        }
    }

    @WrapMethod(method = "extractBossOverlay")
    private void aurora$boss(GuiGraphicsExtractor g/*+delta*/, Operation<Void> original) {
        if (HudRenderer.active()) {
            HudLayout.draw(g, "boss", g.guiWidth() / 2 - 91, 3, 182, 16, () -> original.call(g/*+delta*/));
        } else {
            original.call(g/*+delta*/);
        }
    }

    @Inject(method = "extractBossOverlay", at = @At("TAIL"))
    private void aurora$widgets(CallbackInfo ci, @Local(argsOnly = true) GuiGraphicsExtractor g) {
        if (HudRenderer.active() && !(this.minecraft.gui.screen() instanceof HudEditorScreen)) {
            HudWidgets.draw(g, this.minecraft, false);
        }
    }

    @WrapMethod(method = "extractScoreboardSidebar")
    private void aurora$scoreboard(GuiGraphicsExtractor g/*+delta*/, Operation<Void> original) {
        if (HudRenderer.active()) {
            g.pose().pushMatrix();
            g.pose().translate(-6.0F, 0.0F);
            HudLayout.draw(g, "scoreboard", g.guiWidth() - 100, g.guiHeight() / 2 - 50, 100, 100, () -> original.call(g/*+delta*/));
            g.pose().popMatrix();
        } else {
            original.call(g/*+delta*/);
        }
    }

    /** Header and body are two stacked fills; draw them as one panel when the first arrives. */
    @WrapOperation(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 0))
    private void aurora$scoreHeader(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original, @Share("top") LocalIntRef top) {
        top.set(y0);
        if (!HudRenderer.active()) {
            original.call(g, x0, y0, x1, y1, color);
        }
    }

    @WrapOperation(method = "displayScoreboardSidebar", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V", ordinal = 1))
    private void aurora$scoreBody(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int color, Operation<Void> original, @Share("top") LocalIntRef top) {
        if (HudRenderer.active()) {
            Draw.glass(g, x0 - 3, top.get() - 2, x1 - x0 + 3, y1 - top.get() + 4, 6, Draw.theme().base(), Draw.theme().glassCard());
        } else {
            original.call(g, x0, y0, x1, y1, color);
        }
    }
}
