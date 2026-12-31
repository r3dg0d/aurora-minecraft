# Architecture

Client-only Fabric mod. Everything is under `dev.vincentchambers.aurora`.

| Package | Job |
|---|---|
| `core` | Time, easing, tweens, colour maths. No Minecraft types; unit tested. |
| `config` | Settings as plain fields, saved atomically, validated on load, one file per profile. A broken file is kept aside and defaults are used. |
| `theme`, `desktop` | Theme roles, theme files, and the read-only desktop palette reader. |
| `render` | Shape drawing, blur, menu sky, world aurora, bloom and grading. |
| `skin` | How vanilla parts look: sprites, containers, buttons. |
| `screen` | How screens come and go: transitions, backdrop, chat, menu layout. |
| `hud`, `settings`, `ui`, `input` | HUD and its editor, settings screen, widgets, key bindings. |
| `mixin` | Thin hooks. Logic lives in the packages above. |
| `api` | What extensions may use. |

## A frame

1. `Transitions.beginFrame` advances the clock once, so every animation in a frame agrees on the time.
2. The game records the HUD and the screen. AURORA adds its shapes to the same list as ordinary GUI elements, so order, scissoring and batching stay the game's own.
3. Just before the GUI is drawn, the world image is finished: `WorldGrade` applies bloom and grading, `MenuSky` paints the menu background, and `BlurEngine` blurs the result, only if something on screen asked for glass.
4. The GUI is drawn. Glass shapes sample the blurred textures.

Nothing is read back from the graphics card.

## Shapes

`Draw` submits quads carrying position, colour, local coordinates, size, radius and stroke width. One shader evaluates a rounded-box distance field, which gives fills, strokes and shadows at any scale without textures. Most of the interface is a single draw batch.

## Containers

Container screens are recognised by the background they draw, not by class. `SpriteSkin` swaps known vanilla sprites; `ContainerSkin` replaces the background texture with a glass window and draws slots where the menu has them. A container from another mod with its own artwork keeps that artwork: AURORA only touches what it recognises.

## Leaving screens

A closed screen is removed at once. For about 150 ms AURORA draws it again, fading, with the pointer far away and no input. If that throws, the animation is dropped and nothing else is affected.

## Shader packs

`shaderpack/` is a separate Iris pack. When Iris runs any pack, AURORA's sky and grading switch off and only the interface remains.

## Versions

The source targets the newest Minecraft version. `gradle/versions.gradle` translates it for older ones at build time; `render/Gpu.java` holds nearly all differences in the graphics API. See [CONTRIBUTING.md](CONTRIBUTING.md).

## Failure

Each effect fails alone. If blur cannot run, surfaces become solid. If grading fails, the world is untouched. Both are logged once.
