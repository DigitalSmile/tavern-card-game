# Frame atlases

Design: [ADR 0040](../adr/0040-frame-atlases.md).

`tavern-tools atlas` bakes the grabbed frame set (`dump/ui`, `dump/cardbacks`) into four atlases and a layout manifest. The face compose pass of M3 draws a card face from these alone.

```bash
export JAVA_HOME=~/.jdks/corretto-25.0.4.1
./gradlew -q :tools:installDist
tools/build/install/tavern-tools/bin/tavern-tools atlas            # dump → dump/atlas, about 11 s
```

| Option | Default | Meaning |
|---|---|---|
| `--dump <dir>` | `dump` | grabber output root |
| `--out <dir>` | `<dump>/atlas` | pages, `manifest.json`, `preview.png` |
| `--page-size <px>` | `4096` | largest page side, a power of two |
| `--gutter <px>` | `2` | repeated edge around every piece |

## Output

| File | Content |
|---|---|
| `frame-0.png` | borders, faction and leader banners, provision plates and icon, armor icon, trinkets, ability provision icon, rarity gems, leader ability icons |
| `numbers-0.png` | power, armor, provision and ability provision numbers 0–20 |
| `backs-0.png` | the six faction card backs |
| `icons-0.png` | faction icons, set icons, mulligan and leader marks |
| `manifest.json` | the pages, every sprite's pieces with page and card-space rectangles, the layer order, what the dump lacks |
| `preview.png` | six sample faces drawn from the pages and the manifest only |

An atlas spreads over `-1`, `-2`, … pages only when it does not fit one page of `--page-size`.

## Manifest

```json
{
  "schema": 1,
  "card": {"width": 992, "height": 1424},
  "gutter": 2,
  "layers": ["art", "border", "armor_icon", "armor", "provision_icon", "provision_plate", "provision",
             "banner", "power", "trinket", "ability_icon", "ability_provision_icon", "ability_provision", "rarity"],
  "atlases": {
    "frame": {
      "pages": [{"file": "frame-0.png", "width": 4096, "height": 2048}],
      "sprites": {
        "rarity.epic": {
          "layer": "rarity",
          "source": "ui/img/assets/max/other/rarity_epic.png",
          "pieces": [{"page": 0, "x": 2968, "y": 1167, "width": 56, "height": 54,
                      "card": {"x": 57, "y": 65, "width": 56, "height": 54}}]
        }
      }
    }
  },
  "missing": {"provision.0": ["ui/img/assets/max/number/provision_00.png"]}
}
```

- `x`, `y`, `width`, `height` of a piece: its pixels on the page, gutter excluded.
- `card`: where those pixels go on a 992 × 1424 card. It can be larger than the page rectangle when the layer came from a smaller source (the leader banners), and it is absent for icons.
- A border is four pieces around its art window. The window is transparent and is not baked.

## Sprite keys

| Key | Layer | Picked by |
|---|---|---|
| `border.<color>` | border | `CardColor`: bronze, gold, leader |
| `banner.<faction>`, `banner.leader.<faction>` | banner | `Faction`, leader abilities use the second |
| `provision_icon`, `provision_plate.<faction>`, `provision.<n>` | provision | cards with a provision cost |
| `armor_icon`, `armor.<n>` | armor | armor above 0 |
| `power.<n>` | power | units |
| `trinket.<type>` | trinket | special, artifact, stratagem, leader |
| `ability_icon.<cardId>`, `ability_provision_icon`, `ability_provision.<n>` | ability | leader abilities |
| `rarity.<rarity>` | rarity | `Rarity` |
| `back.<faction>` | – | the whole card |
| `icon.faction.<faction>`, `icon.set.<set>`, `icon.mulligan`, `icon.leader` | – | HUD and deck builder |

Numbers exist from 0 to 20. Values above 20, and coloured (boosted, damaged) values, are for the MSDF digits of the design system.
