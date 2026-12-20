# ADR 0182 — M12 slice 2b: the Modern Random game

Status: Accepted (2026-10-11). The second half of slice 2 of [ADR 0180](0180-m12-plan-and-slice-1-the-modern-deck-rules.md), on the Deck builder of [ADR 0181](0181-m12-slice-2a-the-greedy-deck-builder.md).

## Context

Game-flow 7.4: the Random game's first choice is the Mode. Game-flow 3:

- In Modern, the player's deck is "Built in the deck builder" and the Character's is "Built by the Deck builder from its Collection".
- In a Random game the card source is "the full card pool".
- 3.3, Random decks: "The same builder generates the player's deck in a Modern Random game: a random leader ability, the full card pool, the standard allowance, the greedy pass with the archetype's default taste."
- "Random game pays: Score" in both Modes.
- 4.1: the Record keeps "Classic total, Classic per faction, Modern total, the Rating of each Mode".

The Random game page showed Modern as locked. STATUS also listed the neutral card back for Modern, and game-flow 2.3's belief in Modern: "Unknown slots are sampled from the Home faction and neutral pools … Off-faction cards enter the belief when seen".

## Decision

1. **The page** offers Classic and Modern. The Mode is chosen first and rolls anew.
   - The Rating shown, and the band the roll draws from, are the chosen Mode's (`Roller.candidates/roll(…, mode)`).
   - In Modern, the deck the player picks, or adjusts to, names the archetype their deck is built around. A note says so: "Modern: your deck is built from the whole card pool around the leader ability of Siege Engineers; every card's back is Neutral."
2. **`roster.build.ModernDecks(characterDecks, collectible)`**, everyone at `S` under `free`:
   - **`player(archetype)`**: the archetype's leader ability and stratagem, with the greedy pass over every collectible card at its copy limit. The value is the archetype's ratings plus its taste at T2's `μ` (`PLAYER_MU`), so the deck stays recognisable around its leader. The same archetype always gives the same deck.
   - **`character(character)`**: the Character's deck from its Collection, its Predefined deck plus its Unbound pool (ADR 0181). A T1 Character keeps its Predefined deck.
3. **`TavernApp.randomGame`** plays a Modern start with those decks (made once, `modernDecks()`):
   - It books the match in its Mode. `ClassicBooking` is now `RandomGameBooking`, with `book(…, mode)`. A Modern match goes on the Modern total and Rating, and on no Classic faction ladder (`Ladders.book` already kept those Classic-only).
   - The match shows every card back as Neutral (`CardLooks.neutralBacks()`, the atlas's `back.neutral`). A deck mixes factions, so a back of its Home faction would tell nothing true about the cards behind it.
   - The boards stay the Home faction's.
4. **The Mode is carried and kept:**
   - `RandomGameStart.mode`, `RandomGameSetup.mode`, `RandomGameRun.mode`;
   - `SavedGame.mode`: the profile file's `save.mode`, left out for Classic so older files read as Classic;
   - Load's Saves tab says "Modern Random game against Zyvik · your deck around Blue Stripes · …", and Resume goes on in Modern. The match goes on from the replay's own decks.
5. **The belief needs no change.** It samples the unknown slots from the Home faction's decks and pool by Tier (`Belief.prepare` reads the leader's faction), and counts the cards it has seen. That is game-flow's Modern belief. An Off-faction card is in the belief's view once seen, and the search plays around it from then on.

## Consequences

- New game → Random game is playable in both Modes. Modern games build both decks, book on the Modern ladder and Rating, save and resume in Modern.
- The player cannot hand-edit a Modern Random deck. Game-flow gives the Random game a generated deck; hand-built decks come with the Run's Collection (slice 3).
- Tests:
  - `ModernDecksTest`: every archetype gives a legal deck around its leader ability and stratagem, some mixing factions, the same every time; every Character's built deck is legal;
  - `RandomGameMatchTest.aModernRandomGameBuildsBothDecksAndBooksOnTheModernLadder`: through `TavernApp`, both decks as `ModernDecks` makes them, played to the end, booked on Modern only, kept with its Mode;
  - `RollerTest.aModernRollFollowsTheModernRating`;
  - `ProfileCodecTest`: the save's Mode, Classic when absent;
  - `CardLooksTest.modernLooksDrawEveryBackNeutral`;
  - `FlowScreenTest`: the Mode buttons, the Modern Rating and note, a Modern save on Load resumed in Modern;
  - `TextsTest`.
- Slice 2 is done. Next: slice 3, Collections in a Modern Run.
