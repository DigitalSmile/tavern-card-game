# ADR 0224 — Refactoring phase 6.5: the menu's pages, and the match screen's pointer, keys, timeline and faces

Status: Accepted (2026-10-18). Item 5 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0223](0223-refactoring-phase-6-7-the-lobby-server-in-parts.md). Amended by [ADR 0226](0226-refactoring-phase-6-6-the-game-as-a-composition-root.md): `MatchStart` is a top-level class of `app.flow` with a sealed `MatchKind`.

## Context

`app.flow.FlowScreen` (1,428 lines) built every page of the menu: the main menu, New game, Settings, Free play, Random game, the deck library and builder, the tournaments and Load. `app.match.screen.MatchScreen` (1,294 lines) handled the pointer, the keys, the timeline's clock and the faces' requests beside the table and its panels.

What the player sees and does must not change: ids, classes, layout, texts, keys, pointer and timing.

## Decision

### The menu's pages

`FlowScreen` (339 lines) keeps the state: the page shown, the settings, the match on, the note, the backdrop and the switch that builds the page. The pages are in `app.flow.page`:

| Class | Lines | Holds |
|---|---|---|
| `PageHost` | 57 | what a page asks of the screen: model, settings, rebuilds, going to a page, back, starting and leaving a match, the main menu's note |
| `Page` | 74 | the pages' shared helpers (texts, names, the back button, titles, problems) |
| `MainPages` | 116 | an unreadable profile, the main menu, New game, Settings |
| `FreePlayPage` | 204 | Free play and its choices |
| `RandomGamePage` | 70 | the Random game |
| `DeckPages` | 89 | the deck library and a new deck |
| `BuilderPage` | 262 | the deck builder with its portraits, preview, description and the card shown whole |
| `TournamentPages` | 343 | the Cup's setup, the Run's hub, Series and Stakes, watching, the Cup's result, the open Run and its background work |
| `LoadPage` | 167 | the saved games and the Record |

Notes:

- **`app.flow.FlowIds`** holds every element id and id helper, with the same strings, and the menu's classes the tests use.
- **A Run's deck** used to be a sealed type that the builder and the tournament pages both switched on. It is now `BuilderPage.RunDeck`: what to do with the deck, and the page to go back to. That removes a cycle between the two pages.
- **`MatchStart`** stays in `FlowScreen` until `TavernApp` becomes a composition root (item 6).

### The match screen's parts

`MatchScreen` (829 lines) keeps the table and its panels, the menu's actions, the AI and the banter. The rest is in package-private parts:

| Class | Lines | Holds |
|---|---|---|
| `BoardPointer` | 378 | hover, drag, click, right click, the coin's press, the cursor's shape |
| `MatchKeys` | 156 | the keys, and Space held to pass or pressed to end the turn |
| `TimelinePlayer` | 103 | the clock, timers, whether input waits, and playing a timeline's keyframes |
| `FaceRequests` | 149 | the faces of the picker, browser, history and focus view, and the portrait, video and overlay of the card shown whole |
| `StateChanges` | 11 | what the parts ask of the screen's state: whether it is mounted, and a change |

The screen's state still implements `ScenePointer` and forwards to the pointer and the keys.

## Consequences

- 10 tests more in app (513 → 523 in `test`): `TimelinePlayerTest` 4, `FaceRequestsTest` 4, `FlowIdsTest` 2.
- The pages and the pointer are covered by the existing `FlowScreen*` and `MatchScreen*` tests, whose assertions did not change.
- A new menu page goes into `app.flow.page`, and its ids into `FlowIds`.
- [ADR 0218](0218-refactoring-phase-5f-the-apps-ui-pieces-and-the-msg-split.md)'s grid portraits are `BuilderPage`'s now.
