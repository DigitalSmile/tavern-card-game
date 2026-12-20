# ADR 0055 — A bigger hand, and the inspect view's power, armor and Shield

Status: Accepted (M3, 2026-10-06). The owner's feedback of 2026-10-06:

1. "Make cards in hand bigger";
2. "Card view should also contain power and shield".

## Context

- Hand cards were the size of row cards. On a 1600 × 900 window a hand card was about 145 pixels high: its art and its digits were hard to read without hovering.
- The inspect view (ADR 0050) showed the plain artwork face, without the numbers that change in play. It painted the power and armor over it as discs in the overlay's type. That is unlike the board since ADR 0053, where artwork faces show the card database's digits in the banner's diamond and on the armor's shield. The Shield status was listed in the effects but not shown on the card.

## Decision

1. **The hand is 1.3× a row card** (`BoardLayout.HAND_SCALE`).
   - A hand card's pose carries the scale. Picking, the hover name plate, drags and the presenter's flights follow it, since they all use the pose's matrix or interpolate its scale.
   - A short hand lies side by side (`HAND_PITCH` = 0.74 × 1.3). A full hand of 10 overlaps a little within `HAND_WIDTH` = 8.4 (pitch 0.84 against a card 0.91 wide), so every card's power and armor stay visible.
   - The piles keep their place: `PILE_X` = 4.6 is now its own number, no longer derived from the hand's width. The table, the shadow frustum and the board goldens are unchanged, and a full hand ends just before the deck.
   - `HAND_ZOOM` is now an absolute size: the hovered hand card grows to 2 row cards, as before. 1.3 × 2 would have covered 48% of the screen, past the design system's 42%.
   - 1.35 with a width of 8.2 was tried first. A full hand then overlapped so much that the armor and provision of each card were hidden, so 1.3 was chosen.
2. **The portrait carries the card's numbers now.**
   - `FaceRequest.Portrait(def, PortraitMarks)`: the artwork front composed with the power and armor the card has now, through the same `FaceSample` stacking as the card database. The armor icon and digits sit under the banner, the power on it.
   - A power above or below the printed value is tinted the way the card shader tints it: luminance × tint × 1.15 (`DigitTint`, on a layer of its own, then laid over). The tints are the `boost` and `damage` tokens.
   - `CardFaces.portrait(cardId, marks, onUi)`. `InspectView.marks` derives the marks from `CardDetails.Stats`. `MatchScreen` asks for a new portrait when the card or its numbers change, also while the view is open during the opponent's turn.
   - Numbers the card database has no digit for (above 20), and every number while there is no portrait (no art, or it has not arrived yet), are still painted on the old discs.
3. **The Shield's ward in the inspect view.**
   - `CardDetails.Stats.shielded` comes from the Shield status.
   - The portrait painter draws the ward the card shader draws on the board: a golden glow along the face's edge (six strokes fading inwards, in the `shield` token, now in `LabelInks`) and a faint warm wash. It is static, since the view is a still.

## Rejected

- **Scaling the whole camera or moving the hand towards the camera.** That would also change the rows and the piles and every board golden. The hand alone is what the owner asked about.
- **Drawing the portrait's numbers with the overlay's font.** That is the look ADR 0053 left behind on the board. The two views would disagree.
- **Recolouring digits with a Goldberry blend mode or colour filter.** The painter has neither for images, and a few thousand pixels are cheap to tint on the face cache's worker.

## Consequences

- The `hand-hover` golden is rewritten (the cards around the zoomed one are larger). The other goldens are unchanged.
- Tests:
  - `:render`: `BoardLayoutTest` (hand cards are `HAND_SCALE` large and row cards are not; a short hand lies side by side; a full hand overlaps a little and ends before the deck; a lift still goes along the face), `BoardSceneTest` (the zoom reaches 2 row cards and returns to the hand's size).
  - `:app`:
    - `DigitTintTest`: the tint, alpha kept, premultiplied edges, dark outlines.
    - `FaceComposerTest`: the printed portrait, the power and armor digits, the tinted power, the card database's layer order, no power on a special. `ciri-portrait.png` is written from the real grab.
    - `FaceCacheTest`: the portrait carries its marks.
    - `InspectorTest`: `shielded`.
    - `InspectViewTest`: marks from stats in each tone; the golden ward only when shielded; badges only for numbers the face cannot show. `inspect-view.png` shows a boosted, armored, shielded Ciri.
    - `MatchScreenTest`: the portrait is asked for with the card's power.
- Checked on the GPU: an autoplay capture at seed 7 with a full hand of 10.
