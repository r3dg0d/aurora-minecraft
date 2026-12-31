package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.render.GuiGraphicsAccess;
import dev.vincentchambers.aurora.skin.ContainerSkin;
import dev.vincentchambers.aurora.skin.SlotFx;
import dev.vincentchambers.aurora.skin.SpriteSkin;
import dev.vincentchambers.aurora.skin.Tooltips;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
abstract class GuiGraphicsMixin implements GuiGraphicsAccess {
    @Shadow
    @Final
    private GuiRenderState guiRenderState;
    @Shadow
    @Final
    private GuiGraphicsExtractor.ScissorStack scissorStack;

    @Override
    public GuiRenderState aurora$renderState() {
        return this.guiRenderState;
    }

    @Override
    public @Nullable ScreenRectangle aurora$scissor() {
        return this.scissorStack.peek();
    }

    @Inject(method = "blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIII)V", at = @At("HEAD"), cancellable = true)
    private void aurora$sprite(GuiPipeline pipeline, Identifier id, int x, int y, int w, int h, int color, CallbackInfo ci) {
        if (SpriteSkin.draw((GuiGraphicsExtractor) (Object) this, id, x, y, w, h, color)) {
            ci.cancel();
        }
    }

    /** Partial sprites (progress bars): draw the visible part of the restyled whole. */
    @Inject(method = "blitSprite(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIIIIIIII)V", at = @At("HEAD"), cancellable = true)
    private void aurora$spriteRegion(GuiPipeline pipeline, Identifier id, int sw, int sh, int tx, int ty, int x, int y, int w, int h, int color, CallbackInfo ci) {
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        if (w <= 0 || h <= 0) {
            return;
        }
        self.enableScissor(x, y, x + w, y + h);
        boolean done = SpriteSkin.draw(self, id, x - tx, y - ty, sw, sh, color);
        self.disableScissor();
        if (done) {
            ci.cancel();
        }
    }

    @Inject(method = "blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V", at = @At("HEAD"), cancellable = true)
    private void aurora$texture(GuiPipeline pipeline, Identifier id, int x, int y, float u, float v, int w, int h, int tw, int th, CallbackInfo ci) {
        if (ContainerSkin.blit((GuiGraphicsExtractor) (Object) this, id, x, y, u, v, w, h)) {
            ci.cancel();
        }
    }

    @WrapMethod(method = "item(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;III)V")
    private void aurora$lift(@Nullable LivingEntity owner, @Nullable Level level, ItemStack stack, int x, int y, int seed, Operation<Void> original) {
        float scale = SlotFx.scale();
        if (scale == 1.0F) {
            original.call(owner, level, stack, x, y, seed);
            return;
        }
        GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
        self.pose().pushMatrix();
        self.pose().translate(x + 8, y + 8).scale(scale).translate(-x - 8, -y - 8);
        original.call(owner, level, stack, x, y, seed);
        self.pose().popMatrix();
    }

    @Inject(method = "itemBar", at = @At("HEAD"), cancellable = true)
    private void aurora$durability(ItemStack stack, int x, int y, CallbackInfo ci) {
        if (Aurora.enabled() && AuroraConfig.get().inventory.custom) {
            if (stack.isBarVisible()) {
                SlotFx.bar((GuiGraphicsExtractor) (Object) this, stack, x, y);
            }
            ci.cancel();
        }
    }

    @Inject(method = "itemCount", at = @At("HEAD"), cancellable = true)
    private void aurora$count(Font font, ItemStack stack, int x, int y, @Nullable String text, CallbackInfo ci) {
        if (Aurora.enabled() && AuroraConfig.get().inventory.custom) {
            if (stack.getCount() != 1 || text != null) {
                GuiGraphicsExtractor self = (GuiGraphicsExtractor) (Object) this;
                Component label = Draw.styled(text == null ? Integer.toString(stack.getCount()) : text, Draw.Type.LABEL);
                Draw.textRight(self, label, x + 17.5F, y + 9.0F, 0xE0000000);
                Draw.textRight(self, label, x + 17.0F, y + 8.5F, 0xFFFFFFFF);
            }
            ci.cancel();
        }
    }

    //#if MC >= 26.4
    @WrapMethod(method = "tooltip")
    private void aurora$tooltip(Font font, List<ClientTooltipComponent> parts, int x, int y, ClientTooltipPositioner positioner, @Nullable Identifier style, int width, Operation<Void> original) {
        Draw.withAlpha(Tooltips.presence(), () -> original.call(font, parts, x, y, positioner, style, width));
    }
    //#else
    //#if MC >= 26.3
    //$$ @WrapMethod(method = "tooltip")
    //$$ private void aurora$tooltip(Font font, List<ClientTooltipComponent> parts, int x, int y, ClientTooltipPositioner positioner, @Nullable Identifier style, boolean flag, Operation<Void> original) {
    //$$     Draw.withAlpha(Tooltips.presence(), () -> original.call(font, parts, x, y, positioner, style, flag));
    //$$ }
    //#else
    //$$ @WrapMethod(method = "tooltip")
    //$$ private void aurora$tooltip(Font font, List<ClientTooltipComponent> parts, int x, int y, ClientTooltipPositioner positioner, @Nullable Identifier style, Operation<Void> original) {
    //$$     Draw.withAlpha(Tooltips.presence(), () -> original.call(font, parts, x, y, positioner, style));
    //$$ }
    //#endif
    //#endif

    @ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int aurora$fadeFill(int color) {
        return Draw.faded(color);
    }

    @ModifyVariable(method = "innerFill", at = @At("HEAD"), argsOnly = true)
    private @Nullable Integer aurora$fadeFillEnd(@Nullable Integer color) {
        return color == null ? null : Integer.valueOf(Draw.faded(color));
    }

    @ModifyVariable(method = "innerBlit(Lnet/minecraft/client/gui/GuiPipeline;Lcom/mojang/renderpearl/api/textures/GpuTextureView;Lcom/mojang/renderpearl/api/textures/GpuSampler;IIIIFFFFI)V",
        at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int aurora$fadeBlit(int color) {
        return Draw.faded(color);
    }

    @ModifyVariable(method = "innerTiledBlit", at = @At("HEAD"), argsOnly = true, ordinal = 6)
    private int aurora$fadeTiled(int color) {
        return Draw.faded(color);
    }
}
