# ADR 0226 — Refactoring phase 6.6: the game as a composition root

Status: Accepted (2026-10-18). Item 6 of phase 6 of [ADR 0204](0204-global-refactoring-plan.md), after [ADR 0225](0225-refactoring-phase-6-8-the-search-the-calibrations-commands-and-the-deck-sets.md). Amends [ADR 0224](0224-refactoring-phase-6-5-the-flow-pages-and-the-match-screens-parts.md): `MatchStart` moved out of `FlowScreen`.

## Context

`app.TavernApp` (642 lines) did three jobs:

- it located the game's assets, with six copies of the same try-and-log code;
- it built every kind of match, through four `newMatch` overloads;
- it kept five `AtomicReference` memos.

`MatchStart`, in `FlowScreen`, said which kind of match to play through three Optionals of which at most one was set.

The game must start, find its files and log as before, and play the same matches.

## Decision

`TavernApp` (338 lines) wires the game together:

- **`app.loading.AssetLocator`** (187 lines) finds the dump, the premium bake and its videos, the avatars, the menu's backdrops, the boards, the cursors and the fonts.
  - One generic `locate(asset, search, use, fallback)` logs the missing lines (`no … (-Dx, ENV or ./dir): …`) and the unreadable ones exactly as before.
  - It logs through `TavernApp`'s logger, so the lines read the same.
- **`app.MatchFactory`** (265 lines) builds a match from a `MatchStart`.
  - `play(start)` gives how to make the match from the settings, whether it is saved, and whether "again" is offered.
  - It also makes free play, the Random game, a tournament's Match, a watched Match, and the first match's `--seed`.
- **`app.Lazy<T>`** makes a value once, on first use, also when threads race. It replaces the five memos and the board art's null-check memo. `StableValue` is preview in JDK 25, so it is not used.
- **`app.flow.MatchKind`** is sealed:
  - `Free(opponent, seed)`;
  - `Random(start)`;
  - `Tournament(match)`;
  - `Watch(match)`.

  `app.flow.MatchStart` is `(decks, leave, kind)`.

  Three of the old fields were never read, and are gone:
  - the Random game's opponent with a Dossier, which the factory rebuilds from the Record;
  - the tournament Match's seed, which is its plan's;
  - free play's fallback to `--ai`, since free play always names its opponent.

One change, on failure only: an exception while building the premium videos is logged (`cannot read the premium bake: …`), and the game shows stills. Before, it stopped the game.

## Consequences

- 11 tests more in app (523 → 534 in `test`):
  - `LazyTest` 3, including eight racing threads;
  - `AssetLocatorTest` 5, with the exact log lines;
  - `MatchFactoryTest` 3.
- A real start (`--frames=600 --capture`) reached the main menu with the same log lines.
- `GameOptions` is unchanged.
- A new kind of match is a new `MatchKind` and an arm in `MatchFactory.play`.
