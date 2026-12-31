# Extending AURORA

## Themes, without code

Put a JSON file in `config/aurora/themes/`. Press **Settings → Appearance → Reload themes** and it appears in the list. Once selected, it updates whenever you save the file. The file name is the id. Every colour is optional; anything missing comes from Aurora.

```json
{
  "name": "Moss",
  "dark": true,
  "colors": { "base": "#0C0F0B", "surface": "#141A12", "primary": "#9BC47A", "on_primary": "#0C1408" },
  "glass": { "panel": 0.64, "popup": 0.66 }
}
```

Unknown keys are ignored. A file with an invalid colour is skipped, with the reason in the log. Themes are only data: they cannot run programs or load files.

## Languages, icons and fonts, as a resource pack

- Text: `assets/aurora/lang/<code>.json`. Copy `en_us.json` and translate the values.
- Icons: `assets/aurora/font/aurora_icons.ttf` and `aurora_icons_filled.ttf`, with your glyphs at the codepoints listed in `Icons.java`.
- Interface font: `assets/aurora/font/aurora_sans.ttf` and `aurora_sans_medium.ttf`.
- Sounds: `assets/aurora/sounds/{click,toggle,open,close}.ogg`.

## Mods

Depend on `aurora` and add an entry point:

```json
"entrypoints": { "aurora": ["com.example.MyExtension"] }
```

```java
public final class MyExtension implements AuroraPlugin {
    @Override
    public void register(AuroraApi api) {
        api.registerTheme(MY_THEME);
    }
}
```

| Method | Adds |
|---|---|
| `registerTheme` | A theme in the picker |
| `registerThemeSource` | A live palette, polled about once a second: use it for other desktops |
| `registerHudWidget` | A widget players can place, scale and hide in the HUD editor |
| `registerMenuButton` | An icon and emphasis for a main or pause menu button, including other mods' buttons |
| `registerPreset` | A quality preset |

[`src/example`](../src/example/java/dev/vincentchambers/auroraexample/ExampleExtension.java) uses all five and is loaded in the development client, so it is known to work.

`AuroraApi.VERSION` changes only when something here breaks. Animation presets, notification styles and shader integrations have no extension point yet; see the [roadmap](../ROADMAP.md).
