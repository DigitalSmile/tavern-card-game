# ADR 0050 — The inspect view: a card whole, with its description and effects

Status: Accepted (M3, 2026-10-06). Owner's request of 2026-10-06: "full view with description and effects when clicking the card". The plan lists an inspect view under M4. It is pulled forward here because the owner asked for it. Amended by [ADR 0156](0156-larger-text-in-the-inspect-view.md) and [ADR 0161](0161-left-clicks-never-inspect-no-hand-counts-no-hint.md).

## Context

A card on the board is small. Its name is now on its face (ADR 0049), but its ability, what its keywords mean, and what has happened to it (boosts, damage, statuses, timers, armor) were only in the hover panel at the right, as one short line each, without explanations.

A left click on a card is taken: it picks up a hand card, swaps it in the mulligan, uses an Order, picks a target. Any new gesture must not take one of those away.

The dump has every card's category, keyword explanations (`keyword_html`, one tooltip line per keyword) and flavour, in both languages. Statuses have no strings of their own in the game. They are keywords on the cards that give them (`<span class="keyword shield">`).

## Decision

1. **Gestures.**
   - A **right click** on any card the human can see shows it whole, at any time, even while an action is being shown. Goldberry synthesizes clicks of the primary button only, so the screen takes the secondary button's release.
   - A **left click on a visible card that would do nothing** shows it as well: an opponent's card, your own card without an Order, any card while the opponent acts. It replaces the "that card has nothing to do now" message. Every click that acts still acts.
   - The opponent's hand stays hidden.
   - The prompt column says how ("Right-click any card to see it whole").
2. **The model** (`app.match.inspect`).
   - `Inspector` builds `CardDetails` from the state, in the lexicon's language:
     - name, and a kind line (type · colour · faction · rarity; leaders without the colour);
     - categories, and whose card it is and where;
     - its stats (current power against base, armor, provision);
     - its ability;
     - its keywords, as its own `keyword_html` explains them;
     - its effects now: statuses, Vitality or Bleeding with the turns left, timer, boost or damage against the base power, armor, charges, cooldown, counter;
     - its flavour.
   - Effects are explained by the language's **keyword glossary**.
   - `MatchController.inspect/closeInspection/inspection` keep the shown card. It closes when the card leaves the table or becomes hidden.
3. **The keyword glossary** (`cards.strings.KeywordGlossary`). `CardData` now builds one per locale from the dump. A card's `ability_html` lists its keyword classes in order. Its `keyword_html` explains them in the same order, so where the counts agree each class gets its title and text. The first explanation found wins. Statuses map to classes (`RESILIENCE` → `resilient`, `IMMUNITY` → `immune`, the rest by name), so a status is explained in Russian with the dump's own Russian words. `CardNames` carries each card's full `CardStrings` and the glossary.
4. **The view** (`app.match.screen.InspectView`). It sits on a scrim that stops the pointer.
   - At the left is the card's **portrait**: its artwork face composed at 512 × 736 (twice the face cache's size), whatever the card style. `CardFaces.portrait` composes it off the UI thread (`Goldberry.async`) and hands it back on the UI thread. Without the art, the place stays dark.
   - The current power (boosted or damaged colour) and armor are painted on the portrait's badges, as on the board.
   - At the right are the texts, with headings for Keywords and Effects. Close closes it.
   - A language switch re-reads the details and the portrait.
5. New texts: the colour, faction and rarity names, the headings, the effect lines and the hint, in both bundles.

## Rejected

- **Hold to inspect, or the hover panel grown into the full view.** Hovering is for aiming and dragging. A panel that grows under the pointer would cover the rows you aim at.
- **A modifier key with a left click.** It cannot be found without being told, and Goldberry's key events would add a focus path to the scene.
- **Status explanations written by hand.** The dump has the client's own wording in both languages.

## Consequences

- Tests:
  - `KeywordGlossaryTest`: class order, line parsing with tags and entities, and the dump explaining the statuses in English and Russian.
  - `InspectorTest`: a fresh card; effects explained in order; Russian kind, place, bleeding and damage.
  - `MatchControllerTest`: a click that would do nothing inspects instead; the hidden hand cannot be inspected; a right click inspects any visible card.
  - `InspectViewTest`: offscreen, its parts and Close; the picture with Ciri's real portrait goes to `build/reports/inspect-view.png`.
  - `MatchScreenTest`: a right click on a hand card in the mulligan shows it without swapping it; the portrait is asked for once; Close closes.
- The keyword lines of cards whose markup and tooltip disagree in count are left out of the glossary. The statuses are all present in both languages.
