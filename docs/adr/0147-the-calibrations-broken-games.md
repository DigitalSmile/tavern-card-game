# ADR 0147 — The calibration's broken games: Deithwen Arbalest's endless reactions

Status: Accepted (2026-10-10). Found in the first calibration's outputs ([ADR 0107](0107-m10-slice-4-calibration.md)).

## Context

`RoundRobin` counts a game as broken when the engine throws or the game has no result after 10,000 actions. It leaves the game out of the tally and keeps only a count. The first calibration counted 43 broken games of 15,600 in the decks' round-robin, 19 in the tuning and 58 of 61,600 in the Characters' final. Nothing said which games broke, or why.

## Decision

1. **Found by fuzzing.** A throwaway harness played every ordered pair of the pool's 40 decks with random agents on the Match Host, invariants checked after every action. 93,600 games gave 4 failures, all of one kind, all `ng-status` against `sk-selfwound`: "more than 100000 effects in one action".
2. **The cause.** Deithwen Arbalest (`ng-status`): "Whenever an enemy unit gains a status during your turn, damage it by 1. Counter: 6". Sigvald (`sk-selfwound`) bleeds instead of taking damage from other cards' abilities, and more Bleeding counts as a status gained. The script queued the damage first and the Counter's change after it. Effects resolve depth-first, so Sigvald's new Bleeding woke Deithwen again before the Counter had moved: it never reached 6. Menagerie Keeper's 2 damage on Sigvald was enough to start it.
3. **The fix.** Deithwen spends its Counter before it hits. `NilfgaardProgressCardsTest.deithwenStopsAtItsCounterOnAUnitWhoseDamageIsAStatus` plays the Keeper on Sigvald beside Deithwen: six hits, Sigvald's power unchanged, Bleeding 8. With the old order the test fails with the engine's "more than 100000 effects".
4. **The same pattern elsewhere.** Every reaction that checks a Counter and spends it after an effect was read: Whisperer of Dol Blathanna (it spawns a fresh copy, which keeps its own Counter) and Alzur (it spawns a unit, which never sets off its Spell reaction). Neither can set itself off again, so both stay as they are.
5. **Broken games are told.** `progress.BrokenGame` (both seats, the seed, the cause: the exception and the first three frames of the game's code, or the action cap) goes to `Progress.broken`. `ConsoleProgress` writes it as a `broken:` line, so the owner's log shows each one, and the seats and seed replay it.

## Checks after the fix

- Random agents: 468,000 games (300 for each ordered pair of decks), 0 broken.
- Lookahead agents: 3,120 games (2 for each ordered pair), 0 broken.
- The search agents of the calibration's decks step, the neutral Profile at its Budget (800 iterations, depth 2): 1,560 games (2 for each pair of decks), 0 broken. At the first run's rate (43 in 15,600) about 4 were to be expected, and none would turn up by chance about once in 70 runs.

## Consequences

- The search agents broke games far more often than random play (43 in 15,600 against 4 in 93,600). Each of their decisions plays hundreds of simulated continuations, and one that reached the loop threw out of the agent's own choice. A rare loop anywhere in reach broke a real game.
- The calibration's numbers stand. The broken games were left out, and the new order changes only chains in which one of Deithwen's hits sets off another status gain on an enemy before the Counter moved: in the pool, Sigvald's Bleeding. The owner's next run ([ADR 0148](0148-the-tuners-brackets-and-more-rounds.md)) plays with the fix and logs any broken game.
