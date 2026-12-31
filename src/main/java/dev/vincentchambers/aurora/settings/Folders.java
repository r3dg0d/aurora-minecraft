package dev.vincentchambers.aurora.settings;

import java.nio.file.Path;

public final class Folders {
    private Folders() {
    }

    public static void open(Path folder) {
        //#if MC >= 26.3
        com.mojang.blaze3d.Blaze3D.openPath(folder);
        //#else
        //$$ net.minecraft.util.Util.getPlatform().openPath(folder);
        //#endif
    }
}
