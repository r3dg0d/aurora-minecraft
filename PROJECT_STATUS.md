# Project status

**0.2.0 is on GitHub Releases, in a private repository. Not on Modrinth or CurseForge.** Last updated 31 December 2026.

*Seen* means launched and looked at. *Partly* says what is missing.

| Area | State |
| --- | --- |
| Main menu: landscapes, five layouts, recent places | Seen |
| Glass materials, liquid glass | Seen |
| Inventory, tooltips, containers | Seen |
| Chat styles, faces, timestamps, unread button, search, right-click copy | Seen |
| HUD gauges, arrangements, editor | Seen |
| Motion: screens, HUD, slots, worlds and dimensions | Seen |
| Ambient particles, aurora surges and palettes | Seen. Cherry leaves and desert dust not caught on camera |
| Photo Mode, theme editor, themes from pictures | Seen. Dropping files onto the window not tried |
| Shader pack, seven profiles | Seen. Works on OpenGL with NVIDIA only so far |
| Ray-traced bounce light | Experimental. Whole blocks only, no mirrors, no RT cores |
| Distant Horizons in the shader pack | Missing |
| Resource pack | Partly: sky and weather only, no block textures |
| Minecraft 26.1, 26.1.1, 26.1.2, 26.2, 26.3, 26.4, 26.4.1 | Seen, every release JAR |
| AMD, Intel, Windows, macOS, real servers | Not tested |
| Interface sounds | Never judged by ear. Off unless turned on |
| Publication | GitHub only, private. Going public waits for the owner's decision |

## Before going public

1. Add the repository address to `fabric.mod.json` and the README.
2. Run `python3 tools/package_release.py`, which rebuilds, writes checksums, audits and sorts files per site.
3. Follow [release/README.md](release/README.md).
4. Set the repository variable `RELEASES_ENABLED` to allow the release workflow. It only ever makes drafts.
