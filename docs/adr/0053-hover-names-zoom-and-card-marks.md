# ADR 0053 — Names over the hovered card, the hover zoom, the card database's numbers and the Shield ward

Status: Accepted (M3, 2026-10-06). The owner's feedback on ADR 0049 and ADR 0050, 2026-10-06:

1. "cannot compose the portrait of 122316: … a ShapingBuffer belongs to the thread that created it";
2. "Move Name outside of the card and let it show only on hover";
3. "Add strengths and shield decorations as expected in artwork mode";
4. "The name is too small and I can barely see the card, can you zoom in?"

This partly supersedes ADR 0049: names are no longer on the faces.

## Context

- `FaceComposer` cached Goldberry `Font`s, which belong to the thread that made them. Faces were composed on the cache's worker thread, but the inspect view's portraits ran on `Goldberry.async`'s virtual threads. The first portrait after any face failed.
- Names on the faces were small at board size (a 256-pixel face seen 80–140 pixels wide), and they covered the bottom of the art.
- The artwork faces left out the power and armor, because they change in play. The overlay painted them as plain discs, unlike the card database's cards, where the power sits in the banner's diamond and the armor on a shield, in the frame set's own digits. The Shield status was not shown on the card at all.
- A hand card was ~140 pixels high on a 900-pixel screen. Hovering lifted it by 0.12 units.

## Decision

1. **The composer has no text, and one thread.**
   - `FaceComposer` draws no names, so it needs no fonts. `NameLayout` is gone.
   - `FaceCache.portrait` composes on the cache's own worker and hands the image on through `Goldberry.ui()`.
   - `FaceKey` loses its language: a face has no text, so a language switch no longer recomposes faces.
   - A simple front composes nothing (`CardLooks` gives it `NO_FACE`): the simple style is the shader's own again.
2. **The name shows over the hovered card.** `CardLabels.nameTag` puts a plate with the name above the top edge of the hovered card, if the human can see that card. The type is 2.2% of the view's height (at least 15 px). It is painted in the overlay like the numbers, so it stays crisp.
3. **The hover zoom.**
   - A hovered hand card (not while dragging) grows to `BoardLayout.HAND_ZOOM` = 2× its size, turns to face the camera (pitch −63°), and comes 1.2 units towards the eye. It also rises 0.55 units along the camera's up, so the whole card stays on screen: about 37% of the screen's height, close to the design system's 42% (2.2, "Hover: … upright, fully visible").
   - The rest of the hand moves 0.5 aside.
   - A hovered row or leader card grows 1.3× and lifts 0.15.
   - Pitch and scale now follow a spring like the position (`BoardScene.turns`), so a card turns and grows smoothly. `animating()` waits for them too.
4. **Card marks** (`render.card.CardMarks`, in every `CardLook`): the power with its tone (base, boosted, damaged), the armor, and the Shield status. They are packed into the instance's last two floats (`power + 1000 × tone` or −1; `armor + 1000` if shielded).
   - `app.match.view.Marking` sets them from the views each keyframe shows, so they change on the presenter's beats.
5. **The number sheet** (`render.face.NumberSheet`).
   - It is two layers of the face array, so the card shader reads them with the faces' sampler (GB-018 allows only one). The power layer holds the card database's power digits 0–20. The armor layer holds the armor digits 0–20 and the armor's shield icon. One layer cannot hold all 42 digit cells and the icon at the face's scale.
   - Each cell holds what lands in a box on the face. The boxes are the union of the sprites' card-space rectangles from the manifest, so the digits land exactly where the card database draws them.
   - `FaceComposer` draws the layers (`PowerDigits`, `ArmorDigits`) and works out the geometry. `FaceProvider.numbers()` hands the geometry to the renderer, which asks for the two layers like faces and pushes the boxes and cells as card-shader uniforms.
   - The shader draws the power (tinted by the `boost` and `damage` tokens, from its luminance) and the armor with its icon.
   - In the artwork style with a sheet, `CardLabels` leaves out the power and armor the faces draw. Numbers above 20, which the card database has no picture for, are still painted over the scene. The simple style keeps the discs.
6. **The Shield ward.** A shielded card's face (both styles) gets a golden band along its edge in the `shield` token, breathing slowly, and a warm wash.

## Rejected

- **Recomposing a face for every power and armor.** Each boost would flash the procedural face for the 20–30 ms a new face takes, and a match would make dozens of faces per card.
- **Digits in a second texture.** The card shader would need a second sampler, which Goldberry cannot bind (GB-018).
- **Zooming the camera.** The whole board would have to give way for one card. The hover zoom shows the card you are reading, and the inspect view the whole card.

## Consequences

- The faces' text no longer depends on the language. The name plate and the inspect view are in the current language.
- Golden pictures: `hand-hover` is new. The board goldens are unchanged, since unmarked cards draw as before.
- Tests:
  - `:render`: `CardMarksTest`, `NumberSheetTest`, `BoardSceneTest` (the zoomed hand card is twice as large, whole on the screen, raised, a third of the screen high; a row card grows 1.3×; everything returns and comes to rest), `BoardRendererGpuTest` (the sheet's digit drawn white, green when boosted, red when damaged; the golden ward of a shielded card; the zoom golden).
  - `:app`: `FaceComposerTest` (no ribbon, no simple front, the number sheet's cells and the icon; the real grab's sheet written to `build/reports/faces`), `FaceCacheTest` (the sheet's keys, portraits through the worker), `FaceKeyTest`, `CardLooksTest`, `MarkingTest`, `CardLabelsTest` (numbers left to the faces up to 20; the name plate above the hovered card, none for a hidden one), `MatchScreenTest`.
- Checked on the GPU: artwork capture with the card database's power digits, a boosted 19 in green and armor on its shield.
