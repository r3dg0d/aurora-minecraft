# Compatibility

"Tested" means the release JAR was launched, driven through the game and inspected on screen.

## Minecraft

| File | Minecraft versions | Status |
| --- | --- | --- |
| `aurora-…+mc26.4.jar` | 26.4, 26.4.1 | 0.2.0 tested on 26.4.1, 0.1.0 on both |
| `aurora-…+mc26.3.jar` | 26.3 | Tested |
| `aurora-…+mc26.2.jar` | 26.2 | Tested |
| `aurora-…+mc26.1.jar` | 26.1, 26.1.1, 26.1.2 | 0.2.0 tested on 26.1.2, 0.1.0 on all three |

On every version: main menu, a new world, HUD, night aurora, inventory, pause menu and AURORA's settings. The deeper checks (16 container screens, recipe book, mounts, resolutions, benchmarks) were done on 26.4.1 only.

Needs Fabric Loader 0.20 or newer, Fabric API and Java 25. Forge and NeoForge are not supported.

## Graphics

| Backend | Status |
| --- | --- |
| OpenGL | Tested, NVIDIA on Linux |
| Vulkan (26.4.1) | Tested, NVIDIA on Linux. For 0.2.0 only Photo Mode and the theme editor were rechecked |
| AMD, Intel, Windows, macOS | Not tested |

## Mods, on 26.4.1

| Mod | Version | Result |
| --- | --- | --- |
| Sodium | 0.9.4 | Works |
| Iris | 1.12.5 | Works. AURORA's own sky and colour effects step aside while a shader pack is active |
| Lithium | 0.27.1 | Works |
| ImmediatelyFast | 1.18.1 | Works |
| EntityCulling | 1.12.3 | Works |
| FerriteCore | 9.0.0 | Works |
| Distant Horizons | 3.5.0 | Starts and plays together with everything here. The AURORA shader pack does not draw its distant terrain, and Iris says so |
| Mod Menu | 22.0.0 | Works. Its button and list take AURORA's look, and AURORA's settings open from it |

All eight were also run together with the AURORA shader pack and resource pack. Mods were not tested on 26.1–26.3.

## Other mods' screens

Screens built from the game's own widgets are restyled automatically. A screen that draws its own background or textures keeps them. If a screen looks wrong, please open an issue with the mod's name and version.

## Known limits

- Mods that replace the HUD or the inventory screen may overlap with AURORA's. Turn off the matching part under Settings → HUD or Inventory.
- Resource packs that redraw buttons and panels are hidden while AURORA draws those surfaces. Block and item textures are unaffected.
