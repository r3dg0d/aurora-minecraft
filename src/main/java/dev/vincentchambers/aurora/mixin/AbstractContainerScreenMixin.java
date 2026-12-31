package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.skin.ContainerSkin;
import dev.vincentchambers.aurora.skin.SlotFx;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
abstract class AbstractContainerScreenMixin implements ContainerSkin.SkinnedScreen {
    @Shadow
    protected int leftPos;
    @Shadow
    protected int topPos;
    @Shadow
    @Final
    protected int imageWidth;
    @Shadow
    @Final
    protected int imageHeight;

    @Override
    public int aurora$left() {
        return this.leftPos;
    }

    @Override
    public int aurora$top() {
        return this.topPos;
    }

    @Override
    public int aurora$panelWidth() {
        return this.imageWidth;
    }

    @Override
    public int aurora$panelHeight() {
        return this.imageHeight;
    }

    //#if MC >= 26.4
    @Inject(method = "extractSlots", at = @At("RETURN"))
    private void aurora$travelling(GuiGraphicsExtractor g, CallbackInfo ci) {
        SlotFx.finish(g);
    }
    //#else
    //$$ @Shadow
    //$$ protected net.minecraft.world.inventory.Slot hoveredSlot;
    //$$
    //$$ @Inject(method = "extractSlots", at = @At("RETURN"))
    //$$ private void aurora$travelling(GuiGraphicsExtractor g, int mouseX, int mouseY, CallbackInfo ci) {
    //$$     SlotFx.finish(g);
    //$$ }
    //$$
    //$$ @Inject(method = "extractSlot", at = @At("RETURN"))
    //$$ private void aurora$drawn(CallbackInfo ci) {
    //$$     SlotFx.end();
    //$$ }
    //$$
    //$$ @Inject(method = "extractSlot", at = @At("HEAD"))
    //$$ private void aurora$slot(GuiGraphicsExtractor g, net.minecraft.world.inventory.Slot slot, int mouseX, int mouseY, CallbackInfo ci) {
    //$$     if (ContainerSkin.skinned()) {
    //$$         dev.vincentchambers.aurora.skin.Widgets.slot(g, slot.x - 1, slot.y - 1, 18.0F);
    //$$         SlotFx.begin(g, slot, slot.x, slot.y, slot == this.hoveredSlot);
    //$$     }
    //$$ }
    //#endif
}
