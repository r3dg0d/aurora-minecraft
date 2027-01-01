# Publishing

Nothing here uploads anything. `python3 tools/package_release.py` fills `dist/`:

| Folder | For | Contents |
| --- | --- | --- |
| `github` | GitHub Releases | Everything, with sources and checksums |
| `modrinth/mod`, `curseforge/mod` | The mod's project page | One JAR per Minecraft version |
| `*/shaderpack`, `*/resourcepack` | Two more project pages | One zip each |

Page texts are `modrinth.md` and `curseforge.md`. On both sites mark Fabric API as required, and Sodium and Iris as required for the shader pack only.
