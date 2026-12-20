# ADR 0136 — Expansion slice 5c: the Characters' avatars on free play, the Random game and the match HUD

Status: Accepted (2026-10-09). Slice 5 of the expansion ([ADR 0109](0109-expansion-plan-and-slice-1-three-starter-decks.md)), after 5b ([ADR 0119](0119-expansion-slice-5b-the-table-objects-on-the-signs.md)), which split the avatars into a sub-slice of their own. The owner asked: "Let's wire avatars of characters to the game". Amended by [ADR 0137](0137-larger-avatars-the-two-sides-and-the-left-column.md) and [ADR 0157](0157-larger-avatars.md).

## Context

The owner's art set has 57 avatars (board-art.md section 7, `assets-local/game/avatars/<key>.png`): 512 × 512 rings, bronze in the faction's enamel with the Tier as pips, transparent outside the ring. The manifest's `avatars.items` gives each its key, English name, role, faction, Tier and file. Until now the game showed a Character only as words: free play's stepper and note, the Random game's opponent line, and nothing at all in the match.

Two keys do not match the roster:

- `jorulf-the-wolverine` is the roster's `jorulf`, whose name is "Jorulf" and title "the Wolverine";
- `count-monnier`, the grand master, is not in the roster yet (slice 4b, M11).

Goldberry build 9 has an image widget, `ImageView`. It takes a file source and decodes it off the UI thread through a shared loader that keeps one decode per file for the process. While the pixels are not there it draws nothing, so it does not block a frame.

## Decision

1. **`app.character`**, a new package:
   - `AvatarSet` reads the manifest's `avatars` section, keeping the avatars whose picture is on disk. It finds the art set as the boards do (`-Dtavern.art`, `TAVERN_ART`, `./assets-local/game`). A Character's avatar is the one whose key is its id. Failing that, it is the one whose name is the Character's English name, alone or with its title, which covers Jorulf without a table of exceptions. `of(Roster)` lists the roster's pictures, each once.
   - `AvatarView` builds the avatar widget: an `ImageView` of the file, `Fit.CONTAIN`, with the Character's name as its alt text and the class `avatar`. The stylesheet sizes it. `preload` reads a file into the shared loader the views ask.
   - `SeatedCharacter` is the Character across the table: its profile and its avatar, if any.
2. **The match HUD** (`MatchHud`, `#match-opponent`): against a Character, the top right corner shows its avatar (104 px; 76 px below 800 px of height) over its name, in the title face, and its title, both in the current language. The avatar sits under the far hand's count, right of the far deck and above the far medallion. The left column already holds the round, the history strip and the log, and the far leader lies beside them. Against a plain AI the corner stays empty. `MatchController.seated(…)` carries the Character. `TavernApp.newMatch` seats it on every match whose opponent is a Character, so free play and the Random game both get it.
3. **The Random game**: the rolled Character's avatar (112 px) stands left of its line, Signature rules and Flaws (`RandomGameView.AVATAR`). Reroll and the filters change it with the roll.
4. **Free play**: the avatar of the Character the stepper shows (64 px) stands left of the stepper and the note (`FlowScreen.FREE_CHARACTER_AVATAR`). It follows ◀ ▶ before the Character is seated. At 64 px the row is no taller than the stepper and note were, so the page does not grow.
5. **The loading screen** reads every roster Character's avatar ahead (`GameAssets`, the kind `avatar`, 56 parts), so neither page waits for a picture.
6. **Without the art set** the pages and the HUD look as before, the HUD naming the Character without a picture.
7. **`--character=ID`** seats a roster Character as the game's own opponent: the autoplay's, with its own deck, and free play's fallback. `--ai` is still the tier without it. This lets a capture show the HUD's avatar: `--autoplay --character=zyvik --think=0.05`.

The player has no avatar. The design's "player avatar frame in the corner" waits for a picture of the player, which the art set does not have.

## Consequences

- A real run at 1600 × 900 against Zyvik shows his ring with "Zyvik" and "Kaedweni sergeant" under it in the top right corner, clear of the deck, the hand count and the medallion. At 1280 × 720 in Russian, Barnabas-Basil Foulty's name, the longest, fits beside the far row tile. The log "57 Characters' avatars" is written once.
- Free play at 1280 × 720 still reports its deck rows 4 px over, as it did before (ADR 0118's known item); the Random game has no overrun at either size.
- Stjepan's and Dodger's avatars come from 600 px previews (board-art.md 9) and look a little softer.
- Tests:
  - `AvatarSetTest`: by id, else by name and title (Jorulf); a missing picture or no section, none; the roster's pictures once each, in its order; the repository's art set has an avatar for every Character.
  - `AvatarViewTest`: the picture whole, its alt, id and classes; `shows`.
  - `MatchHudTest`: the Character's column with its avatar, name and title; Russian without an avatar; none against a plain AI.
  - `GameAssetsTest.everyCharactersAvatarIsAPartAfterTheKit`.
  - `FlowScreenTest`: the rolled Character beside its avatar, through Reroll, without overruns; free play's stepper shows the browsed Character's avatar; without the art set, none.
  - `RandomGameMatchTest.aCharactersMatchSeatsItWithItsAvatarAndAPlainAisNone`: the Random game's match seats its Character with its avatar; an autoplay with `--character` seats it with its own deck.
  - `GameOptionsTest.aCharacterPlaysTheGamesOwnOpponentInsteadOfTheTier`.
