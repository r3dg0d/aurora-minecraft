package dev.vincentchambers.aurora.ui;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** AURORA's own interface sounds; every one of them is opt-in. */
public final class Sounds {
    private static final Holder<SoundEvent> CLICK = event("click");
    private static final Holder<SoundEvent> OPEN = event("open");
    private static final Holder<SoundEvent> CLOSE = event("close");

    private Sounds() {
    }

    private static Holder<SoundEvent> event(String name) {
        return Holder.direct(SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath(Aurora.MOD_ID, name)));
    }

    /** Returns true when the game's own click should not play. */
    public static boolean click(SoundManager manager) {
        AuroraConfig.Sound cfg = AuroraConfig.get().sound;
        if (!Aurora.enabled() || "vanilla".equals(cfg.mode)) {
            return false;
        }
        if ("aurora".equals(cfg.mode)) {
            manager.play(instance(CLICK, cfg.volume));
        }
        return true;
    }

    public static void screen(boolean opening) {
        AuroraConfig.Sound cfg = AuroraConfig.get().sound;
        if (Aurora.enabled() && "aurora".equals(cfg.mode)) {
            Minecraft.getInstance().getSoundManager().play(instance(opening ? OPEN : CLOSE, cfg.volume * 0.6F));
        }
    }

    private static SimpleSoundInstance instance(Holder<SoundEvent> sound, float volume) {
        //#if MC >= 26.4
        return SimpleSoundInstance.forUI(sound, 1.0F, volume);
        //#else
        //$$ return SimpleSoundInstance.forUI(sound.value(), 1.0F, volume);
        //#endif
    }
}
