package dev.vincentchambers.aurora.hud;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.api.HudWidget;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Optional information pills. All are off until enabled in the HUD editor. */
public final class HudWidgets {
    private static final Map<String, HudWidget> WIDGETS = new LinkedHashMap<>();
    private static final String[] COMPASS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

    static {
        register(new Pill("coordinates", "Coordinates", Icons.GRID, mc -> {
            var p = mc.player.blockPosition();
            return p.getX() + "  " + p.getY() + "  " + p.getZ();
        }));
        register(new Pill("direction", "Direction", Icons.GLOBE, mc -> COMPASS[Mth.floor(Mth.wrapDegrees(mc.player.getYRot()) / 45.0F + 0.5F) & 7]));
        register(new Pill("fps", "Frame rate", Icons.SPEED, mc -> mc.getFps() + " fps"));
        register(new Pill("clock", "World time", Icons.CLOCK, mc -> {
            int minutes = (int) (Math.floorMod(mc.level.getDefaultClockTime() + 6000L, 24000L) * 60L / 1000L);
            return String.format("%02d:%02d", minutes / 60, minutes % 60);
        }));
    }

    private HudWidgets() {
    }

    public static void register(HudWidget widget) {
        if (WIDGETS.putIfAbsent(widget.id(), widget) != null) {
            Aurora.LOGGER.warn("HUD widget {} is already registered", widget.id());
        }
    }

    public static boolean isWidget(String id) {
        return WIDGETS.containsKey(id);
    }

    public static String name(String id) {
        HudWidget w = WIDGETS.get(id);
        return w != null ? w.name() : Component.translatable("aurora.hud." + id).getString();
    }

    /** {@code editing} also records hidden widgets, so the editor can offer them. */
    public static void draw(GuiGraphicsExtractor g, Minecraft mc, boolean editing) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        float y = 6.0F;
        for (HudWidget w : WIDGETS.values()) {
            AuroraConfig.Placement p = AuroraConfig.get().hud.layout.get(w.id());
            if (!editing && (p == null || !p.visible)) {
                continue;
            }
            float home = 6.0F + 18.0F * indexOf(w.id());
            try {
                HudLayout.draw(g, w.id(), 6, home, w.width(mc), w.height(mc), () -> {
                    g.pose().pushMatrix();
                    g.pose().translate(6, home);
                    w.draw(g, mc);
                    g.pose().popMatrix();
                });
            } catch (RuntimeException e) {
                Aurora.LOGGER.error("HUD widget {} failed and was hidden", w.id(), e);
                AuroraConfig.get().hud.layout.computeIfAbsent(w.id(), k -> new AuroraConfig.Placement()).visible = false;
            }
        }
    }

    private static int indexOf(String id) {
        int i = 0;
        for (String key : WIDGETS.keySet()) {
            if (key.equals(id)) {
                return i;
            }
            i++;
        }
        return i;
    }

    private record Pill(String id, String name, String icon, Function<Minecraft, String> value) implements HudWidget {
        @Override
        public float width(Minecraft mc) {
            return Draw.width(Draw.styled(this.value.apply(mc), Draw.Type.LABEL)) + 22.0F;
        }

        @Override
        public float height(Minecraft mc) {
            return 15.0F;
        }

        @Override
        public void draw(GuiGraphicsExtractor g, Minecraft mc) {
            Theme t = Draw.theme();
            float w = this.width(mc);
            Draw.glass(g, 0, 0, w, 15, 7.5F, t.base(), t.glassCard());
            Draw.icon(g, this.icon, Draw.Type.ICON_SMALL, 9, 7.5F, t.accentText());
            Draw.text(g, Draw.styled(this.value.apply(mc), Draw.Type.LABEL), 16, 3.5F, t.text());
        }
    }
}
