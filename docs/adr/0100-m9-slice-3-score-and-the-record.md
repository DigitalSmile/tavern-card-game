# ADR 0100 — M9 slice 3: Score and the Record

Status: Accepted (M9, 2026-10-08). Slice 3 of the plan in [ADR 0098](0098-m9-plan-and-slice-1-the-deck-pool.md).

## Context

Game-flow 4.1 gives a Match its Score, `round(100 × T × R × D × F) + M`, and the Record its ladders: Classic total, Classic per faction, Modern total, a Rating per Mode. The Rating starts at 900 and moves by the Elo rule against the Character's calibrated Elo (2.5), which M10 measures. Game-flow 2.4 has every Character record its Dossier keys after a Match and read them before the next; 7.6 shows ladders and Dossiers on the Load screen's Records tab, a Dossier at a time to be reset. The glossary puts the settings in the Record too; since ADR 0048 they lived in the Java preferences.

Slice 4's Random game is the first thing that books a Match. This slice builds what it books into, and shows it.

## Decision

### Where the Record lives

`:profile` grows into the Record, as the README planned. `Profile` gets a `record` (package `profile.record`), stored in the same file under schema 2; a schema 1 file reads with an empty Record. `:profile` now has `api :roster` for the Tiers and the Dossiers.

`Record(ladders, dossiers, settings)`:

- `Ladders(modes, classic, ratings)`: a `Standing(score, matches, wins)` per `Mode` (Classic, Modern) and per faction of the player's deck in Classic, and a `Rating` per Mode. Finished Runs, replays and the multiplayer rating join with their milestones.
- `dossiers`: each Character's `Dossier`, by Character id.
- `settings`: the settings by name, as the game writes them; `:profile` keeps them without reading them.

**One file, three writers.** Free play's decks, the settings and the bookings each change only their own part. `ProfileStore.update(change)` reads the stored profile (an empty one when there is none), changes it and keeps it, and refuses an unreadable one. `FlowController` saves through it, so a deck saved after a settings change no longer puts the old settings back from its own copy.

### Score and the Rating

- `Score(opponent, result, difficulty, declinedStake, margin)`: `points()` is game-flow's formula; `M` is the margin capped at 50, nothing on a loss. `StrengthTier.scoreFactor()` is `T` (1, 1.5, 2.25, 3.5, 5). `Result` is `R` from the round wins: a win without a lost round is 2–0, a loss with a won round 1–2. `Difficulty` is `D`, Normal until the setting arrives. `F` is 0.5 only for a Modern Run's declined Stake.
- `Rating(elo)`: starts at 900, `K` = 32. Until M10 calibrates, a Character stands for its Tier's band middle (`StrengthTier.placeholderElo()`: 900, 1200, 1500, 1800, 2100). `band()` is the glossary's rating band (`StrengthTier.ofRating`: the Tier whose band holds it, or the one below), which slice 4's roll draws by.
- `Booking.book(record, report)` books a `MatchReport` (Mode, Character, the player's faction, the match read from the player's side, difficulty, declined Stake). It adds the Score to the Mode's ladder and, in Classic, to the faction's, moves the Mode's Rating, and grows the Character's Dossier. Free play never books.

### The Dossiers

`roster.dossier` (game content, beside the Characters; `MemoryKey` moves here from `roster.character`):

- `MatchReader` plays a finished match's replay again and reads it from one player's side into a `MatchRead`: the result, both round wins, the margin of game-flow's `M`, and an `Observation`. The match is read after it ended, when everything is open, as a tournament shows deck lists. The Observation holds:
  - the deck list;
  - the hand at each pass, by round;
  - the cards played in a round begun a round win up (the bleed);
  - the largest gain of lead over one of the player's turns, ending at their `TurnEnded` or `Passed` (the burst);
  - the units played to each row;
  - the three tallest units at each round's end (the engines);
  - the cards mulliganed.
- `Dossier.record(observation, remembered)` grows a Dossier under the keys the Character remembers. `pass-point` and `bleed-rate` are tallies (count and sum, read as means), `max-burst` the largest seen, `row-preference` counts per row, and `decklist` the last list. `engine-list` and `mulligan-pattern` count cards and keep the ten most frequent. `answer-kept` needs card classes and `trap-triggers` needs traps: neither records yet (M10, M14). A Character who remembers nothing keeps no Dossier.
- `DossierCodec` writes and reads a Dossier as JSON, leaving out what was never recorded.
- **Reading:** `CharacterProfile.persona(dossier)`. Of the rules tier 1 keeps, Renuald aep Matsen's reads its Dossier: his Round 1 pass waits for a lead past the player's largest burst, and never below his own 10. The others' Dossiers are read by the search's beliefs (M10).

### The settings in the Record

`SettingsCodec` turns `Settings` into names and values and back; the names are the Java preferences' of ADR 0048, and a broken value falls back to its default as before. `RecordSettingsStore` keeps them in the Record:

- The first time the Record has none, it imports the Java preferences' settings and keeps them, once. From then on the preferences are never read.
- An unreadable profile is never written: its settings are the preferences', and a change lasts only for the run.
- A run that plays itself (`--autoplay`) reads the same way and keeps nothing, as it never touched the profile.

`PreferencesStore` stays as the import's source. `TavernApp` holds one profile store and one settings store, and the fullscreen key keeps the display mode through it.

### The Records tab

Load's Records tab shows each Mode's ladder with its Rating and band ("Classic: 162 points · 1 matches, 1 won · Rating 927 (T1)"), and Classic per faction. Below them comes every Dossier in the roster's order: "Zyvik · 1 matches · remembers when you pass", with Forget, which drops it and keeps the ladders. Nothing booked says "No records yet." as before. The Memory keys have their words in English and Russian (`Texts.memory`). The global reset under Settings → Gameplay comes with the Gameplay items it belongs with.

### Checks

- `roster`: `DossierTest` (every key grows, only the remembered ones, the kept ten, the row tie, the codec, tallies), `MatchReaderTest` (six vanilla matches read from both sides against a plain walk of the same replays, the burst exactly the strongest unit played; four scripted matches of the pool), `RosterTest` (Renuald's threshold from the Dossier).
- `profile`: `ScoreTest` (game-flow's example and every factor), `RatingTest` (the Elo rule and the bands), `BookingTest` (Classic and Modern ladders, the Rating, Dossiers by Memory, forgetting), `ProfileCodecTest` (the Record round trip, schema 1 reads empty, broken Records refused), `FileProfileStoreTest` (`update` on a missing, a stored and an unreadable profile).
- `app`: `RecordSettingsStoreTest` (imported once, a change keeps the rest of the profile, an unreadable profile is never written, the non-writing store, the codec), `SettingsStoreTest`, `FlowControllerTest` (a deck change keeps settings kept meanwhile), `FlowScreenTest` (the Records tab and Forget), `TextsTest`.
- A real run with a throwaway profile (`TAVERN_PROFILE=/tmp/…`) imported the owner's stored settings into a schema 2 file.

## Consequences

- Slice 4 books a Classic Random game: `MatchReader` on the session's replay, `Booking.book` through `ProfileStore.update`, and the result screen's Score and Rating change from `Booked`. It seats the Character with `agent(engine, seed, dossier)`.
- Slice 5's saves and later the Runs live beside the Record in the same file.
- M10 calibrates the Characters' Elo, which replaces `placeholderElo`, and gives the other keys their readers.
