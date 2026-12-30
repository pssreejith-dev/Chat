# Take Your Stream Chat - 1.8.9 (early version)
Shows Twitch chat as honey bubbles in the top-left corner. Not yet built or tested in Minecraft.

## Build
- On your PC: install JDK 21 and Gradle 9.2.1, then run `gradle build`.
- On GitHub: upload all files (including `.github`) to a new repository, open Actions, download `mod-jar`.

The jar is in `build/libs` (use the one without `-sources`).

## Use
1. Install Legacy Fabric for 1.8.9 (https://legacyfabric.net).
2. Put the jar in the `mods` folder and start the game once.
3. Write your Twitch channel name in `config/tysc-twitch.txt`, then restart.
4. Fonts: put any `.ttf` or `.otf` files in `config/tysc-fonts` (example: Sunny Spells Basic). Press F8 in game to switch fonts.
