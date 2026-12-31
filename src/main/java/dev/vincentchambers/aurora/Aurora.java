package dev.vincentchambers.aurora;

import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.config.ConfigIO;
import dev.vincentchambers.aurora.core.Clock;
import dev.vincentchambers.aurora.core.Motion;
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
        Themes.poll(Clock.now());
        FontScale.sync(minecraft);
    }
}
