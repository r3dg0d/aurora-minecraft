package dev.vincentchambers.aurora.hud;

import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.render.Draw;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Applies user placement to HUD elements and remembers where each one sits by default, for the editor. */
public final class HudLayout {
    public record Bounds(float x, float y, float w, float h) {
    }

    private static final Map<String, Bounds> DEFAULTS = new LinkedHashMap<>();
    private static final AuroraConfig.Placement HOME = new AuroraConfig.Placement();

    private HudLayout() {
    }

    public static Map<String, Bounds> known() {
        return DEFAULTS;
    }

    public static AuroraConfig.Placement placement(String id) {
        return AuroraConfig.get().hud.layout.getOrDefault(id, HOME);
    }

    /** Notes where something sits by default without drawing it. */
    public static void record(String id, float x, float y, float w, float h) {
        DEFAULTS.put(id, new Bounds(x, y, w, h));
    }

    public static void draw(GuiGraphicsExtractor g, String id, float x, float y, float w, float h, Runnable body) {
        DEFAULTS.put(id, new Bounds(x + g.pose().m20(), y + g.pose().m21(), w, h)); // screen position, including the lift of the hotbar group
        AuroraConfig.Placement p = placement(id);
        if (p == HOME) {
            body.run();
            return;
        }
        if (!p.visible) {
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate(x + p.x, y + p.y).scale(p.scale).translate(-x, -y);
        Draw.withAlpha(p.opacity, body);
        g.pose().popMatrix();
    }
}
