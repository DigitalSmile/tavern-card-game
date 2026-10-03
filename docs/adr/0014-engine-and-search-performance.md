# ADR 0014: Engine and search performance: script table, allocation-free board loops, search key

Status: Accepted (M2, 2026-10-03). STATUS "Next" item 1 (AI performance).

## Context

The tier 1 mirror on the starter decks took 116 ms per match (1,000 matches in 116.5 s on 8 cores), the slowest batch in the project. Every batch run, and later M3's AI turn time, pays for it.

A JFR profile of 300 such matches (`-PbatchJvmArgs`, below) gave this split of 11,494 samples:

| Where | Share | Why |
|---|---|---|
| `EffectResolver.graces` (inclusive) | 41% | runs after **every** resolved effect; built a boxed `Board.cards` list and looked up each board card's script |
| `ScriptRegistry.find` → `LinkedHashMap.get` | 22% | `Integer` boxing and hashing per lookup, about 30 call sites |
| `GameState.hash` | 12% | byte-wise FNV-1a over ~900 values, called twice per search node |
| `GameState` copy | 6% | per search node |

## Decision

Pure speed-ups first: **the AI must play exactly the same matches**. Every step was checked with the same batch (`1000 1 starter lookahead lookahead`): 543 / 435 / 22, 115,071 actions, every time.

1. **`ScriptTable`** (`rules.script`). The engine indexes `CardScripts` once, into a read-only table keyed by the primitive card id. Card ids span about 100,000 (112103–203262), so the table is normally a dense array indexed by `cardId - base`. Ids spread wider than 2^18 fall back to open addressing with linear probing (only tests do that). `find` hands out one cached `Optional` per card, so the 30 existing `script(...)` call sites allocate nothing. Per card the table also stores a trigger bit mask and a board-reaction bit mask: `has(cardId, Trigger)` and `reactsTo(cardId, Reaction)` answer without touching the script. The table is immutable after construction, so one engine serves parallel matches without locks.
2. **`CardScripts` is enumerable.** `byCardId()` replaces the single-method lambda form: the table must see every script up front, and lazy caching would need synchronisation. The only implementations were `NONE`, `CardScripts.of` and `ScriptRegistry`.
3. **Allocation-free board loops** in the paths that run after every effect: `graces`, `listen`, `queueTurnStart`, `turnEnd` and `Evaluator.engine` walk `zoneSize`/`cardAt` instead of building `List<Integer>`s. They skip cards without Graces or the reaction from the mask, before the Lock check. Iteration order is unchanged, so the events and effects come out in the same order.
4. **One key per search node.** `TurnSearch.explore` computed `state.hash()` twice (lookup, store); now once.
5. **`GameState.searchKey()`** for the transposition table. It hashes the same field walk as `hash()`, through the new `Hash64` interface (sealed: `Fnv1a64`, `WordHash64`). `WordHash64` mixes each value with its position on its own and sums the terms, so multiplications don't wait for each other, then applies a SplitMix64 finalizer. It is not stable across versions and is never stored. `hash()` stays FNV-1a: replays and golden tests depend on it.
6. **Bulk hashing.** The per-instance data is fed array by array (`putInts`, `putBytes`, `putBooleans`) instead of card by card, so each sink loops with its state in local variables. This changes the stable hash's **value** (same data, new order). The golden constant in `ReplayRunnerTest` was updated; the replayed match is unchanged. `ResolutionQueue` is `Iterable`, so hashing no longer copies the queue.
7. **Profiling hook.** `./gradlew :sim:batch -PbatchJvmArgs='-XX:StartFlightRecording=filename=/tmp/batch.jfr,settings=profile' --args='300 1 starter lookahead lookahead'`.

## Results

1,000 matches, `starter`, tier 1 mirror, seed 1, 8 cores, results identical at every step:

| Step | Time | Per match |
|---|---|---|
| Before | 116.5 s | 116 ms |
| Script table (open addressing), board loops, one hash per node | 65.9 s | 66 ms |
| Dense script table | 61.1 s | 61 ms |
| Trigger and reaction masks | 60.6 s | 61 ms |
| `searchKey` + bulk hashing | 59.0 s | 59 ms |

`hash()` went from 3.8 µs to 2.8 µs per call on a starter-deck state, and `searchKey()` takes 1.1 µs. Other batches, results unchanged: scripted tier 1 mirror 10,000 162.4 s → 107.0 s (6,097 / 3,604 / 299 both). Scripted random 10,000 gives the recorded 5,549 / 4,205 / 246.

## Rejected or deferred

- **A time cap on the turn search.** Batches promise that a summary depends only on its arguments, and a wall-clock cap breaks that. The action budget (1,500) stays the only cap.
- **Reusing transpositions across decisions** (measured over 100 starter mirror matches): follow-up decisions within a turn make up 6,169 of 9,427 searches and 47% of all nodes, so reuse has real potential. But each decision samples hidden information afresh, so keys never match between searches. Reuse needs one sample per turn, which changes how the AI plays. It is handled separately (ADR 0015 if adopted), not in this pure speed-up.
- **Skipping `graces` unless an event could unlock one** (power gain, board entry, Lock lost). This would be cheaper still, but correctness would depend on every state change emitting an event. The mask check made the scan cheap enough.
