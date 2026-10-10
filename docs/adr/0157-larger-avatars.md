# ADR 0157 — Larger avatars

Status: Accepted (2026-10-10). Amends [ADR 0136](0136-expansion-slice-5c-the-characters-avatars.md) and [ADR 0137](0137-larger-avatars-the-two-sides-and-the-left-column.md). The owner asked: "Make avatars even more larger".

## Decision

The Character's avatar in the match's top right corner is 240 px at 1920 wide (was 168), 200 px at 1600 (was 140) and 156 px at 1280 (was 112). The column moves up and right to make room (`top` 34 px, `right` 12 px; 30 px at 1280). It fills the corner between the far deck and the far score medallion. The avatar is round, so the corner of its box over the medallion's end is empty; it clears the far hand's count above it.

## Consequences

- Offscreen GPU pictures at 1920 × 1080 and 1280 × 720: the avatar stands clear of the far deck, the far medallion, the crowns and the hand's count.
- Tests: `MatchHudTest.theAvatarIsLargeAndStepsWithTheWindow` (the art set's Zyvik at 240, 200 and 156 px inside the window).
