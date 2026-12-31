package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.font.GlyphInfo;
import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import dev.vincentchambers.aurora.render.FontScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The game emboldens by drawing twice a whole unit apart, which doubles the thin stems of an outline font. */
@Mixin(targets = "com.mojang.blaze3d.font.TrueTypeGlyphProvider$Glyph")
abstract class TrueTypeGlyphMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/font/GlyphInfo;simple(F)Lcom/mojang/blaze3d/font/GlyphInfo;"))
    private GlyphInfo aurora$bold(float advance, Operation<GlyphInfo> original, @Local(argsOnly = true) TrueTypeGlyphProvider provider) {
        if (!((FontScale.Scalable) provider).aurora$tracked()) {
            return original.call(advance);
        }
        return new GlyphInfo() {
            @Override
            public float getAdvance() {
                return advance;
            }

            @Override
            public float getBoldOffset() {
                return 0.4F;
            }
        };
    }
}
