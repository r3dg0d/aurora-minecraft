package dev.vincentchambers.aurora.mixin;

//#if MC < 26.2
//$$ import dev.vincentchambers.aurora.screen.Transitions;
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.gui.screens.Screen;
//$$ import org.jspecify.annotations.Nullable;
//$$ import org.objectweb.asm.Opcodes;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.Shadow;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//$$ @Mixin(Minecraft.class)
//$$ abstract class MinecraftScreenMixin {
//$$     @Shadow
//$$     public @Nullable Screen screen;

//$$     @Inject(method = "setScreen", at = @At("HEAD"))
//$$     private void aurora$remember(@Nullable Screen next, CallbackInfo ci) {
//$$         Transitions.leavingFrom(this.screen);
//$$     }

//$$     @Inject(method = "setScreen", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Minecraft;screen:Lnet/minecraft/client/gui/screens/Screen;", opcode = Opcodes.PUTFIELD, shift = At.Shift.AFTER))
//$$     private void aurora$changed(@Nullable Screen next, CallbackInfo ci) {
//$$         Transitions.arrivedAt(this.screen);
//$$     }
//$$ }
//#endif
