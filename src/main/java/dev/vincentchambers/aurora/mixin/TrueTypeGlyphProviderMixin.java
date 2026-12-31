package dev.vincentchambers.aurora.mixin;

import com.mojang.blaze3d.font.TrueTypeGlyphProvider;
import dev.vincentchambers.aurora.render.FontScale;
import net.minecraft.client.gui.font.CodepointMap;
import net.minecraft.client.gui.font.providers.FreeTypeUtil;
import org.jspecify.annotations.Nullable;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.util.freetype.FT_Face;
import org.lwjgl.util.freetype.FT_Vector;
import org.lwjgl.util.freetype.FreeType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

@Mixin(TrueTypeGlyphProvider.class)
abstract class TrueTypeGlyphProviderMixin implements FontScale.Scalable {
    @Shadow
    private @Nullable FT_Face face;
    @Shadow
    @Final
    @Mutable
    private float oversample;
    @Shadow
    @Final
    private CodepointMap<TrueTypeGlyphProvider.GlyphEntry> glyphs;
    @Unique
    private float aurora$size;
    @Unique
    private float aurora$shiftX;
    @Unique
    private float aurora$shiftY;

    @Override
    public void aurora$track(float size, float shiftX, float shiftY) {
        this.aurora$size = size;
        this.aurora$shiftX = shiftX;
        this.aurora$shiftY = shiftY;
    }

    @Override
    public boolean aurora$tracked() {
        return this.aurora$size > 0.0F;
    }

    @Override
    public void aurora$rescale(float scale) {
        FT_Face f = this.face;
        if (f == null || scale == this.oversample) {
            return;
        }
        synchronized (f) {
            this.oversample = scale;
            int pixels = Math.max(1, Math.round(this.aurora$size * scale));
            FreeType.FT_Set_Pixel_Sizes(f, pixels, pixels);
            try (MemoryStack stack = MemoryStack.stackPush()) {
                // Whole physical pixels only: a fractional offset would soften every horizontal stem.
                FT_Vector v = FreeTypeUtil.setVector(FT_Vector.malloc(stack), Math.round(this.aurora$shiftX * scale), -Math.round(this.aurora$shiftY * scale));
                FreeType.FT_Set_Transform(f, null, v);
            }
            this.glyphs.forEach((codepoint, entry) -> entry.glyph = null);
        }
    }
}
