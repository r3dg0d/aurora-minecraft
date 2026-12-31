# Performance

Everything here was measured on one machine. Treat it as a guide to relative cost, not a promise for yours.

**Machine:** Core i9-14900K, GeForce RTX 4090 (NVIDIA 620.85), Linux, Java 25.
**Game:** Minecraft 26.4.1 from release JARs, OpenGL, 3440×1440, render distance 12, no frame cap, vertical sync off.
**Scene:** one fixed camera over a shoreline and forest, time frozen, HUD visible in spectator mode.
**Method:** each configuration was measured for one second in several interleaved rounds within one session. The tables give the median frame time of the median round. Other programs were using the processor at the time, so 99th percentile times are noisier than medians. Compare numbers within a table, not between tables.

The unmodified game cannot be driven by the test harness without a mod loader. The baseline is therefore Fabric with Fabric API and the measuring mod, without AURORA.

## By day

| Configuration | Median frame | Added by AURORA |
| --- | --- | --- |
| Fabric without AURORA | 0.447 ms (2237 fps) | – |
| AURORA installed, switched off | 0.463 ms | within noise |
| Potato | 0.472 ms | about 0.02 ms |
| Low | 0.525 ms | 0.08 ms |
| Balanced | 0.573 ms | 0.13 ms |
| High | 0.613 ms (1631 fps) | 0.17 ms |
| Ultra, Cinematic, RTX 4090 | 0.613 ms | 0.17 ms |

The baseline comes from a separate session under the same settings.

## Aurora overhead at night

The camera looks up at a sky full of aurora, the most expensive case.

| Configuration | Median frame |
| --- | --- |
| AURORA switched off | 0.294 ms |
| Potato | 0.510 ms |
| Low | 0.662 ms |
| Balanced | 0.905 ms |
| High | 1.191 ms |
| Ultra | 1.518 ms |
| Cinematic, RTX 4090 | 1.850 ms (541 fps) |

An earlier version took 7.7 ms here at Ultra. The aurora is now drawn at half resolution with a cheaper shader and blended up.

## With a menu open

Pause menu over the world, world blur included.

| Configuration | Median frame |
| --- | --- |
| AURORA switched off | 0.588 ms |
| Potato (blur off) | 0.417 ms |
| High | 0.582 ms |
| Ultra | 0.557 ms |

AURORA's blur replaces the game's own menu blur, so opening a menu costs no more than before.

## With performance mods

Sodium 0.9.4, Lithium 0.27.1 and ImmediatelyFast 1.18.1.

| Configuration | Median frame |
| --- | --- |
| Those mods, AURORA switched off | 0.441 ms (2268 fps) |
| Low | 0.441 ms |
| High | 0.558 ms (1792 fps) |
| Ultra | 0.558 ms |

## With the shader pack

Sodium, Iris 1.12.5, Lithium, ImmediatelyFast, EntityCulling and the AURORA shader pack at default settings: **2.638 ms (379 fps)** median, 2.80 ms at the 99th percentile.

## If it is slow

1. Settings → General → Preset. Start with Balanced, then Low.
2. Leave adaptive quality on. It steps effects down when frames miss the target and back up when there is room.
3. Aurora detail is the most expensive setting at night. Blur is the most expensive one in menus.

Not measured: other graphics cards, Windows, macOS, memory use over long sessions, servers with many players.
