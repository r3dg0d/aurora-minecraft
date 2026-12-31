# Third-party notices

AURORA's source code and shaders are under the [MIT License](LICENSE). Its original visual assets (icon, artwork, sounds, documentation images) are under [Creative Commons Attribution 4.0](https://creativecommons.org/licenses/by/4.0/).

These third-party works are included in the mod JAR, under their own licences:

| Work | Files | Licence | Changes |
|---|---|---|---|
| [Google Sans Flex](https://github.com/googlefonts/googlesans-flex) | `aurora_sans.ttf`, `aurora_sans_medium.ttf` | [SIL OFL 1.1](licenses/OFL-1.1.txt) | Fixed at two weights, reduced to Latin, Greek, Cyrillic and common symbols |
| [Gabarito](https://github.com/naipefoundry/gabarito) | `aurora_title.ttf` | [SIL OFL 1.1](licenses/OFL-1.1.txt) | Fixed at one weight, reduced character set |
| [Material Symbols Rounded](https://github.com/google/material-design-icons) | `aurora_icons.ttf`, `aurora_icons_filled.ttf` | [Apache 2.0](licenses/Apache-2.0.txt) | Reduced to the icons AURORA uses |

`tools/build_fonts.py` reproduces those files from the upstream fonts.

The following are needed to build or run AURORA but are not included in it: Fabric Loader, Fabric API and Fabric Loom (Apache 2.0 / MIT), MixinExtras (MIT), Mod Menu (MIT, optional), JUnit (EPL 2.0, tests only).

AURORA can follow the palette that the iNiR desktop shell and other Material colour generators write to disk. That reader was written from the file format alone. No iNiR code or artwork is included.

No Minecraft textures, models, sounds or source code are included. AURORA is not an official Minecraft product and is not approved by or associated with Mojang or Microsoft.
