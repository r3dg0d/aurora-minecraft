# Project status

**0.1.0, built and tested locally. Not published anywhere.** Last updated 31 December 2026.

| Phase | State |
| --- | --- |
| Discovery and foundation | Done |
| Playable interface | Done |
| Interface coverage: menus, 16 containers, HUD, chat, toasts, settings | Done |
| World: auroras, bloom, grading, optional Iris shader pack | Done |
| Integration: desktop colours, Mod Menu, extension API, presets, themes | Done |
| Optimisation and measurements | Done, on one machine |
| Minecraft 26.1–26.4.1 | Done, every version launched |
| Docs, licences, audit, packages | Done |
| Publication | Waiting for the owner's decision |

## Not done

- Camera polish options and an original resource pack. See [ROADMAP.md](ROADMAP.md).
- Testing on AMD or Intel graphics, Windows, macOS and multiplayer servers.
- Other mods on Minecraft 26.1–26.3.
- Judging the interface sounds by ear. They are off unless turned on.

## Before publishing

1. Choose the repository address and add it to `fabric.mod.json` and the README.
2. Run `python3 tools/package_release.py`, which rebuilds, writes checksums and audits.
3. Set the repository variable `RELEASES_ENABLED` to allow the release workflow. It only ever makes drafts.
