package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.font.GlyphProvider;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.render.FontScale;
import it.unimi.dsi.fastutil.ints.IntSet;
import it.unimi.dsi.fastutil.ints.IntSets;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(TrueTypeGlyphProviderDefinition.class)
abstract class TrueTypeDefinitionMixin {
    @Shadow
    @Final
    private Identifier location;
    @Shadow
    @Final
    private float size;
    @Shadow
    @Final
    private TrueTypeGlyphProviderDefinition.Shift shift;
    @Shadow
    @Final
    private String skip;

    @WrapMethod(method = "load")
    private GlyphProvider aurora$load(ResourceManager resources, Operation<GlyphProvider> original) {
        if (!Aurora.MOD_ID.equals(this.location.getNamespace())) {
            return original.call(resources);
        }
        boolean replacesGameFont = this.skip.contains("\uE7FF");
        if (replacesGameFont && !(Aurora.enabled() && AuroraConfig.get().general.font)) {
            return new GlyphProvider() {
                @Override
                public IntSet getSupportedGlyphs() {
                    return IntSets.EMPTY_SET;
                }
            };
        }
        GlyphProvider provider = original.call(resources);
        if (provider instanceof FontScale.Scalable s) {
            s.aurora$track(this.size, this.shift.x(), this.shift.y());
            FontScale.register(s);
        }
        return provider;
    }
}
