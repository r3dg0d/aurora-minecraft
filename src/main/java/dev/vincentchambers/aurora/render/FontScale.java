package dev.vincentchambers.aurora.render;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;

/** Keeps AURORA's outline fonts rasterised at exactly the physical pixel size implied by the GUI scale. */
public final class FontScale {
    public interface Scalable {
        void aurora$track(float size, float shiftX, float shiftY);

        void aurora$rescale(float oversample);

        /** Whether this is one of AURORA's own fonts. */
        boolean aurora$tracked();
    }

    private static final Set<Scalable> PROVIDERS = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    private static volatile int current = 2;

    private FontScale() {
    }

    public static void register(Scalable provider) {
        PROVIDERS.add(provider);
        provider.aurora$rescale(current);
    }

    public static void sync(Minecraft minecraft) {
        int scale = Math.max(1, minecraft.getWindow().getGuiScale());
        if (scale == current) {
            return;
        }
        current = scale;
        synchronized (PROVIDERS) {
            PROVIDERS.forEach(p -> p.aurora$rescale(scale));
        }
        minecraft.updateFontOptions(); // drops baked glyphs and measured widths
    }
}
