package dev.vincentchambers.aurora.mixin;

//#if MC >= 26.2
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.screen.Transitions;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import org.jspecify.annotations.Nullable;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;
    @Shadow
    private @Nullable Screen screen;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void aurora$begin(DeltaTracker delta, boolean level, boolean loaded, CallbackInfo ci) {
        Aurora.beginFrame(this.minecraft);
        Transitions.beginFrame();
    }

    @WrapOperation(method = "extractRenderState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    private void aurora$screen(Screen screen, GuiGraphicsExtractor graphics/*+mouse*/, Operation<Void> original) {
        Transitions.extractScreen(screen, graphics, () -> original.call(screen, graphics/*+mouse*/));
    }

    @Inject(method = "extractRenderState",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Hud;extractSavingIndicator(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
    private void aurora$afterScreen(DeltaTracker delta, boolean level, boolean loaded, CallbackInfo ci, @Local GuiGraphicsExtractor graphics) {
        Transitions.endFrame(graphics);
    }

    @Inject(method = "setScreen", at = @At("HEAD"))
    private void aurora$remember(@Nullable Screen next, CallbackInfo ci) {
        Transitions.leavingFrom(this.screen);
    }

    @Inject(method = "setScreen", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
    private void aurora$changed(@Nullable Screen next, CallbackInfo ci) {
        Transitions.arrivedAt(this.screen);
    }
}
//#endif
