# ADR 0119 — Expansion slice 5b: the table objects on the signs

Status: Accepted (2026-10-09). Slice 5 of the expansion ([ADR 0109](0109-expansion-plan-and-slice-1-three-starter-decks.md)), after 5a, the boards' art ([ADR 0117](0117-expansion-slice-5a-the-boards-art-on-the-table.md), [ADR 0118](0118-board-art-read-as-painted-and-the-stepper-row.md)).

## Context

The board's signs ([ADR 0056](0056-board-signs-as-3d-props.md)) are flat-coloured prisms from `SignMesh`: the coin, the score medallions over their trims, two crowns a side, a tile at the end of each row and a diamond on each pile, lit and shadowed, with the counts written on their tops from the digit sheet. The owner's art set has a picture for each (board-art.md section 6, `assets-local/game/table`), trimmed to its ink, each pair brought to one outline:

| Picture | Size | For |
|---|---|---|
| `coin-blue`, `coin-red` | 512 × 512 | the coin's two faces |
| `row-melee-blue/red`, `row-ranged-blue/red` | 512 × 512 | a row tile's top, the row's emblem in its side's colour |
| `medallion-blue/red` | 512 × 330 | a medallion's top; the digits stay with the label pass |
| `pile-diamond` | 512 × 512 | the count diamond |
| `crown-lit`, `crown-unlit` | 512 × 332 | painted with depth: camera-facing sprites, not faces of the flat crown |
| `card-back` | 644 × 964 | a neutral card back |

## Decision

### Slice 5 again

The avatars, planned with 5b, become their own sub-slice, since they touch different screens:

| Sub-slice | What |
|---|---|
| 5a | The ground plates and rails (ADR 0117, 0118), done |
| 5b (this ADR) | The table objects on the signs |
| 5c | The avatars: the Characters' rings on free play, the Random game and the match HUD |
| 5d | The per-card effect entries of Monsters, Skellige and Scoia'tael |
| 5e | The premium captures of the new cards |

### The pictures

- **`TablePicture`** (`render.board.art`): the eleven pictures the signs wear, each a layer of one array (its ordinal), blue the near side's and red the far side's. `card-back` is not one of them: the cards keep the dump's faction backs, which are the original's. The neutral back could replace the procedural back of a game without the dump, which is not done here.
- **`BoardArtManifest`** reads `table[]` (`{key, file}`) beside the boards; `hasTable()` holds when all eleven are on disk, and the signs wear all of them or none.
- **`BoardArtProvider.table()`**: the eleven pictures in order when decoded, a default of none. `BoardArtLoader` decodes them once on its executor and brings each to 512 × 512 with Goldberry's `Image.scaled`. The medallions and crowns are wider than tall; their shapes give the aspect back.

### The signs

- **`SignMesh`**: a vertex also carries u and v and which of its instance's two pictures it wears (top, bottom, none): 40 bytes. A top's u and v span its outline's bounds, so a picture trimmed to its ink fills it: the octagon's flat sides, the diamond's corners, the plate's rounded rectangle, the coin's disc. The far edge is the picture's top, so the pictures stand upright for the viewer on both sides. The coin's bottom is mirrored, so the far face reads right once the coin has turned over. The flat crown and the ring wear none.
- **`SignShape.SPRITE`**: a picture standing on its base, 2 wide and 2 × 332/512 tall, facing +z.
- **`SignProp`** carries the layers of its top and bottom (`TablePicture.NONE` for the paint alone): 112 bytes.
- **`SignArrangement.of(…, pictures)`**: with pictures, the coin wears both its faces, each medallion its side's picture over its painted trim (which still turns gold and glows for the leader), each tile its row and side, each diamond the pile's. Each crown is a sprite, the lit or unlit picture, `CROWN_SPRITE` = 0.13 to its half-width (it grows as it lights up, as the flat crown did). It is screen-aligned: turned back by the camera's pitch so it faces back along the view, and seen square wherever it stands. Without pictures the signs are as they were.
- **`sign.frag`** reads a face's picture from the array instead of its paint, adds the paint's glow over the picture's colour, and cuts a sprite out where the picture's alpha is below one half. The pictures are premultiplied, so the colour is divided by alpha. They are read as stored, like the cards' faces (ADR 0118).
- **`SignPass`** makes the array (11 layers of 512², `B8G8R8A8_UNORM`, a mip chain, anisotropy 8) and clears it once, so the shader always has it bound. It uploads the pictures once the provider has them and fills the mips. `hasPictures()` tells `BoardRenderer`, which arranges the signs with pictures from that frame on. The shadow pass leaves the sprites out, since a quad's shadow would be its square.
- The match needs no new wiring: the renderer asks the boards' provider (ADR 0117) for the table as well.

## Consequences

- In an autoplay match the medallions, the coin and its ring, the silver and gold crowns, the row tiles and the pile diamonds wear the owner's pictures, with the counts on top. A count covers its row tile's emblem but reads well.
- With a table but no boards (or the other way round), each draws what it has.
- Tests: `SignMeshTest` (tops' u and v over their outlines, the far edge up, the coin's bottom mirrored, the sprite, no picture on the flat crown and ring), `SignArrangementTest` (every sign's layer with pictures, the crowns as sprites facing back along the view, none without), `BoardArtManifestTest` (the table read, all or none, the repository's art set has it), `BoardArtLoaderTest` (decoded once, in order), `SignPassGpuTest` (the coin's two pictures by whose turn it is, golden `signs-pictures` with crowns cut out along a picture's edge). The golden `signs` is unchanged.
