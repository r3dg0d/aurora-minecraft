package dev.vincentchambers.aurora.settings;

import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.config.ConfigIO;
import dev.vincentchambers.aurora.config.Materials;
import dev.vincentchambers.aurora.config.Presets;
import dev.vincentchambers.aurora.hud.HudEditorScreen;
import dev.vincentchambers.aurora.photo.PhotoScreen;
import dev.vincentchambers.aurora.theme.Themes;
import dev.vincentchambers.aurora.theme.editor.ThemeEditorScreen;
import dev.vincentchambers.aurora.ui.Icons;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.function.DoubleFunction;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** Every setting, once. The screen, search and reset all derive from this list. */
final class SettingsModel {
    record Category(String id, String icon, List<Setting> settings) {
    }

    private static final DoubleFunction<String> PERCENT = v -> Math.round(v * 100) + "%";
    private static final DoubleFunction<String> TIMES = v -> String.format(Locale.ROOT, "%.2f×", v);
    private static final AuroraConfig D = new AuroraConfig();

    private SettingsModel() {
    }

    private static AuroraConfig c() {
        return AuroraConfig.get();
    }

    private static Function<String, String> named(String prefix) {
        return v -> Component.translatable("aurora.value." + prefix + "." + v).getString();
    }

    private static Setting.Choice choice(String key, java.util.function.Supplier<String> get, java.util.function.Consumer<String> set, String fallback, String prefix, String... values) {
        return new Setting.Choice(key, get, set, fallback, () -> List.of(values), named(prefix));
    }

    static List<Category> categories() {
        return List.of(
            new Category("appearance", Icons.PALETTE, List.of(
                new Setting.Choice("theme", () -> c().theme.id, v -> c().theme.id = v, D.theme.id, Themes::ids, Themes::displayName),
                new Setting.Accent("accent", () -> c().theme.accent, v -> c().theme.accent = v),
                new Setting.Toggle("font", () -> c().general.font, v -> {
                    c().general.font = v;
                    Minecraft.getInstance().reloadResourcePacks();
                }, D.general.font),
                new Setting.Toggle("density", () -> c().general.desktopDensity, v -> {
                    c().general.desktopDensity = v;
                    Minecraft.getInstance().resizeGui();
                }, D.general.desktopDensity),
                new Setting.Header("theme_files"),
                new Setting.Action("theme_folder", Icons.FOLDER, () -> Folders.open(Themes.directory())),
                new Setting.Action("theme_export", Icons.SAVE, () -> {
                    try {
                        Themes.export(Themes.active(), "exported");
                    } catch (IOException e) {
                        Aurora.LOGGER.warn("Could not export the theme", e);
                    }
                }),
                new Setting.Action("theme_reload", Icons.REFRESH, Themes::reload),
                new Setting.Action("theme_editor", Icons.EDIT, () -> Minecraft.getInstance().gui.setScreen(new ThemeEditorScreen(Minecraft.getInstance().gui.screen()))))),
            new Category("glass", Icons.BLUR, List.of(
                new Setting.Choice("material", Materials::current, Materials::apply, "inir", Materials::ids, named("material")),
                new Setting.Toggle("blur", () -> c().glass.blur, v -> c().glass.blur = v, D.glass.blur),
                new Setting.Toggle("transparency", () -> c().glass.transparency, v -> c().glass.transparency = v, D.glass.transparency),
                new Setting.Slider("strength", () -> c().glass.strength, v -> c().glass.strength = v, D.glass.strength, 0.25F, 2.0F, 0.05F, PERCENT),
                new Setting.Slider("opacity", () -> c().glass.opacity, v -> c().glass.opacity = v, D.glass.opacity, 0.4F, 1.6F, 0.05F, PERCENT),
                new Setting.Slider("dim", () -> c().glass.dim, v -> c().glass.dim = v, D.glass.dim, 0.0F, 0.8F, 0.02F, PERCENT),
                new Setting.Slider("radius", () -> c().glass.radius, v -> c().glass.radius = v, D.glass.radius, 0.0F, 1.5F, 0.05F, PERCENT),
                new Setting.Slider("grain", () -> c().glass.grain, v -> c().glass.grain = v, D.glass.grain, 0.0F, 1.0F, 0.05F, PERCENT),
                new Setting.Toggle("highlight", () -> c().glass.highlight, v -> c().glass.highlight = v, D.glass.highlight),
                new Setting.Slider("shine", () -> c().glass.shine, v -> c().glass.shine = v, D.glass.shine, 0.0F, 1.0F, 0.05F, PERCENT),
                new Setting.Slider("refraction", () -> c().glass.refraction, v -> c().glass.refraction = v, D.glass.refraction, 0.0F, 1.0F, 0.05F, PERCENT),
                new Setting.Slider("clarity", () -> c().glass.clarity, v -> c().glass.clarity = v, D.glass.clarity, 0.0F, 1.0F, 0.05F, PERCENT),
                new Setting.Slider("border", () -> c().glass.border, v -> c().glass.border = v, D.glass.border, 0.0F, 1.0F, 0.05F, PERCENT),
                new Setting.Toggle("spotlight", () -> c().glass.spotlight, v -> c().glass.spotlight = v, D.glass.spotlight),
                new Setting.Toggle("shadows", () -> c().glass.shadows, v -> c().glass.shadows = v, D.glass.shadows))),
            new Category("motion", Icons.MOTION, List.of(
                new Setting.Toggle("motion", () -> c().motion.enabled, v -> c().motion.enabled = v, D.motion.enabled),
                new Setting.Toggle("reduced", () -> c().motion.reduced, v -> c().motion.reduced = v, D.motion.reduced),
                new Setting.Slider("speed", () -> c().motion.speed, v -> c().motion.speed = v, D.motion.speed, 0.5F, 2.0F, 0.05F, TIMES),
                new Setting.Toggle("parallax", () -> c().motion.parallax, v -> c().motion.parallax = v, D.motion.parallax))),
            new Category("menus", Icons.HOME, List.of(
                new Setting.Toggle("menu", () -> c().menu.custom, v -> c().menu.custom = v, D.menu.custom),
                choice("background", () -> c().menu.background, v -> c().menu.background = v, D.menu.background, "background", "valley", "forest", "city", "islands", "rain", "lake", "end", "aurora", "panorama"),
                choice("layout", () -> c().menu.layout, v -> c().menu.layout = v, D.menu.layout, "layout", "aurora", "minimal", "cinematic", "classic", "desktop"),
                choice("time", () -> c().menu.time, v -> c().menu.time = v, D.menu.time, "time", "scene", "clock", "day", "sunset", "night"),
                choice("season", () -> c().menu.season, v -> c().menu.season = v, D.menu.season, "season", "auto", "winter", "spring", "summer", "autumn"),
                new Setting.Slider("detail", () -> c().menu.detail, v -> c().menu.detail = v, D.menu.detail, 0.5F, 2.0F, 0.25F, PERCENT),
                new Setting.Toggle("dof", () -> c().menu.depthOfField, v -> c().menu.depthOfField = v, D.menu.depthOfField),
                new Setting.Toggle("recent", () -> c().menu.recent, v -> c().menu.recent = v, D.menu.recent),
                new Setting.Toggle("clock", () -> c().menu.clock, v -> c().menu.clock = v, D.menu.clock),
                new Setting.Toggle("pause", () -> c().menu.customPause, v -> c().menu.customPause = v, D.menu.customPause))),
            new Category("hud", Icons.DASHBOARD, List.of(
                new Setting.Toggle("hud", () -> c().hud.custom, v -> c().hud.custom = v, D.hud.custom),
                choice("hud_style", () -> c().hud.style, v -> c().hud.style = v, D.hud.style, "hud_style", "aurora", "classic", "minimal", "immersive"),
                new Setting.Action("hud_editor", Icons.EDIT, () -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.level != null) {
                        mc.gui.setScreen(new HudEditorScreen(mc.gui.screen()));
                    }
                }),
                choice("gauges", () -> c().hud.gauges, v -> c().hud.gauges = v, D.hud.gauges, "gauges", "continuous", "segmented", "numeric", "hybrid", "original"),
                new Setting.Toggle("magnify", () -> c().hud.magnify, v -> c().hud.magnify = v, D.hud.magnify),
                new Setting.Toggle("hud_rarity", () -> c().hud.rarity, v -> c().hud.rarity = v, D.hud.rarity))),
            new Category("inventory", Icons.INVENTORY, List.of(
                new Setting.Toggle("inventory", () -> c().inventory.custom, v -> c().inventory.custom = v, D.inventory.custom),
                new Setting.Toggle("blur_world", () -> c().inventory.blurWorld, v -> c().inventory.blurWorld = v, D.inventory.blurWorld),
                new Setting.Toggle("item_motion", () -> c().inventory.motion, v -> c().inventory.motion = v, D.inventory.motion),
                new Setting.Toggle("rarity", () -> c().inventory.rarity, v -> c().inventory.rarity = v, D.inventory.rarity),
                new Setting.Toggle("tooltips", () -> c().inventory.tooltips, v -> c().inventory.tooltips = v, D.inventory.tooltips))),
            new Category("chat", Icons.CHAT, List.of(
                new Setting.Toggle("chat", () -> c().chat.custom, v -> c().chat.custom = v, D.chat.custom),
                new Setting.Toggle("chat_motion", () -> c().chat.animateMessages, v -> c().chat.animateMessages = v, D.chat.animateMessages),
                choice("chat_style", () -> c().chat.style, v -> c().chat.style = v, D.chat.style, "chat_style", "inir", "minimal", "terminal", "messaging", "classic"),
                new Setting.Slider("chat_opacity", () -> c().chat.opacity, v -> c().chat.opacity = v, D.chat.opacity, 0.2F, 1.0F, 0.05F, PERCENT),
                new Setting.Toggle("avatars", () -> c().chat.avatars, v -> c().chat.avatars = v, D.chat.avatars),
                new Setting.Toggle("timestamps", () -> c().chat.timestamps, v -> c().chat.timestamps = v, D.chat.timestamps))),
            new Category("world", Icons.LANDSCAPE, List.of(
                choice("auroras", () -> c().world.auroras, v -> c().world.auroras = v, D.world.auroras, "auroras", "off", "rare", "natural", "frequent", "always", "cinematic"),
                new Setting.Slider("aurora_intensity", () -> c().world.auroraIntensity, v -> c().world.auroraIntensity = v, D.world.auroraIntensity, 0.1F, 1.5F, 0.05F, PERCENT),
                choice("aurora_palette", () -> c().world.auroraPalette, v -> c().world.auroraPalette = v, D.world.auroraPalette, "aurora_palette", "natural", "emerald", "violet", "rose", "ice", "theme"),
                new Setting.Slider("aurora_quality", () -> (float) c().world.auroraQuality, v -> c().world.auroraQuality = Math.round(v), D.world.auroraQuality, 8, 64, 4, v -> Integer.toString((int) v)),
                new Setting.Toggle("ambience", () -> c().world.ambience, v -> c().world.ambience = v, D.world.ambience),
                new Setting.Slider("ambience_density", () -> c().world.ambienceDensity, v -> c().world.ambienceDensity = v, D.world.ambienceDensity, 0.25F, 2.0F, 0.25F, PERCENT),
                new Setting.Header("image"),
                new Setting.Toggle("grade", () -> c().world.grade, v -> c().world.grade = v, D.world.grade),
                new Setting.Slider("bloom", () -> c().world.bloom, v -> c().world.bloom = v, D.world.bloom, 0, 1, 0.05F, PERCENT),
                new Setting.Slider("contrast", () -> c().world.contrast, v -> c().world.contrast = v, D.world.contrast, 0, 1, 0.05F, PERCENT),
                new Setting.Slider("vibrance", () -> c().world.vibrance, v -> c().world.vibrance = v, D.world.vibrance, 0, 1, 0.05F, PERCENT),
                new Setting.Slider("vignette", () -> c().world.vignette, v -> c().world.vignette = v, D.world.vignette, 0, 1, 0.05F, PERCENT),
                new Setting.Action("photo_mode", Icons.CAMERA, () -> {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.level != null) {
                        mc.gui.setScreen(new PhotoScreen(mc.gui.screen()));
                    }
                }))),
            new Category("accessibility", Icons.ACCESSIBILITY, List.of(
                new Setting.Toggle("contrast_theme", () -> c().theme.id.equals("high_contrast"), v -> c().theme.id = v ? "high_contrast" : D.theme.id, false),
                new Setting.Toggle("still", () -> c().motion.reduced, v -> c().motion.reduced = v, D.motion.reduced),
                new Setting.Toggle("opaque", () -> !c().glass.transparency, v -> c().glass.transparency = !v, !D.glass.transparency),
                new Setting.Toggle("no_glow", () -> !c().world.auroraMotion, v -> c().world.auroraMotion = !v, false))),
            new Category("general", Icons.TUNE, List.of(
                new Setting.Choice("preset", Presets::current, Presets::apply, D.general.preset, Presets::ids, Presets::name),
                new Setting.Toggle("adaptive", () -> c().general.adaptive, v -> c().general.adaptive = v, D.general.adaptive),
                new Setting.Slider("adaptive_target", () -> (float) c().general.adaptiveTarget, v -> c().general.adaptiveTarget = Math.round(v), D.general.adaptiveTarget, 30, 240, 5, v -> Math.round(v) + " fps"),
                choice("profile", () -> c().general.profile, ConfigIO::switchProfile, D.general.profile, "profile", "default", "building", "combat", "cinematic"),
                choice("sounds", () -> c().sound.mode, v -> c().sound.mode = v, D.sound.mode, "sounds", "vanilla", "aurora", "silent"),
                new Setting.Slider("sound_volume", () -> c().sound.volume, v -> c().sound.volume = v, D.sound.volume, 0, 1, 0.05F, PERCENT),
                new Setting.Header("transfer"),
                new Setting.Action("copy", Icons.COPY, () -> Minecraft.getInstance().keyboardHandler.setClipboard(ConfigIO.exportText())),
                new Setting.Action("paste", Icons.DOWNLOAD, () -> {
                    if (ConfigIO.importText(Minecraft.getInstance().keyboardHandler.getClipboard())) {
                        commit();
                    }
                }),
                new Setting.Header("mod"),
                new Setting.Toggle("enabled", () -> c().general.enabled, v -> {
                    c().general.enabled = v;
                    Minecraft.getInstance().reloadResourcePacks();
                    Minecraft.getInstance().resizeGui();
                }, D.general.enabled),
                new Setting.Action("open_config", Icons.FOLDER, () -> Folders.open(ConfigIO.directory())))));
    }

    static void reset(Setting s) {
        switch (s) {
            case Setting.Toggle t -> t.set().accept(t.fallback());
            case Setting.Slider t -> t.set().accept(t.fallback());
            case Setting.Choice t -> t.set().accept(t.fallback());
            case Setting.Accent t -> t.set().accept("");
            case Setting.Action t -> {
            }
            case Setting.Header t -> {
            }
        }
    }

    static boolean changed(Setting s) {
        return switch (s) {
            case Setting.Toggle t -> t.get().getAsBoolean() != t.fallback();
            case Setting.Slider t -> Math.abs(t.get().get() - t.fallback()) > 1.0E-4F;
            case Setting.Choice t -> !t.get().get().equals(t.fallback());
            case Setting.Accent t -> !t.get().get().isEmpty();
            default -> false;
        };
    }

    static Component name(Setting s) {
        return Component.translatable("aurora.setting." + s.key());
    }

    static Component description(Setting s) {
        return Component.translatable("aurora.setting." + s.key() + ".desc");
    }

    static void commit() {
        Aurora.applyConfig();
        ConfigIO.save();
    }
}
