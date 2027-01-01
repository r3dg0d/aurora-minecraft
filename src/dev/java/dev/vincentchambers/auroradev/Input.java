package dev.vincentchambers.auroradev;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;

/** Feeds events into the game's own input handlers, whose shape differs between versions. */
final class Input {
    private Input() {
    }

    static void button(Minecraft mc, int button, int action) {
        //#if MC >= 26.3
        mc.mouseHandler.onButton(mc.getWindow().handle(), new MouseButtonInfo(button, 0), action);
        //#else
        //$$ call(mc.mouseHandler, "onButton", mc.getWindow().handle(), new MouseButtonInfo(button, 0), action);
        //#endif
    }

    static void scroll(Minecraft mc, double amount) {
        //#if MC >= 26.3
        mc.mouseHandler.onScroll(mc.getWindow().handle(), 0, amount);
        //#else
        //$$ call(mc.mouseHandler, "onScroll", mc.getWindow().handle(), 0.0, amount);
        //#endif
    }

    static void move(Minecraft mc, double x, double y) {
        double k = mc.getWindow().getScreenWidth() / (double) mc.getWindow().getGuiScaledWidth();
        //#if MC >= 26.3
        mc.mouseHandler.onMove(mc.getWindow().handle(), x * k, y * k, 0, 0);
        //#else
        //$$ call(mc.mouseHandler, "onMove", mc.getWindow().handle(), x * k, y * k);
        //#endif
    }

    static void key(Minecraft mc, String name) throws ReflectiveOperationException {
        hold(mc, name, true);
        hold(mc, name, false);
    }

    static void hold(Minecraft mc, String name, boolean down) throws ReflectiveOperationException {
        hold(mc, name, down, 0);
    }

    static void hold(Minecraft mc, String name, boolean down, int modifiers) throws ReflectiveOperationException {
        int key = InputConstants.class.getField("KEY_" + name.toUpperCase(Locale.ROOT)).getInt(null);
        long window = mc.getWindow().handle();
        //#if MC >= 26.3
        //#if MC >= 26.4
        KeyEvent e = new KeyEvent(key, name.length() == 1 ? name.toLowerCase(Locale.ROOT).charAt(0) : 0, modifiers, false);
        //#else
        //$$ KeyEvent e = new KeyEvent(key, 0, modifiers);
        //#endif
        mc.keyboardHandler.keyPress(window, down ? 1 : 0, e);
        //#else
        //$$ KeyEvent e = new KeyEvent(key, 0, modifiers);
        //$$ call(mc.keyboardHandler, "keyPress", window, down ? 1 : 0, e);
        //#endif
    }

    static void type(Minecraft mc, String text) {
        //#if MC >= 26.3
        mc.keyboardHandler.textInput(mc.getWindow().handle(), text);
        //#else
        //$$ text.codePoints().forEach(c -> call(mc.keyboardHandler, "charTyped", mc.getWindow().handle(), new net.minecraft.client.input.CharacterEvent(c)));
        //#endif
    }

    private static void call(Object target, String name, Object... args) {
        try {
            for (var m : target.getClass().getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                    m.setAccessible(true);
                    m.invoke(target, args);
                    return;
                }
            }
            throw new NoSuchMethodException(name);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}
