# ADR 0149 — Space ends the turn once a card is played

Status: Accepted (2026-10-10). Extends [ADR 0091](0091-hold-space-to-pass.md) (Space held to pass). The owner asked: "Pressing space when card is already played ends turn".

## Context

After a card is played, the rules offer End turn and no longer Pass (`Engine.legalActions`). The engine ends the turn by itself after a play unless an Order or the leader ability is still usable (`Engine.settle`). So the player waits on End turn exactly when they have a charge left. Space was the pass's key alone: `MatchScreen.holdPass` started nothing without a pass offered, so Space did nothing then, and the player had to click the coin or press Enter.

## Decision

1. **Space ends the turn as it goes down when End turn is offered** (`MatchScreen.ScreenState.endTurn`, called from the scene input's `key` before `holdPass`). There is no hold: ending a turn gives nothing away, unlike a pass, which gives up the round. Auto-repeats do nothing, as before.
2. The same guards as the hold apply. Nothing happens with the menu, the inspect view or the graveyard browser open, or while an animation plays. A card picker is never up while End turn is offered.
3. Before a card is played Space works as before: held for a second, it passes. The hint line names both ("hold Space pass, Space end turn").

## Consequences

- Tests: `MatchScreenTest.onceACardIsPlayedATapOfSpaceEndsTheTurn` (on the starter decks, whose leaders have charges: a card dragged onto a row, then Space down ends the turn with no ring and no pass). It fails without the fix. `MatchScreenTest` opens a screen on any match through `open(Supplier<MatchSession>)`.
