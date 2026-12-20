# ADR 0076 — M7 slice 2: the main menu, the starter choice and the deck list

Status: Accepted (M7, 2026-10-07). Second slice of M7's plan (ADR 0075).

## Context

Slice 1 gave the game a profile model (`:profile`), but the game still opened straight into a match of the two starter decks. The plan's screens (section 9) begin with "main menu · profile (new game, starter deck choice) · … · deck list". The deck builder screen is slice 3, so this slice can only work with decks that already exist: the starter deck and copies of it.

## Decision

### The game opens on the main menu

`TavernApp.root()` returns `app.home.HomeScreen` unless:

- `--lab` is given: the VFX lab, as before;
- `--autoplay` is given: a match that plays itself starts at once, with the starter decks, and never touches the profile. Captures (ADR 0047) keep working unchanged.

The profile is `FileProfileStore.user()` (ADR 0075: `-Dtavern.profile`, `TAVERN_PROFILE`, else the platform's data directory). Its path is logged at start.

### `app.home`: the model apart from the widgets

**`HomeController`** is the menu's model; it is tested without a window.

- `open()` reads the store and returns the first `Page`: `Starter` for a new player, `Main`, or `Unreadable(reason)`.
- `begin(starter)` makes and saves a new profile.
- `decks()` opens every saved deck in the `DeckBuilder` over the collection and returns `DeckRow`s: faction, `Opened`, `DeckSummary`, selected flag. `playable()` is true when the summary is legal.
- `select`, `rename` (false for a name that is not a deck name), `copy` (the copy is cut to 32 characters and selected) and `delete` edit the list.
  - **The last deck cannot be deleted** (`deletable()`). Until the builder (slice 3) can make a new deck, a profile without a deck would have nothing to play.
- `play()` returns `MatchDecks` when the selected deck is playable: the deck as opened, against an opponent. **Until the roster (M8), the opponent plays the first starter deck of another faction**, so Northern Realms meets Imperial Formation and Nilfgaard meets Siege Engineers.
- Every change is saved at once. A save that fails (`ProfileStoreException`) keeps the change for this run, and `problem()` says why; the page shows it.

`Page` is a sealed interface: `Unreadable`, `Starter`, `Main`, `Decks`, `Playing(MatchDecks)`.

### `HomeScreen`: the pages

The screen is one panel in the middle of a dark table, in the match menu's colours (`home.css`).

- **Starter:** "Choose your starter deck", one button per starter deck ("Northern Realms: Siege Engineers").
- **Main:**
  - the selected deck and its faction;
  - when it cannot be played, the first line of its validation, or "its leader is no longer playable";
  - the opponent, when it can be played;
  - Play (disabled while the deck is not playable) and Decks;
  - the languages, kept in the same `SettingsStore` as the match menu's.
- **Decks:** a scrolling list. Each deck shows:
  - its name, which Rename turns into a `TextInput` (at most 32 characters) with Save and Cancel;
  - faction, cards and provisions spent of the limit;
  - its validation line in green or red, with the number of cards left out on opening;
  - Select, Rename, Copy and Delete.

  Back returns to the main menu.
- **Unreadable:** the reason, and "Start a new profile". That sets the old file aside (ADR 0075) and goes to the starter choice, which says where the old file went.
- **Playing:** Play builds the match widget once (`HomeScreen.MatchStart(decks, leave)`) and shows it instead of the menu. The match's menu gets a **Main menu** button (`MatchMenu.LEAVE`), which brings the menu back. The menu then reloads the settings, since the match's menu may have changed the language.

### The deck's validation line in words

`app.deck.DeckTexts.violation` says each `DeckViolation` in the player's language, with cards by name: "10 of at least 25 cards", "170 of 165 provisions", "too many copies of Ves". The deck builder's validation line (slice 3) will use it too. Every new text has English and Russian patterns (`Msg` `HOME_*`, `STARTER_*`, `PROFILE_*`, `DECKS_*`, `DECK_*`, `VIOLATION_*`, `MENU_LEAVE`).

### The match side

- `MatchSession.of(data, human, opponent, config)` plays any two decks; `starter` now calls it.
- `TavernApp.newMatch(settings, decks)` logs both deck names.
- `MatchScreen` has a new last component, `Optional<Runnable> leave`. Its older constructors pass none, so the tests and `--autoplay` are unchanged.
- `MatchMenu.Actions` has a matching `leave`.

## Consequences

- A new player now picks a starter deck before the first match, and the choice lasts between runs. Before this slice, every run was Northern Realms against Nilfgaard.
- A deck that the pool no longer allows in full still shows in the list, with what was left out and why it cannot be played.
- The menu cannot make a new deck yet; New comes with the builder (slice 3).
- There is no Quit button. The window's close button ends the game, as before.
- Checked in the real window: captures of the starter page and the main menu with a temporary profile (`TAVERN_PROFILE`), and an offscreen picture of the deck list with a rename open.
- Tests: `HomeControllerTest` (6, on the dump), `HomeScreenTest` (4, offscreen: the first run, the deck list's edits with typing, the language, the unreadable profile), `DeckTextsTest` (3), `MatchMenuTest` (2), and `MatchSessionTest.aMatchOfTwoChosenDecksDealsThem`.
