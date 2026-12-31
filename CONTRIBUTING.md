# Contributing

Bug reports, fixes, translations, themes and ideas are welcome.

## Building

You need a Java 25 JDK. On NixOS, `nix develop` provides one along with the libraries the game loads.

```
./gradlew build                 # newest Minecraft version
./gradlew build -Pmc=26.2       # 26.1, 26.2, 26.3 or 26.4
./gradlew runClient             # play it, in an isolated run/ folder
./gradlew test
```

JARs land in `build/<version>/libs/`.

## One source tree, four versions

The code is written for the newest Minecraft version. Older versions are produced at build time by the small filter in `gradle/versions.gradle`, which applies a rename table and `//#if MC >= 26.3` blocks. Prefer a rename to a block, and a helper method in one place (such as `render/Gpu.java`) to blocks spread around.

After changing a mixin, check its targets against every version without launching the game:

```
python3 tools/check_mixins.py build/26.2/sources/main <newest merged jar> <26.2 merged jar>
```

## Expectations

- Launch the game and look at the result before opening a pull request. Attach a screenshot for anything visible.
- Animation runs on real time, never on ticks, and never delays input. See [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md).
- Colours come from the theme. New settings need a translation in every language file; a unit test checks this.
- Don't include assets or code you do not have the right to publish under this project's licences. That includes anything extracted from Minecraft.
- Performance claims need the numbers and how they were measured.

By contributing you agree that your code is released under the MIT License and your artwork under CC BY 4.0.
