# ADR 0152 — The hovered card's ability in larger type

Status: Accepted (2026-10-10). Amends [ADR 0124](0124-the-ability-below-the-hovered-card-and-no-card-panel.md) (the ability below the hovered card). The owner said: "The description text below cards is usually too small". Amended by [ADR 0155](0155-accents-in-the-hovered-cards-ability.md).

## Context

Since ADR 0124 the hovered card's ability stands in a box below the card. `AbilityBox.fit` set it at a sixteenth of the box's width (the card's width or 16% of the view's, whichever is wider), and shrank it, down to 12 px, until it fit the room between the card and the view's bottom. The box moved up over the card only below that.

On a 1920 × 1080 screen a row card's box started at 19 px. A hand card zooms near the bottom of the view, so there is almost no room below it, and its text always shrank to 12 px. The hand is where cards are read most. At 1280 × 720 every box started at 12.8 px.

## Decision

1. **The type follows the window, not the room** (`CardLabels.abilitySize`): 2.1% of the view's height (`ABILITY_SIZE`), at least 16 px (`ABILITY_SMALLEST`). That is 22.7 px at 1080, 18.9 px at 900 and 16 px at 720, about the name plate's size above the card (2.2%, at least 15 px). It never shrinks to fit: the box moves instead.
2. **The box is 20 ems wide** (`ABILITY_EMS`): 454 px at 1080, 320 px at 720, or the card's width when that is wider. That is about 40 characters a line. Its padding is 0.7 em (`AbilityBox.PAD`), so it grows with the type.
3. **Where it stands** (`CardLabels.abilityBox`):
   - Centred below the card when it fits above the bottom margin.
   - Else beside the card, at its right, or at its left when the right has no room. Its top is level with the card's top, as far as the view lets it.
   - Else (a card as wide as the view) under the card, moved up over it just as far as keeps it on the screen, as before.
   The bottom margin is now 4% of the height (`ABILITY_MARGIN`, was 1%). The box keeps clear of the hint line at the bottom, and a zoomed hand card's box goes beside the card instead of over the other hand cards' lower edges.
4. `AbilityBox.fit` is replaced by `AbilityBox.set`, which sets a text at a given size, and `at` moves a box. `above` stays.

## Consequences

- Offscreen pictures at 1920 × 1080 with the game's faces: a hovered hand card's two-line ability stands at its right in 22.7 px type, level with its top (it was 12 px over the hand's lower edge). A row card's ability stands below it.
- Tests: `AbilityBoxTest` (set at the size asked, as high as its lines, padding with the type, moved; moved up only as far as a limit asks), `CardLabelsTest.theHoveredCardsAbilityStandsBelowIt` (below a row card, centred, 20 ems wide), `theAbilitysTypeGrowsWithTheViewAndNeverShrinksToFit` (16 px at 720, 2.1% at 1080, a hand card's never shrunk at three sizes), `withoutRoomBelowTheBoxStandsBesideTheCardAtItsRightElseItsLeft` (right, left by the view's edge, kept on the screen, a card as wide as the view).
