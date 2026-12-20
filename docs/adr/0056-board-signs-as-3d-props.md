# ADR 0056 — The board's signs as 3D props

Status: Accepted (M3, 2026-10-06). The next M3 item in STATUS after ADR 0055: "the HUD's signs as 3D props on the board (score medallions, crowns, the coin, pile counts)". Replaced in part by [ADR 0066](0066-score-column-by-the-board.md).

## Context

- Design system 9.2: "Scores, crowns, deck counts and the coin with its label are 3D objects in the scene, not widgets."
- ADR 0046 drew them as a 2D overlay (`SignLayout`), pinned to the board through the camera. That was a stand-in until the scene had props, lighting and materials.
- The blockout board (ADR 0052) brought the prop pipeline, the light rig and the shadow pass. The faces (ADR 0049, ADR 0053) brought a texture array that shaders can read digits from.
- Constraint: GB-018 allows one sampler for all of a shader's textures. A lit, shadowed prop shader samples the shadow map with a comparison sampler, so the same shader cannot also read digits from the face array.

## Decision

1. **The signs as props** (`render.sign`).
   - `TableSigns` says what they show:
     - per side (`Side.NEAR`, the viewer's, and `FAR`): the total, the rounds won and the newest crown lighting up;
     - whose turn the coin shows, and how far it has turned over;
     - each row's total and each pile's count.
   - `SignArrangement.of` is a pure function from it to `SignProp`s (a shape, a model matrix, three paints) and `DigitQuad`s:
     - **The right column** takes the design system's 1080p places (2.2), kept to the right edge of the view and brought down onto the table through the camera (`column`). It stays at the edge for any aspect ratio. Its sizes are the design's pixel sizes in world units (about 0.006 a pixel there).
     - **Score medallions** (far side at y 379, near side at 698): a rounded plate in the side's colour over a trim. While a side leads, its trim and digits are `gold-200` and glow. The trailing side's digits are `score-trailing`.
     - **Crowns** (436 and 628): two per side, extruded from three spikes, a band and a gem. A crown won is `crown`, `crown-shade` and `gem`; one not yet won is `text-500`. The newest won crown grows 1.35× and glows, settling over its 700 ms clip.
     - **The coin** (540): a disc with the near side's colour on top, the far side's below and a `gold-700` rim. The side to act is up. As a turn begins, the coin rises 0.35 and turns over about x (the clip's `turning`). On the viewer's turn a flat ring of `turn-active` glows around it, breathing. Before the toss and after the match both faces are `ink-700`.
     - **Row tiles**: an octagon at each row's right end (`BoardLayout.rowTotal`), `ink-900` with a rim in the row's side colour.
     - **Pile diamonds**: a diamond on each pile's top (`pileTop`), `ink-900` with a `gold-700` rim.
     - **Counts** lie flat on their sign's top, upright as the viewer reads them.
   - `SignMesh`: every shape in one vertex buffer of convex prisms, extruded from outlines on the table. Each vertex names a paint slot. The shapes are unit-sized and scaled uniformly, so their normals stay true.
   - `SignPalette`: the colours come from the colour tokens.
2. **The renderer** (`render.gpu.SignPass`, used by `BoardRenderer`).
   - `BoardRenderer.signs(Supplier<Optional<TableSigns>>)` is asked every frame. Without a supplier nothing is drawn, as in the spike and the older tests.
   - Props are grouped by shape, one instanced draw per shape (the instance buffer bound at the group's offset).
   - They are drawn into the shadow map (they cast shadows), and lit and shadowed in the scene by `sign.vert`/`sign.frag`, plus their paint's glow.
   - Counts are drawn by `label.vert`/`label.frag`, a separate pipeline that samples the face array's digit layer with the faces' sampler (GB-018).
     - The digits are unlit and blended premultiplied "over".
     - The count pipeline tests depth but does not write it, after the cards, so a card above a sign hides its count.
3. **The digits** (`render.face.DigitSheet`, `FaceProvider.digits()`).
   - One layer of the face array holds 0–9 in white on a 3 × 4 grid with 10-pixel gutters. They are drawn in tavern's number font, `gnum.ttf` from the dump's grabbed stylesheet fonts (`FaceAssets.numberFont`), the same face as the cards' digits. Without the dump, Goldberry's Inter SemiBold is used.
   - `FaceComposer.digitSheet` measures the digits' ink (all ten drawn on a scratch layer). A glyph's box runs from the top of the ink to its bottom and across its advance, so a count's height is the digits' visible height.
   - Fonts are made for each use on the thread that composes or measures (ADR 0053: a font belongs to its thread).
   - `FaceKey.scoreDigits()` and `FaceRequest.ScoreDigits` request the layer. The renderer asks for it every frame, like the number sheet, so it stays resident.
4. **The table under the column.**
   - `BoardLayout.TABLE_HALF_WIDTH` = 7: the blockout table now reaches past the screen's edges at 16:9.
   - The shadow box reaches x ± 6.8 (`ShadowFrustum`), so the column casts and receives shadows.
   - The piles keep `PILE_X`.
5. **The overlay keeps the widgets** (`app.match.overlay`).
   - `SignModel.of(Scoreboard, Tally, Moment)` makes the `TableSigns` from what the table shows now: the totals from the cards' views, and the clips from the announcements. The screen hands it to the renderer.
   - `SignLayout` keeps only what design system 9.2 calls widgets: the hand counts `n/10`, the "PASSED" plaques and the banners.
   - `Sign` is down to `Plate` and `Label`. `OverlayInks` loses the colours that moved to `SignPalette`.

## Rejected

- **Numbers in the overlay over 3D props.** The numbers would not be in the scene: a card dragged over a medallion would pass under its number, and nothing would light or occlude them.
- **Digits in the prop shader.** It would need the shadow map's comparison sampler and the face array's sampler at once (GB-018).
- **the card database's card digits (the number sheet) for the scores.** They only exist with the baked frame set, are pictures of 0–20 rather than digits, and a total of 34 would need two cells. The number font is the same face in any size.
- **World positions fixed for 16:9.** At 4:3 the column would fall off the screen, and at 21:9 it would stand in the middle of the table. The design measures the column from the right edge, so it is unprojected every frame.
- **A label on the coin.** Still unknown what it says (ADR 0046).

## Consequences

- The scores, crowns, coin and counts are lit, cast shadows and sit on the table, where the design puts them. The overlay has only the widgets.
- Golden pictures: `board-msaa4`, `board-msaa1` and `hand-hover` are rewritten (the wider table). `signs` is new.
- Tests:
  - `:render`:
    - `SignMeshTest`: ranges, winding against normals, paint slots, the coin centred.
    - `SignArrangementTest`: the column at its reference places for three aspect ratios; the leader gold; crowns lit and lighting up; the coin's face, toss and turn; tiles and diamonds in place; the counts' digits flat, upright and centred.
    - `TableSignsTest`, `DigitSheetTest`.
    - `SignPassGpuTest`: the golden; the coin's colour by turn; counts from the digit layer.
  - `:app`:
    - `FaceComposerTest`: the digit sheet's cells and ink without the dump; tavern's number font with the grab.
    - `FaceKeyTest`, `FaceCacheTest`.
    - `SignModelTest`.
    - `SignLayoutTest`: only hand counts, plaques and banners.
    - `OverlayInksTest`.
- Checked on the GPU: seed 7 autoplay captures mid-round (the coin with its ring, the leading medallion gold) and at the match's end (both crowns lit, the coin neutral).
