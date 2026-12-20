# ADR 0040 — Frame atlases: the grabbed frame set baked into atlases with a measured layout

Status: Accepted (M0, 2026-10-05). Covers the M0 exit item "frame atlases baked" (plan section 11). The plan's section 8 says "the baker packs them into atlases … the layout lives in data".

## Context

A card's picture in the dump is raw art. The face is built from the frame set the grabber took from the card database (`dump/ui`, ADR 0002): borders, faction banners, provision plates, the pre-drawn numbers, trinkets, rarity gems, leader ability icons, card backs and icons. The design system's asset manifest asks for a **frame atlas** and an **icon atlas**. The face compose pass of M3 needs each sprite's pixels and its place on the card.

Inventory of the grabbed set (2026-10-05):

- the card database's **"maximum" set** (`ui/img/assets/max/…`, 255 files) is **whole-card pictures**: 992 × 1424 (the art's size), transparent outside the part they draw. Its stylesheet stacks them with `position:absolute; top:0; width:100%; height:100%`. So **the layout is in the pixels**: a layer's alpha bounds are its place on the card. Examples: rarity gem at (57, 65) 56 × 54, provision plate at (757, 1146) 203 × 249, power digits at about (123, 88).
- The stacking order is the same on every card page in the dump: `img, border, armor-icon, armor, provision-icon, provision-bg, provision, banner, power | trinket, ability-icon, ability-provision-icon, ability-provision, rarity`.
- Gaps: the **leader banners** (`ability_<faction>`) are missing at max size. They exist at high (497 × 713) and, for Northern Realms, only at medium (249 × 357). `provision_00` and `provision_20` were never on the site (404). There are 42 leader ability icons (`max/ability/<cardId>.png`).
- Older sets (`image/card/uber`, `…/medium/open-beta`: silver border, open-beta banners) are earlier the card database styles at lower sizes. The `image/taunt/border` files (125) are profile avatar frames, not card parts.
- Each border is 18% visible pixels. The rest is the art window.

## Decision

1. **`tavern-tools atlas`** (`tools.atlas`) bakes the frame set into four atlases, `dump/atlas/<atlas>-<page>.png` plus `manifest.json`:
   - `frame`: borders (bronze, gold, leader), faction banners, leader banners, provision plates, the provision and armor icons, trinkets (special, artifact, stratagem, leader crown), the ability provision icon, rarity gems, leader ability icons.
   - `numbers`: power, armor, provision and ability provision numbers 0–20.
   - `backs`: the faction card backs.
   - `icons`: faction icons, set icons, the mulligan and leader marks.

   The design system's frame atlas is split three ways. Numbers and backs change on their own schedule: the digits may give way to MSDF digits (design system, "Digits (MSDF)"), and only two backs are on screen at a time.
2. **The catalogue is code, keyed by the rules' enums** (`tools.atlas.catalog.FrameCatalog`). Keys are `border.gold`, `banner.northern_realms`, `banner.leader.skellige`, `provision_plate.monsters`, `trinket.stratagem`, `rarity.epic`, `power.12`, `ability_icon.200160`, `back.nilfgaard`, `icon.set.thronebreaker`, from `CardColor`, `Faction`, `CardType` and `Rarity` in lower case. A layer has **candidate files, best first**: the leader banners fall back from max to high to medium. Leader ability icons and set icons are whatever the grab found. Syndicate is out of scope and left out. So are the older sets and the avatar frames.
3. **The layout is measured, not typed in.** Each source is trimmed to its alpha bounds. The manifest stores, per piece, its **page rectangle** and its **card-space rectangle** (992 × 1424). A layer from a smaller source keeps its own pixels, and its card rectangle is scaled to card space: the compose pass stretches it. Card backs (1024 × 1533) are card-space sprites over the whole card. Icons have no card rectangle. The manifest also lists the **layer order** (`layers`, from `Layer`), so a face is "these keys, drawn bottom to top".
4. **Large transparent windows are not baked.** A sprite whose largest fully transparent rectangle covers at least 25% of it, and at least 256² pixels, is stored as the **pieces around the window**, up to four, each trimmed again. This is lossless, because the window has no visible pixel. In the dump only the three borders qualify (four pieces each, 0.79 M instead of 1.41 M pixels). That brings the `frame` page from 4096² to 4096 × 2048. The window is found exactly (largest rectangle in a histogram, row by row).
5. **Packing: MaxRects, best short side fit** (`tools.atlas.pack.MaxRectsPacker`). Pieces are placed largest side first, ties by key, so a bake is reproducible: two runs give byte-identical pages. An atlas goes onto **one page if any power-of-two page up to `--page-size` (4096) holds it**: the smallest area first, then the squarer, then the wider. Otherwise it fills square pages of `--page-size`.
6. **Filtering hygiene.** Every piece has a **2 px gutter** that repeats its edge (`Pixels.blit`), so a linear sampler half a texel outside reads the edge again. Pages keep **straight alpha**, and the RGB of transparent pixels is **bled** from visible neighbours over 8 passes (`AlphaBleed`), so filtering does not darken edges. Pages are PNG, written through `.part` files.
7. **`preview.png` checks the manifest.** It shows six sample faces: a bronze armored NR unit, a gold NG unit, a Monsters artifact, a Skellige special, a Scoia'tael stratagem and a Neutral leader. They are drawn from the written pages and the manifest read back alone (`tools.atlas.preview`). The leader banner is the one the leader face uses. A stratagem (provision 0) shows no provision badge.

## Rejected

- **Hand-written layout tokens for the badges.** The pictures already carry the layout exactly. A table would be a second source that can drift. The reference set (M0) can still correct a position later through an offset in data.
- **One atlas holding everything.** It would need two 4096² pages. The backs alone fill most of one, and the board uses two backs at a time.
- **Scaling the high-size leader banners up while baking.** It would add pixels that aren't there. The compose pass stretches anyway, and its filter decides the look.
- **Premultiplied alpha in the PNGs.** It's a viewer-hostile file format, and bleeding gives the same filtering safety. The compose pass can premultiply on upload.
- **A 9-slice description of the borders.** The corners and edges aren't uniform (the banner corner, the provision corner), so 9-slice stretching would distort them. The window cut keeps every pixel in place.
- **Normal, roughness and metal maps for the borders now.** The plan has the baker derive them, but nothing consumes them until the M3 `card_surface` shader exists. They are deferred to M3, built from the same pieces.
- **Mip levels.** Goldberry textures have one level (GB-010). Gutter and bleed already leave room for a few levels later.

## Consequences

- Full run on the grab (2026-10-05), 11 s. `frame`: 74 sprites, one 4096 × 2048 page (8.3 MiB PNG). `numbers`: 82 sprites, 2048 × 1024 (0.6 MiB). `backs`: 6 sprites, 4096 × 4096 (10.2 MiB). `icons`: 20 sprites, 512 × 512 (0.2 MiB). Missing: `provision.0` and `provision.20` only. The preview faces match the card database's composition by eye.
- The backs page is 64 MiB as an RGBA texture. If M3 finds that too much, the board can upload two backs as their own textures. The manifest already lets it cut them.
- Leader faces: the card database shows two leader styles across its pages (crown trinket with provision; ability icon with provision bonus). The preview uses the second. The face compose pass picks one when M3 builds it, recorded in that ADR.
- `dump/atlas` is derived from CDPR assets and stays git-ignored with the rest of `dump/`.
- Tests: `RectTest`, `MaxRectsPackerTest` (no overlaps, inside the page, reproducible, overflow pages), `PixelsTest` (alpha bounds, crop, gutter, largest window, paletted sources), `AlphaBleedTest`, `WindowTest`, `FrameCatalogTest` (unique keys, every layer covered, the card database spellings, fallbacks, found icons), `SpriteSpecTest`, `SpriteLoaderTest` (trim, card-space scaling, icons, border cut, small windows kept, missing and blank), `AtlasPackerTest` (piece order and pixels, smallest page, overflow), `AtlasManifestTest` (round trip, JSON shape), `FaceSampleTest`, `FacePreviewTest`, `AtlasConfigTest`, `AtlasBakeTest` (a synthetic dump end to end), `ToolsMainTest` (exit codes).
