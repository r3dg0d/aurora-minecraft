package dev.vincentchambers.aurora.compat;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.fabricmc.loader.api.FabricLoader;

/** Whether an Iris shader pack is in charge of the world. Then AURORA leaves sky and grading to the pack. */
public final class ShaderPacks {
    private static final MethodHandle IN_USE = lookup();

    private ShaderPacks() {
    }

    private static MethodHandle lookup() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return null;
        }
        try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            Object instance = api.getMethod("getInstance").invoke(null);
            return MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(instance);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    public static boolean active() {
        if (IN_USE == null) {
            return false;
        }
        try {
            return (boolean) IN_USE.invoke();
        } catch (Throwable e) {
            return false;
        }
    }
}
