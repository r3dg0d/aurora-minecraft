package dev.vincentchambers.aurora.mixin;

import dev.vincentchambers.aurora.skin.ContainerSkin;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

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
}
