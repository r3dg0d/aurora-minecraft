package dev.vincentchambers.aurora.screen;

import com.mojang.blaze3d.platform.NativeImage;
import dev.vincentchambers.aurora.Aurora;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.minecraft.world.level.storage.LevelSummary;
import org.jspecify.annotations.Nullable;

/**
 * Worlds and servers offered on the main menu. Reads the same lists the game's own screens read, contacts nobody, and
 * opens something only when it is clicked. Server addresses are never shown.
 */
public final class RecentPlaces {
    public record Place(String name, long lastPlayed, boolean world, @Nullable Identifier icon, Runnable open) {
    }

    /** Keeps these icons apart from the ones the game's own lists load and release. */
    private static final String OWN = "aurora-recent-";
    private static final long LINGER = 600_000_000L;
    private static final Map<String, FaviconTexture> ICONS = new HashMap<>();
    private static long releaseAt;
    private static @Nullable CompletableFuture<List<LevelSummary>> loading;
    private static List<LevelSummary> worlds = List.of();
    private static List<ServerData> servers = List.of();

    private RecentPlaces() {
    }

    /** Starts reading in the background. Called when the main menu opens. */
    public static void refresh(Minecraft mc) {
        try {
            LevelStorageSource source = mc.getLevelSource();
            loading = source.loadLevelSummaries(source.findLevelCandidates());
        } catch (Exception e) {
            loading = null;
            Aurora.LOGGER.debug("No world list", e);
        }
        ServerList list = new ServerList(mc);
        list.load();
        List<ServerData> found = new ArrayList<>();
        for (int i = 0; i < list.size() && found.size() < 3; i++) {
            found.add(list.get(i));
        }
        servers = found;
    }

    /** True once, when the world list has just arrived. */
    public static boolean arrived() {
        if (loading == null || !loading.isDone()) {
            return false;
        }
        try {
            worlds = loading.join().stream().filter(w -> !w.isDisabled() && !w.requiresManualConversion() && !w.isDowngrade()).sorted().toList();
        } catch (RuntimeException e) {
            Aurora.LOGGER.debug("World list failed", e);
        }
        loading = null;
        return true;
    }

    public static List<Place> places(Minecraft mc, Screen parent, int maxWorlds, int maxServers) {
        List<Place> out = new ArrayList<>();
        for (LevelSummary w : worlds.subList(0, Math.min(maxWorlds, worlds.size()))) {
            out.add(new Place(w.getLevelName(), w.getLastPlayed(), true, worldIcon(mc, w), () -> mc.createWorldOpenFlows().openWorld(w.getLevelId(), () -> mc.gui.setScreen(parent))));
        }
        for (ServerData s : servers.subList(0, Math.min(maxServers, servers.size()))) {
            out.add(new Place(s.name, 0L, false, serverIcon(mc, s), () -> ConnectScreen.startConnecting(parent, mc, ServerAddress.parseString(s.ip), s, false, null)));
        }
        return out;
    }

    private static @Nullable Identifier worldIcon(Minecraft mc, LevelSummary w) {
        Path file = w.getIcon();
        return file == null || !Files.isRegularFile(file) ? null : icon("w" + w.getLevelId(), () -> FaviconTexture.forWorld(mc.getTextureManager(), OWN + w.getLevelId()), () -> Files.newInputStream(file));
    }

    private static @Nullable Identifier serverIcon(Minecraft mc, ServerData s) {
        byte[] bytes = s.getIconBytes();
        return bytes == null ? null : icon("s" + s.ip, () -> FaviconTexture.forServer(mc.getTextureManager(), OWN + s.ip), () -> new java.io.ByteArrayInputStream(bytes));
    }

    private interface Opener {
        InputStream open() throws java.io.IOException;
    }

    private static @Nullable Identifier icon(String key, java.util.function.Supplier<FaviconTexture> create, Opener data) {
        releaseAt = 0L;
        try (InputStream in = data.open()) {
            FaviconTexture texture = ICONS.get(key);
            if (texture == null) {
                texture = create.get();
                texture.upload(NativeImage.read(in)); // takes ownership of the image
                ICONS.put(key, texture);
            }
            return texture.textureLocation();
        } catch (Exception e) {
            Aurora.LOGGER.debug("Unreadable icon", e);
            return null;
        }
    }

    /**
     * Lets the icons go once the menu has faded out; it is still drawn for a moment after it closes. They are read again
     * the next time the menu opens, because a world may have changed its picture meanwhile.
     */
    public static void release() {
        releaseAt = System.nanoTime() + LINGER;
    }

    static void frame() {
        if (releaseAt != 0L && System.nanoTime() - releaseAt > 0L) {
            releaseAt = 0L;
            ICONS.values().forEach(FaviconTexture::close);
            ICONS.clear();
        }
    }
}
