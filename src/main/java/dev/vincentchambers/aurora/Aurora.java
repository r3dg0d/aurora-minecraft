package dev.vincentchambers.aurora;

import dev.vincentchambers.aurora.api.AuroraApi;
import dev.vincentchambers.aurora.api.AuroraPlugin;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.config.ConfigIO;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Motion;
import dev.vincentchambers.aurora.input.Keys;
import dev.vincentchambers.aurora.skin.Tooltips;
import dev.vincentchambers.aurora.world.Ambience;
import dev.vincentchambers.aurora.render.AdaptiveQuality;
import dev.vincentchambers.aurora.render.FontScale;
import dev.vincentchambers.aurora.theme.Themes;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class Aurora implements ClientModInitializer {
    public static final String MOD_ID = "aurora";
    public static final Logger LOGGER = LoggerFactory.getLogger("AURORA");

    @Override
    public void onInitializeClient() {
        ConfigIO.init(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID));
        AuroraApi api = new AuroraApi();
        FabricLoader.getInstance().getEntrypointContainers(MOD_ID, AuroraPlugin.class).forEach(plugin -> {
            try {
                plugin.getEntrypoint().register(api);
            } catch (Throwable e) {
                LOGGER.error("Extension {} failed to register", plugin.getProvider().getMetadata().getId(), e);
            }
        });
        Keys.register();
        Tooltips.register();
        Ambience.register();
        applyConfig();
    }

    /** Re-derives everything that is computed from settings. Call after any change. */
    public static void applyConfig() {
        AuroraConfig.MotionSection m = AuroraConfig.get().motion;
        Motion.configure(m.enabled, m.reduced, m.speed);
        Themes.reload();
    }

    public static boolean enabled() {
        return AuroraConfig.get().general.enabled;
    }

    /** Start of GUI extraction, once per rendered frame. */
    public static void beginFrame(Minecraft minecraft) {
        Clock.beginFrame(System.nanoTime());
        AdaptiveQuality.frame(Clock.delta());
        Themes.poll(Clock.now());
        FontScale.sync(minecraft);
    }
}
