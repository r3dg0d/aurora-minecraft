package dev.vincentchambers.aurora.skin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.screen.Transitions;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Replaces vanilla container backgrounds with glass. Only textures known by name are touched, so a modded container
 * that ships its own background keeps it, labels included.
 */
public final class ContainerSkin {
    private static final String PREFIX = "textures/gui/container/";
    private static final Set<String> KNOWN = Set.of("anvil", "beacon", "blast_furnace", "brewing_stand", "cartography_table", "crafter", "crafting_table",
        "dispenser", "enchanting_table", "furnace", "generic_54", "grindstone", "hopper", "horse", "inventory", "loom", "nautilus", "shulker_box", "smithing",
        "smoker", "stonecutter", "villager");
    private static final int VANILLA_LABEL = 0xFF404040;

    private static SkinnedScreen screen;
    private static boolean skinned;

    /** Implemented on container screens. */
    public interface SkinnedScreen {
        int aurora$left();

        int aurora$top();

        int aurora$panelWidth();

        int aurora$panelHeight();
    }

    private ContainerSkin() {
    }

    public static void begin(@org.jspecify.annotations.Nullable SkinnedScreen s) {
        screen = s;
        skinned = false;
    }

    /** Whether the container being drawn right now has an AURORA panel, and so needs AURORA slots. */
    public static boolean skinned() {
        return skinned;
    }

    /** Vanilla draws labels in fixed dark grey, which only works on its own light panels. */
    public static int label(int color) {
        return color == VANILLA_LABEL && skinned && Transitions.inScreen() ? Draw.theme().textDim() : color;
    }

    public static boolean blit(GuiGraphicsExtractor g, Identifier id, int x, int y, float u, float v, int w, int h) {
        if (!Aurora.enabled() || !"minecraft".equals(id.getNamespace())) {
            return false;
        }
        String path = id.getPath();
        if (path.endsWith("menu_list_background.png") || path.endsWith("header_separator.png") || path.endsWith("footer_separator.png")
            || path.endsWith("tab_header_background.png")) {
            return true; // replaced by the sheet behind the whole menu
        }
        if (path.endsWith("menu_background.png") && h <= 30 && w <= 200) {
            return true; // the square plate behind a selected tab
        }
        if (path.equals("textures/gui/advancements/window.png") || path.startsWith("textures/gui/advancements/backgrounds/")) {
            return true; // AdvancementsScreenMixin draws the glass
        }
        if (!AuroraConfig.get().inventory.custom) {
            return false;
        }
        if (path.equals("textures/gui/recipe_book.png")) {
            Draw.panel(g, x, y, w, h, 12);
            Widgets.field(g, x + 23, y + 11, 84, 16, 0, true);
            return true;
        }
        if (screen == null || !path.startsWith(PREFIX)) {
            return false;
        }
        if (path.startsWith(PREFIX + "creative_inventory/")) {
            panel(g, x, y, screen.aurora$panelWidth(), screen.aurora$panelHeight());
            if (path.endsWith("tab_item_search.png")) {
                Widgets.field(g, x + 80, y + 4, 90, 12, 0, true);
            }
            if (path.endsWith("tab_inventory.png")) {
                Draw.fill(g, x + 73, y + 6, 32, 43, 5, Colors.alpha(Draw.theme().base(), 0.45F));
            } else {
                Draw.fill(g, x + 179, y + 18, 4, 110, 2, Widgets.veil(0.05F));
            }
            return true;
        }
        String name = path.substring(PREFIX.length(), path.length() - 4);
        if (!KNOWN.contains(name)) {
            return false;
        }
        if (u != 0 || v != 0) {
            return true; // continuation strips of the same background
        }
        panel(g, screen.aurora$left(), screen.aurora$top(), screen.aurora$panelWidth(), screen.aurora$panelHeight());
        decorate(g, name, screen.aurora$left(), screen.aurora$top());
        return true;
    }

    private static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        skinned = true;
        Draw.panel(g, x - 2, y - 2, w + 4, h + 4, 13);
    }

    /** Glass for a fixed-size window that is not a container. */
    public static void window(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        panel(g, x, y, w, h);
    }

    static void arrow(GuiGraphicsExtractor g, float x, float cy, float w, int color) {
        Draw.fill(g, x, cy - 1.25F, w, 2.5F, 1.25F, color);
    }

    private static void sign(GuiGraphicsExtractor g, String icon, float cx, float cy) {
        Draw.icon(g, icon, Draw.Type.ICON, cx, cy, Draw.theme().textDim());
    }

    /** What the vanilla texture paints besides slots. Coordinates are the texture's own. */
    private static void decorate(GuiGraphicsExtractor g, String name, int x, int y) {
        Theme t = Draw.theme();
        switch (name) {
            case "inventory" -> {
                Draw.fill(g, x + 26, y + 8, 49, 70, 7, Colors.alpha(t.base(), 0.45F));
                sign(g, Icons.ARROW_RIGHT_ALT, x + 143, y + 37);
            }
            case "crafting_table" -> sign(g, Icons.ARROW_RIGHT_ALT, x + 101, y + 43);
            case "furnace", "blast_furnace", "smoker" -> {
                arrow(g, x + 79, y + 42, 24, Widgets.veil(0.12F));
                Draw.icon(g, Icons.FIRE, Draw.Type.ICON, x + 63, y + 43, t.textDisabled());
            }
            case "anvil" -> {
                sign(g, Icons.ADD, x + 62, y + 56);
                sign(g, Icons.ARROW_RIGHT_ALT, x + 112, y + 56);
                Draw.icon(g, Icons.EDIT, Draw.Type.ICON_LARGE, x + 32, y + 23, t.textDim());
            }
            case "smithing" -> {
                sign(g, Icons.ARROW_RIGHT_ALT, x + 80, y + 56);
                Draw.fill(g, x + 121, y + 20, 40, 60, 7, Colors.alpha(t.base(), 0.4F));
            }
            case "grindstone" -> sign(g, Icons.ARROW_RIGHT_ALT, x + 106, y + 43);
            case "cartography_table" -> {
                sign(g, Icons.ADD, x + 41, y + 43);
                sign(g, Icons.ARROW_RIGHT_ALT, x + 134, y + 43);
                Draw.fill(g, x + 66, y + 12, 68, 68, 5, Colors.alpha(t.base(), 0.4F));
            }
            case "crafter" -> sign(g, Icons.ARROW_RIGHT_ALT, x + 101, y + 35);
            case "stonecutter" -> {
                Draw.fill(g, x + 50, y + 13, 68, 58, 5, Colors.alpha(t.base(), 0.35F));
                Draw.fill(g, x + 123, y + 15, 4, 54, 2, Widgets.veil(0.05F));
            }
            case "loom" -> {
                Draw.fill(g, x + 58, y + 11, 60, 60, 5, Colors.alpha(t.base(), 0.35F));
                Draw.fill(g, x + 123, y + 13, 4, 56, 2, Widgets.veil(0.05F));
            }
            case "enchanting_table" -> Draw.fill(g, x + 58, y + 12, 112, 61, 6, Colors.alpha(t.base(), 0.35F));
            case "horse", "nautilus" -> Draw.fill(g, x + 26, y + 18, 52, 52, 6, Colors.alpha(t.base(), 0.45F));
            case "brewing_stand" -> {
                Draw.fill(g, x + 60, y + 44, 18, 4, 2, Widgets.veil(0.1F));
                Draw.fill(g, x + 100, y + 17, 2.5F, 27, 1.25F, Widgets.veil(0.12F));
                Draw.fill(g, x + 87.5F, y + 35, 1, 14, 0.5F, Widgets.veil(0.18F));
                Draw.fill(g, x + 65, y + 47.5F, 46, 1, 0.5F, Widgets.veil(0.18F));
            }
            case "villager" -> {
                Draw.fill(g, x + 5, y + 18, 89, 141, 6, Colors.alpha(t.base(), 0.3F));
                sign(g, Icons.ARROW_RIGHT_ALT, x + 197, y + 44);
            }
            case "beacon" -> Draw.fill(g, x + 8, y + 8, 214, 92, 8, Widgets.veil(0.035F));
            default -> {
            }
        }
    }
}
