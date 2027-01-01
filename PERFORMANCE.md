# Performance

Everything here was measured on one machine. Treat it as a guide to relative cost, not a promise for yours.

**Machine:** Core i9-14900K, GeForce RTX 4090 (NVIDIA 620.85), Linux, Java 25.
**Game:** Minecraft 26.4.1 from release JARs, OpenGL, 3440×1440, render distance 16, with Sodium 0.9.4, no frame cap, vertical sync off.
**Scene:** a village by the sea, one fixed camera.
**Method:** each configuration was measured for two seconds in two or three interleaved rounds within one session. The tables give the median frame time of the median round. Other programs were using the processor at the time, so 99th percentile times are noisier than medians. Compare numbers within a table, not between tables.

The unmodified game cannot be driven by the test harness without a mod loader. The baseline is therefore Fabric with Fabric API and the measuring mod, without AURORA.

## The mod, at night under a full aurora

The most expensive case: the aurora is set to appear and the camera looks up at it.

| Preset | Median frame | 99th percentile |
| --- | --- | --- |
| Without AURORA (separate session, by day) | 0.55 ms (1,825 fps) | 1.56 ms |
| AURORA installed, switched off | 0.52 ms (1,919 fps) | 1.30 ms |
| Performance | 0.84 ms (1,193 fps) | 2.19 ms |
| Balanced | 1.09 ms (917 fps) | 1.62 ms |
| High | 1.29 ms (775 fps) | 2.02 ms |
| Ultra | 1.61 ms (622 fps) | 2.49 ms |
| Cinematic | 1.80 ms (554 fps) | 2.47 ms |
| Experimental | 1.86 ms (536 fps) | 2.40 ms |
| RTX 4090 | 1.87 ms (535 fps) | 2.68 ms |

With the inventory open over that view: High 1.31 ms, Ultra 1.57 ms. The blurred background adds next to nothing.

## The shader pack, by day

Sodium and Iris 1.12.5. AURORA at its defaults.

| Profile | Median frame | 99th percentile | Rounds ranged |
| --- | --- | --- | --- |
| Shaders off | 0.67 ms (1,495 fps) | 1.45 ms | one round |
| PERFORMANCE | 3.75 ms (267 fps) | 5.69 ms | 3.5–4.0 ms |
| BALANCED | 4.70 ms (213 fps) | 6.03 ms | 4.7–4.7 ms |
| HIGH | 5.41 ms (185 fps) | 7.72 ms | 5.4–5.8 ms |
| RTX4090 | 5.33 ms (188 fps) | 6.78 ms | 5.2–5.8 ms |
| EXPERIMENTAL | 10.1 ms (99 fps) | 18.3 ms | 10.1–10.2 ms |
| ULTRA | 10.7 ms (94 fps) | 15.4 ms | 7.5–13.9 ms |
| CINEMATIC | 12.3 ms (82 fps) | 18.2 ms | 8.9–15.6 ms |

The RTX4090 profile was tuned to stay above 180 fps here. Its slowest frames do not: expect occasional dips to about 150. ULTRA and CINEMATIC varied a lot between rounds, so read those two as rough.

## If it is slow

1. Settings → General → Preset. Start with Balanced, then Performance.
2. Leave adaptive quality on. It steps effects down when frames miss the target and back up when there is room.
3. Aurora detail is the most expensive setting at night. Blur is the most expensive one in menus.

Not measured: other graphics cards, Windows, macOS, memory use over long sessions, servers with many players.
