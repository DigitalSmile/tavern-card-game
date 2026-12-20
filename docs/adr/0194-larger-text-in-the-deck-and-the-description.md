# ADR 0194 — Larger text in the builder's deck and in the card description, the description kept on the page

Status: Accepted (2026-10-11). Follows the deck builder of [ADR 0190](0190-the-deck-library-and-a-tavern-deck-builder.md) and its card description of [ADR 0192](0192-the-builders-card-tip-and-details.md).

## Context

The owner: "Make the text in the deck and the descriptions bigger."

The deck panel used the toolkit's body size (about 14 px), its count plates and strip costs 13 px, and its strips were 36 px high. The description's lines were 13 px and its ability the body size. Larger text makes the description taller, and pictures at 1280 × 720 showed a long one (Siege) standing on its card's foot and running off the page's top. ADR 0192 placed it from the card's edge alone.

## Decision

1. **The deck panel at 17 px** (15 px on a window under 800 high):
   - the stratagem, the name field, the validation line, the notes and the strips' names and copies;
   - the count plates and the strips' cost discs at 15 px;
   - the leader's banner name at 24 px and its caption at 14;
   - the strips 42 px high (34 on a short window).
2. **The description**:
   - at 400 px wide (340 on a short window), with its text at 17 px, its name at 24 and its kind, categories and numbers at 15;
   - the ability at 17 px and the keywords' meanings at 15.
   - The grid's card names went from 12 to 14 px (12 on a short window), and the filters' captions from 11 to 13.
3. **The description stays on the page.**
   - `Floating` now spans between two opposite edges when both are given. The description's room runs from the page's top to its foot beside the card.
   - In that room a new `app.widget.Give` (space of a length worked out in code that shrinks but never grows) keeps the description level with the card's top, or standing on its foot. When the description would leave the page, the space gives way and the description slides back onto it.
   - A description taller than the whole page is cut at its foot (`max-height: 100%`).

## Consequences

- The deck reads at the inspect view's scale, and a long description is whole on a 1280 × 720 window.
- The deck panel shows fewer strips at once (it scrolls, as before).
- **Tests:** `CardTipTest` checks the lead space and its floor at zero. Pictured offscreen at 1920 × 1080 and 1280 × 720 without overruns.
