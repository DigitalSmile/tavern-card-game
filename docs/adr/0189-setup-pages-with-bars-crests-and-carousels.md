# ADR 0189 — The setup pages with bars, crests and carousels

Status: Accepted (2026-10-11). Follows the two sides of [ADR 0137](0137-larger-avatars-the-two-sides-and-the-left-column.md), the Tournament's setup of [ADR 0169](0169-m11-slice-4-the-tournaments-pages.md), [ADR 0177](0177-custom-cups-on-the-setup-page.md) and [ADR 0186](0186-m12-slice-4b-the-stakes-pages.md), and the Settings page of [ADR 0097](0097-m8-slice-5-settings-and-m8-done.md).

## Context

The owner: "Let's redo the menus of game setup — it has too many buttons, it's better to use other controls. Make it more fancy."

Every choice on the pages before a game was a row of buttons, the chosen one pressed (disabled, on the gold plate):

- the Random game: Classic or Modern, five Tier buttons, six faction buttons for the opponent, five faction buttons and up to eight deck buttons for the player;
- free play: five faction buttons and up to eight deck buttons on each side, three AI buttons;
- the Tournament: the Mode, four Cup buttons, three `off-faction` buttons, Stakes on and off, four Pot bands, two payouts, and for every place of the Lineup five faction buttons and its decks' buttons; the custom Cup another six rows of them;
- Settings: eight rows of choices and four volumes with − and +.

The Tournament page with a Modern Cup showed about forty buttons, and they all looked alike: what was a choice, what was an action and what was chosen read only from the plate's colour.

Goldberry offers the controls these choices want: the segmented control (one of a few values on a joined bar, `Segmented` with `Option`s), the switch (`Toggle`), the slider and the carousel (one slide at a time, arrows and dots). The frame set's icon atlas has the factions' crests (`icon.faction.*`, the card database's filter emblems), and the dump has every card's art.

## Decision

1. **New package `app.control`**, the game's own controls built on Goldberry's, drawn by a new sheet `controls.css` (in `TavernStyle.base()` after `flow.css`):
   - **`ChoiceBar`**: one of a few values on Goldberry's `Segmented`. The bar is a dark pill in a gold rim, and a gold plate travels to the chosen segment. A value that may not be chosen now is a disabled segment (a league of sixteen). Each segment keeps the id its button had, so a page's tests press it as before.
   - **`CrestPicker`**: a faction chosen by its crest. The emblems sit in gold rings, the chosen one lit and its name beside the row (or not, in a Lineup's narrow place). Without the frame set a ring holds the name's first letter. Each crest keeps its button's id. `FactionCrests` makes the factions' crests, with "Any" first under the neutral emblem for a filter.
2. **New package `app.art`**: the pictures the menus show besides the UI kit.
   - **`MenuArt`**: the crests, cut from the icon atlas's page as image regions (one decode for all), and parts of a card's art.
   - **`ArtCrop`**: the part of the art to show. `STRIP`, `BANNER` and `TILE` are shares of the art's height (the subject stands in its upper half), scaled small. Goldberry's shared loader reads, cuts and scales them on a virtual thread (`ImageSource.supplied`), once a part.
   - **A deck's cover** (`MenuArt.cover`): the deck's dearest gold unit, the first on a tie. A leader ability's art is an emblem rather than a scene, so the leader stands for the deck only when it has no gold unit.
   - **`ArtPanel`**: a `Stack` of the art (cover-fitted) under a shade, with words laid on its foot.
3. **`app.deck.DeckCarousel`**: a faction's decks one at a time on Goldberry's `Carousel` (looping, the arrows and the dots under the banner). Each deck is a banner over its cover's art with its name, its leader ability and its strength badge (the calibration's, ADR 0165) or where it comes from (free play, the player's collection). Only the deck shown is built, under the slide id its button had.
4. **The pages:**
   - **The Random game:** the Mode bar beside the title; the rating on a small plaque; the player's deck by crest and carousel; the opponent's Tier bar and faction crests (with Any).
   - **Free play:** each side's deck by crest and carousel, the seed under the player's deck, Play across the page. Who plays the opponent is a bar of short words (Random, Lookahead, Search), the full sentence under it, then the Character stepper with round arrows beside its avatar.
   - **The Tournament:** the Mode bar beside the title; the Cup bar; the rules on a plaque; the `off-faction` bar of short words (Free, Limited, None) with the limit said under it when limited; Stakes a switch, the Pot's band and the payout bars. The Lineup's places stand side by side as cards: a place's free factions' crests over its carousel, Edit under it in Modern. Each side scrolls when it is longer than the window has room for.
   - **The custom Cup:** field and bracket, Series and Bans, and a Tier range as pairs of bars side by side; the opponents a bar; the faction crests. The hand-picked Characters stay buttons: they are many values chosen at once, not one of a few.
   - **The Series' Stake:** its bands a bar.
   - **Settings:** every choice is a bar, the volumes are sliders with their number beside them, and the mute is a switch.
5. **New texts:**
   - `OFF_FACTION_LIMITED_SHORT`: the full rule did not fit a segment.
   - `FREE_AI_RANDOM_SHORT`, `FREE_AI_LOOKAHEAD_SHORT`, `FREE_AI_SEARCH_SHORT`: "Просчитывает дерево ходов" did not fit either.
6. **Tests:**
   - A test-side `ControlProbe` reads a control's state: a segment selected, a crest lit, a switch on, a button pressed. It drives what a click by id cannot: a carousel's slide, a slider's value.
   - New: `ChoiceBarTest`, `CrestPickerTest`, `DeckCarouselTest`, `ArtCropTest`, `MenuArtTest`.
   - `FlowScreenTest` and `TournamentFlowTest` now say "chosen", "shown" and "brought" where they said "disabled".
   - The pages were pictured offscreen at 1920×1080, 1600×900 and 1280×720, and in Russian at 1280×720, without overruns.

## Consequences

- A page shows what is chosen at a glance, and the factions and decks as pictures: the Tournament page with a Modern Cup keeps only its commands as buttons (Enter, Back, Edit, the Pot's arrows) instead of about forty.
- **A deck is chosen by stepping its carousel** (or pressing its dot), not by pressing its name among all the faction's. Only the shown deck's slide exists, so tests bring a deck by its slide id (`ControlProbe.bring`).
- `FlowScreen` takes a `MenuArt`; `TavernApp` makes it from the asset dump. Without the dump the crests are letters and the banners a plain gradient.
- A segment cuts its words with an ellipsis rather than overrunning. The overflow log cannot see that, so long words were checked on pictures. Bars of long words use the smaller type (`choice-small`) or short words with the sentence under them.
