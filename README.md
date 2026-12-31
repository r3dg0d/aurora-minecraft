<p align="center"><img src="docs/images/banner.webp" alt="AURORA" width="100%"></p>

**A client-side visual overhaul for Minecraft Java Edition.** Frosted glass that really blurs the world behind it, motion that keeps up with you, a HUD you can rearrange, and northern lights on some nights.

![Main menu](docs/images/menu.webp)

| Inventory | HUD |
|---|---|
| ![Inventory](docs/images/inventory.webp) | ![HUD](docs/images/hud.webp) |
| **An aurora night** | **Shader pack (optional, Iris)** |
| ![Aurora night](docs/images/night.webp) | ![Shaders](docs/images/shaders.webp) |

<details><summary>Before and after</summary>

![Vanilla pause menu beside AURORA's](docs/images/before-after.webp)

</details>

![Opening and closing the inventory](docs/images/motion.webp)

## What it does

- **Interface:** main and pause menus, settings, chat, containers, tooltips, lists, advancements, scoreboard, toasts. Real blur, one accent colour, no clutter.
- **Motion:** runs on real time, can be interrupted at any point, and never delays a key or a click.
- **HUD:** five styles and an editor to move, scale, fade or hide each element.
- **World:** aurora borealis, bloom and gentle grading, all optional.
- **Shader pack:** an original one for Iris, with shadows, water and volumetric light.
- **Themes:** five built in, your own as small JSON files, or *Desktop*, which follows the colours your Linux desktop generates.
- **Comfort:** reduced motion, no blur, no transparency, high contrast, still auroras.

It works on any server, because it only changes what you see. It sends nothing anywhere.

## Install

1. Install [Fabric Loader](https://fabricmc.net/use/) 0.20 or newer for your Minecraft version.
2. Put [Fabric API](https://modrinth.com/mod/fabric-api) and the AURORA file for that version into `mods`.
3. Start the game. The palette button on the main menu opens the settings.

| Minecraft | File |
|---|---|
| 26.1, 26.1.1, 26.1.2 | `aurora-…+mc26.1.jar` |
| 26.2 | `aurora-…+mc26.2.jar` |
| 26.3 | `aurora-…+mc26.3.jar` |
| 26.4, 26.4.1 | `aurora-…+mc26.4.jar` |

For the shader pack, add Sodium and Iris and put `AURORA-Shaders-….zip` into `shaderpacks`. More in [docs/install.md](docs/install.md).

What has and has not been tested is in [COMPATIBILITY.md](COMPATIBILITY.md); measured frame rates are in [PERFORMANCE.md](PERFORMANCE.md).

## Questions

**Does the server need it?** No.

**My frame rate dropped.** Pick a lower preset in Settings → General, or turn on *Adaptive quality*. Blur and world effects are the only parts with a real cost.

**A mod's screen looks unchanged.** AURORA leaves artwork it doesn't recognise alone, so nothing breaks.

**Can I keep the original HUD or menu?** Yes. Each part has its own switch.

**How do I use my desktop's colours?** Choose the *Desktop* theme. It finds Quickshell and matugen palettes by itself; for others, set the file in `config/aurora/`.

**Can I write my own theme or add-on?** Yes: [docs/extensions.md](docs/extensions.md).

## Building and contributing

`./gradlew build -Pmc=26.4` with Java 25. See [CONTRIBUTING.md](CONTRIBUTING.md), [ARCHITECTURE.md](ARCHITECTURE.md) and [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md).

## Licence

Code and shaders: [MIT](LICENSE). Original artwork and sounds: [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Bundled fonts: [third-party notices](THIRD_PARTY_NOTICES.md).

Not an official Minecraft product. Not approved by or associated with Mojang or Microsoft.
