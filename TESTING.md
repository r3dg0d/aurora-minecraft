# Testing

## Automated

| Check | Command |
| --- | --- |
| Build and unit tests | `gradle build` |
| Another Minecraft version | `gradle build -Pmc=26.1` (or `26.2`, `26.3`) |
| Hooks still exist in a version | `python3 tools/check_mixins.py SOURCES REFERENCE_JAR TARGET_JAR` |
| Same places, different looks | `python3 tools/visual_qa.py prepare`, then `shoot LOOK`, then `sheet` |
| Formatting | `python3 tools/check_format.py` |
| Private data in files and history | `python3 tools/audit.py --history` |

The 33 unit tests cover animation timing at different frame rates, reversing animations, colour contrast, theme and config parsing, damaged config files, translations, adaptive quality, aurora timing, photo looks and picture themes.

## In the game

`src/dev` holds a small driver mod that never ships. It reads commands from `driver.in` in the run folder and answers in `driver.out`:

```
load MyWorld
waitworld
key e
wait 500
shot inventory
bench 2 inventory
```

It can press keys, click, type, resize the window, change settings, take screenshots and measure frame times. Without AURORA installed it still works, apart from the settings commands, which is how baselines are measured.

## Checked for 0.2.0

- Release JARs launched and driven on 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4 and 26.4.1.
- Thirteen places photographed without AURORA, with the interface only, and with five shader profiles; all compared by eye.
- On 26.4.1 with eight other mods, both packs, and the settings, inventory and creative screens.

The container, resolution and Vulkan checks below were not repeated in full.

## Checked by hand for 0.1.0

| Area | Checked |
| --- | --- |
| Versions | 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 |
| Resolutions | 1280×720, 1920×1080, 2560×1080, 2560×1440, 3440×1440, 3840×2160 |
| Containers | Chest, barrel, shulker box, crafting table, furnace, anvil, enchanting table, brewing stand, beacon, loom, stonecutter, smithing table, grindstone, cartography table, hopper, dispenser |
| HUD | Health, armour, hunger, air, mount health, experience, effects, boss bar, scoreboard, off hand |
| Backends | OpenGL, Vulkan |

Not tested: multiplayer servers, Realms, screen readers, controllers, long play sessions, and how the interface sounds are perceived. They were checked as files only.
