# ADR 0160 — The HUD's blocks on the kit's plates

Status: Accepted (2026-10-10). Amends [ADR 0127](0127-the-owners-ui-kit-on-the-widgets.md) and [ADR 0137](0137-larger-avatars-the-two-sides-and-the-left-column.md). The owner asked: "Make panels in game more styled with the other game content".

## Context

The match's panels already wear the art set's UI kit (ADR 0127): the menu, the picker, the graveyard browser and the inspect view sit in the ornate panel, the buttons in their frames, the result on its cloth. The HUD's own blocks did not. The round and the prompt, the cards played, the log, and the Character's name and title were bare text over the dark table. They read as debug text beside the painted table and its signs.

## Decision

1. **Plates** (`.match-plate`) under the HUD's blocks: `#match-info` (the round and the prompt), `#match-history` (the cards played), `#match-log`, and the Character's name and title. With the art set they wear the kit's small plain panel (`panel-plain-small` at 0.4); without it, a leather plate with a dim gold edge. Their padding is small (8 × 12 px), so the left column keeps to the bands ADR 0137 fits it in, at every width.
2. **The Character's name plate**: its name and title sit in a column of their own (`.match-opponent-plate`) on the kit's `name-plate`, under the avatar. They are 19 and 16 px at 1920 and 1600 wide, 15 and 13 px at 1280, where the plate keeps the column's width and the title may wrap.
3. The hint line at the bottom stays bare: it is a line of help along the window's edge, not a block.

## Consequences

- Offscreen GPU pictures at 1920 × 1080 and 1280 × 720: the round and prompt, the log and the name plate stand on the kit's plates, clear of the leaders, the far deck and the crowns.
- Tests: the existing layout tests of the left column (ADR 0137) and `MatchHudTest` (the name and title read through the plate's column; without an avatar the column holds the plate alone).
