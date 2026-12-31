package dev.vincentchambers.aurora.skin;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.core.Colors;
import dev.vincentchambers.aurora.hud.HudRenderer;
import dev.vincentchambers.aurora.render.Draw;
import dev.vincentchambers.aurora.theme.Theme;
import dev.vincentchambers.aurora.ui.Icons;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;

/**
 * Redraws the game's interface sprites with AURORA surfaces. Working at sprite level means every vanilla screen, and
 * modded screens built from vanilla widgets, are restyled without touching their layout or behaviour. Anything not
 * recognised here is drawn exactly as before.
 */
public final class SpriteSkin {
    private static final Map<String, String> GLYPHS = Map.ofEntries(
        Map.entry("icon/language", Icons.LANGUAGE), Map.entry("icon/accessibility", Icons.ACCESSIBILITY), Map.entry("icon/search", Icons.SEARCH),
        Map.entry("icon/info", Icons.INFO), Map.entry("icon/checkmark", Icons.CHECK), Map.entry("pause_menu/bug", Icons.WARNING),
        Map.entry("pause_menu/feedback", Icons.EDIT),
        Map.entry("pause_menu/player_reporting", Icons.CHAT), Map.entry("pause_menu/social_interactions", Icons.PERSON), Map.entry("pause_menu/other_players", Icons.GROUP), Map.entry("friends/friends", Icons.PERSON),
        Map.entry("widget/page_forward", Icons.CHEVRON_RIGHT), Map.entry("widget/page_backward", Icons.BACK),
        Map.entry("recipe_book/page_forward", Icons.CHEVRON_RIGHT), Map.entry("recipe_book/page_backward", Icons.BACK),
        Map.entry("widget/cross_button", Icons.CLOSE), Map.entry("transferable_list/select", Icons.CHEVRON_RIGHT),
        Map.entry("transferable_list/unselect", Icons.BACK), Map.entry("world_list/join", Icons.PLAY), Map.entry("server_list/join", Icons.PLAY),
        Map.entry("friends/accept", Icons.CHECK), Map.entry("friends/reject", Icons.CLOSE), Map.entry("friends/cancel", Icons.CLOSE),
        Map.entry("pending_invite/accept", Icons.CHECK), Map.entry("pending_invite/reject", Icons.CLOSE),
        Map.entry("container/beacon/confirm", Icons.CHECK), Map.entry("container/beacon/cancel", Icons.CLOSE));

    private static float sliderX;
    private static float sliderY;
    private static float sliderW;

    private SpriteSkin() {
    }

    /** Returns true when the sprite was handled. */
    public static boolean draw(GuiGraphicsExtractor g, Identifier id, int x, int y, int w, int h, int color) {
        if (!Aurora.enabled() || !"minecraft".equals(id.getNamespace()) || w <= 0 || h <= 0) {
            return false;
        }
        String path = id.getPath();
        int slash = path.indexOf('/');
        if (slash < 0) {
            return false;
        }
        float alpha = (color >>> 24) / 255.0F;
        boolean hot = path.endsWith("_highlighted") || path.endsWith("_focused");
        String base = hot ? path.substring(0, path.lastIndexOf('_')) : path;
        String glyph = GLYPHS.get(base);
        if (glyph != null) {
            float hover = HoverCache.value(base, x, y, hot);
            Draw.withAlpha(alpha, () -> Draw.icon(g, glyph, w >= 28 ? Draw.Type.ICON_LARGE : Draw.Type.ICON, x + w * 0.5F, y + h * 0.5F,
                hot ? Colors.mix(Draw.theme().text(), Draw.theme().accentText(), hover) : Draw.theme().text()));
            return true;
        }
        return switch (path.substring(0, slash)) {
            case "widget" -> widget(g, base.substring(7), hot, x, y, w, h, alpha);
            case "tooltip" -> tooltip(g, path, x, y, w, h, alpha);
            case "container" -> container(g, base.substring(10), hot, x, y, w, h, alpha);
            case "recipe_book" -> recipeBook(g, base.substring(12), hot, x, y, w, h, alpha);
            case "advancements" -> advancement(g, path.substring(13), x, y, w, h);
            case "boss_bar" -> bossBar(g, path.substring(9), x, y, w, h);
            case "toast" -> toast(g, path, x, y, w, h);
            case "popup", "social_interactions" -> panel(g, path, x, y, w, h);
            case "hud" -> hud(g, path, x, y, w, h);
            default -> false;
        };
    }

    private static boolean widget(GuiGraphicsExtractor g, String name, boolean hot, int x, int y, int w, int h, float alpha) {
        Theme t = Draw.theme();
        switch (name) {
            case "button", "realms_button" -> {
                float hover = HoverCache.value(name, x, y, hot);
                Widgets.button(g, x, y, w, h, ButtonStyle.Kind.STANDARD, true, hover, 0, false, alpha);
            }
            case "button_disabled", "realms_button_disabled" -> Widgets.button(g, x, y, w, h, ButtonStyle.Kind.STANDARD, false, 0, 0, false, alpha);
            case "slider" -> {
                sliderX = x;
                sliderY = y;
                sliderW = w;
            }
            case "slider_handle" -> {
                if (sliderY != y || x < sliderX || x > sliderX + sliderW) {
                    return false;
                }
                float value = (x - sliderX) / Math.max(1.0F, sliderW - 8.0F);
                Widgets.slider(g, sliderX, y, sliderW, h, value, true, HoverCache.value(name, (int) sliderX, y, hot), false, alpha);
            }
            case "text_field" -> Widgets.field(g, x, y, w, h, HoverCache.value(name, x, y, hot), true);
            case "checkbox", "checkbox_selected" -> Widgets.checkbox(g, x, y, Math.min(w, h), name.endsWith("selected"), HoverCache.value("cb", x, y, hot), alpha);
            case "scroller" -> Draw.fill(g, x + w * 0.25F, y, w * 0.5F, h, w * 0.25F, Widgets.veil(0.32F));
            case "scroller_background" -> Draw.fill(g, x + w * 0.25F, y, w * 0.5F, h, w * 0.25F, Widgets.veil(0.05F));
            case "tab" -> Draw.fill(g, x + 1, y + 2, w - 2, h - 4, 6, Widgets.veil(0.09F * HoverCache.value("tab", x, y, hot)));
            case "tab_selected" -> {
                Draw.fill(g, x + 1, y + 2, w - 2, h - 4, 6, Widgets.veil(0.12F));
            }
            case "locked_button", "unlocked_button", "locked_button_disabled", "unlocked_button_disabled" -> {
                Widgets.button(g, x, y, w, h, ButtonStyle.Kind.STANDARD, !name.endsWith("disabled"), HoverCache.value(name, x, y, hot), 0, false, alpha);
                Draw.icon(g, Icons.SHIELD, name.startsWith("un") ? Draw.Type.ICON : Draw.Type.ICON_FILLED, x + w * 0.5F, y + h * 0.5F, t.text());
            }
            case "slot_frame" -> Widgets.slot(g, x, y, Math.min(w, h));
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean tooltip(GuiGraphicsExtractor g, String path, int x, int y, int w, int h, float alpha) {
        if (path.equals("tooltip/frame")) {
            return true;
        }
        if (!path.equals("tooltip/background")) {
            return false;
        }
        // The sprite carries a 9 unit margin around the padded content.
        float px = x + 7.0F, py = y + 7.0F, pw = w - 14.0F, ph = h - 14.0F;
        Draw.shadow(g, px, py + 1, pw, ph, 6, 6, 0.45F);
        Draw.glass(g, px, py, pw, ph, 6, Draw.theme().surface(), Draw.theme().glassTooltip());
        return true;
    }

    private static boolean container(GuiGraphicsExtractor g, String name, boolean hot, int x, int y, int w, int h, float alpha) {
        Theme t = Draw.theme();
        if (name.startsWith("creative_inventory/tab_")) {
            boolean selected = !name.contains("unselected");
            boolean top = name.contains("tab_top");
            float ty = top ? y + 3 : y + 1;
            Draw.glass(g, x + 1, ty, w - 2, h - 4, 7, selected ? t.primary() : t.base(), selected ? 0.55F : t.glassPanel());
            return true;
        }
        switch (name) {
            case "slot" -> Widgets.slot(g, x, y, Math.min(w, h));
            case "slot_highlight_back" -> Widgets.slotHighlight(g, x + 3, y + 3, w - 6, 1.0F);
            case "slot_highlight_front" -> {
            }
            case "creative_inventory/scroller", "loom/scroller", "stonecutter/scroller", "villager/scroller" ->
                Draw.fill(g, x + w * 0.5F - 2, y, 4, h, 2, Widgets.veil(0.4F));
            case "creative_inventory/scroller_disabled", "loom/scroller_disabled", "stonecutter/scroller_disabled", "villager/scroller_disabled" ->
                Draw.fill(g, x + w * 0.5F - 2, y, 4, h, 2, Widgets.veil(0.12F));
            case "stonecutter/recipe", "loom/pattern", "enchanting_table/enchantment_slot", "beacon/button" ->
                Draw.fill(g, x + 0.5F, y + 0.5F, w - 1, h - 1, 4, Widgets.veil(0.07F + 0.08F * HoverCache.value(name, x, y, hot)));
            case "stonecutter/recipe_selected", "loom/pattern_selected", "beacon/button_selected" ->
                Draw.fill(g, x + 0.5F, y + 0.5F, w - 1, h - 1, 4, Colors.alpha(t.primary(), 0.55F));
            case "enchanting_table/enchantment_slot_disabled", "beacon/button_disabled" -> Draw.fill(g, x + 0.5F, y + 0.5F, w - 1, h - 1, 4, Widgets.veil(0.025F));
            case "anvil/text_field" -> Widgets.field(g, x, y, w, h, 1.0F, true);
            case "anvil/text_field_disabled" -> Widgets.field(g, x, y, w, h, 0.0F, false);
            case "inventory/effect_background", "inventory/effect_background_ambient" -> Draw.panel(g, x, y, w, h, 7);
            case "furnace/burn_progress", "blast_furnace/burn_progress", "smoker/burn_progress" -> ContainerSkin.arrow(g, x, y + 8, w, t.primary());
            case "furnace/lit_progress", "blast_furnace/lit_progress", "smoker/lit_progress" ->
                Draw.icon(g, Icons.FIRE, Draw.Type.ICON_FILLED, x + 7, y + 7, t.warning());
            case "anvil/error", "smithing/error", "grindstone/error", "cartography_table/error", "loom/error", "villager/out_of_stock" ->
                Draw.icon(g, Icons.CLOSE, Draw.Type.ICON, x + w * 0.5F, y + h * 0.5F, t.error());
            case "crafter/disabled_slot" -> Draw.icon(g, Icons.CLOSE, Draw.Type.ICON, x + w * 0.5F, y + h * 0.5F, t.textDisabled());
            case "horse/chest_slots" -> {
                for (int sy = 0; sy + 18 <= h; sy += 18) {
                    for (int sx = 0; sx + 18 <= w; sx += 18) {
                        Widgets.slot(g, x + sx, y + sy, 18);
                    }
                }
            }
            case "villager/trade_arrow" -> Draw.icon(g, Icons.ARROW_RIGHT_ALT, Draw.Type.ICON, x + w * 0.5F, y + h * 0.5F, t.textDim());
            case "villager/trade_arrow_out_of_stock" -> Draw.icon(g, Icons.CLOSE, Draw.Type.ICON, x + w * 0.5F, y + h * 0.5F, t.error());
            case "villager/experience_bar_background" -> Draw.fill(g, x, y, w, h, 2, Widgets.veil(0.1F));
            case "villager/experience_bar_current" -> Draw.fill(g, x, y, w, h, 2, t.primary());
            case "villager/experience_bar_result" -> Draw.fill(g, x, y, w, h, 2, Colors.alpha(t.secondary(), 0.7F));
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean recipeBook(GuiGraphicsExtractor g, String name, boolean hot, int x, int y, int w, int h, float alpha) {
        Theme t = Draw.theme();
        float hover = HoverCache.value(name, x, y, hot);
        switch (name) {
            case "button" -> {
                Widgets.button(g, x, y, w, h, ButtonStyle.Kind.STANDARD, true, hover, 0, false, alpha);
                Draw.icon(g, Icons.BOOK, Draw.Type.ICON, x + w * 0.5F, y + h * 0.5F, t.text());
            }
            case "filter_enabled", "furnace_filter_enabled", "filter_disabled", "furnace_filter_disabled" -> {
                boolean on = name.endsWith("enabled");
                Draw.fill(g, x, y, w, h, 5, on ? t.primary() : Widgets.veil(0.07F + 0.07F * hover));
                Draw.icon(g, Icons.TUNE, Draw.Type.ICON, x + w * 0.5F, y + h * 0.5F, on ? t.onPrimary() : t.textDim());
            }
            case "slot_craftable", "slot_many_craftable" -> Draw.fill(g, x + 1, y + 1, w - 2, h - 2, 4, Widgets.veil(0.08F));
            case "slot_uncraftable", "slot_many_uncraftable" -> Draw.fill(g, x + 1, y + 1, w - 2, h - 2, 4, Colors.alpha(t.error(), 0.13F));
            case "slot_highlight_back" -> Widgets.slotHighlight(g, x + 3, y + 3, w - 6, 1.0F);
            case "slot_highlight_front" -> {
            }
            case "overlay_recipe" -> Draw.popup(g, x, y, w, h, 7);
            case "crafting_overlay", "furnace_overlay" -> Draw.fill(g, x + 1, y + 1, w - 2, h - 2, 4, Widgets.veil(0.09F + 0.08F * hover));
            case "crafting_overlay_disabled", "furnace_overlay_disabled" -> Draw.fill(g, x + 1, y + 1, w - 2, h - 2, 4, Colors.alpha(t.error(), 0.14F + 0.08F * hover));
            case "tab" -> Draw.glass(g, x + 2, y + 1, w - 4, h - 2, 7, t.base(), t.glassPanel());
            case "tab_selected" -> Draw.glass(g, x, y + 1, w - 2, h - 2, 7, t.primary(), 0.55F);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean advancement(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
        Theme t = Draw.theme();
        boolean done = name.endsWith("_obtained");
        if (name.startsWith("tab_")) {
            boolean selected = name.endsWith("_selected");
            Draw.glass(g, x + 2, y + 2, w - 4, h - 4, 7, selected ? t.primary() : t.base(), selected ? 0.55F : t.glassPanel());
            return true;
        }
        switch (name) {
            case "title_box" -> Draw.popup(g, x, y, w, h, 7);
            case "box_obtained", "box_unobtained" -> Draw.fill(g, x, y + 1, w, h - 2, 7, done ? t.primaryContainer() : t.surfaceHighest());
            default -> {
                if (!name.contains("_frame_")) {
                    return false;
                }
                // Task, goal and challenge keep distinct outlines: rounded square, circle, and a ringed circle.
                float r = name.startsWith("task") ? 7 : 12;
                Draw.fill(g, x + 1, y + 1, w - 2, h - 2, r, done ? t.primary() : t.surfaceHighest());
                Draw.stroke(g, x + 1, y + 1, w - 2, h - 2, r, 1.0F, done ? t.accentText() : t.outline());
                if (name.startsWith("challenge")) {
                    Draw.stroke(g, x - 1, y - 1, w + 2, h + 2, 14, 1.0F, t.tertiary());
                }
            }
        }
        return true;
    }

    private static boolean bossBar(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
        if (name.startsWith("notched_")) {
            int n = Integer.parseInt(name.substring(8, name.indexOf('_', 8)));
            if (name.endsWith("background")) {
                for (int i = 1; i < n; i++) {
                    Draw.fill(g, x + 182.0F * i / n - 0.25F, y + 0.5F, 0.5F, h - 1, 0, Colors.alpha(Draw.theme().base(), 0.6F));
                }
            }
            return true;
        }
        Theme t = Draw.theme();
        if (name.endsWith("_background")) {
            Draw.shadow(g, x, y, w, h, h * 0.5F, 4, 0.35F);
            Draw.fill(g, x, y, w, h, h * 0.5F, Colors.alpha(t.base(), 0.55F));
            return true;
        }
        int c = switch (name.substring(0, name.indexOf('_'))) {
            case "pink" -> Colors.mix(t.error(), 0xFFFFB0E0, 0.5F);
            case "red" -> t.error();
            case "green" -> t.success();
            case "yellow" -> t.warning();
            case "purple" -> Colors.mix(t.primary(), 0xFFC38CFF, 0.75F);
            case "white" -> t.text();
            default -> t.primary();
        };
        Draw.gradientH(g, x, y, w, h, h * 0.5F, Colors.mix(c, 0xFF000000, 0.22F), c);
        return true;
    }

    private static boolean toast(GuiGraphicsExtractor g, String path, int x, int y, int w, int h) {
        switch (path) {
            case "toast/advancement", "toast/recipe", "toast/system", "toast/tutorial", "toast/now_playing" -> {
                Draw.shadow(g, x + 2, y + 4, w - 4, h - 4, 9, 8, 0.4F);
                Draw.glass(g, x + 2, y + 2, w - 4, h - 4, 9, Draw.theme().surface(), Draw.theme().glassPopup());
                return true;
            }
            default -> {
                return false;
            }
        }
    }

    private static boolean panel(GuiGraphicsExtractor g, String path, int x, int y, int w, int h) {
        if (path.endsWith("/background")) {
            Draw.panel(g, x, y, w, h, 12);
            return true;
        }
        return false;
    }

    private static boolean hud(GuiGraphicsExtractor g, String path, int x, int y, int w, int h) {
        if (path.equals("hud/effect_background") || path.equals("hud/effect_background_ambient")) {
            Draw.glass(g, x, y, w, h, 7, path.endsWith("ambient") ? Draw.theme().primary() : Draw.theme().base(), path.endsWith("ambient") ? 0.35F : Draw.theme().glassPopup());
            return true;
        }
        if (w != 182 || !HudRenderer.active()) {
            return false;
        }
        Theme t = Draw.theme();
        float by = y + 1.0F, bh = 3.0F;
        switch (path) {
            case "hud/experience_bar_background", "hud/locator_bar_background", "hud/jump_bar_background" -> {
                Draw.shadow(g, x, by, w, bh, 1.5F, 3, 0.3F);
                Draw.fill(g, x, by, w, bh, 1.5F, Colors.alpha(t.base(), 0.55F));
            }
            case "hud/experience_bar_progress" -> Draw.gradientH(g, x, by, w, bh, 1.5F, Colors.mix(t.success(), t.primary(), 0.35F), t.success());
            case "hud/jump_bar_progress" -> Draw.gradientH(g, x, by, w, bh, 1.5F, t.primary(), t.accentText());
            case "hud/jump_bar_cooldown" -> Draw.fill(g, x, by, w, bh, 1.5F, Colors.alpha(t.error(), 0.6F));
            default -> {
                return false;
            }
        }
        return true;
    }
}
