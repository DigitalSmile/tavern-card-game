# ADR 0085 — Picking never moves the cards

Status: Accepted (2026-10-07). Completes ADR 0083 and ADR 0084, after the owner saw the zoomed card still animating out and in while the mouse moved on it.

## Context

After ADR 0084 the hovered hand card kept the hover through every move, and `MatchScreenTest` proved it. The card still shrank and grew again while the mouse moved on it.

The hover was right; the springs were not. `BoardScene.pick` read the cards where they are drawn through `live(now)`, and `live` stepped every card's spring by the time since its last step. `pick` runs inside `moved()`, after `SceneInput`'s capture phase has cleared the hover (ADR 0084). So each pick stepped the springs towards the poses with nothing hovered: the zoomed card's spring was pulled back towards the hand.

A mouse reports far more often than frames come (125–1000 times a second against 60). Every move stepped the springs by the time since the move before, towards the unzoomed card, and the frame that followed stepped them only by the last millisecond or two, towards the zoom. Most of the time between two frames was integrated towards the wrong target, and the card drifted out of its zoom while the pointer moved and back when it stopped.

The ADR 0084 test missed it: one move a frame, on a virtual clock that does not run between them, so every pick stepped by nothing. It also never drew a frame (no GPU in the offscreen session), so the springs moved only when it picked.

## Decision

- `BoardScene.live(now, step)` takes whether to step the springs. `instances()` (the renderer's frame) and `anchors()` (the card labels, built once a frame with the hover settled) step them; `pick` never does. It reads where the cards are, whatever the hover is at that moment.
- `MatchScreenTest` draws a frame as the game does: the widgets, then `scene.instances()`, which is what the renderer asks for and what moves the springs.

## Consequences

- Any number of pointer moves between two frames leaves every card where it is; only the time between frames, stepped with the hover the frame sees, moves them.
- `MatchScreenTest.aZoomedHandCardStaysStillWhileAFastPointerMovesOnIt`: eight moves a frame, 2 ms apart, over 30 frames; the zoomed card's model matrix stays within 1e-3 of its settled zoom. It fails without the change at frame 0 (the card's scale already down to 0.99 of the hand's).
- `BoardSceneTest.pickingBetweenFramesLeavesTheCardsWhereTheyAre`: the same at the scene, the hover cleared and set around every pick. It fails without the change.
- `aHoveredHandCardStaysZoomedWhileThePointerMovesOnIt` (ADR 0084) now draws its frames through the scene, as the game does; before, its card was zoomed only by its own picks.
