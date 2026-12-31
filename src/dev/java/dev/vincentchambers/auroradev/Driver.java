package dev.vincentchambers.auroradev;

import com.mojang.blaze3d.platform.InputConstants;
import dev.vincentchambers.aurora.Aurora;
import dev.vincentchambers.aurora.config.AuroraConfig;
import dev.vincentchambers.aurora.settings.SettingsScreen;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Reads commands from {@code driver.in} in the run directory, one per line, and appends results to {@code driver.out}. */
public final class Driver {
    private static final Deque<String> QUEUE = new ArrayDeque<>();
    private static final Path IN = Path.of("driver.in");
    private static final Path OUT = Path.of("driver.out");
    private static long waitUntil;
    private static long nextPoll;
    private static long[] frames;
    private static int frameCount;
    private static long lastFrame;

    private Driver() {
    }

    public static void frame(Minecraft mc) {
        long now = System.nanoTime();
        if (frames != null && frameCount < frames.length) {
            frames[frameCount++] = now - lastFrame;
        }
        lastFrame = now;
        if (now > nextPoll) {
            nextPoll = now + 50_000_000L;
            poll();
        }
        while (now >= waitUntil && !QUEUE.isEmpty()) {
            String line = QUEUE.poll();
            try {
                run(mc, line);
            } catch (Throwable e) {
                say("ERROR " + line + ": " + e);
            }
        }
    }

    private static void poll() {
        try {
            if (Files.exists(IN)) {
                String text = Files.readString(IN);
                Files.delete(IN);
                text.lines().map(String::strip).filter(l -> !l.isEmpty()).forEach(QUEUE::add);
            }
        } catch (IOException e) {
            Aurora.LOGGER.warn("driver", e);
        }
    }

    private static void say(String s) {
        try {
            Files.writeString(OUT, s + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            Aurora.LOGGER.warn("driver", e);
        }
    }

    private static void run(Minecraft mc, String line) throws Exception {
        String[] a = line.split("\\s+");
        String rest = line.contains(" ") ? line.substring(line.indexOf(' ') + 1) : "";
        long window = mc.getWindow().handle();
        switch (a[0]) {
            case "wait" -> waitUntil = System.nanoTime() + Long.parseLong(a[1]) * 1_000_000L;
            case "waitworld" -> {
                if (mc.level == null || mc.player == null || mc.gui.screen() != null && mc.gui.screen().getClass().getSimpleName().contains("Load")) {
                    QUEUE.addFirst(line);
                    waitUntil = System.nanoTime() + 200_000_000L;
                }
            }
            case "size" -> mc.getWindow().setWindowed(Integer.parseInt(a[1]), Integer.parseInt(a[2]));
            case "scale" -> {
                mc.options.guiScale().set(Integer.parseInt(a[1]));
                mc.resizeGui();
            }
            case "shot" -> Screenshot.grab(mc.gameDirectory, a[1] + ".png", mc.gameRenderer.mainRenderTarget(), 1, c -> say("shot " + a[1]));
            case "move" -> move(mc, Double.parseDouble(a[1]), Double.parseDouble(a[2]));
            case "click" -> {
                move(mc, Double.parseDouble(a[1]), Double.parseDouble(a[2]));
                int button = a.length > 3 ? Integer.parseInt(a[3]) : InputConstants.MOUSE_BUTTON_LEFT;
                mc.mouseHandler.onButton(window, new MouseButtonInfo(button, 0), 1);
                mc.mouseHandler.onButton(window, new MouseButtonInfo(button, 0), 0);
            }
            case "press" -> press(mc, rest);
            case "hover" -> {
                AbstractWidget w = find(mc.gui.screen(), rest);
                move(mc, w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0);
            }
            case "scroll" -> mc.mouseHandler.onScroll(window, 0, Double.parseDouble(a[1]));
            case "key" -> {
                int key = InputConstants.class.getField("KEY_" + a[1].toUpperCase(Locale.ROOT)).getInt(null);
                KeyEvent e = new KeyEvent(key, a[1].length() == 1 ? a[1].toLowerCase(Locale.ROOT).charAt(0) : 0, 0, false);
                mc.keyboardHandler.keyPress(window, 1, e);
                mc.keyboardHandler.keyPress(window, 0, e);
            }
            case "type" -> mc.keyboardHandler.textInput(window, rest);
            case "cmd" -> mc.player.connection.sendCommand(rest);
            case "chat" -> mc.gui.hud.getChat().addClientSystemMessage(Component.literal(rest));
            case "world" -> mc.createWorldOpenFlows().createFreshLevel(a[1],
                new LevelSettings(a[1], GameType.CREATIVE, new LevelSettings.DifficultySettings(Difficulty.NORMAL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(a.length > 2 ? Long.parseLong(a[2]) : 26L, true, false), WorldPresets::createNormalWorldDimensions, new TitleScreen());
            case "load" -> mc.createWorldOpenFlows().openWorld(a[1], () -> say("load cancelled"));
            case "look" -> {
                mc.player.setYRot(Float.parseFloat(a[1]));
                mc.player.setXRot(Float.parseFloat(a[2]));
            }
            case "menu" -> {
                var server = mc.getSingleplayerServer();
                var id = mc.player.getUUID();
                var pos = mc.player.blockPosition().offset(Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]));
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(id);
                    p.openMenu(p.level().getBlockState(pos).getMenuProvider(p.level(), pos));
                });
            }
            case "title" -> mc.gui.setScreen(new TitleScreen());
            case "settings" -> mc.gui.setScreen(new SettingsScreen(mc.gui.screen()));
            case "hudedit" -> mc.gui.setScreen(new dev.vincentchambers.aurora.hud.HudEditorScreen(null));
            case "drag" -> {
                move(mc, Double.parseDouble(a[1]), Double.parseDouble(a[2]));
                mc.mouseHandler.onButton(window, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 1);
                QUEUE.addFirst("dragend " + a[3] + " " + a[4]);
                waitUntil = System.nanoTime() + 60_000_000L;
            }
            case "dragend" -> {
                move(mc, Double.parseDouble(a[1]), Double.parseDouble(a[2]));
                QUEUE.addFirst("release");
                waitUntil = System.nanoTime() + 80_000_000L;
            }
            case "release" -> mc.mouseHandler.onButton(window, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 0);
            case "close" -> mc.gui.setScreen(null);
            case "screen" -> say("screen " + (mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getName()));
            case "widgets" -> {
                for (GuiEventListener c : mc.gui.screen().children()) {
                    say(c instanceof AbstractWidget w ? w.getClass().getSimpleName() + " '" + w.getMessage().getString() + "' " + w.getX() + "," + w.getY() + " " + w.getWidth() + "x" + w.getHeight() : c.toString());
                }
            }
            case "cfg" -> {
                String[] path = a[1].split("\\.");
                Object section = AuroraConfig.class.getField(path[0]).get(AuroraConfig.get());
                Field f = section.getClass().getField(path[1]);
                f.set(section, f.getType() == boolean.class ? (Object) Boolean.valueOf(a[2]) : f.getType() == float.class ? (Object) Float.valueOf(a[2])
                    : f.getType() == int.class ? (Object) Integer.valueOf(a[2]) : a.length > 2 ? a[2] : "");
                Aurora.applyConfig();
            }
            case "fpscap" -> mc.options.framerateLimit().set(Integer.parseInt(a[1]));
            case "reload" -> mc.reloadResourcePacks();
            case "bench" -> {
                frames = new long[2_000_000];
                frameCount = 0;
                QUEUE.addFirst("benchend " + rest);
                waitUntil = System.nanoTime() + Long.parseLong(a[1]) * 1_000_000_000L;
            }
            case "benchend" -> {
                long[] f = Arrays.copyOf(frames, frameCount);
                frames = null;
                long total = Arrays.stream(f).sum();
                Arrays.sort(f);
                long slow = 0;
                int n = Math.max(1, f.length / 100);
                for (int i = f.length - n; i < f.length; i++) {
                    slow += f[i];
                }
                say(String.format(Locale.ROOT, "bench %s frames=%d avg=%.1ffps 1%%low=%.1ffps median=%.3fms p99=%.3fms", a.length > 2 ? a[2] : "", f.length,
                    f.length * 1e9 / total, n * 1e9 / slow, f[f.length / 2] / 1e6, f[f.length - n] / 1e6));
            }
            case "echo" -> say(rest);
            case "quit" -> mc.stop();
            default -> say("unknown " + line);
        }
    }

    private static void press(Minecraft mc, String text) {
        AbstractWidget w = find(mc.gui.screen(), text);
        long window = mc.getWindow().handle();
        move(mc, w.getX() + w.getWidth() / 2.0, w.getY() + w.getHeight() / 2.0);
        mc.mouseHandler.onButton(window, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 1);
        mc.mouseHandler.onButton(window, new MouseButtonInfo(InputConstants.MOUSE_BUTTON_LEFT, 0), 0);
    }

    private static AbstractWidget find(Screen screen, String text) {
        return find((net.minecraft.client.gui.components.events.ContainerEventHandler) screen, text, true);
    }

    private static AbstractWidget find(net.minecraft.client.gui.components.events.ContainerEventHandler parent, String text, boolean top) {
        for (GuiEventListener c : parent.children()) {
            if (c instanceof AbstractWidget w && w.getMessage().getString().toLowerCase(Locale.ROOT).contains(text.toLowerCase(Locale.ROOT))) {
                return w;
            }
        }
        for (GuiEventListener c : parent.children()) {
            if (c instanceof net.minecraft.client.gui.components.events.ContainerEventHandler nested) {
                AbstractWidget w = find(nested, text, false);
                if (w != null) {
                    return w;
                }
            }
        }
        if (!top) {
            return null;
        }
        throw new IllegalArgumentException("no widget called " + text);
    }

    private static void move(Minecraft mc, double x, double y) {
        double k = mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth();
        mc.mouseHandler.onMove(mc.getWindow().handle(), x * k, y * k, 0, 0);
    }
}
