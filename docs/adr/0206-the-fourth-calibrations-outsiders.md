# ADR 0206 — The fourth calibration's outsiders: the tuning aims inside the bands, two rungs below two turns ahead, four T4s on stronger decks

Status: Accepted (2026-10-18). Follows [ADR 0107](0107-m10-slice-4-calibration.md#the-fourth-calibration-2026-10-12)'s fourth calibration and [ADR 0203](0203-the-third-calibrations-outsiders.md). Needs a fifth calibration run.

## Context

The fourth calibration left 48 of 56 Characters in their bands. ADR 0203's six deck moves worked: five of the six are inside, and otto-bamber is 3 points over. The eight outside are of two kinds.

**Four T4s at the Ladder's strongest rung, on weak decks:**

| Character | Deck (strength) | Elo | Short by |
|---|---|---|---|
| longlocks | `mo-wildhunt` (1411) | 1576 | 124 |
| count-tybalt | `ng-status` (1452) | 1620 | 80 |
| josta | `sk-graveyard` (1487) | 1643 | 57 |
| patricia-vegelbud | `ng-assimilate` (1427) | 1678 | 22 |

The T4s inside their band play decks of 1510–2019. The two rungs ADR 0203 put above the old top bought about +45–65, not the +110 the Ladder guessed. josta and patricia-vegelbud were inside in the third run. raymond-maarloeve and hjort on their stronger decks have raised the T4s' field, and the two now fall short.

**Four near an edge, inside the Ladder:** liam-de-coronata (T1, 1031), otto-bamber (T2, 1303), zyvik (T2, 1314) and fergus-graem (T2, 1331). The tuner stops moving a Character as soon as its rating is anywhere inside the band. The final then measures every Character again, at 40 games a pair on another seed. Against the tuning's last round, at the same rungs, the final landed:

- 8 points lower on average, mostly the shift moving from 1367 to 1358;
- with a spread (standard deviation) of 21;
- from −50 to +47 at the extremes.

A Character the tuning leaves within about 40 points of an edge can therefore end up outside it. Every rung step the tuning measured was worth at most 71 points, except one: for chireadan on `st-symbiosis`, the step from rung 24 (the plain search, 400 iterations one turn ahead) to rung 25 (800 iterations two turns ahead) was worth +250. He came out at 1700, on the edge of T4, because neither rung puts him well inside.

## Decision

### The tuning aims 40 points inside each band

- **`Bands.MARGIN = 40`, and `Bands.offAim(elo, tier)`:** how far a rating lies outside its band less 40 at each end. T5's open top has no margin. The tuning aims at 840–960 for T1, 1140–1260 for T2, 1440–1560 for T3 and 1740–1860 for T4.
- **`Tuner.next` moves every Character off its aim**, still towards the band's middle. The tuning stops once every Character is on its aim (`Step.offAim`).
- **`Brackets` learns rungs by the aim:** a rung that leaves a Character in its band but within 40 of an edge counts as too weak or too strong.
- **The final judges by the bands themselves** (`Bands.outside`), as `M10ExitTest` does.
- **The tuning's table marks each Character** `in`, `edge` (in its band, off its aim) or `OUT`, and its first line counts both: `outside N, near an edge M`.

40 is about twice the spread of 21. The aims are 120 points wide, wider than every rung step but chireadan's. A narrower aim would leave more Characters with no rung inside it.

**At most 10 tuning rounds, not 8** (`calibrate.cmd`, `calibrate.sh`, `CalibrationMain`), because the aim moves more Characters. A late round replays only the moved Characters' pairs, about 15–20 minutes each in the fourth run.

### Two rungs between the plain search and two turns ahead

Between rung 24 (`SEARCH`) and the old rung 25 (`TWO_TURNS`: 800 iterations, noise 0.5, prior 0.5, depth 2), two rungs look two turns ahead but slip:

| Rung | Budget | Estimated Elo |
|---|---|---|
| 24 | 400 iterations, depth 1 | 0 |
| 25 (new) | `TWO_TURNS`, slip 0.3 | 30 |
| 26 (new) | `TWO_TURNS`, slip 0.15 | 55 |
| 27 | `TWO_TURNS` | 80 |

The estimates are guesses, as ADR 0203's were. The tuner moves by them, and its brackets correct it. The Ladder now has 32 rungs, and `Ladder.START` moves from 27 to 29. It is the same Budget as before, 1,500 iterations three turns ahead.

### Four T4s on stronger decks of their faction

| Character | Tier | From | To | Why this deck |
|---|---|---|---|---|
| count-tybalt, tournament finalist | T4 | `ng-status` (1452) | `ng-knights` (1609) | the Toussaint Tourney for the tournament finalist; its Round 1 tempo suits "never loses Round 1 on even cards" |
| patricia-vegelbud, matriarch | T4 | `ng-assimilate` (1427) | `ng-control` (1715) | Tactical Decision plays Morvran Voorhis, who looks at the top cards: her values are "cards ↑, information" |
| longlocks, tower wraith | T4 | `mo-wildhunt` (1411) | `mo-vampires` (1860) | Blood and Wine's deck for a Blood and Wine Character; "always bleeds Round 2" fits any |
| josta, priestess of Freya | T4 | `sk-graveyard` (1487) | `sk-selfwound` (1639) | Skellige's only deck above 1600; it holds golds, and cards that discard, consume or remove, for her rule |

**patricia-vegelbud's texts follow her deck.**
- Her rule (`no-leader-before`, Round 2) now reads "Never uses Tactical Decision before Round 2" (ru "Не применяет Тактическое решение до второго раунда").
- Her Flaw spoke of Double Cross's stolen cards. It now reads "Plays for card advantage; a fast Round 1 can run away before her hand pays off" (ru "Копит преимущество в картах; быстрый первый раунд может уйти до того, как её рука окупится"). Like the other Nilfgaard Flaws, it is text only.

**What the new decks are expected to give.** At the top rungs the four measured 150–250 points above their decks. On the new decks they should reach their band, and the tuning can bring the stronger ones down. josta's move is the smallest step, 152 points.

**After the moves:**
- `sk-selfwound` has three Characters: valgard (T2), hjort and josta (T4).
- `ng-control` has three: happen (T2), barnabas-basil-foulty (T3), patricia-vegelbud (T4).
- `ng-assimilate`, `sk-graveyard` and `sk-alchemy` have none. They stay in the pool for the player, the Random game and the Modern Lineups.
- Every faction keeps a T1 on its starter (`RosterTest`).
- `ScoiataelCharactersTest`, `MonstersCharactersTest` and `SkelligeCharactersTest` check that each deck holds what its Character's rules read.

**Game-flow's roster tables follow** (v0.5.3).

### Left as they are

- liam-de-coronata stays on `ng-starter`, which is frozen (ADR 0013), and each faction keeps a T1 on its starter. The aim moves him down a rung or two.
- otto-bamber, zyvik and fergus-graem stay on their decks; the aim moves them.
- chireadan stays on `st-symbiosis`; the new rungs are for him.

### Not chosen

- **More rungs above the top.** The two added by ADR 0203 bought +45–65 together, less than guessed. A third (depth 5 or more iterations) would make every T4 game dearer for a gain no larger.
- **Moving Characters to other Tiers.** The Tiers' counts are game-flow's (10, 18, 18, 10; `RosterTest`), and a Character's Tier sets Score and the Cups it enters.
- **Polishing in the final:** replaying an outsider's pairs at 40 a pair after moving it. Each moved Character would cost about 20 minutes a round. It would also tune the final to its own seed, which is the bias the final's fresh seed exists to avoid (ADR 0175).

## Consequences

- **The fifth run.** The owner makes it from a fresh bundle of this commit: `./gradlew :sim:calibrationZip -Ptavern.windowsJdk=…`, a new unzip, `calibrate.cmd` with no options.
  - The 2026-10-12 `run` folder must not be put back. Its tuning played other decks and another Ladder.
  - Its `decks.json` would be replayed anyway, because the code it was played on changed (`sim`'s classes, ADR 0175).
  - Estimate: decks about 2½ hours, the tuning 5–7 hours over up to 10 rounds, the final 8–9 hours. That is 16–18 hours, much like the fourth run, unless fewer Characters need the dearest rungs.
- **Until then the game plays the four on their new decks at the fourth run's Budgets**, the strongest rung. They will play above their band. Their calibrated Elos (`calibration.json`) are those of their old decks, and the Random game's roll and a Cup's seeding read them. `InstalledCalibrationTest` still passes, because it checks Budgets, not decks. `M10ExitTest`'s band test stays disabled.
- **Tests:**
  - `BandsTest`: the aim is the band less 40 at each end, with T5's top open; two rungs slip between the plain search and two turns ahead; the tuning still starts at the 1,500-iteration, depth-3 Budget, two below the top.
  - `BracketsTest`: a rung in the band near its edge brackets too.
  - `TunerTest`: a Character in its band but near its edge moves alone, and the table counts it near an edge; `place` tells `in`, `edge` and `OUT`.
  - `MonstersCharactersTest` and `SkelligeCharactersTest` pin the new decks. `sk-selfwound` holds at least three cards that discard, consume or remove, for josta's rule.
