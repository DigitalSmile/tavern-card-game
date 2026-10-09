# ADR 0117 — Expansion slice 5a: the boards' art on the table

Status: Accepted (2026-10-09). Slice 5 of the expansion planned in [ADR 0109](0109-expansion-plan-and-slice-1-three-starter-decks.md) ("the boards, the per-card effect entries, the premium captures of the new cards"); slice 4a was [ADR 0116](0116-expansion-slice-4a-the-expansion-characters.md). Corrected by [ADR 0118](0118-board-art-read-as-painted-and-the-stepper-row.md): the colour pictures are read as stored, not as sRGB, and the brightness table below measured the wrong thing.

## Context

Every match so far is drawn on the blockout of [ADR 0038](0038-spike-a-gpu-board-in-goldberry.md) and [ADR 0052](0052-blockout-board-lighting-and-shadows.md): a procedural wood surface with the rows darker (`board.frag`) and five flat-coloured boxes (`BlockoutMesh`). The design system (2.4) wants one half-board per faction, the player's near and the opponent's far, joined at the centre line, all on the one play surface so rules, camera and HUD never depend on the board.

The owner prepared the art on 2026-10-09 (board-art.md v0.3, `assets-local/game`): ten ground plates (five factions, five venues), each warped so its painted lanes lie on the rows, with a normal map; ten frame materials with normal maps and a suggested tile; three shared materials; the table objects; 57 avatars; 87 UI sprites; all listed in `assets-local/game/manifest.json`. Section 9 of board-art.md says nothing could be drawn yet because the shaders sample no texture and the texture formats waited on GB-027 to GB-031. Those were fixed in Goldberry build 9 ([ADR 0108](0108-goldberry-build-9.md)).


## Decision

### Slice 5 in four

| Sub-slice | What |
|---|---|
| 5a (this ADR) | The ground plates and the rails: each half of the table in its board's pictures |
| 5b | The table objects on the signs (coin, row tiles, medallions, pile diamonds, card back) and the avatars on the Characters' screens and the match HUD |
| 5c | The per-card effect entries of Monsters, Skellige and Scoia'tael in the VFX lab (`gwent-tools vfx`, ADR 0070) |
| 5d | The premium captures of the new cards |

The UI sprite kit (nine-slice panels, GB-024 to GB-026) is not part of the expansion and comes after it. The 3D pilots (`assets-local/pilots`) are reference, not game data.

### `render.board.art`: the art set as data

- **`BoardKey`**: the ten boards, each `FACTION` or `VENUE`, with its key in the manifest.
- **`BoardArtManifest`** reads `manifest.json` (schema 1): per board its plate and normal map, its frame material and normal map, and `tile_units` (0.66, three rail widths, when missing). A board whose four files are not all on disk is left out. `locate()` reads `-Dgwent.art`, then `GWENT_ART`, then `./assets-local/game` or `../assets-local/game`, as `FaceAssets` finds the dump. Gradle passes `gwent.art` to every `JavaExec` and test task.
- **`GroundMapping`**: board-art.md section 4 as code. A plate is 14.4 × 8.04 units at 191.11 pixels a unit, centred on x, its top edge on the centre line; the far half is the quad turned 180°. `ground.vert` does the same.
- **`BoardPicture`** (BGRA texels, level 0, repacked when rows are padded) and **`BoardPictures`** (a board's four).
- **`BoardArtProvider`**: what the renderer asks each frame. `take(key)` must not block, `prefetch(table)` starts the decoding, and `NONE` means no art. **`BoardArtLoader`** decodes the four PNGs with Goldberry's decoder on an executor and keeps at most `KEPT` = 4 boards, dropping the board asked for longest ago. A board that fails to decode is reported and stays the blockout.
- **`TableBoards(near, far)`**: the two halves of a match. `both(key)` is a venue, or a mirror match.

### The rail

`render.board.RailMesh` is the blockout's four rails with the side rails cut at the centre line, so each half wears its own frame material: three boxes per half, near first. A vertex holds its position, normal, tangent and bitangent, and u and v in world units. On the top and the long sides u runs along the rail; on the ends it runs across. v runs across the top and down the sides. The shader divides u and v by the board's tile. The shadow pass still draws the blockout boxes, whose rails are the same geometry.

### `GroundPass`

- The colour pictures are `B8G8R8A8_UNORM_SRGB` and the normal maps `B8G8R8A8_UNORM`. Both are made as render targets with the full mip chain, which the GPU fills (`generateMipmaps` averages sRGB in linear). They are read trilinearly with 16× anisotropy, the plates clamped and the frame materials repeated.
- One board is uploaded a frame. At most `RESIDENT` = 4 boards stay on the GPU, never one the table shows.
- `ground.frag` lights the plate with its normal map, held to 0.6 of its relief because the map is a first pass taken from the paint's brightness. The OpenGL layout turns with the half: picture right and up are world +x and −z near, −x and +z far. The plate receives the cards' shadows, takes the rows' weather and has the blockout's vignette. `rail.frag` does the same for the frame material, through the vertex's frame. Both halves are drawn in a loop by side, so a venue or a mirror match draws one board twice.
- The weather moved from `board.frag` into `weather.hlsli` (`Ground`, `weathered`), shared by both surfaces. The blockout draws the same picture as before: its goldens are unchanged.
- `BoardRenderer.boards(provider, table)` asks for the table every frame. Until both halves are on the GPU, and whenever there is no art, the blockout is drawn. `boardsShown()` says which one the last frame drew.

### In the game

- **`app.match.table.MatchBoards`**: each side's deck brings its faction's half-board, the viewer's near. A deck of no faction plays at the Tavern table. The venues are for M11's Cups (the Tavern Cup at the Tavern table, and so on), decided there.
- `MatchController.boards()`. `MatchScreen` has a `boards` component: the renderer draws the controller's table, and every match start prefetches it. The constructor without it is the blockout.
- `GwentApp` makes one loader on two low-priority daemon threads and logs where the art is. Without it, the log says every match is on the blockout.
- The VFX lab and the demo board stay on the blockout.

### Brightness

(Corrected by ADR 0118: these are the values an sRGB read produced, about the square of the stored ones, and the cause of the dark boards.)

The plates' mean linear albedo over the lanes, measured from `assets-local/game` (R, G, B):

| Board | Albedo |
|---|---|
| Northern Realms | 0.12 0.11 0.10 |
| Nilfgaard | 0.04 0.04 0.04 |
| Monsters | 0.08 0.07 0.07 |
| Skellige | 0.08 0.09 0.10 |
| Scoia'tael | 0.57 0.50 0.39 |
| Tavern table | 0.26 0.12 0.05 |
| Harbour deck | 0.29 0.26 0.22 |
| Noble's study | 0.10 0.04 0.02 |
| Market stall | 0.49 0.36 0.26 |
| Tournament hall | 0.59 0.51 0.42 |

The blockout's wood is about 0.38. Under the one rig the dark plates read as night and the light ones as day. The design system gives each board its own rig (2.3, 2.4) and a colour-grading LUT (section 4). Both wait for later; the art is drawn as painted, with no per-board gain.

## Consequences

- An autoplay match (`--autoplay --frames=400`) shows Northern Realms near and Nilfgaard far, with the piles, leaders and score column on the side strips. Offscreen checks of Scoia'tael against Skellige, and of the Tavern table on both halves, show the lanes on the rows.
- VRAM: a plate with its mips is about 22.5 MB, and a board's four pictures about 39 MB, so four resident boards take about 160 MB. Block compression (BC7 for colour, BC5 for normals; Goldberry has both since build 9) would quarter that. It needs an encoder in `gwent-tools`, and the GPU cannot generate mips for compressed textures, so the encoder must write them too. Not done.
- Until a board is decoded and uploaded, its match shows the blockout. The loading screen does not preload boards.
- Left open from board-art.md section 9: the joint at the centre line (two factions meet with a hard edge), the rough normal maps, and the plates' resolution at 4K.
- Tests: `GroundMappingTest` (the painted lanes under the rows, the turned half, pixels to world), `BoardArtManifestTest` (a board read with its tile, a missing picture, the schema, where it is found, every board of the repository's art set when it is there), `BoardArtLoaderTest` (decoded off the caller, once, prefetch, a failure, the boards dropped), `BoardPictureTest`, `RailMeshTest` (winding, the orthonormal frame, u and v, the halves at the centre line, the blockout's footprint), `GroundPassGpuTest` (each half in its board's colour, golden `board-art`, the painted lanes lighter than the gap between on both halves of one board, the blockout until both halves are up), `MatchBoardsTest`, `MatchScreenBoardsTest` (each match prefetches its table).
