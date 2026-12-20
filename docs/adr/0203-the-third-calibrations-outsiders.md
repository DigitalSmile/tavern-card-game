# ADR 0203 — The third calibration's outsiders: six Characters on other decks, two rungs above the top

Status: Accepted (2026-10-11). Follows [ADR 0107](0107-m10-slice-4-calibration.md#the-third-calibration-2026-10-11)'s third calibration and [ADR 0171](0171-weak-characters-never-pass-at-random.md). Needs a fourth calibration run.

## Context

The third calibration, the first under ADR 0171's levers, left twelve Characters outside their bands. Ten of them sit at an end of the Ladder, and their decks explain it:

| Where | Characters (deck, its strength) | Off by |
|---|---|---|
| Too strong at the weakest rung | otto-bamber T2 (`st-symbiosis`, 2008) | +261 |
| | dodger T1 (`mo-thrive`, 1453) | +91 |
| | bernard-tulle T1 (`ng-starter`, 1591) | +59 |
| | liam-de-coronata T1 (`ng-starter`, 1591) | +28 |
| | jonas T1 (`sk-starter`, 1406) | +5 |
| Too weak at the strongest rung | hjort T4 (`sk-alchemy`, 1370) | −172 |
| | raymond-maarloeve T4 (`nr-control`, 1215) | −155 |
| | count-tybalt T4 (`ng-status`, 1458) | −75 |
| | longlocks T4 (`mo-wildhunt`, 1403) | −66 |
| | chireadan T4 (`st-harmony`, 1756) | −18 |

The other two sit at a band's edge, inside the Ladder: finneas (T2, +6) and cedric (T3, −5).

ADR 0171 already decided the bottom: "If a Character stays outside its band even on the lowest rung …, the fix is content, not levers". A weaker bottom rung could only come from a worse judgement of when to pass, which is what ADR 0171 took away.

At the top, the stronger searches gain little: slice 4 measured 4,000 iterations at about +48 over 1,500 at depth 3, and the round's end at about +62. That is enough for chireadan, longlocks and count-tybalt, but not for hjort and raymond-maarloeve.

The owner chose a mix of the two.

The owner also asked two things about the run's time:

- **Why it went from 8 to 16 hours.** It took 16 h 6 min; the log's `all done in 10:04:34` is the final step alone.
- **Why it slowed down by the end.**

## Decision

### Six Characters on other decks of their faction

| Character | Tier | From | To | Why this deck |
|---|---|---|---|---|
| raymond-maarloeve, detective | T4 | `nr-control` (1215) | `nr-knights` (1672) | cheap Round 1, long Round 3: the detective who holds his leader ability until Round 3 |
| hjort, seer | T4 | `sk-alchemy` (1370) | `sk-selfwound` (1631) | Skellige's strongest; its payoff finishers suit "his biggest finisher is always his last card" |
| otto-bamber, herbalist | T2 | `st-symbiosis` (2008) | `st-harmony` (1756) | an engine deck 250 points weaker, with the protect and removal cards his rule and Flaw read |
| chireadan, healer | T4 | `st-harmony` (1756) | `st-symbiosis` (2008) | the two swap: Brokilon's nine protect cards suit a healer, and he was 18 short |
| dodger, rock troll | T1 | `mo-thrive` (1453) | `mo-starter` (1356) | the Tavern's deck; "always plays his highest-power card" fits any |
| bernard-tulle, card player | T1 | `ng-starter` (1591) | `ng-tactics` (1377) | cards-first, for a hoarder |

The new decks give the tuning room. Each deck's strength moves its Character's starting rung (`Tuner.start`), so a Character on a stronger deck starts lower and one on a weaker deck starts higher.

**Game-flow's roster tables follow** (v0.5.2).

**Left on their decks:**
- **liam-de-coronata stays on `ng-starter`.** Every faction keeps a T1 on its starter, the Tavern's deck (`RosterTest`), and `ng-starter` is frozen (ADR 0013). He misses by 28, within what one run to the next moves a rating.
- **jonas** (+5), **finneas** and **cedric** stay as they are.
- **count-tybalt and longlocks** stay too, for the new rungs.

otto-bamber's rule ("Protects the most threatened ally first") and Flaw ("Never uses removal proactively") need a deck with at least three protect and three removal cards (`ScoiataelCharactersTest`). Of the Scoia'tael decks only `st-starter` (the Tavern's, a T1's), `st-harmony` and `st-symbiosis` qualify; `st-handbuff`, the first pick, holds two protect cards. At the weakest rung the Characters measured about 450–560 below their decks, so otto-bamber on `st-harmony` should land near 1250, inside T2 but close to its top.

### Two rungs above the top

| Rung | Budget | Estimated Elo |
|---|---|---|
| 27 (the old top) | 1,500 iterations, depth 3 | 250 |
| 28 | 4,000 iterations, depth 3 | 300 |
| 29 | 4,000 iterations, depth 4 | 360 |

**Decisions stay fast.** A throwaway timing of three raymond-maarloeve against josta matches, every decision timed:

| Budget | Median | p90 |
|---|---|---|
| 1,500, depth 3 | 66 ms | 121 ms |
| 3,000, depth 3 | 171 ms | 245 ms |
| 4,000, depth 3 | 201 ms | 302 ms |
| 1,500, depth 4 | 88 ms | 129 ms |

That is far under the T4s' 3 s cap in the game. The worry of slice 4, that these Budgets would make T4s slow to answer, no longer holds.

**The tuning still starts at rung 27** (`Ladder.START`). Starting every T4 at the new, guessed top would start the whole field differently and play round 1 at the dearest rung. The rungs above it are for a T4 the tuning finds too weak.

### Why the third run took twice as long, and why it slowed at the end

**Its Character games cost three times as much.** Since ADR 0171 every decision is searched; before, a weak Character's slip was a random action taken without one.

| Step | Second run (2026-10-10) | Third run (2026-10-11) |
|---|---|---|
| decks, 15,600 games | 1:39 | 1:40 |
| tune | 1:08 (5 rounds) | 4:21 (8 rounds) |
| final, the Characters, 61,600 games | 2:13, 7.69 a second | 6:27, 2.65 a second |
| final, the decks, 31,200 games | 3:16 | 3:37 |
| in all | 8:16 | 16:06 |

The tuning's rounds ran at 3–7 games a second, against 9–15 before. Since ADR 0171 more Characters also sit high up the Ladder: three T3s tuned to 1,500 iterations at depth 3.

**The tail.** The bundle was made from 255cc5c (ADR 0171), the commit before three speed-ups. It still played its games in chunks of a parallel stream, so one thread could be left with a long run of the dearest pairs while the others idled:

| Step | Last tenth of its games | Of its time |
|---|---|---|
| final, the Characters | 113 min, at 55 games a minute against about 200 | 387 min |
| tuning round 2 | 23 min | 74 min |

The three speed-ups come with the next bundle:

- **[ADR 0174](0174-calibration-games-one-a-task-dearest-first.md):** one game a task, the dearest first. The tails go.
- **[ADR 0175](0175-the-decks-played-once.md):** the decks are played once, saving step 1's 1:40.
- **[ADR 0176](0176-engine-hot-spots-of-the-search.md):** the engine's hot spots, about 15% off every game.

The fourth run should take about 11–13 hours (an estimate):

| Step | Estimate |
|---|---|
| decks, played once | about 3:10 |
| tune | about 3½ hours, depending on its rounds |
| final, the Characters | about 5 hours |

The Characters still cost three times what they did before ADR 0171, and the new top rungs make the T4s' games dearer.

## Consequences

- **The fourth run.** The owner makes it from a fresh bundle of this commit: `./gradlew :sim:calibrationZip -Ptavern.windowsJdk=…`, a new unzip, `calibrate.cmd` with no options.
  - The 2026-10-11 `run` folder must not be put back: its games were played on other decks and a shorter Ladder.
  - Its `decks.json` would be played again anyway: an older bundle wrote it, without the inputs ADR 0175 checks.
- **Until then the game plays these six on their new decks at the third run's Budgets.** Their calibrated Elos (`calibration.json`) are those of their old decks; the Random game's roll and a Cup's seeding read them. `InstalledCalibrationTest` still passes, since it checks Budgets, not decks. `M10ExitTest`'s band test stays disabled.
- **Tests:**
  - `RosterTest`: bernard-tulle is now the T1 off a starter, not dodger.
  - `SkelligeCharactersTest`, `MonstersCharactersTest` and `ScoiataelCharactersTest` pin the new decks and check that each holds what its Character's rules read.
  - `TunerTest`: the weak-deck start uses raymond-maarloeve's new deck; the tuning starts at `Ladder.START`.
  - `M12ExitTest`'s scenario 3 walks its candidates from `SCENARIO_3_FROM` (13,851,445, the first that plays it now, the 45th from 0), up to 40 after it. Every change to the Characters' strength moves the Cups, and walking 45 candidates from 0 took minutes.
