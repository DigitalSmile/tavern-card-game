# ADR 0107 — M10 slice 4: calibration

Status: **Accepted** (M10, 2026-10-08; replanned 2026-10-09; the first calibration's results installed 2026-10-10, the second's the same day). Slice 4 of the plan in [ADR 0103](0103-m10-plan-and-slice-1-the-search.md). Its work in progress was committed (2026-10-09) without results. The first run on the owner's machine left 54 of 56 Characters in their bands; the second, with the tuner's brackets ([ADR 0148](0148-the-tuners-brackets-and-more-rounds.md)) and the broken games fixed ([ADR 0147](0147-the-calibrations-broken-games.md)), all 56: M10's exit criterion is met. The third (2026-10-11), the first under [ADR 0171](0171-weak-characters-never-pass-at-random.md)'s levers, was installed with twelve outside their bands, ten of them at an end of the Ladder: see [the third calibration](#the-third-calibration-2026-10-11). The fourth (2026-10-12), with [ADR 0203](0203-the-third-calibrations-outsiders.md)'s six deck moves and two rungs above the top, is installed with eight outside: see [the fourth calibration](#the-fourth-calibration-2026-10-12).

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

Installed on 2026-10-10: the 56 Character files with their tuned Budgets and `calibration.json`, into the roster's resources. `M10ExitTest.everyDeckHasItsStrengthAndItsCardsTheirRatings` ran again and passed; `everyCharacterSitsInItsTiersBand` stayed disabled, naming the two Characters, until the second calibration below replaced these results.

## The second calibration (2026-10-10)

Run by the owner from a bundle of commit 7493aa8 (ADR 0147 and ADR 0148 in it), on the same machine with the same defaults (`-Decks 20 -Tune 12 -Rounds 8 -Final 40 -Seed 1`). Instead of going on from the first run's checkpoint with `-From more` (ADR 0148's plan), they ran every step anew. 8 h 16 min in all. The log and the outputs are kept in [docs/calibration/2026-10-10](../calibration/2026-10-10).

| Step | Games | Time | Pace |
|---|---|---|---|
| decks: the neutral Profile, 780 pairs × 20 | 15,600 | 1:39:16 | 2.62 a second |
| tune: 5 rounds, 12 a pair; later rounds only the moved Characters' pairs | 18,480 + 13,260 + 8,148 + 3,780 + 2,568 | 1:07:37 | 9–15 a second |
| final: the Characters, 1,540 pairs × 40 | 61,600 | 2:13:31 | 7.69 a second |
| final: the decks, 780 pairs × 40 | 31,200 | 3:15:40 | 2.66 a second |

No game broke in any step (`failures 0` throughout, no `broken:` line). The tuning left 26 Characters outside after round 1, 14 after round 2, 6 after round 3, 4 after round 4 and none after round 5, so it stopped there, three rounds early. The final put the ratings on the bands' scale with a shift of 1346 and found every Character in its band:

| Tier | Characters by rating |
|---|---|
| T1 (800–1000) | elihal 837, liam-de-coronata 849, stjepan 897, willis 901, haddy-of-midcopse 921, aldert-geert 949, jonas 967, dodger 984, simun-brambling 986, bernard-tulle 996 |
| T2 (1100–1300) | tobias-hoffman 1122, happen 1170, valgard 1170, wham-a-wham 1186, finneas 1194, uve-jabberjaw 1198, joachim-von-gratz 1210, irina-renarde 1212, niellen 1212, matilda-vermentino 1217, thirteen 1225, zyvik 1231, patrick-hazelnutt 1245, fergus-graem 1247, eustace 1249, folan 1268, vaska 1270, otto-bamber 1283 |
| T3 (1400–1600) | corinne-tilly 1411, seherim 1422, albert-vegelbud 1434, sjusta 1444, jorulf 1450, vetala 1451, shakeslock 1457, filibert-fourfingers 1464, grim 1479, mererid 1483, cedric 1487, barnabas-basil-foulty 1491, vimme-vivaldi 1491, salma 1499, renuald-aep-matsen 1502, aryan-la-valette 1513, patrick-de-weyze 1541, adam-pangratt 1546 |
| T4 (1700–1900) | chireadan 1705, velerad 1719, hjort 1722, josta 1751, abigail 1756, cecil-burdon 1765, raymond-maarloeve 1768, longlocks 1787, count-tybalt 1807, patricia-vegelbud 1839 |

What it showed:

- **The brackets did their work.** otto-bamber's rungs were 2, 10, 6, 8 and then 7, the rung the first run never tried, which measured 1253 in the tuning and 1283 in the final. vetala moved from rung 15 to 17 (slip 0.35 to 0.22) and ended at 1451.
- **Six Budgets differ from the first run's**: aldert-geert (slip 0.6 → 0.72), eustace (0.9 → 0.8), folan (0.84 → 0.93), liam-de-coronata (0.93 → 0.84), otto-bamber (slip 1, blunder 0 → slip 0.93, blunder 1) and vetala (0.35 → 0.22). The other 50 tuned to the same Budgets as before.
- **The decks' strengths are the first run's**, the final's seed being the same: four decks moved by a point or two (ng-lockup 1291 → 1289, st-harmony 1755 → 1756, sk-alchemy 1369 → 1370, sk-selfwound 1630 → 1631), from the games that broke before and count now. The spread stays 1215–2008, `st-symbiosis` far the strongest.
- The bands' edges are near for some: tobias-hoffman (T2) at 1122, corinne-tilly (T3) at 1411, chireadan (T4) at 1705. A later run on another seed may put one of them outside; that is for the tuning to settle then, not a reason to tune again now.

Installed on 2026-10-10: the six changed Character files and `calibration.json`, into the roster's resources (the other 50 files were already the run's). `M10ExitTest.everyCharacterSitsInItsTiersBand` is enabled again and passes. A new `sim` test, `InstalledCalibrationTest.everyCharacterWasMeasuredAtTheBudgetItsFileHolds`, reads each Character's Budget from `calibration.json` and checks it against the Character's file, so a Budget changed by hand, or a run's `calibration.json` installed without its `apply`, fails the build.

## After the second calibration

[ADR 0171](0171-weak-characters-never-pass-at-random.md) changes the slip and blunder: neither is a pass any more. The weak Characters had given rounds away with full hands. The Ladder gains two weaker rungs. The installed Budgets were measured with the old levers, so a third calibration run is due; its numbers will replace the tables above.

## The third calibration (2026-10-11)

**The run.** The owner ran it from a bundle of commit 255cc5c, with ADR 0171's levers, on the same machine and with the same defaults (`-Decks 20 -Tune 12 -Rounds 8 -Final 40 -Seed 1`). Every step was run anew, and the old run folder was not put back. It took 16 h 6 min, twice the second run's 8 h 16 min (the log's `all done in 10:04:34` times the final step alone; [ADR 0203](0203-the-third-calibrations-outsiders.md) explains the rest). The log and the outputs are kept in [docs/calibration/2026-10-11](../calibration/2026-10-11).

| Step | Games | Time | Pace |
|---|---|---|---|
| decks: the neutral Profile, 780 pairs × 20 | 15,600 | 1:40:06 | 2.60 a second |
| tune: 8 rounds, 12 a pair; later rounds only the moved Characters' pairs | 18,480 + 16,848 + 12,528 + 10,044 + 3,780 + 2,568 + 0 + 0 | 4:21:03 | 3–7 a second |
| final: the Characters, 1,540 pairs × 40 | 61,600 | 6:27:30 | 2.65 a second |
| final: the decks, 780 pairs × 40 | 31,200 | 3:37:03 | 2.40 a second |

**No game broke** (`failures 0` throughout).

**The tuning.** The Characters outside after each round:

| Round | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|
| Outside | 40 | 29 | 23 | 14 | 14 | 10 | 10 | 10 |

From round 6 on, all ten left outside sat at an end of the Ladder, so rounds 7 and 8 had nothing to move and played no games.

**The final** put the ratings on the bands' scale with a shift of 1355, and left twelve outside:

| Tier | In its band | Outside |
|---|---|---|
| T1 (800–1000) | simun-brambling 867, haddy-of-midcopse 907, willis 954, elihal 955, aldert-geert 980, stjepan 989 | jonas 1005, liam-de-coronata 1028, bernard-tulle 1059, dodger 1091 (all at the weakest rung) |
| T2 (1100–1300) | irina-renarde 1118, vaska 1131, eustace 1188, folan 1210, zyvik 1213, matilda-vermentino 1232, happen 1239, joachim-von-gratz 1243, uve-jabberjaw 1249, tobias-hoffman 1252, patrick-hazelnutt 1263, wham-a-wham 1265, niellen 1275, thirteen 1276, valgard 1278, fergus-graem 1279 | finneas 1306, otto-bamber 1561 (at the weakest rung) |
| T3 (1400–1600) | shakeslock 1417, grim 1420, jorulf 1423, filibert-fourfingers 1424, sjusta 1439, seherim 1441, mererid 1463, vetala 1469, barnabas-basil-foulty 1477, corinne-tilly 1484, albert-vegelbud 1489, aryan-la-valette 1499, adam-pangratt 1501, renuald-aep-matsen 1525, vimme-vivaldi 1533, salma 1555, patrick-de-weyze 1556 | cedric 1395 |
| T4 (1700–1900) | patricia-vegelbud 1720, josta 1731, velerad 1766, abigail 1846, cecil-burdon 1853 | hjort 1528, raymond-maarloeve 1545, count-tybalt 1625, longlocks 1634, chireadan 1682 (all at the strongest rung) |

**The decks** measure as before: 1215–2008, `nr-control` the weakest and `st-symbiosis` the strongest.

**What it showed: the Ladder's ends do not hold the decks.**

- **The weakest rung is stronger since ADR 0171**, because a random or worst action is never a pass. The T1s left above it play the strongest starters or a strong deck:
  - `ng-starter` (1591): liam-de-coronata and bernard-tulle;
  - `mo-thrive` (1453): dodger;
  - `sk-starter` (1406): jonas.

  The T1s inside the band play the weaker starters, `nr-starter` (1300), `st-starter` (1309) and `mo-starter` (1356), or sit higher up the Ladder. otto-bamber plays `st-symbiosis` (2008), far the strongest deck, and stays 261 points above T2 even at the weakest rung.
- **The strongest rung does not lift a weak deck into T4.** The T4s left below it play four of the five weakest decks of their Tier:
  - `nr-control` (1215, the weakest deck in the pool): raymond-maarloeve;
  - `sk-alchemy` (1370): hjort;
  - `mo-wildhunt` (1403): longlocks;
  - `ng-status` (1458): count-tybalt.

  The T4s inside the band play decks of 1440–1740. chireadan, on `st-harmony` (1756), misses by 18.
- **Two sit at a band's edge:** finneas (T2, 1306, rung 9) and cedric (T3, 1395, rung 25). A run on another seed may settle them as the tuner goes on.

**Installed** on 2026-10-11: the 46 changed Character files and `calibration.json`, into the roster's resources. They replace Budgets measured under the old levers, which no longer hold.
- `InstalledCalibrationTest` passes.
- `M10ExitTest.everyCharacterSitsInItsTiersBand` is disabled again, naming the twelve.
- Tests pinned to the old numbers follow the new ones:
  - zyvik's calibrated Elo is 1213, no longer 1231;
  - a loss to raymond-maarloeve, now 1545, costs a 900 one point;
  - `M12ExitTest`'s scenario 3 walks up to 40 seeds rather than 12, because the T1s on strong decks now often beat Irina before the semi-final. A seed whose rebuilt Lineup leaves out the card Irina took counts as not playing the scenario, since she stakes out of her Lineup (game-flow 4.3).

**Next.** [ADR 0203](0203-the-third-calibrations-outsiders.md): six Characters on other decks and two rungs above the top, then a fourth run.

## The fourth calibration (2026-10-12)

**The run.** The owner ran it from a bundle of commit b328376 (ADR 0203, with the uncommitted ADR 0204 text, which changes no code), on the same machine (16 cores, 64 GB, Windows 11), with the bundle's defaults (`-Decks 40 -Tune 12 -Rounds 8 -Final 40 -Seed 1`). Every step was run anew. It took 17 h 22 min (01:00 to 18:22), against ADR 0203's estimate of 11–13 hours. No game broke (`failures 0` throughout). The log and the outputs are kept in [docs/calibration/2026-10-12](../calibration/2026-10-12).

| Step | Games | Time | Pace |
|---|---|---|---|
| decks: the neutral Profile, 780 pairs × 40, played once (ADR 0175) | 31,200 | 2:23:50 | 3.61 a second |
| tune: 8 rounds, 12 a pair; later rounds only the moved Characters' pairs | 18,480 + 16,644 + 9,588 + 7,644 + 3,780 + 2,568 + 2,568 + 3,780 | 6:11:00 | 2.1–6.7 a second |
| final: the Characters, 1,540 pairs × 40 | 61,600 | 8:47:36 | 1.95 a second |

**Why it took longer than estimated.**
- **Ten Characters tuned to the two new rungs.** Ten think with 4,000 iterations: abigail and velerad at rung 28, and eight at rung 29 (depth 4). Four of those eight are T4s and four are T3s on weak decks (shakeslock, mererid, jorulf, cedric). Their games are the dearest, and the final played 1.95 games a second against the third run's 2.65.
- **All eight tuning rounds played.** The near-edge Characters kept stepping in and out of their bands, so rounds 7 and 8 had Characters to move. In the third run those two rounds played nothing.
- **The tail is gone (ADR 0174).** The final's last fifth took 17 minutes, faster than its average.

**The tuning.** The Characters outside after each round:

| Round | 1 | 2 | 3 | 4 | 5 | 6 | 7 | 8 |
|---|---|---|---|---|---|---|---|---|
| Outside | 38 | 22 | 18 | 10 | 8 | 8 | 11 | 10 |

**The final** put the ratings on the bands' scale with a shift of 1358. The log calls ten outside by their unrounded ratings. `calibration.json` keeps whole numbers, and by those aldert-geert (1000) and chireadan (1700) sit on their band's edge, so eight are outside:

| Tier | In its band | Outside |
|---|---|---|
| T1 (800–1000) | simun-brambling 864, bernard-tulle 935, elihal 965, willis 972, haddy-of-midcopse 977, dodger 983, jonas 985, stjepan 992, aldert-geert 1000 | liam-de-coronata 1031 (rung 3) |
| T2 (1100–1300) | vaska 1205, folan 1217, irina-renarde 1221, thirteen 1232, happen 1241, matilda-vermentino 1246, tobias-hoffman 1263, eustace 1264, wham-a-wham 1273, finneas 1273, uve-jabberjaw 1276, patrick-hazelnutt 1281, niellen 1282, valgard 1286, joachim-von-gratz 1299 | otto-bamber 1303 (rung 8), zyvik 1314 (rung 9), fergus-graem 1331 (rung 6) |
| T3 (1400–1600) | all eighteen, shakeslock 1402 to barnabas-basil-foulty 1571 | none |
| T4 (1700–1900) | chireadan 1700, velerad 1717, hjort 1755, raymond-maarloeve 1777, cecil-burdon 1781, abigail 1782 | longlocks 1576, count-tybalt 1620, josta 1643, patricia-vegelbud 1678 (all at the strongest rung) |

**The decks** measure 1175–2019, `nr-control` the weakest and `st-symbiosis` the strongest. They are now played once, at 40 games a pair. Only `nr-control` moved by more than 40 points (1215 to 1175).

**What it showed.**

- **ADR 0203's deck moves worked.** Five of the six moved Characters are in their bands:
  - raymond-maarloeve 1545 → 1777;
  - hjort 1528 → 1755;
  - bernard-tulle 1059 → 935;
  - dodger 1091 → 983;
  - chireadan 1682 → 1700.

  otto-bamber came down from 1561 to 1303, 3 points over his band, and he is no longer at a Ladder end.
- **The two new rungs bought about +45–65, not the +110 the Ladder guessed.** Three T3s climbed from rung 27 to rung 29 during the tuning, each against roughly the same field:
  - jorulf 1365 → 1411;
  - mererid 1380 → 1429;
  - cedric 1400 → 1465.

  Four T4s on weak decks are still below their band at rung 29:
  - longlocks, on `mo-wildhunt` (1411);
  - count-tybalt, on `ng-status` (1452);
  - josta, on `sk-graveyard` (1487);
  - patricia-vegelbud, on `ng-assimilate` (1427).

  josta and patricia-vegelbud were inside in the third run (1731, 1720). They fell out because raymond-maarloeve and hjort, now on strong decks, made the T4s' field stronger. The T4s inside play decks of 1510–2019.
- **The other four outsiders are measurement drift, not the Ladder.** liam-de-coronata, otto-bamber, zyvik and fergus-graem sit inside the Ladder, within 31 points of their band. The tuner stops moving a Character once its 12-games-a-pair rating is anywhere inside the band. The final then measures it again on another seed at 40 a pair, and lands on average 8 lower, with a spread of 21 (from −50 to +47 across the 56). A Character the tuning left within about 40 points of an edge can therefore end up outside it.

**Installed** on 2026-10-18: the 53 changed Character files and `calibration.json`, into the roster's resources.
- `InstalledCalibrationTest` passes.
- `M10ExitTest.everyCharacterSitsInItsTiersBand` stays disabled, now naming the eight.
- Tests pinned to the old numbers follow the new ones:
  - zyvik's calibrated Elo is 1314, no longer 1213, so a win against him lifts a 900 to 929 rather than 927;
  - Blue Stripes (`nr-commandos`) measures 1751, no longer 1744;
  - `M12ExitTest`'s `SCENARIO_3_FROM` moves to 13,858,155, the first candidate that plays scenario 3 now. ADR 0203's start no longer seeds the Cup the scenario needs.
- The new card ratings change two tests:
  - The Deck builder's suggestions change. Its greedy pass now leaves the Monsters and Scoia'tael starter leaders 16 provisions short of their limit, not 9 (`StartingAllowanceTest`).
  - The `nr-siege` deck it builds holds two copies of its first card, so `CardCollectionTest` now doubles a card other than the one it replaces.

**Next.** [ADR 0206](0206-the-fourth-calibrations-outsiders.md): the tuning aims 40 points inside each band, two rungs between the plain search and two turns ahead, and four T4s on stronger decks; then a fifth run.

## Remaining

None in this slice. Slice 5 follows: the calibrated Elos in the Rating, the roll and the deck picker. Rebalancing the decks (1215–2008) stays the owner's choice, with `bench` on their machine.

## Consequences

- The weaker Tiers are weak by playing random and, at the bottom, deliberately bad moves, not by thinking less: noise and iterations do not spread the strengths enough. A T1 Character will make visibly poor moves.
- The difficulty of ADR 0106 scales iterations only (game-flow 2.3); on Characters whose weakness is slip or blunder it changes little. To be looked at in slice 5 or with the owner.
- The T4s think with far fewer iterations than game-flow's 15,000 (at most 1,500 at depth 3 on the ladder), answering faster in the game.
