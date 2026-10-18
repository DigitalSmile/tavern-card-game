# ADR 0096 — M8 slice 4: the flow and the new main menu

Status: Accepted (M8, 2026-10-07). Slice 4 of the plan in ADR 0093. Amended by [ADR 0133](0133-the-menu-at-the-left-without-a-panel.md).

## Context

Since M7 the game opened on `app.home`. A first run chose a starter deck, which became the profile's collection and first deck. The main menu showed the selected deck and its opponent, Play, the deck list (select, rename, copy, delete, New deck, Edit), the Collection browser, Free play, the languages and Exit.

ADR 0086 replaced this with game-flow's screen map (7.1): Main menu → New game, Load, Settings, Quit. Free play moves under New game as a sandbox, and the out-of-Run collection and deck list go away (decided 1). Decks then live in Runs, Random games and lobbies, which M9, M11 and M13 bring. `app.flow` replaces `app.home.Page`.

## Decision

### The screen map

`app.flow.Flow` is the sealed map: `Main`, `NewGame`, `FreePlay`, `NewDeck`, `Building`, `Load`, `Settings`, `Unreadable`, `Playing`. `Flow.up(flow)` is one step up the map, which Esc and a page's cross take: New game, Load and Settings go to the main menu; free play goes to New game; a new deck goes to free play. There is no step up from the main menu, the deck builder (whose Cancel loses its changes) or a match (which has its own menu). Leaving a match goes back to free play, where it was started.

`FlowScreen` replaces `HomeScreen`:

- **Main menu:** New game (primary), Load, Settings, and Exit (the button keeps the game's word, "Exit" / "Выход", as in the pause menu).
- **New game:** the four kinds of game, each with a line about what it is. Random game, Tournament and Multiplayer are shown but cannot be pressed ("Random game · not yet"), so the player sees what is coming. Free play opens free play.
- **Free play:** as in ADR 0078: both decks, the AI, the seed, Play; the free-play decks with New deck, Edit and Delete; the deck builder over every implemented card.
- **Load:** Saves and Records, both "nothing yet" until M9 keeps them.
- **Settings:** the language, moved here from the main menu. Slice 5 fills the page with game-flow's groups.
- **An unreadable profile** is set aside on request, as before, and the game goes on with an empty one.

`FlowController` replaces `HomeController`. It keeps the profile, free play's decks (builder, create, edit, keep, delete) and free play's choices: the starters, the playable free-play decks, and the decks a profile of ADR 0075 built from its collection. `FlowController.opponent(choices, yours)` is free play's default opponent, the first choice of another faction. The loading screen uses it too: `PreloadPlan.forMenu` now makes free play's first two decks ahead.

### What went away

- The first run's starter choice, the deck list (select, rename, copy), Play with the selected deck, and the Collection browser. Also gone: `Page`, `HomeController`, `HomeScreen`, `deck.CollectionBrowser`, `deck.CollectionView` and `deck.DeckKind`, their tests and 24 texts. `DeckEditor` no longer has a kind: its deck is a free-play deck.
- Nothing of the player's data is lost. **The profile's starter is optional** (`Profile.empty()`, `Optional<Faction> starter`; the file omits `starter` for an empty profile and still reads old files). A first run no longer writes a file until the first free-play deck is kept. An M7 profile keeps its starter, collection and decks, and free play still offers its legal decks ("your deck"). The headless collection model in `:profile` (`profile.collection`, `profile.browse`, the builder over a collection) stays, for the Runs of M11 and M12.

The files moved with `git mv` (`home` → `flow`, `home.css` → `flow.css`), so their history follows them. The CSS rules of the deck list and the collection are gone.

### Checks

- `FlowControllerTest`: a first run opens the main menu on an empty profile and writes it on the first change; a stored profile opens the main menu; an unreadable one is set aside for an empty one; free-play decks are built, changed, refused a blank name and deleted; free play offers the starters, its playable decks and an old profile's deck; the default opponent; a failed save keeps the change.
- `FlowScreenTest` (offscreen): the main menu's buttons and Exit; New game's locked kinds and free play's defaults; Load; the language in Settings, kept and applied; the unreadable profile; free play building a deck from every card and starting the match with the chosen decks, AI and seed, the match's way back leading to free play; editing and deleting a free-play deck; a refused card; Esc and the cross one step up the map, never out of the builder or the match; `Flow.up`.
- `ProfileTest`, `ProfileCodecTest`: an empty profile and its file without a starter.
- A real run with a throwaway profile shows the main menu, and offscreen shots of New game and Load were looked at. The owner's profile file was not touched: opening the menus writes nothing.

## Consequences

- The game's first screen is the one game-flow describes. Everything a player can do today is under New game → Free play.
- When the Random game arrives (M9), it plugs into New game and Load; its decks come from the roster, not from a profile's deck list.
- Slice 5 is next: the Settings screen with the Gameplay, Video and Audio groups. Then M8's exit criterion is checked.
