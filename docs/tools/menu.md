# gwent-tools menu — the menus' backdrops

Prepares the owner's painted backdrops for the menus (ADR 0129). The game shows them behind the loading screen and every menu page, crossfading from one to the next, the fire in them moving (ADR 0130).

```bash
./gradlew -q :tools:run --args="menu --source $PWD/assets-local/menu --art $PWD/assets-local/game"
```

| Option | Default | |
|---|---|---|
| `--source <dir>` | `assets-local/menu` | the downloads, `Main_menu_bg_<letter>_-_<name>.png` |
| `--art <dir>` | `assets-local/game` | the prepared art set; the backdrops go to its `menu` folder |

For each picture, in the order of the file names:

- **The picture** is copied byte for byte under its key, with the extension its bytes call for: SpriteCook's downloads are JPEG named `.png`, so `Main_menu_bg_A_-_Tavern at night.png` becomes `tavern-at-night.jpg`.
- **The mask**, `<key>-mask.png`, is a quarter of the picture's size, made from its colours (`BackdropMask`): red is how much of a pixel is flame (bright red, green well up, red well above blue: candle and hearth flames, a lantern, a campfire; not moonlight, not a red sunset), blurred a little; green is the flames blurred wide and scaled to 1 at the brightest: the firelight. Blue is 0, alpha opaque.
- **`menu/backdrops.json`** lists them: key, name, source file, picture, mask, their sizes.

Run it again after adding or replacing a download; it rewrites the whole folder's entries.
