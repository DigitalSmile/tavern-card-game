# ADR 0218 — Refactoring phase 5f: the app's video reveal, portrait LRU, Ui and Css, and Msg split by area

Status: Accepted (2026-10-18). Part of phase 5 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0217](0217-refactoring-phase-5c-words-bundled-json-and-the-tools-common-package.md). Amends [ADR 0048](0048-english-and-russian.md): `Msg` is a sealed interface over one enum per area. The owner chose the split on 2026-10-18 (ADR 0204's question 8, [ADR 0213](0213-refactoring-phase-3-dead-and-test-only-code.md)).

## Context

ADR 0204 found copies in the app's UI code:

- **The premium video reveal** was written three times: the inspected card in `FlowScreen`, the builder's preview in `FlowScreen`, and the inspected card in `MatchScreen`. Each copy held the card, its player, whether it plays, and the overlay.
- **Two portrait caches** each kept their own access-ordered map.
- **The same widgets were built by hand,** for example `home-title` about ten times, and about 140 CSS class names were written as string literals in Java.

`Msg`, one enum of 476 texts, mixed every area of the game.

What the player sees must not change: the same texts in both languages, the same ids, classes and layout.

## Decision

### `app.premium.VideoReveal`

`VideoReveal` holds the one premium card whose video is shown:

- `start` begins one;
- `overlay` notes the card's overlay;
- `moving()` gives the video and its overlay, once the video plays and the overlay is made;
- `end` stops the player, if one was started.

Notes about a card that is no longer shown are ignored. Its three users drop 13 fields between them. `InspectView.Moving` is `VideoReveal.Moving`, so `app.premium` still depends on no other app package.

Two small differences, neither seen on screen:

- `FlowScreen` now asks for an overlay only when the card has a video, as `MatchScreen` did.
- The builder's preview still forgets a card without a video, so it is asked again on the next hover.

### `app.card.face.Lru`

`Lru<K, V>` (`get`, `put`, `remove`, `size`) is the one least-recently-used map. It serves `FaceCache`'s 128 portraits and `FlowScreen`'s grid portraits.

### `app.widget.Ui` and `app.widget.Css`

`Css` names the 43 class names that Java uses more than once, grouped by stylesheet; 277 sites use it. A class used once stays literal.

`Ui` builds the repeated widgets, at about 174 sites in 16 files:

- `title`, `label`, `note` and `warning`;
- the `primary`, `outlined` and `arrow` buttons;
- `choice`: primary and disabled when chosen, else outlined;
- `row`, `field` and `withAvatar`.

Five local copies of these are gone. Ids and class sets are unchanged.

### `Msg` by area

`Msg` is a sealed interface. 14 enums implement it, and every constant keeps its name:

| Enum | Texts |
|---|---|
| `LogMsg` | 37 |
| `TermMsg` (status, zone, type, colour, faction, rarity, cause words) | 41 |
| `MatchMsg` (HUD, choices, banners, result, picker, browser, history, inspect) | 83 |
| `MenuMsg` | 20 |
| `SettingsMsg` | 22 |
| `HomeMsg` (main menu, profile, New game, Load) | 31 |
| `RecordsMsg` (records, memory keys) | 20 |
| `DecksMsg` | 19 |
| `BuilderMsg` | 34 |
| `FreePlayMsg` | 24 |
| `RandomMsg` | 17 |
| `TournamentMsg` (setup) | 59 |
| `HubMsg` (hub, watching, Cup result) | 47 |
| `SeriesMsg` | 22 |

How the texts load:

- **Keys:** `Msg.all()` lists every area's constants. `Texts` maps names to them and fails when two areas share a name. The properties files keep their keys, so no translation moved.
- **Checks kept:**
  - an unknown key in a file fails the load;
  - a text missing in either language fails it too;
  - `TextsTest` checks the arguments.
- **Narrower types:** the `Texts` mappers of words return `TermMsg` (and `RecordsMsg` for memory keys).
- **References:** 537 were rewritten, in 44 files.
- **Kept:** `STAKES_OFF`, `FREE_DECKS` and `FREE_NEW_DECK` have no Java user any more. They stay, with their texts, for a later cleanup.

### JDK 25 spot fixes

- `Presenter`'s round events and `FlowScreen.build`'s two checks are pattern switches.
- `FaceCache` has `_` for an unused catch parameter.
- The `Entrant.Seated` downcasts are in `:tournament`, for the Series part of phase 5.

## Consequences

- 12 tests more in app:
  - `MsgTest` 3: every area's keys are in `all()`, the names are unique, and both bundles hold exactly the keys;
  - `VideoRevealTest` 3, `LruTest` 2, `UiTest` 4.
- A new text goes into its area's enum and both properties files.
- A class name used from Java a second time goes into `Css`.
