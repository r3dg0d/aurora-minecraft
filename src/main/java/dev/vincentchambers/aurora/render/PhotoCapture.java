package dev.vincentchambers.aurora.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.compat.ShaderPacks;
import dev.vincentchambers.aurora.photo.PhotoMode;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.util.Util;
import org.jspecify.annotations.Nullable;

/** Takes the photo. The world is rendered again at the requested size; the interface is not part of that pass. */
public final class PhotoCapture {
    /** About 1.5 GB of graphics memory while the picture is taken. */
    private static final long MAX_PIXELS = 100_000_000L;
    private static int scale = 1;

    private static final int SETTLE = 40;

    private PhotoCapture() {
    }

    /** Enlargement of the picture being rendered right now. */
    public static int scale() {
        return scale;
    }

    /** Enlargements this window and graphics card can manage. */
    public static List<Integer> scales(Window window) {
        List<Integer> out = new ArrayList<>(List.of(1));
        int limit = Gpu.maxTexture();
        for (int s : new int[] {2, 3, 4, 6, 8}) {
            long w = (long) window.getWidth() * s;
            long h = (long) window.getHeight() * s;
            if (w <= limit && h <= limit && w * h <= MAX_PIXELS) {
                out.add(s);
            }
        }
        return out;
    }

    public record Result(@Nullable Path file, int width, int height) {
    }

    /** Must run between frames. {@code done} is called on the game thread once the file is written. */
    public static void take(Minecraft mc, int times, Consumer<Result> done) {
        Window window = mc.getWindow();
        RenderTarget target = Gpu.screen();
        int w = window.getWidth();
        int h = window.getHeight();
        float[] inside = PhotoMode.look().bars() ? new float[] {1.0F, 1.0F} : PhotoMode.look().inside(w, h);
        try {
            scale = times;
            window.setWidth(w * times);
            window.setHeight(h * times);
            target.resize(w * times, h * times);
            DeltaTracker now = mc.getDeltaTracker();
            //#if MC >= 26.2
            mc.gameRenderer.update(now);
            //#else
            //$$ mc.gameRenderer.update(now, true);
            //#endif
            // A shader pack starts afresh at a new size, and its sky, exposure and shadows take some frames to settle.
            int frames = times > 1 && ShaderPacks.active() ? SETTLE : 1;
            for (int i = 0; i < frames; i++) {
                mc.gameRenderer.extract(now, true);
            //#if MC >= 26.3
                mc.gameRenderer.renderLevel();
            //#else
            //$$     mc.gameRenderer.renderLevel(now);
            //#endif
            }
            WorldGrade.render(target);
            PhotoLens.render(target);
            Screenshot.takeScreenshot(target, picture -> Util.ioPool().execute(() -> {
                Result result = save(mc, picture, inside);
                mc.execute(() -> done.accept(result));
            }));
        } catch (RuntimeException e) {
            Aurora.LOGGER.error("Could not take the photo", e);
            done.accept(new Result(null, 0, 0));
        } finally {
            scale = 1;
            window.setWidth(w);
            window.setHeight(h);
            target.resize(w, h);
        }
    }

    private static Result save(Minecraft mc, NativeImage picture, float[] inside) {
        int w = Math.max(1, Math.round(picture.getWidth() * inside[0]));
        int h = Math.max(1, Math.round(picture.getHeight() * inside[1]));
        try (picture) {
            Path folder = folder(mc);
            Files.createDirectories(folder);
            String name = "photo_" + Util.getFilenameFormattedDateTime();
            Path file = folder.resolve(name + ".png");
            for (int i = 1; Files.exists(file); i++) {
                file = folder.resolve(name + "_" + i + ".png");
            }
            if (w == picture.getWidth() && h == picture.getHeight()) {
                picture.writeToFile(file);
            } else {
                try (NativeImage cut = new NativeImage(w, h, false)) {
                    picture.copyRect(cut, (picture.getWidth() - w) / 2, (picture.getHeight() - h) / 2, 0, 0, w, h, false, false);
                    cut.writeToFile(file);
                }
            }
            return new Result(file, w, h);
        } catch (IOException | RuntimeException e) {
            Aurora.LOGGER.error("Could not save the photo", e);
            return new Result(null, 0, 0);
        }
    }

    public static Path folder(Minecraft mc) {
        return mc.gameDirectory.toPath().resolve(Screenshot.SCREENSHOT_DIR);
    }
}
