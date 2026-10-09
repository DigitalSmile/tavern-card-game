# ADR 0123 — The hovered card's ability on the card

Status: Superseded by [ADR 0124](0124-the-ability-below-the-hovered-card-and-no-card-panel.md) (2026-10-09): the ability stands below the card, and the panel is gone. The owner asked: "there is some place in bottom of card, you can move description (without name and other stuff) there", meaning the hovered card.

## Context

A hovered card on the board or in the hand is zoomed (ADR 0053, ADR 0082), its name in a plate just above it (`CardLabels.nameTag`). The HUD's card panel at the right (`MatchHud.CARD`, from `MatchStatusBuilder.describe`) showed its name, a line of numbers (type, power, armor, charges, cooldown, provision), its statuses and its ability. The ability was the longest of these, and the farthest from the card it describes.

## Decision

1. **The ability lies over the lower half of the hovered card.** `CardLabels.abilityTag` gives the room, the screen bounds of the face's lower half inside its border (`ABILITY_ROOM`, 0.04 in), and the text, for a visible card with an ability that no dissolve is burning. The overlay paints it in a box of the labels' translucent disc ink, in the name's ink.
2. **`AbilityBox` lays it out**: words wrapped to the box's width (a line break in the text starts a line), the font as large as a twelfth of the room's width allows, shrinking by 8% a step until the lines fit the room, but never below 9 px. Past that the box grows above the room rather than lose words. The box stands on the room's bottom and is as high as its lines.
3. **The HUD's card panel keeps the name, the numbers and the statuses** and drops the ability.

## Consequences

- An offscreen frame with the real faces shows a hovered Siege Master's Order text in the lower part of the zoomed card, readable, and its name, numbers and armor in the panel.
- Tests: `AbilityBoxTest` (wrapping, the largest size that fits, the box on the room's bottom, never below 9 px), `CardLabelsTest.theHoveredCardsAbilityLiesOverItsFacesLowerHalf` (over the lower half, none without an ability or for a hidden card), `MatchStatusBuilderTest` (the panel without the ability).
