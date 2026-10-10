# ADR 0148 — The tuner's brackets, and more rounds after a finished tuning

Status: Accepted (2026-10-10). A follow-up to M10 slice 4, the calibration ([ADR 0107](0107-m10-slice-4-calibration.md)), after its first run on the owner's machine.

## Context

The first calibration (2026-10-09, 16 cores, 5 h 22 min) tuned 54 of the 56 Characters into their bands in eight rounds. The final round-robin left two outside:

- **otto-bamber** (T2, band 1100–1300) at 1416. His rungs round by round were 2, 10, 6, 8, 5, 8, 5, 8. Rung 6 measured 1079, just below the band, and rung 8 about 1450, above it. Rung 7 was never tried. `Tuner.next` steps each Character from its last measurement alone (`Ladder.toward`, by the Ladder's estimated Elos), so from rung 8 it went back to 5 and from 5 to 8. His deck, `st-symbiosis`, is the strongest in the pool (2008, 93% against the neutral Profile). On it a Character who plays every move at random (rung 8) is already a T3, and the Ladder's estimates, measured on average decks, overstate the steps for him.
- **vetala** (T3, band 1400–1600) at 1398, two points below the band. That is noise for 40 games a pair; another round moves her one rung up.

A tuning ends after its rounds (the runner marks it done) and its checkpoint keeps only its last round. To go on, one had to delete `tune.done` and the final's output and run `resume` with a larger round count by hand.

## Decision

1. **Brackets** (`sim.calibrate.Brackets`). The tuning remembers, for each Character, the highest rung that left it below its band and the lowest that left it above, each with how far out it was. `Tuner.next(step, brackets)` keeps a Character's next rung strictly between the two, as near the Ladder's proposal as it can. When no rung is left between, the Character stays on whichever of the two lay nearer its band. At the Ladder's ends it stays at the bottom when even rung 0 is too strong, and at the top when even the top is too weak. Rungs are taken to grow stronger upwards, as the Ladder orders them. `Tuner.tune` records every round, and the checkpoint's round when it resumes. otto-bamber's next steps are now 7 after 6 and 8, never 5 again.
2. **`-From more`** (`--from more`) in both runners. It deletes `tune.done` and the final's output, keeps `tune.json` and its checkpoint, and goes on tuning from the checkpoint for `-Rounds` more rounds, then plays the final and installs again. Behind it, `tune … more` in `CalibrationMain` plays up to the checkpoint's round plus `rounds` (`resume` stops at `rounds`).
3. A resumed tuning knows only the checkpoint's round, so its brackets fill again as it plays. From round 8, otto-bamber goes to rung 5 once more (the step from 8 alone), and then to 7. Six more rounds leave room for that and for the Characters near their bands' edges. The checkpoint's format is unchanged, so the owner's checkpoint of 2026-10-09 can be continued.

## Consequences

- The owner's next run: put back the `run` folder of 2026-10-09 in the bundle made from this commit, then `calibrate.cmd -From more -Rounds 6`. (The owner ran every step anew instead, on 2026-10-10. The brackets took otto-bamber through rungs 2, 10, 6 and 8 to 7, and all 56 Characters ended in their bands after five rounds: [ADR 0107](0107-m10-slice-4-calibration.md#the-second-calibration-2026-10-10).) That is the tuning's rounds for the moved Characters' pairs only, then the final round-robins (about 2 h of Characters and 3 h 20 min of decks on 16 cores), then the install.
- The games the checkpoint keeps were played before the fix of [ADR 0147](0147-the-calibrations-broken-games.md). It changes only games where Deithwen Arbalest met Sigvald, which broke and were left out anyway, so they stand.
- Tests: `BracketsTest` (otto-bamber's rounds narrowed to rung 7, proposals between the brackets kept, the nearer of two adjacent rungs, the Ladder's ends, each Character on its own), `TunerTest.aStepStaysWithinTheRungsTheRoundsHaveBracketed`, `CalibrationMainTest.moreGoesOnPastAFinishedTuningWhereResumeStopsAtItsRounds`.
- `st-symbiosis` stays as it is. At 2008 it is far the strongest deck, and rebalancing it is the owner's choice with `bench` on their machine.
