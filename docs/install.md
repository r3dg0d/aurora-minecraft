# Installing AURORA

## With a launcher such as Prism or the Modrinth App

1. Create a new instance with your Minecraft version and **Fabric**. A new instance keeps your existing worlds and settings untouched.
2. Add **Fabric API**, then add the AURORA JAR for that version.
3. Recommended: **Sodium** for speed and **Mod Menu** for a settings entry in the mod list.

## With the Minecraft launcher

1. Run the [Fabric installer](https://fabricmc.net/use/) for your version.
2. Copy Fabric API and AURORA into the `mods` folder: `%APPDATA%\.minecraft\mods` on Windows, `~/Library/Application Support/minecraft/mods` on macOS, `~/.minecraft/mods` on Linux.

## Shader pack

Needs Iris and Sodium. Copy the shader zip into `shaderpacks` (don't unpack it), then choose it under **Options → Video Settings → Shader Packs**. AURORA's own sky and colour effects step aside while any pack runs.

## Resource pack

Optional. Copy `aurora-resource-enhancements-….zip` into `resourcepacks` and enable it under **Options → Resource Packs**. It replaces rain, snow, splashes, clouds, sun, moon and the End sky. It works without the mod too.

## Opening the settings

The palette button on the main or pause menu, or Mod Menu. You can also bind a key under **Controls → AURORA**.

## Checking a download

Compare `sha256sum <file>` with `SHA256SUMS` from the same release.

## Removing it

Delete the JAR. Settings live in `config/aurora/`; delete that folder too if you want no trace. Worlds are never changed.
