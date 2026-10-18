# ADR 0230 — Refactoring phase 8: the card files by set, and the target builders

Status: Accepted (2026-10-18). Phase 8 of [ADR 0204](0204-global-refactoring-plan.md), the last, after [ADR 0229](0229-refactoring-phase-7-the-record-codec-protocol-7-and-the-run-file.md). Amends [ADR 0215](0215-refactoring-phase-5d-rules-and-cards-shared-logic.md): the order of `ScriptSources` is the order of the files by set, pinned by a test.

## Context

The Neutral, Northern Realms and Nilfgaard scripts were filed by the batch that scripted them: `*Cards`, `*KeywordCards`, `*StandardCards`, `*UtilityCards`, `*ProgressCards` and `*InfusedCards`. The later factions are filed by card set. ADR 0204 also counted 254 copies of `deploy(ctx -> ctx.choose(1)).choice(1, …)` and 149 for an Order.

Behaviour must not change.

## Decision

### The files by set

The 323 cards of the 18 batch classes moved to one class per faction and set, as the later factions are filed:

- **The set** is the dump's. `Unmillable` cards go to the base set.
- **Leaders** go to the `*LeaderCards` classes. The neutral stratagems join `NeutralLeaderCards`; a faction's stratagems go to its Merchants of Ofir class, as Monsters' do.
- **Tokens** go with the card that makes them.
- **New classes:** `NorthernRealmsMerchantsOfOfirCards` and `NilfgaardMerchantsOfOfirCards`. The script classes go from 94 to 78.
- **The code moved verbatim:** the per-card comments with their rules notes, and the helpers.
- **The tests went with their cards:** the 27 batch test classes became the tests of the card's new class, so each test class tests one script class.

The registry's order of cards could not be kept. The old order interleaved one set's cards across the batch classes, so no order of the classes by set gives it back. Nothing that decides play reads that order:

- **Create offers and random pools** come from `CardPool.creatable()`, which is in card-id order.
- **`ScriptTable`** finds a script by its card id.
- **The reaction zones** are a set.

Only the order of the tools' `--pool scripted` reports follows it. The same 1,191 cards have the same scripts, as a fingerprint of each script before and after showed. `ScriptSourcesTest` pins the new order.

### The target builders

`CardScript.Builder` gains:

- `deployTarget(targets, chosen)`;
- `orderTarget(spec, targets, chosen)`;
- `orderTarget(spec, availability, targets, chosen)`.

They expand to the ability that asks question 1 and its choice. 391 sites use them: 247 Deploys and 144 Orders, in every faction. Five sites, where another ability of the card asks question 1 too, and the `choose(1)` calls that are not next to their choice, stay as they were.

### `Action.Choose` keeps its list

ADR 0204 proposed that `Action.Choose` hold one index. It stays a list:

- its users are in ai, host, app, sim and tournament;
- its `hashCode` would change, and sets of actions exist;
- `ReplayFormat` would have to refuse at parse time what the engine refuses at apply time, which `net`'s seat play relies on.

## Consequences

- **The check:** the digest of ADR 0222 again played 40 random matches per deck set (23 sets), under the standard rules and every variant: 171,425 actions. All 46 digests were the same after the builders and after the move. `ReplayRunnerTest` and the batch replays pass.
- **Tests:**
  - cards 1,336 → 1,337, with the order's pin;
  - rules 445 → 448, `CardScriptTest`'s target builders.
- **New scripts:** a new card goes into its faction's class for its set, and is listed through `ScriptSources`.
- **Phase 8 ends the refactoring of ADR 0204.**
