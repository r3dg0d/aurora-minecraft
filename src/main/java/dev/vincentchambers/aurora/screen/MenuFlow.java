package dev.vincentchambers.aurora.screen;

import dev.vincentchambers.aurora.skin.ButtonStyle;
import dev.vincentchambers.aurora.ui.Icons;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/**
 * Re-flows the buttons a vanilla menu created into a compact column. It works on whatever buttons exist, in the order
 * they were added, so entries from other mods, server links and conditional options all keep their place.
 */
public final class MenuFlow {
    private record Look(String icon, ButtonStyle.Kind kind) {
    }

    private static final Map<String, Look> LOOKS = Map.ofEntries(
        Map.entry("menu.singleplayer", new Look(Icons.PLAY, ButtonStyle.Kind.PRIMARY)),
        Map.entry("menu.playdemo", new Look(Icons.PLAY, ButtonStyle.Kind.PRIMARY)),
        Map.entry("menu.multiplayer", new Look(Icons.GLOBE, ButtonStyle.Kind.STANDARD)),
        Map.entry("menu.online", new Look(Icons.CLOUD, ButtonStyle.Kind.STANDARD)),
        Map.entry("menu.options", new Look(Icons.SETTINGS, ButtonStyle.Kind.STANDARD)),
        Map.entry("options.worldOptions.button", new Look(Icons.LANDSCAPE, ButtonStyle.Kind.STANDARD)),
        Map.entry("menu.quit", new Look(Icons.POWER, ButtonStyle.Kind.DANGER)),
        Map.entry("menu.returnToGame", new Look(Icons.PLAY, ButtonStyle.Kind.PRIMARY)),
        Map.entry("gui.advancements", new Look(Icons.TROPHY, ButtonStyle.Kind.STANDARD)),
        Map.entry("gui.stats", new Look(Icons.CHART, ButtonStyle.Kind.STANDARD)),
        Map.entry("menu.returnToMenu", new Look(Icons.LOGOUT, ButtonStyle.Kind.DANGER)),
        Map.entry("menu.disconnect", new Look(Icons.LOGOUT, ButtonStyle.Kind.DANGER)),
        Map.entry("menu.shareToLan", new Look(Icons.LAN, ButtonStyle.Kind.STANDARD)),
        Map.entry("modmenu.title", new Look(Icons.EXTENSION, ButtonStyle.Kind.STANDARD)));

    private static final int GAP = 4;
    private static final int ROW = 22;

    private MenuFlow() {
    }

    public static String key(Component c) {
        return c.getContents() instanceof TranslatableContents t ? t.getKey() : "";
    }

    private static void dress(AbstractWidget w) {
        Look look = LOOKS.get(key(w.getMessage()));
        ButtonStyle.apply(w, look == null ? null : look.icon, look == null ? ButtonStyle.Kind.STANDARD : look.kind, look != null);
    }

    /** Places {@code widgets} in a column at (x, y) and returns its height. Square icon buttons gather into one row. */
    public static int arrange(List<? extends AbstractWidget> widgets, int x, int y, int width, boolean iconsLast) {
        List<AbstractWidget> icons = new ArrayList<>();
        List<AbstractWidget> halves = new ArrayList<>();
        int cursor = y;
        boolean iconsPlaced = false;
        for (AbstractWidget w : widgets) {
            if (w.getWidth() <= 30) {
                icons.add(w);
            }
        }
        for (AbstractWidget w : widgets) {
            if (w.getWidth() <= 30) {
                if (!iconsLast && !iconsPlaced) {
                    cursor = flushHalves(halves, x, cursor, width);
                    cursor = placeIcons(icons, x, cursor, width);
                    iconsPlaced = true;
                }
                continue;
            }
            dress(w);
            if (w.getWidth() < 140) {
                halves.add(w);
                if (halves.size() == 2) {
                    cursor = flushHalves(halves, x, cursor, width);
                }
            } else {
                cursor = flushHalves(halves, x, cursor, width);
                cursor = put(w, x, cursor, width);
            }
        }
        cursor = flushHalves(halves, x, cursor, width);
        if (iconsLast) {
            cursor = placeIcons(icons, x, cursor, width);
        }
        return cursor - y - GAP;
    }

    private static int put(AbstractWidget w, int x, int y, int width) {
        w.setX(x);
        w.setY(y);
        w.setWidth(width);
        w.setHeight(ROW);
        return y + ROW + GAP;
    }

    private static int flushHalves(List<AbstractWidget> halves, int x, int y, int width) {
        if (halves.isEmpty()) {
            return y;
        }
        int each = (width - GAP * (halves.size() - 1)) / halves.size();
        int cx = x;
        for (AbstractWidget w : halves) {
            put(w, cx, y, each);
            cx += each + GAP;
        }
        halves.clear();
        return y + ROW + GAP;
    }

    private static int placeIcons(List<AbstractWidget> icons, int x, int y, int width) {
        if (icons.isEmpty()) {
            return y;
        }
        float each = (width - GAP * (icons.size() - 1)) / (float) icons.size();
        for (int i = 0; i < icons.size(); i++) {
            int left = x + Math.round(i * (each + GAP));
            put(icons.get(i), left, y, x + Math.round(i * (each + GAP) + each) - left);
        }
        return y + ROW + GAP;
    }
}
