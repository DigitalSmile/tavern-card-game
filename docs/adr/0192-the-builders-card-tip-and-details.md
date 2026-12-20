# ADR 0192 — The deck builder's card description on hover and its details on a right click

Status: Accepted (2026-10-11). Follows the deck builder of [ADR 0190](0190-the-deck-library-and-a-tavern-deck-builder.md) and [ADR 0191](0191-a-builder-grid-by-the-window-and-premium-previews.md), the hovered card's ability box in a match ([ADR 0124](0124-the-ability-below-the-hovered-card-and-no-card-panel.md)) and the inspect view ([ADR 0050](0050-card-inspect-view.md)).

## Context

The owner: "On hover: I need a similar popup with description. On right click: open a dialog with more information."

In a match the hovered card's ability is drawn beside it, and a right click shows the card whole in the inspect view. The deck builder's grid showed only a portrait and a name.

A widget page has no free placement: the CSS subset has `position: absolute` against the parent and no `fixed`, and `z-index` is one bit. A description laid beside a card inside the grid would be covered by the cards after it, and its box would take the pointer from the cards it covers. Goldberry's popups (`Host.popup`) are platform windows: the pointer would leave the game's window for them, and offscreen tests cannot drive them.

## Decision

1. **`app.widget.Spot`**: a box that is told where the last frame painted it (Goldberry's `Located`) and that hears the secondary button pressed on it. Each grid card is wrapped in one: the screen keeps the cards' painted rectangles by card id, and the builder's whole stage is wrapped in another.
2. **`app.widget.Floating`**: a box of no size placed absolutely at edges worked out in code, its content hanging from it. The content is drawn as **scenery**: its boxes carry no owner, and Goldberry's hit test skips an ownerless box. A description over the neighbouring cards therefore never takes the pointer from them. The box is the last layer of a `Stack` over the builder, so it is drawn over both panels.
3. **`app.deck.CardTip`**: the description, as the match's ability box tells it.
   - It shows the name in gold, the kind (type, colour, faction, rarity), the categories, the provisions (and the power of a unit), the ability with its keywords in gold (the inspect view's `ability`), and what those keywords mean.
   - It goes right of the card where the page has room, else left of it; level with the card's top in the page's upper half, with its foot level with the card's in the lower half.
   - It shows while the pointer is on the card. It is gone when the pointer leaves the card and while the details are open.
   - `CardDetails` come from `Inspector.printed` with a `Lexicon` in the player's language.
4. **A right click** opens the match's inspect view over the builder:
   - the card's art with its printed numbers, its ability, keywords and flavour;
   - its premium inspect stream **with sound** once it plays and its frame is made. As in a match, a card shown whole plays whatever the policy.
   - The cross or Esc closes it. Esc closes only the details, and the builder stays.
   - A right click adds nothing: Goldberry raises `CLICKED` for the primary button only.
5. **New texts:** `TIP_STATS` and `TIP_UNIT_STATS`. `InspectView.ability(details, id)` and `InspectView.explained` became public.

## Consequences

- The builder reads like the match: hover for the text, right click for the whole card.
- `Floating` and `Spot` are general. A page that needs something beside an element without stealing the pointer can use them.
- The description is placed from the rectangle of the last frame: it appears on the frame after the pointer arrives, and follows a resize from the next frame.
- **Tests:**
  - `CardTipTest`: the placement.
  - `FlowScreenTest`: the description follows the pointer onto a card under it, and goes when the pointer leaves the cards. A right click shows the card whole and adds nothing; Esc and the cross close it.
  - `ControlProbe.rightClick` presses the secondary button on an element's middle.
  - Pictured offscreen at 1920×1080 and 1280×720 with the dump's art and the bake's videos, without overruns.
