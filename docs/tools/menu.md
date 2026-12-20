# tavern-tools menu — the menus' backdrops

Prepares local backdrop images to display behind the loading screen and menus. The game crossfades between images and animates the masked areas. [ADR 0129](../adr/0129-the-menu-backdrops-prepared.md), [ADR 0130](../adr/0130-the-animated-menu-backdrop.md)

```bash
./gradlew -q :tools:run --args="menu --source $PWD/assets-local/menu --art $PWD/assets-local/game"
```

| Option | Default | |
|---|---|---|
| `--source <dir>` | `assets-local/menu` | Source `.png` and `.jpg` images |
| `--art <dir>` | `assets-local/game` | Local art pack root. Backdrops go in its `menu` folder |

For each picture, in the order of the file names:

- **The picture** is copied byte for byte under a key derived from its name. The detected image format determines the extension.
- **The mask** is written as `<key>-mask.png`, at one quarter of the picture's width and height. Red marks flame, green marks firelight, and blue marks light from large fires. Alpha is opaque. The baker skips regions that `StillAreas` marks as static. [ADR 0131](../adr/0131-the-backdrop-finished.md)
- **`menu/backdrops.json`** records the key, display name, source, picture and mask with their dimensions.

Run the baker again after adding or replacing an image. It regenerates the backdrop index from the source directory. The pack still needs a root `manifest.json` for the game to discover it. [Local pack format](../design/board-art.md)
