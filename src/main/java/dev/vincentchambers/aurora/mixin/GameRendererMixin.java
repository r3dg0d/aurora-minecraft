package dev.vincentchambers.aurora.mixin;

//#if MC < 26.2
//$$ import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
//$$ import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//$$ import com.llamalad7.mixinextras.sugar.Local;
//$$ import dev.vincentchambers.aurora.Aurora;
//$$ import dev.vincentchambers.aurora.screen.Transitions;
//$$ import net.minecraft.client.DeltaTracker;
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.gui.GuiGraphicsExtractor;
//$$ import net.minecraft.client.gui.screens.Screen;
//$$ import net.minecraft.client.renderer.GameRenderer;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//$$ /** What GuiMixin does on later versions: 26.1 drew the interface from here. */
//$$ @Mixin(GameRenderer.class)
//$$ abstract class GameRendererMixin {
//$$     @Inject(method = "extractGui", at = @At("HEAD"))
//$$     private void aurora$begin(CallbackInfo ci) {
//$$         Aurora.beginFrame(Minecraft.getInstance());
//$$         Transitions.beginFrame();
//$$     }

//$$     @WrapOperation(method = "extractGui", at = @At(value = "INVOKE",
//$$         target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
//$$     private void aurora$screen(Screen screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partial, Operation<Void> original) {
//$$         Transitions.extractScreen(screen, graphics, () -> original.call(screen, graphics, mouseX, mouseY, partial));
//$$     }

//$$     @Inject(method = "extractGui", at = @At(value = "INVOKE",
//$$         target = "Lnet/minecraft/client/gui/Gui;extractSavingIndicator(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V"))
//$$     private void aurora$afterScreen(CallbackInfo ci, @Local GuiGraphicsExtractor graphics) {
//$$         Transitions.endFrame(graphics);
//$$     }
//$$ }
//#endif
