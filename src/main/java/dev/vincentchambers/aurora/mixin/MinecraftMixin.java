package dev.vincentchambers.aurora.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.vincentchambers.aurora.Aurora;
import java.util.List;
import java.util.Optional;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.VanillaPackResources;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
    @Shadow
    @Final
    private VanillaPackResources vanillaPackResources;

    /** The loading screen draws before resource packs load, so AURORA's shape shaders join the game's own early set. */
    //#if MC >= 26.3
    @ModifyExpressionValue(method = "loadCriticalShaders", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/VanillaPackResources;asResourceManager()Lnet/minecraft/server/packs/resources/ResourceManager;"))
    private ResourceManager aurora$earlyShaders(ResourceManager vanilla) {
        var game = this.vanillaPackResources.fullResources();
        //#else
        //#if MC >= 26.2
        //$$ @ModifyExpressionValue(method = "loadCriticalShaders", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/VanillaPackResources;asProvider()Lnet/minecraft/server/packs/resources/ResourceProvider;"))
        //#else
        //$$ @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/packs/VanillaPackResources;asProvider()Lnet/minecraft/server/packs/resources/ResourceProvider;"))
        //#endif
        //$$ private net.minecraft.server.packs.resources.ResourceProvider aurora$earlyShaders(net.minecraft.server.packs.resources.ResourceProvider vanilla) {
        //$$ var game = this.vanillaPackResources;
        //#endif
        PackLocationInfo info = new PackLocationInfo("aurora_early", Component.literal("AURORA"), PackSource.BUILT_IN, Optional.empty());
        var root = FabricLoader.getInstance().getModContainer(Aurora.MOD_ID).orElseThrow().findPath("assets").orElseThrow().getParent();
        return new MultiPackResourceManager(PackType.CLIENT_RESOURCES, List.of(game, new PathPackResources(info, root)));
    }
}
