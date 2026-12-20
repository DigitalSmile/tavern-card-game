# ADR 0193 — A power filter in the deck builder, and the leader, the stratagem and the deck's cards shown whole

Status: Accepted (2026-10-11). Follows the deck builder of [ADR 0190](0190-the-deck-library-and-a-tavern-deck-builder.md) and its card details of [ADR 0192](0192-the-builders-card-tip-and-details.md).

## Context

The owner: "1) The filter in the deck builder by power is not working properly. 2) I need to click on the leader card to see details."

1. The builder had no power filter. Its third bar ("0–5, 6–8, 9+") filtered by **provisions**, and it did so correctly: "0–5" showed cards of 4 and 5 provisions. But it had no caption. A card's portrait shows its power large in its top corner and its provisions small at its foot, so the bar read as a power filter, and it let units of power 7 through "0–5". The bands did not fit the pool either: no card costs under 4.
2. The leader ability's banner, the stratagem and the deck's cards could not be shown whole. Only the grid's cards could, by a right click (ADR 0192).

## Decision

1. **`CardQuery` gains a power range** (`minPower`, `maxPower`, `withPower`, `powerFiltered`). A range other than every power lets units alone through, as only they have power. Every power again lets every card through.
2. **The builder's filters have captions over their bars:** Type, Color, Provisions, Power.
   - The provisions bar is All, ≤5, 6–7, 8–9, 10+: tavern's cost bands, the cheapest a card costs being 4.
   - A new power bar is All, ≤3, 4–6, 7+, with segments `builder-filter-power-<i>`.
3. **The leader ability's banner and the stratagem line are pressed** to show the card whole, in the inspect view over the builder (ADR 0192). The banner also answers a right click. The arrows beside them still step through the leaders and stratagems.
4. **A deck card right-clicked shows whole too.** A left click still takes a copy out.
5. **The inspect view leaves out "Effects" for a card that is nowhere** (no place, nothing on it): the deck builder's cards, and a Create effect's offers in a match. Its heading and "No effects on this card" said nothing there.
6. New texts: `BUILDER_FILTER_TYPE`, `BUILDER_FILTER_COLOR`, `BUILDER_FILTER_PROVISIONS`, `BUILDER_FILTER_POWER`. `InspectView.NAME` names the view's card name for tests.

## Consequences

- A filter says what it filters by, and the power can be filtered.
- The filters take two lines on a narrow window: the toolbar wraps.
- **Tests:**
  - `CardQueryTest`: the power range, units only.
  - `FlowScreenTest`: the power bar narrows the grid; the leader's banner and the stratagem pressed, and a deck card right-clicked, show whole, and the deck card stays in the deck.
