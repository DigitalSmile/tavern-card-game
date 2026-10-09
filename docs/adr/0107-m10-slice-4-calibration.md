# ADR 0107 — M10 slice 4: calibration

Status: **In progress** (M10, 2026-10-08; replanned 2026-10-09; the first calibration's results installed 2026-10-10). Slice 4 of the plan in [ADR 0103](0103-m10-plan-and-slice-1-the-search.md). Its work in progress was committed (2026-10-09) without results. The first run on the owner's machine is below: 54 of 56 Characters in their bands, the tuning to go on for the other two ([ADR 0148](0148-the-tuners-brackets-and-more-rounds.md)).

## Context

Game-flow 2.5: a headless round-robin over all Characters (200 Matches per pair, alternating coin, fixed seeds, Classic decks); Elo from the results; "Budget and noise are tuned until each Character sits in its band (T1 800–1000, T2 1100–1300, T3 1400–1600, T4 1700–1900, T5 2000+)"; card ratings from the same logs; a second round-robin of one neutral Profile on every Predefined deck gives each deck a strength rating. M10's exit criterion: each of the 24 Characters sits in its Tier's band.

ADR 0103 found that iterations stop buying strength at a fixed depth, so Budgets alone would not spread the Tiers.

## What was built

### `ai`
- `Budget.slip`: the chance a decision is a random action its rules allow (`withSlip`).
- `Budget.blunder`: the chance a decision that does not slip takes the root action the search valued least (`withBlunder`; `SearchAgent.worst`). Both default to 0. Character files read `slip` and `blunder` in `budget` (`CharacterFile`); `CharacterProfile.withBudget`.

### `sim.calibrate` (`./gradlew :sim:calibrate --args='…'`, run from the repository's root)
- `RoundRobin` (every pair, both seats, parallel, a function of its arguments; a filter of the pairs to play), `Tally` (games, points, card counts; `merge`), `EloFit` (Bradley–Terry by minorization–maximization, draws as half), `Bands` (the one shift that leaves the Characters least outside their bands), `Contestant`.
- `Ladder`: the rungs a Character is moved along, each a `Rung(budget, elo)`. `Tuner`: a round plays the round-robin at the current rungs (only the pairs whose Budget changed), fits and shifts, and moves each Character outside its band to the rung whose Elo is as far up or down as its band's middle is from its rating (`Ladder.toward`). It starts the strongest Tier at the top and the others as far below as their bands' middles.
- `Checkpoint`: after every round, `out.checkpoint` beside the output (round, matches, seed, rungs, the Budget of each, the games as half points). `tune … resume` goes on from it and replays only the pairs whose rung now stands for another Budget. A run of `tune` was killed in its sixth round after 51 minutes and lost everything; this is why.
- `BudgetSpec`: a Budget in letters for the command line and the checkpoints, `i1500,d2,p0.4` (`i` iterations, `n` noise, `p` prior, `d` depth or `r` for the round, `s` slip, `b` blunder).
- `NeutralProfile`: neutral Values, the deck's Habits and Plan, the archetype belief with counting, a given Budget (the deck round-robin's is 800 iterations at depth 2).
- `Probe`: one Budget against another with the neutral Profile in mirror matches on every deck, both seats, so neither deck nor coin decides.
- `BudgetFiles`: writes tuned Budgets into the roster's Character files, the rest of each file unchanged.
- `DeckBench`: deck lists tried against the pool. The neutral Profile on each variant plays every pool deck but the one it would replace, both seats, on the same seeds for every variant (so two variants of one deck meet the same games), and is rated against the pool's ratings of a `decks` run (the performance rating, a win and a loss against their average added), with its cards' ratings. It replaced the throwaway `DeckProbe`.
- `Tuner.start(decks)`: the starting rungs allow for the decks' strengths. Each Character's target is its band's middle less its deck's distance from 1500, and the highest target starts at the top. `tune … decks.json` reads them from a `decks` run.
- `measure` and `all` take a `tune` output as their last argument and measure the Characters at its Budgets, so the final run needs no rebuild after `apply`.
- Commands: `tune`, `measure`, `decks`, `all` (writes `calibration.json`), `probe a b [games per deck] [seed] [decks]`, `ladder [games per deck] [seed] [from] [to]`, `bench games seed ratings.json deck.json…`, `apply [tune output]`.

### `roster`
- `store.RosterFiles`: the deck pool, the Characters and `calibration.json` are read from this module's resources, or from a directory of the same layout named by `-Dgwent.roster`. `BudgetFiles.characters()` and so `apply` write into that directory when it is set.
- `calibration.Calibration`: reads `calibration.json` (each Character's Elo, each deck's strength, each deck's card ratings, games per pair). The file does not exist yet.
- `M10ExitTest`: every Character calibrated and in its band, at least 40 games per pair; every deck with a strength and card ratings. It is `@Disabled` until the bundle's results bring `calibration.json`, so the slice's work in progress could be committed with a green build.

### The calibration bundle
`./gradlew :sim:calibrationZip [-Pgwent.windowsJdk=<an unpacked Windows JDK 25>]` makes `sim/build/distributions/gwent-calibration.zip`, to run the calibration on another machine without build tools:
- `lib`: the game's jars; `roster`: an editable copy of the roster's files, which the runners pass as `-Dgwent.roster`, so decks can be edited and Budgets written without a build; `data.json`: the dump (the owner's private copy; the zip lives in the git-ignored `build`);
- `runtime`: with `-Pgwent.windowsJdk`, a Windows x64 runtime that jlink links from that JDK's jmods with the modules `jdeps` finds (only `java.base`). jlink needs the target's jmods to be of its own version: Corretto 25.0.4.8.1 for Windows, unpacked in `~/.jdks/windows`. The task checks what it linked: the runtime's modules exactly the `jdeps` list and no JVM options linked in (`jdk/internal/vm/options`), else the build fails. A bundle of 2026-10-09 shipped a runtime with `jdk.internal.vm.ci` and the JVMCI compiler switched on (`-XX:+EnableJVMCIProduct`) but no Graal compiler, so its `java.exe` stopped at once with "Cannot use JVMCI compiler: No JVMCI compiler found"; the cause was GraalVM CE's jlink (the toolchain took whichever JDK 25 Gradle ran on), which always links in `jdk.internal.vm.ci` and those options to keep its own compiler on. The task now asks the toolchains for jlink of the target's vendor, Amazon (Corretto);
- `calibrate.cmd`/`calibrate.ps1` (Windows) and `calibrate.sh` (Linux, macOS): decks (20 games a pair), tune (12 a pair, at most 8 rounds, from the decks' strengths), final (`all`, 40 a pair, on the next seed, at the tuned Budgets), install (`apply` into `roster/character`, `calibration.json` into `roster`). Each step keeps its output in `run` and is skipped when it is there; a stopped tuning resumes from its checkpoint; `-From decks|tune|final` starts a step again; `-Run <command…>` runs one calibration command (`bench` for a deck variant, `probe`, `ladder`). The results come back as the bundle's `roster` and `run` folders.

The runs say what they do: each runner starts with the bundle's `version.txt` (commit, time made), the machine, Java, the data and roster paths, the parameters and the plan of every step with its games (pairs × games a pair, seeds, inputs and outputs, done or to do); every calibration command prints its arguments, cores, heap and sources; every round-robin reports its games done, time so far and time to go (`progress.ConsoleProgress`, at each tenth and at most every minute) and its pace at the end; every command its time. The outputs carry every pair's score (`pairs`, `deck-pairs`) and each Character's Budget beside its rating, so the results can be judged from the files alone. `-Run` commands are logged to `run/commands.log`. With no options the runners run every step with the defaults; `calibrate.cmd` started from Explorer keeps its window open at the end.

Both runners were tried end to end on tiny runs (one game a pair) from the unpacked zip, the PowerShell one with PowerShell 7 on Linux. The bundle replaced a first `scripts/calibrate.sh` that ran from a jar snapshot in the repository; it came after a final run inside a session was lost when the session ended.

## Measurements discarded

On 2026-10-09 the owner moved the calibration and the rebalancing to a more powerful machine and had everything measured on the development machine discarded: they found the results incomplete without the other factions. Only Northern Realms and Nilfgaard have decks and Characters (game-flow's first release; the Monsters, Skellige and Scoia'tael cards are not scripted yet, STATUS item 2), so a run on the other machine measures the same 16 decks and 24 Characters until those factions come. The deck lists and the Character files went back to their committed state. What the code keeps from those runs is reasoning, not numbers:

- The tuning ran out of room at the bottom, not the top, so the `Ladder` goes down to Budgets that blunder (rungs mixing random actions and the search's worst choice).
- More iterations at depth 2 bought less than depth 3, so the top rung looks three turns ahead. 4,000 iterations at depth 3 and depth 4 were dropped: they would make the T4s slow to answer.
- The `Ladder`'s Elos are estimates the Tuner uses only to choose its steps; `ladder` measures them.
- Players who mostly play random moves gain little from a stronger deck, so the decks' strengths only set the starting rungs, and the tuning does the rest.

## The first calibration (2026-10-09)

Run by the owner from a bundle of commit 4ad894e (no game, card or AI code changed since then), on 16 cores and 64 GB under Windows 11, with the defaults: `-Decks 20 -Tune 12 -Rounds 8 -Final 40 -Seed 1`. The decks took 1 h 39 min, the tuning 1 h 14 min and the final 5 h 22 min. The log and the outputs are kept in [docs/calibration/2026-10-09](../calibration/2026-10-09) (`calibrate.log`, `decks.json`, `tune.json`, `calibration.json`).

| Step | Games | Time | Pace |
|---|---|---|---|
| decks: the neutral Profile, 780 pairs × 20 | 15,600 | 1:39:08 | 2.62 a second |
| tune: 8 rounds, 12 a pair; later rounds only the moved Characters' pairs | 18,480 + 13,260 + 8,148 + 2,568 + 2,568 + 1,308 × 3 | 1:14:18 | 7–15 a second |
| final: the Characters, 1,540 pairs × 40 | 61,600 | 2:04:21 | 8.26 a second |
| final: the decks, 780 pairs × 40 | 31,200 | 3:17:39 | 2.63 a second |

The tuning left 26 Characters outside after round 1, 14 after round 2, 4 after round 3, and 2 from round 5 on. The final put the ratings on the bands' scale with a shift of 1348:

| Tier | Characters by rating |
|---|---|
| T1 (800–1000) | aldert-geert 810, elihal 843, stjepan 899, willis 900, haddy-of-midcopse 929, liam-de-coronata 939, jonas 971, dodger 984, simun-brambling 992, bernard-tulle 997 |
| T2 (1100–1300) | tobias-hoffman 1131, valgard 1170, happen 1175, wham-a-wham 1183, finneas 1203, uve-jabberjaw 1206, niellen 1211, joachim-von-gratz 1214, irina-renarde 1216, matilda-vermentino 1219, eustace 1224, thirteen 1230, folan 1231, zyvik 1239, fergus-graem 1245, patrick-hazelnutt 1247, vaska 1270, **otto-bamber 1416** |
| T3 (1400–1600) | **vetala 1398**, corinne-tilly 1413, seherim 1426, albert-vegelbud 1441, sjusta 1448, jorulf 1450, shakeslock 1457, filibert-fourfingers 1466, mererid 1479, grim 1481, cedric 1487, barnabas-basil-foulty 1495, vimme-vivaldi 1499, salma 1504, renuald-aep-matsen 1507, aryan-la-valette 1516, patrick-de-weyze 1543, adam-pangratt 1552 |
| T4 (1700–1900) | chireadan 1702, velerad 1724, hjort 1731, josta 1754, abigail 1758, cecil-burdon 1761, raymond-maarloeve 1774, longlocks 1781, count-tybalt 1807, patricia-vegelbud 1841 |

The decks' strengths, from the final's neutral Profile round-robin (1500 the average):

| Faction | Decks by strength |
|---|---|
| Northern Realms | nr-commandos 1744, nr-siege 1691, nr-knights 1672, nr-uprising 1530, nr-orders 1510, nr-shields 1397, nr-starter 1300, nr-control 1215 |
| Nilfgaard | ng-control 1734, ng-knights 1604, ng-starter 1591, ng-status 1458, ng-assimilate 1440, ng-tactics 1377, ng-soldiers 1369, ng-lockup 1291 |
| Monsters | mo-vampires 1859, mo-relicts 1636, mo-thrive 1453, mo-carapace 1425, mo-wildhunt 1403, mo-deathwish 1392, mo-swarm 1370, mo-starter 1356 |
| Skellige | sk-selfwound 1630, sk-pirates 1522, sk-graveyard 1499, sk-fury 1419, sk-starter 1406, sk-warriors 1385, sk-alchemy 1369, sk-rain 1354 |
| Scoia'tael | st-symbiosis 2008, st-harmony 1755, st-dwarves 1740, st-handbuff 1592, st-elves 1535, st-movement 1343, st-traps 1315, st-starter 1309 |

What it showed:

- **Two Characters outside.** otto-bamber's tuning swung between rungs 5 and 8 and never tried 7 (his deck, `st-symbiosis`, is the strongest by far). vetala ended 2 points under her band. [ADR 0148](0148-the-tuners-brackets-and-more-rounds.md) keeps the tuner's steps between the rungs it has found too weak and too strong, and adds `-From more` to go on from the checkpoint.
- **Broken games**: 43 in the decks' round-robin, 19 in the tuning, 58 in the final, left out of the tallies without a word. They were Deithwen Arbalest's endless reactions to Sigvald, fixed in [ADR 0147](0147-the-calibrations-broken-games.md). Since then every broken game gets a line in the log.
- The decks spread from 1215 to 2008. The starters sit at 1300–1591. The decks were not rebalanced: that is the owner's to do with `bench`.

Installed on 2026-10-10: the 56 Character files with their tuned Budgets and `calibration.json`, into the roster's resources. `M10ExitTest.everyDeckHasItsStrengthAndItsCardsTheirRatings` runs again and passes. `everyCharacterSitsInItsTiersBand` stays disabled, naming the two Characters, until the tuning goes on.

## Remaining

1. The owner runs `calibrate.cmd -From more -Rounds 6` from a bundle of ADR 0148's commit, with the 2026-10-09 `run` folder put back, and brings back `roster` and `run`.
2. Their files go into the roster's resources, the numbers into this ADR, and `everyCharacterSitsInItsTiersBand` is enabled again and passes.
3. Accept this ADR, update STATUS, commit slice 4. Then slice 5: the calibrated Elos in the Rating, the roll and the deck picker.

## Consequences so far

- The weaker Tiers are weak by playing random and, at the bottom, deliberately bad moves, not by thinking less: noise and iterations do not spread the strengths enough. A T1 Character will make visibly poor moves.
- The difficulty of ADR 0106 scales iterations only (game-flow 2.3); on Characters whose weakness is slip or blunder it changes little. To be looked at in slice 5 or with the owner.
- The T4s think with far fewer iterations than game-flow's 15,000 (at most 1,500 at depth 3 on the ladder), answering faster in the game.
