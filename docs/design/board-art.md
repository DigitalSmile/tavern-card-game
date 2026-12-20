# Board art and local visual packs

Tavern Card Game can load boards, table pictures, avatars, menu backdrops and a UI kit from a local art pack. Place the pack at `assets-local/game` or set `TAVERN_ART` to its root. When launching Java directly, use `-Dtavern.art=<dir>`. Cursor packs have their own location and manifest. Without a local pack, the game uses its blockout board, drawn signs, built-in styles and system cursors. [ADR 0117](../adr/0117-expansion-slice-5a-the-boards-art-on-the-table.md)

## 1. What the art has to fit

One world unit is a card's height. Cards are 0.662 units wide. The x-axis points right, the z-axis points towards the player, and the centre line is at z = 0. The play surface extends to x ±3.75 and z ±2.55, with a 0.22-unit frame rail. The rows are centred at z ±0.64 and ±1.8. Each row has nine slots on a pitch of 0.76 units.

## 2. Rules for a half-board

- Keep both side strips from |x| 4.05 to 4.92 flat for signs, leaders and piles. Each half can be rotated for the far side.
- Keep standing props outside |x| 4.95 so they stay clear of the board and hand.
- Keep the frame off the ground plate. The rail mesh takes its own material.
- Align painted lanes with the playable rows, then check the fit at several window sizes. [Design system](tavern-design-system.md)

## 3. The package per board

Use a `manifest.json` at the local pack root. Set `schema` to `1` and include the `boards` array, which may be empty when the pack supplies only other sections. Resolve image paths relative to the pack root. Each board entry uses a supported `key`, a `ground` object and a `frame` object. Both objects declare a `file` and a `normal` map. The frame can set `tile_units`, which defaults to 0.66.

```json
{
  "schema": 1,
  "boards": [
    {
      "key": "tavern-table",
      "ground": {"file": "my-board/ground.png", "normal": "my-board/ground-normal.png"},
      "frame": {"file": "my-board/rail.png", "normal": "my-board/rail-normal.png", "tile_units": 0.66}
    }
  ]
}
```

The loader uses a board when all four pictures are available. The renderer keeps the blockout visible until both halves are ready.

## 4. Ground plate to world

A ground plate covers 14.4 × 8.04 world units with its top edge on the centre line. For a 2752 × 1536 plate, pixel coordinates map to `x = px / 191.11 − 7.2` and `z = py / 191.11`. The far half rotates 180° around the origin.

## 5. The boards

| Kind | Manifest keys |
|---|---|
| Faction half-boards | `northern-realms`, `nilfgaard`, `monsters`, `skellige`, `scoiatael` |
| Venues used on both halves | `tavern-table`, `harbour-deck`, `nobles-study`, `market-stall`, `tournament-hall` |

## 6. Table objects

An optional `table` array lists each picture's `key` and `file`. Supply the full set to replace the drawn signs. The keys are `coin-blue`, `coin-red`, `row-melee-blue`, `row-melee-red`, `row-ranged-blue`, `row-ranged-red`, `row-score-blue`, `row-score-red`, `medallion-blue`, `medallion-red`, `pile-diamond`, `crown-lit` and `crown-unlit`. The crown pictures face the camera. [ADR 0119](../adr/0119-expansion-slice-5b-the-table-objects-on-the-signs.md)

## 7. Avatars

The optional `avatars.items` array has a `key`, `name` and `file` per portrait. Use the character ID for the key. An absent portrait leaves the character's name in the UI. [ADR 0136](../adr/0136-expansion-slice-5c-the-characters-avatars.md)

## 8. UI sprites

The optional `ui.sprites` array has a `key`, `file`, `width`, `height` and `scale` per sprite. A nine-slice sprite adds `slice` with pixel insets in top, right, bottom, left order. Use the keys in the `kit.css` template. Missing sprite files disable the kit so the built-in stylesheet can supply the controls. [ADR 0127](../adr/0127-the-owners-ui-kit-on-the-widgets.md)

## 8a. Menu backdrops

The game reads a separate `menu/backdrops.json` from the pack. Its schema is `1`, and the `backdrops` array lists a `key`, `name`, `picture` and `mask` for each entry. Picture and mask paths are relative to `menu/`. Bake this file and the masks with `tavern-tools menu`. [Menu tool](../tools/menu.md)

## 9. Open points

Check the centre-line join between faction boards, normal-map quality and plate resolution at 4K. Per-board lighting rigs and grading LUTs are tracked in the project status. [Status](../STATUS.md)

## 10. Cursors

Place `cursors.json` and the PNGs at `assets-local/cursors`, set `TAVERN_CURSORS`, or use `-Dtavern.cursors=<dir>` when launching Java directly. The manifest uses schema `1` and a `cursors` array. Each entry has a `name`, an optional `css` keyword that defaults to its name, and a `hotspot` object. An entry such as `"32": [4, 3]` defines the hotspot from the top left of `<name>-32.png`. The shapes supplied by the pack replace their system equivalents. [ADR 0135](../adr/0135-the-cursors-over-the-board.md)
