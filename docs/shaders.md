# AURORA Shaders

An original shader pack for Minecraft 26.4.1 with Iris 1.12.5 and Sodium 0.9.4. It is optional and separate from the AURORA mod. It has been run only on OpenGL with an NVIDIA RTX 4090 under Linux.

## Install

1. Build the pack: `python3 tools/build_shaderpack.py VERSION OUTPUT_FOLDER`.
2. Put the zip in the `shaderpacks` folder and choose it in Iris.
3. Pick a profile in the pack's settings. HIGH is the default.

## What it draws

- **Light:** a G-buffer with deferred lighting, soft sun and moon shadows, contact shadows, ambient occlusion built up over several frames, and light from a torch in the hand.
- **Coloured block light:** lamps spread their own colour through a grid of 192 x 96 x 192 blocks around the camera. Beyond the grid, block light is warm white. This needs shadows to be on.
- **Sky:** scattering atmosphere, volumetric clouds, stars, and an aurora that lights the ground and shows in water.
- **Air:** mist that follows height, biome, time and rain, with light shafts. The Nether, the End, water, lava and powder snow have their own fog.
- **Water:** moving waves, refraction, absorption, reflections of the screen with the sky as fallback, light patterns on the bed, foam at the shore, and rings from rain.
- **Rain:** wet ground and puddles, leaning rain, snow, and lightning that lights the scene.
- **Materials:** roughness, metal and glow for each kind of block, without a resource pack. **Resource pack materials** reads labPBR normal and specular maps, and **Parallax depth** uses their height.
- **Image:** temporal anti-aliasing, adapting exposure, bloom, sharpening, and optional depth of field and motion blur.

## Ray-traced bounce light (experimental)

The EXPERIMENTAL profile follows rays through the same block grid to find light that has bounced once, then smooths the result over time and space. It is off in every other profile.

- Rays see whole blocks only. Stairs, fences, mobs and other small shapes are ignored.
- It stops at the edge of the block grid.
- Light that changes suddenly takes a fraction of a second to settle.
- It is not hardware ray tracing: Iris gives shader packs no access to RT cores.

Traced reflections are not included. The grid holds one colour per block, so a mirror would show flat cubes; reflections use the screen instead.

## Speed

Village by day, 3440 x 1440, render distance 10, frame limit off, RTX 4090, Sodium and Iris only. Each figure comes from one 10 second run with the camera still. A large software build was using much of the processor at the time, which mostly affects the slowest frames.

| Profile | Median frame | Average | Slowest 1% |
| --- | --- | --- | --- |
| PERFORMANCE | 3.67 ms | 256 fps | 103 fps |
| BALANCED | 4.19 ms | 229 fps | 161 fps |
| HIGH | 5.14 ms | 182 fps | 96 fps |
| ULTRA | 7.59 ms | 128 fps | 54 fps |
| RTX4090 | 8.02 ms | 125 fps | 99 fps |
| EXPERIMENTAL | 9.86 ms | 102 fps | 83 fps |
| CINEMATIC | 9.62 ms | 101 fps | 43 fps |

Without shaders the same view ran at 1,687 fps on average.

## Known limits

- Reflections show only what is on the screen, so they fade near its edges.
- Mobs and moving blocks have no motion vectors. Anti-aliasing limits trails by comparing nearby colours, but fast mobs look a little softer.
- With a short render distance, the round edge of the loaded world is visible from high up.
- Translucent blocks are lit as they are drawn and do not receive ambient occlusion.

## Working on it

Sources are in `shaderpack/shaders`: shared code in `lib`, one file per stage in `program`. `tools/build_shaderpack.py` writes the small stage files that Iris expects, one set per dimension, and generates the noise texture. No third-party shader code or textures are used.
