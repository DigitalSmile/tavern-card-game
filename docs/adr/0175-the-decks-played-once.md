# ADR 0175 — The decks played once, and reused while nothing they depend on changes

Status: Accepted (2026-10-10). Changes the steps of the calibration run ([ADR 0107](0107-m10-slice-4-calibration.md)).

## Context

The calibration runner played the deck round-robin twice. Step 1 played it at 20 games a pair (15,600 games), and the tuning started from those deck strengths. Step 3 (`all`) played it again at 40 games a pair (31,200 games) on the next seed, for `calibration.json`. On 2026-10-10 the two took 1:39 and about 3:16, so 5 of the run's 8¼ hours went to deck games. A deck game costs about four times a Character game, because the neutral Profile searches 800 iterations two turns deep.

The deck round-robin doesn't depend on the Characters or the tuning. Only four things decide its outcome:

- the dump the cards are read from;
- the deck pool's files;
- the game's code (rules, card scripts, AI, roster, calibration);
- the neutral Profile's Budget.

Playing it twice in one run, once at half the games, gained nothing. Playing it again in the next run with the same four inputs gained nothing either: the runs of 2026-10-09 and 2026-10-10 played the same deck games.

Unlike the Characters' final, the decks don't need a fresh seed. The Characters' final replays on another seed because the tuning stopped when its own games put every Character in its band, so those games would flatter the result. Nothing is tuned on the decks' games, so the same games can be used for both.

## Decision

1. **Played once, at 40 games a pair.** The runners' `--decks`/`-Decks` default goes from 20 to 40. The tuning starts from the better estimates, and the final takes the decks from `run/decks.json`: `all … [tune output | -] [decks output]`. `calibration.json` keeps the decks run's own games per pair (`deck-matches`) and its seed (new `deck-seed`). `--final`/`-Final` now sets only the Characters' games per pair.
2. **A `decks.json` records what it was played on.** `sim.calibrate.inputs.DeckInputs` has four fields, each a SHA-256 in hex except the Budget:
   - `cards`: the dump file's bytes;
   - `decks`: `deck/pool.json` and every deck file it names, read as JSON so the layout doesn't count, from the roster directory or the resources;
   - `code`: the class files where `Engine`, `ScriptRegistry`, `SearchAgent`, `DeckPool`, `JsonReader` and `NeutralProfile` were loaded from;
   - `budget`: the neutral Profile's Budget as a `BudgetSpec`.

   Only class files count toward `code`. The jars' resources (Character files, `calibration.json`) change with every calibration installed, and that must not make a `decks.json` stale. Paths don't count either: a bundle's jars and a Gradle build's class directories of the same commit give the same digest. This was checked both ways on this machine, with the same values for all four fields.
3. **Checked before use.** The new command `check-decks [decks output]` exits with 1 and says what differs, or says that the file predates the inputs. `all` refuses a stale `decks.json`.

   When `run/decks.json` exists, the runners check it first. If it is stale, they rename it `decks.json.stale`, drop the tuning and the final (both played on the stale inputs), and play step 1 again. A `decks.json` put back from an earlier run is therefore reused only when its inputs still match.

## Consequences

- A run plays 31,200 deck games instead of 46,800, about 1:39 less (on 2026-10-10: 1:39 + 3:16 → about 3:16). With ADR 0174, a run should take about 5¼ hours instead of 8¼.
- A calibration on unchanged cards, decks and code that reuses an earlier `run/decks.json` skips the deck games entirely: about 3½ hours. Any change to the AI, the rules or the card scripts changes `code` and replays the decks. That is deliberately cautious, because those changes move deck strengths.
- `calibration.json`'s decks now come from the tuning's seed, not the next one. `Calibration.read` doesn't read the seeds, so the game is unaffected.
- A run folder of an older bundle has a `decks.json` without inputs. The runner plays it again and drops the later steps.
- Tests:
  - `DeckInputsTest`: kept and read back, differences by name, stale or not or unknown, this process's inputs stable;
  - `DigestsTest`: SHA-256 of a file; part boundaries and names count; a jar and a class directory of the same classes match and resources don't count; the game code's digest is stable;
  - `CalibrationMainTest.aCalibrationKeepsTheDecksRunsOwnGamesAndSeed`.

  Checked by hand through the bundle's `calibrate.sh`:
  - a current `decks.json`: reused, every step skipped;
  - one with another code digest: renamed `.stale`, later steps dropped, decks replayed;
  - `--run check-decks` exits 0 or 1.
