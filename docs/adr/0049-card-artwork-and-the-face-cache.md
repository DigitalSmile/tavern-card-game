# ADR 0049 — Card artwork beside the simple faces: the face cache, names on the cards

Status: Accepted (M3, 2026-10-06). Owner's request of 2026-10-06: "keep this simple interface alongside with card artwork. Selectable from menu", and "add card names to the view". It is also the M3 face-cache item that Goldberry build 7 unblocked (ADR 0047: texture arrays, GB-005; mip levels, GB-010). Superseded in part by [ADR 0053](0053-hover-names-zoom-and-card-marks.md).

## Context

Up to now every card has been drawn by the card shader alone. It draws a faction-tinted art window, a bronze or gold frame and a badge, and the overlay paints the numbers over them (ADR 0043). The owner likes that look and wants to keep it, with the cards' real art as the other choice. Neither style showed a card's name. You had to hover the card and read the panel.

What exists:

- The grab has every card's art at 992 × 1424 (`dump/art/max/<artId>.jpg`, ADR 0002).
- The frame set is baked into atlases with a measured card-space layout (`dump/atlas`, ADR 0040). The manifest model lived in `:tools`.
- Goldberry build 7 can make texture arrays with mip levels, and its painter can draw into any pixel buffer (`Frame.over`): images scaled with Lanczos (`Image.scaled`), crops of images, paths and text in the bundled Inter font, which has Cyrillic. Decoding is `Image.decode` (PNG, JPEG).

## Decision

1. **`:faces`**, a small new module (on `:rules` and `:json`). It holds the frame set's shared vocabulary: the manifest model (`faces.atlas`: `AtlasManifest`, `AtlasPage`, `BakedSprite`, `BakedPiece`, `AtlasKind`, `Layer`), `faces.geom.Rect`, and `faces.layout` (`FrameKeys`: card space and key spelling; `FaceSample`: which sprites a face stacks). These moved out of `:tools`. The baker writes the manifest and the game reads it, with no copy of the format.
2. **The face cache on the GPU** (`render.face`, rules-free).
   - `CardLook` names a composed front and back by opaque `long` keys (`NO_FACE` = 0).
   - `FaceImage` is a premultiplied BGRA face of 256 × 368 (the card's aspect) with its 9 mip levels. They are made on the CPU by a 2 × 2 box filter, so neither an upload nor `generateMipmaps` needs a colour-target array.
   - `FaceTextures` is one `B8G8R8A8_UNORM` array of 96 layers, sampled trilinearly. Each frame it asks a `FaceProvider` (non-blocking) for the keys its cards want that have no layer, and uploads at most 6 ready faces.
   - `FaceLayers` assigns layers: a free one, else the least recently drawn, never one drawn in the current frame.
   - `CardInstance` grows to 96 bytes with the front's and back's layers (-1 for none).
   - `card.frag` samples the array and lays the premultiplied texel over the procedural albedo, so a transparent face leaves the procedural one. A card shows the procedural face until its composed one arrives.
3. **Composing faces** (`app.card.face`).
   - `FaceKey` packs (front/back, card id or faction, `CardStyle`, `Language`) into a never-zero `long`. The name is on the face, so the language is part of a front's key.
   - `FaceComposer` paints with Goldberry into a pixel buffer, synchronously (`Frame.over(…, 0)`):
     - **Artwork front**: the art (Lanczos to size); the `FaceSample` sprites from the atlas pages, each page decoded once and scaled to the face's scale (kept softly, full-size pages dropped); the name on a dark ribbon above the bottom border, stopping short of the provision plate.
     - **Simple front**: transparent but for the name, on the procedural face's banner.
     - **Artwork back**: the faction's back sprite.
     - **Simple back**: nothing, so the procedural back shows.
   - The power and armor digits are left out. They change in play, and the overlay paints them in the boosted, damaged or armor colours (ADR 0043).
   - `NameLayout` fits a name: one line at the largest size, else two lines broken between words, else the smallest size with an ellipsis.
   - `FaceCache` makes the faces on one virtual thread and keeps them until the renderer takes them. A face that cannot be made is logged and never tried again. `MatchController.faceKeys()` lists both backs, the human's hand, then every card of the match, and the screen prefetches them when a match starts or the style or language changes.
   - `FaceAssets` finds the dump: `-Dtavern.assets`, `TAVERN_ASSETS`, `./dump`. Gradle passes the repository's `dump` to runs and tests. With no dump, artwork faces are dark with names, and the menu says so.
4. **Looks and the hidden cards.** `CardLooks.faces(style, language)` makes looks with face keys; `CardLooks.standard()` alone has none, as before. Face-down cards (the opponent's hand, decks, an empty graveyard) take their side's faction back (`CardLooks.back`, the leader's faction).
5. **The setting.** `Settings.cards` is a `CardStyle`, `ARTWORK` by default. It is stored with the language, overridden for one run by `--cards=simple|artwork`, and switched in the menu, which takes effect at once.
6. **The counter disc** (charges or cooldown, ADR 0046) moved up from the bottom of the face to just above the name.

## Rejected

- **Composing on the GPU from the atlases each frame.** It would take one draw per layer per card, or a big uber-shader with the manifest in uniforms. A face never changes in play once the numbers are left out, so composing once is the cheaper design. The plan's "face cache" is exactly this.
- **Names as 2D text over the scene, like the numbers.** Names are long. In the fanned hand the cards overlap, and overlay text would draw the name of the card behind over the card in front. On the face, the name tilts, hides and mips with its card.
- **`generateMipmaps` on the array.** It needs the array to be a colour target too, and it regenerates every layer for one new face.
- **Keeping the backs page (64 MiB) or the full frame page in memory.** Only the scaled pages are kept, softly.

## Consequences

- Composing a face takes about 20–30 ms (JPEG decode, Lanczos, sprites). A match's 50 or so faces are ready a second or two after the deal. Until then the cards are procedural.
- Leader abilities' "art" in the dump is their ability icon on a blue field (e.g. Stockpile, art 5176). The leader faces show it.
- Simple names are small at board size. The inspect view (next) shows the whole card.
- Tests:
  - `:render`: `FaceImageTest` (chain, box filter, odd sizes, transparency), `FaceLayersTest` (free first, least recently drawn, never this frame), `CardInstanceTest` (layers packed, -1); `ShaderManifestTest` covers the recompiled shaders.
  - `:faces`: the moved `AtlasManifestTest`, `RectTest`, `FaceSampleTest`.
  - `:app`: `FaceKeyTest`, `NameLayoutTest`, `FaceAssetsTest`, `FaceComposerTest` (a synthetic dump: art, border sprite, back; simple banner; no art; and the real grab's Ciri and Stockpile written to `build/reports/faces`), `FaceCacheTest`, `CardLooksTest`, `SettingsStoreTest`, `GameOptionsTest`, `MatchScreenTest` (the menu switches the style, the faces are made ahead, the opponent's hand shows backs).
- Checked on the GPU: captures in both styles, Russian names on simple faces.
