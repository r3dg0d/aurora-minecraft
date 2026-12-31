# Design system

AURORA should feel like part of a modern tiling desktop: calm dark surfaces, one accent, frosted glass used where something sits *above* the world, and motion that answers at once. No neon, no rainbow effects, no decoration that carries no meaning.

## Colour

A theme is a set of roles, not a list of widget colours. Everything drawn takes its colour from a role, so any theme restyles everything.

| Roles | Used for |
|---|---|
| `base`, `surface`, `surface_high`, `surface_highest` | Backgrounds, from furthest to nearest |
| `text`, `text_dim`, `text_disabled` | Content, captions, unavailable |
| `primary` / `on_primary`, `primary_container` / `on_primary_container` | The one emphasised action, selection, focus |
| `secondary`, `tertiary` | Rare second accents: commands in chat, aurora colours |
| `success`, `warning`, `error` | State only |
| `glass_panel`, `glass_card`, `glass_popup`, `glass_tooltip` | How opaque each kind of glass is |

Body text must reach a contrast of 4.5:1 and secondary text 3:1 against its surface; unit tests enforce this for the built-in themes. A custom accent is moved in OKLCH lightness until it is legible, keeping its hue.

Built in: Aurora, Aurora Light, OLED, High Contrast, and Desktop, which follows the palette your desktop generates.

## Glass

Glass is a real blur of the finished world image: four halving passes, then upsampling to a narrow and a wide radius. Panels tint it, lift it with a faint top highlight, and add fine grain against banding. Only the scene behind is blurred. Interface elements never are.

With *Transparency* off, or if blur fails on a system, the same surfaces become opaque and keep their shape.

## Shape and spacing

GUI units, on a 2-unit grid. Corner radius grows with size: 5–6 for controls and slots, 8–10 for popups and chat, 14–16 for windows. Buttons are 20 high, as in the original game, so other mods' layouts still fit. Lists use rows, not boxes in boxes.

## Type

Google Sans Flex for text, Gabarito for the wordmark, Material Symbols Rounded for icons. Six text styles: caption, body, label, heading, display, title. Characters the fonts lack fall back to the game's own font.

## Motion

| Curve | Used for |
|---|---|
| Emphasised decelerate | Things arriving: windows, chat, selection |
| Standard | Leaving, colour and size changes |
| Effects | Fades |

Rules:

1. Real time, never ticks. A dropped frame skips ahead; it does not slow down.
2. Every animation can be interrupted and reversed from wherever it is.
3. Input is never delayed. A closed screen is closed at once; what you see leaving is only a picture.
4. What you can click is where you see it. Pointer positions go through the same transform as the drawing.
5. Durations are 95–240 ms. Hover answers in under 100 ms. Slot highlights are immediate.
6. *Reduce motion* removes movement and scale and keeps short fades. *Animations off* removes everything.

## Aurora

The aurora is the one signature. In the world it is rare enough to be an event: the night is decided by the world's day count, so everyone on a server sees it on the same nights, and it is likelier where it snows.
