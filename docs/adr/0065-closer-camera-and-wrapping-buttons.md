# ADR 0065 — A closer camera, fitted to the width, and button rows that wrap

Status: Accepted (2026-10-06). The owner's report after M5 slice 4: "make camera more zoomed on board, it is now too little", and an overflow warning from Goldberry.

## Context

1. **The board looked small.**
   - With the blockout camera (ADR 0038: 63° pitch, 38° field of view, 10.6 units from (0, 0, 0.55)), the rows spanned 23% to 77% of a 16:9 screen. Much of the frame was table.
   - The camera could not simply come closer. The hand's near edge was already at 95% of the screen height, and the decks were in the screen's corners.
2. **A Goldberry warning:** "`button` overruns `row` by 7.0 wide". In a Russian match the action panel (`.match-buttons`, max-width 300 px) holds «Пас» beside «Лидер: <ability>», and a long ability name does not fit. Goldberry names three answers: a scroll, an ellipsis, or a minimum width.

## Decision

1. **The camera comes in** (`BoardLayout`):
   - The distance goes from 10.6 to 9.0, and the target from z 0.55 to 0.75, towards the player. The rows now span 19% to 81% of a 16:9 screen's width, about 17% larger. The pitch and the field of view stay the design system's.
   - The hand and the piles come in with it, so the hand's near edge and the decks stay just inside the screen:

     | Constant | Before | After |
     |---|---|---|
     | `HAND_Z` | 3.10 | 3.00 |
     | `OPPONENT_HAND_Z` | −3.05 | −2.90 |
     | `PILE_X` | 4.6 | 4.3 |
     | `HAND_WIDTH` | 8.4 | 7.75 |

     A full hand still ends before the deck and overlaps only a little (`BoardLayoutTest`).
   - These are found by measuring the board's extremes on screen at candidate distances, not by eye. The fit against the original's layout still waits for the M0 reference set.
2. **The camera fits narrower screens to the width** (`Camera.fitAspect`; `BoardLayout.FIT_ASPECT` = 16:9):
   - Below 16:9 the vertical field of view widens so the horizontal one stays 16:9's (`Camera.fovY(aspect)`). A 16:10 screen then sees the whole width of the table and a little more of its depth, instead of losing the decks at the sides.
   - The projection, picking (`ray`) and `screen` share it.
   - `Camera.moved` keeps it for the shaken view (ADR 0063).
3. **Button rows wrap** (`match.css`):
   - `.match-buttons` (the action panel's commands) and `.pick-buttons` (the picker's and the browser's) take `flex-wrap: wrap`, the picker's centred. A long command goes to a line of its own inside the panel.
   - Neither a scroll nor an ellipsis: a command must be read whole. Nor a minimum width: the panel shrinks to its content (ADR 0046).

## Consequences

- The board fills more of the screen. The opponent's piles stand at the top edge with their counts visible, and their hand is partly above it; the original shows neither.
- The Russian match of seed 42 at ×2 runs without the overrun warning.
- The GPU goldens were rewritten.
- Tests:
  - `CameraTest`: fitted views keep the width and show more height; `moved` keeps the fit.
  - `BoardLayoutTest`: the player's piles are whole on screen at 16:9, 16:10 and 21:9; every card of a full board, both hands included, on screen at all three; a full hand clear of the deck.
  - `BoardRendererGpuTest`: the impact light's margin re-measured for the closer camera.
- Checked on the GPU: seed 42, Russian, autoplay at ×2.
