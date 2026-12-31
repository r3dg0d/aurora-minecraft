package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.vincentchambers.aurora.hud.HudEditorScreen;
import dev.vincentchambers.aurora.hud.HudLayout;
import dev.vincentchambers.aurora.hud.HudWidgets;
import dev.vincentchambers.aurora.hud.HudRenderer;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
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
    private void extractSlot(GuiGraphicsExtractor graphics, int x, int y, Player player, ItemStack stack, int seed) {
        throw new AssertionError();
    }

    /** Hotbar, vitals and experience float slightly above the edge as one group. */
    @WrapMethod(method = "extractHotbarAndDecorations")
    private void aurora$float(GuiGraphicsExtractor g, Operation<Void> original) {
        if (!HudRenderer.active()) {
            original.call(g);
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate(0.0F, -HudRenderer.LIFT);
        original.call(g);
        g.pose().popMatrix();
    }

    @Inject(method = "extractItemHotbar", at = @At("HEAD"), cancellable = true)
    private void aurora$hotbar(GuiGraphicsExtractor g, CallbackInfo ci) {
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
        HudRenderer.hotbar(g, player.getInventory().getSelectedSlot(), !offhand.isEmpty() && left, !offhand.isEmpty() && !left, attack, () -> {
            int seed = 1;
            for (int i = 0; i < 9; i++) {
                this.extractSlot(g, cx - 88 + i * 20, y, player, player.getInventory().getItem(i), seed++);
            }
            if (!offhand.isEmpty()) {
                this.extractSlot(g, left ? cx - 117 : cx + 101, y, player, offhand, seed);
            }
        });
        ci.cancel();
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

    @WrapMethod(method = "extractEffects")
    private void aurora$effects(GuiGraphicsExtractor g, Operation<Void> original) {
        if (HudRenderer.active()) {
            g.pose().pushMatrix();
            g.pose().translate(-3.0F, 3.0F);
            HudLayout.draw(g, "effects", g.guiWidth() - 100, 1, 99, 50, () -> original.call(g));
            g.pose().popMatrix();
        } else {
            original.call(g);
        }
    }

    @WrapMethod(method = "extractBossOverlay")
    private void aurora$boss(GuiGraphicsExtractor g, Operation<Void> original) {
        if (HudRenderer.active()) {
            HudLayout.draw(g, "boss", g.guiWidth() / 2 - 91, 3, 182, 16, () -> original.call(g));
        } else {
            original.call(g);
        }
    }

    @Inject(method = "extractBossOverlay", at = @At("TAIL"))
    private void aurora$widgets(GuiGraphicsExtractor g, CallbackInfo ci) {
        if (HudRenderer.active() && !(this.minecraft.gui.screen() instanceof HudEditorScreen)) {
            HudWidgets.draw(g, this.minecraft, false);
        }
    }

    @WrapMethod(method = "extractScoreboardSidebar")
    private void aurora$scoreboard(GuiGraphicsExtractor g, Operation<Void> original) {
        if (HudRenderer.active()) {
            HudLayout.draw(g, "scoreboard", g.guiWidth() - 100, g.guiHeight() / 2 - 50, 100, 100, () -> original.call(g));
        } else {
            original.call(g);
        }
    }
}
