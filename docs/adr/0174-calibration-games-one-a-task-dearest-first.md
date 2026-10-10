# ADR 0174 — The calibration's games, one a task, the dearest first

Status: Accepted (2026-10-10). Changes how [`RoundRobin`](0107-m10-slice-4-calibration.md) runs its games; the results stay the same.

## Context

A full calibration run (ADR 0107) takes 8¼ hours on a Ryzen 7 5800X (8 cores, 16 threads). The logs of 2026-10-09 and 2026-10-10 (`docs/calibration/`) show that much of that time is spent waiting for the last few games of a round-robin:

| Round-robin (2026-10-10) | 95 % of the games after | All of them after |
|---|---|---|
| final, Characters, 61,600 games | 1:15:03 | 2:13:31 |
| tune, round 1, 18,480 games | about 0:14 | 0:22:53 |
| tune, round 2, 13,260 games | 0:12:09 | 0:21:34 |

The last 5% of the final Characters round-robin took 58 minutes, about 15 games a minute against the usual 500.

`RoundRobin.run` played its games with `IntStream.range(0, total).parallel()`. A parallel stream cuts the range into about four chunks per thread (about 960 games each for 61,600) and plays a chunk on one thread from start to end. Neighbouring indexes are the same pair, so a chunk is a long run of one or two pairs. Late in the run, one thread can still have hundreds of games between strong Characters (`i1500,d3` on top of the Ladder) in its chunk, while the others have nothing left to take.

## Decision

1. **`GameScheduler`** (new package `sim.calibrate.schedule`) runs the games on a fixed pool of platform threads, one per core. Each free thread takes the next single game from a shared counter. A thread is never left holding a chunk of games that the others could play.
2. **The dearest games first.** `GameCost.of(Budget)` estimates a player's cost as iterations × depth, with depth capped at 4 for `ROUND`. Slips and blunders don't lower the cost because every decision is still searched (ADR 0171). Each `Contestant` carries its cost: the Character's Budget in `measure` and the Tuner, the neutral Profile's Budget for decks, probes and benches. A game costs the sum of its two players' costs. The scheduler plays the dearest games first, so the cheap ones fill the end of the run. A `Contestant` made without a cost (tests, random agents) costs `GameCost.UNKNOWN`.
3. **The results do not change.** Each game's seed still comes from its index, each result is stored at its index, and the tally is summed in index order, as before. A round-robin is still a function of its arguments, whatever the thread count or the costs. A broken game is still left out and reported (ADR 0147). A game that throws outside `play`'s own catch stops the run, and the exception is rethrown.

## Consequences

- The tails should mostly disappear, saving about an hour on the final Characters round-robin and 5–10 minutes on each large tuning round: from 8¼ hours to about 7. The 40-game deck round-robins had small tails and change little. The remaining time is ADR 0175's and ADR 0176's subject.
- The progress lines are unchanged. Because the dear games run first, the "about … to go" estimate starts high and drops over the run.
- `BatchRunner` (the fuzzing batch) keeps its parallel stream: its games all cost about the same.
- Tests: `GameSchedulerTest` (dearest first and ties by index, one thread runs in that order, results by index for 1, 3 and 16 threads, each job once on at most its threads, a failure stops the run and is rethrown, no jobs), `GameCostTest`, `RoundRobinTest.theThreadsAndTheCostsDoNotChangeTheTally`. A probe run before and after the change gave the same score: 0.563 in 8 games, seed 1.
