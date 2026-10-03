# ADR 0004 — Rules core: resolution queue, PCG32, mutable state with copy, event list, replay format

Status: Accepted (M1, 2026-10-03)

## Context

The rules core (`:rules`, plan sections 4.1 and 10) has to serve four consumers with conflicting needs:

- the **view** (3D board, console) wants a precise, ordered description of what happened so it can animate it, and must never block the rules while a clip plays;
- the **AI** (Tier 1 lookahead, Tier 2 MCTS) needs to apply thousands of actions per second on copies of the state;
- **save/resume and replay** need a match to be reproducible bit for bit from a small record;
- **card scripts** (M2) will produce effects that trigger other effects and sometimes stop to ask a player for a choice (targeted Deploy, plan section 4.3).

M1 implements only vanilla units, but the structures chosen now constrain M2, so they were decided up front.

## Decision

1. **Resolution queue instead of the Java call stack.** Effects are data (`resolution.QueuedEffect`), pushed to an explicit FIFO (`resolution.ResolutionQueue`) held in `GameState`. An effect that needs input will set `GameState.pendingChoice` and return; the next legal action is then only `Choose`. No rule ever waits on a Java stack frame, so a state is copyable, hashable and serializable at every action boundary. In M1 the queue and pending choice exist but stay empty; the invariant checker enforces "queue empty at an action boundary unless a choice is pending".

2. **Own PRNG: PCG32** (`random.Pcg32`, PCG-XSH-RR 64/32, reference-vector tested). All rule randomness — coin flip, deck shuffles, mulligan reinsertion — draws from one generator stored in the state. Its whole state is two `long`s, so it is copied with the game state and hashed into it. `java.util.Random` was rejected: its algorithm is weak, it cannot be cloned cheaply and its state is not part of our data. Agents use their own PCG32 instances, never the match generator.

3. **Mutable state with an explicit deep `copy()`.** `state.GameState` stores card instances column-wise (definition, owner, power, armor, side, zone per instance id in parallel arrays) and zones as int lists of instance ids. `Engine.apply` mutates in place; AI search copies first. Copying is a handful of array clones (no object graph), cheaper than persistent/immutable structures and far simpler. `GameState.hash()` is a 64-bit FNV-1a (`hash.Fnv1a64`) over every field in a fixed order; it never depends on identity hash codes, `Object.hashCode` or map iteration order, so it is stable across runs and JVMs. Low-level mutators are public (no rule checks) so given/when/then tests can build exact situations.

4. **Actions in, events out.** `Engine.legalActions(state)` and `Engine.apply(state, action) → List<Event>` are the only rule entry points; human input and agents use the same sealed `action.Action` hierarchy. Illegal actions throw `IllegalActionException` and leave the state untouched. Rules resolve instantly — including automatic follow-ups such as auto-pass, round end and the next round's draws — and the returned fine-grained sealed `event.Event` records (with hidden information included; hiding is the view's job) are the only thing a view consumes.

5. **Replay = seed + both decks (card ids) + action list,** stored as a line-based text format (`replay.ReplayFormat`, version 1, `#` comments, a closing `end` line to detect truncation). `ReplayRunner` re-applies a replay and returns the final state hash; a golden replay with a fixed hash runs in every build, and the `:sim` batch runner round-trips every fuzzed match through the text format.

## Consequences

- Determinism is a hard rule for every future change: no `HashMap` iteration in rule logic, no wall clock, no randomness outside the match PCG32. Any change to rules, PRNG use or state layout changes the golden hash; it must be updated deliberately (`ReplayRunnerTest.GOLDEN_HASH`).
- The replay format does not store the ruleset; version 1 replays assume `RuleSet.STANDARD`. A ruleset change needs a format version bump (or a `rules` line).
- Replays store card ids, so they need a `CardCatalog` with identical definitions; changing a card's stats invalidates old replays of matches that used it.
- Effects must be immutable records with a stable hash so the queue copies shallowly and hashes deterministically.
- Public low-level mutators make it possible to build invalid states; the invariant checker (`invariant.InvariantChecker`) catches them in tests and in the batch runner.
- The engine is an instance (stateless in M1) so that M2 can inject a card script registry without changing call sites.
- Events carry hidden information; any network or log output in the future must filter per viewer, as the console narrator already does.
