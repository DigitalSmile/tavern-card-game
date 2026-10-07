# ADR 0084 — The hover survives SceneInput's clear at the start of every move

Status: Accepted (2026-10-07). Completes ADR 0083, which the owner found did not fix the game. The card still animated under a fast mouse: picking stepped the springs, see [ADR 0085](0085-picking-never-moves-the-cards.md).

## Context

ADR 0083 made `BoardScene.pick` keep the hovered hand card while the pointer is on it, as drawn or by its own resting slot. Its test drove the scene directly and passed, but in the game the hovered card still unzoomed and zoomed again as the mouse moved on it.

An offscreen reproduction through the whole match screen found why: a hovered, zoomed hand card, with the pointer wandering over it through the pointer router at 60 frames a second. The hover was lost every time the pointer went above the top of the card's resting slot (about y 692 at 1600 × 900, with the zoomed card reaching up to y 604), and came back below it.

The cause is `SceneInput` (ADR 0038). Its capture phase calls `ScenePointer.left()` on every move, before any widget, so that a HUD panel which swallows the move leaves no stale hover. Its bubble phase then calls `moved()`, which picks again. `MatchScreen.left()` had already cleared the scene's hover by then, so `pick` ran with nothing hovered and ADR 0083's "hovered card first" rule never applied. Above the resting slot, nothing was picked: the card unzoomed, and the next move below the slot zoomed it again.

## Decision

- `BoardScene.pick(fx, fy, aspect, kept)` takes the card to keep explicitly. `pick(fx, fy, aspect)` keeps the scene's hovered card, as before.
- `MatchScreen.left()` remembers the hovered card (`hoveredBeforeMove`) before clearing it. The next `moved()` picks keeping that card, then forgets it.
  - If a widget swallowed the move, no `moved()` follows and the hover stays cleared, as `SceneInput` intends.
  - After a real exit, the remembered card is kept only if the pointer comes back onto it.
- `BoardView` (Spike A's demo board) does the same.

## Consequences

- The hover is cleared and set again inside one pointer event, before any frame. Nothing shows of it, and the card stays zoomed while the pointer is anywhere on it.
- `MatchScreenTest.aHoveredHandCardStaysZoomedWhileThePointerMovesOnIt` reproduces the owner's case through the router: 240 moves of a wandering pointer over a zoomed hand card. It fails without this change (the hover lost at step 19) and passes with it.
- Lesson recorded here: a pointer fix needs a test that goes through `SceneInput`, not only the scene.
