# ADR 0124 — The ability below the hovered card, and no card panel

Status: Accepted (2026-10-09). Supersedes [ADR 0123](0123-the-hovered-cards-ability-on-the-card.md). The owner asked: "move the description below the card" and "remove the right box completely". Amended by [ADR 0152](0152-the-hovered-cards-ability-in-larger-type.md).

## Decision

1. **The ability stands below the hovered card.** `CardLabels.abilityTag` gives the card's bounds on the screen as drawn now, and `CardLabels.abilityBox` places the box under them, `ABILITY_GAP` (0.8% of the view's height) below the card. It is centred on the card, as wide as the card or 16% of the view's width (`ABILITY_WIDTH`), whichever is wider, and kept inside the view. It grows down from there. When the room above the view's bottom margin (`ABILITY_MARGIN`, 1%) is too small for the text at its smallest size, the box moves up just as far as keeps it on the screen (`AbilityBox.above`), over the card's lower edge. That happens for hand cards, which zoom near the bottom of the view.
2. **`AbilityBox`** now grows down from the room's top. Its sizes suit the wider box: at most a sixteenth of the box's width, at least 12 px (so a long ability stays readable and moves up rather than shrinks).
3. **The HUD's card panel is gone.** The hovered card is told by the card itself: its name in the plate above it (ADR 0053), its ability below it, its numbers on its face. `MatchStatus.hovered`, `MatchStatusBuilder.describe`, `MatchHud.CARD`, `#match-card` and the texts only the panel used (`HIDDEN_CARD`, `FACE_DOWN_CARD`, `STAT_*`, `STATUS_LINE`) are removed. A card's statuses still show on its face (ADR 0068), and the inspect view (right click) still lists everything.

## Consequences

- Offscreen frames with the real faces: a hovered Odrin's ability in a box under it; Siege Master's three lines under it, the box moved up over the card's lower edge to stay above the window's bottom.
- Tests: `AbilityBoxTest` (grown down from the room's top, never below 12 px, moved up only as far as a limit asks), `CardLabelsTest.theHoveredCardsAbilityStandsBelowIt` (below the card and centred under it with room, kept on the screen without), `MatchStatusBuilderTest` and `MatchControllerTest` without the panel.
