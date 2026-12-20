# ADR 0088 — A cross in the upper right corner closes a panel

Status: Accepted (2026-10-07). The owner's request: "Make panels closable by clicking on cross on upper right corner (where needed)".

## Context

The match's panels closed with a text button at their bottom: Close in the menu, the graveyard browser and the inspect view. The menu pages (deck list, a new deck's leader choice, free play, the collection) went back with a Back button among their other buttons. Nothing sat where a player looks for a way out of a panel: its upper right corner.

## Decision

- `app.panel.CloseCross`: a small square button showing `×`, class `panel-close`. The theme (`tavern.css`) places it absolute, 10 px from the upper right corner, in the panels' leather and gold.
  - The panels that carry one are `position: relative`.
  - The cross is the panel's last child, so it is drawn over the panel's own lines.
- **Where.** A cross does what Esc does there (ADR 0087).

| Panel | Cross | Notes |
|---|---|---|
| Match menu | Closes it | Replaces the Close button; ids `menu-close` kept |
| Graveyard browser | Closes it | Replaces the Close button; ids `browse-close` kept |
| Inspect view | Closes it | Replaces the Close button; ids `inspect-close` kept |
| Deck list, a new deck's leader choice, free play | Back a page (`HomeScreen.back`) | Back buttons stay |
| Collection | Back to the main menu | Back button stays |

- **Not on:**
  - **The card picker.** The mulligan or a choice has to be answered; it already has Hide.
  - **The result banner.** It has New match.
  - **The deck builder.** Its Cancel loses the deck's changes; a cross there would be one stray click from that.
  - **The main menu.** There is nothing to close.
- `Msg.MENU_CLOSE` is gone with the last Close button.
- The match's widget tests use the game's own cascade, `TavernStyle.stylesheets()`, theme included. Before, they loaded `match.css` alone and never saw the theme's rules.

### Filed

**GB-023.** Goldberry places an absolute child against its containing block's **content** box, while its Javadoc (and CSS) say the padding box. The cross therefore sits 10 px inside the panel's padding (34–44 px from the corner) until the fix. The CSS stays written for the documented rule (house rule), so the crosses move into the corner when GB-023 is fixed.

## Consequences

- `MatchScreenTest.theMenuTheBrowserAndTheInspectViewCloseByTheCrossInTheirUpperRightCorner`: each cross lies inside its panel, in its upper right corner (within the padding plus a little, because of GB-023), small, and closes the panel.
- `HomeScreenTest.theCrossClosesTheDeckListTheCollectionAndFreePlay`: none on the main menu or the builder.
- The existing tests that click `menu-close`, `browse-close` and `inspect-close` now click the crosses.
- A long title can run under the cross. None does in English or Russian today.
