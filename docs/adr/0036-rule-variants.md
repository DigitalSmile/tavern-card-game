# ADR 0036 — Rule variants for the weakly sourced client rules (D10–D18)

Status: Accepted (M2, 2026-10-05)

## Context

The client research of 2026-10-05 ([rules.md](../rules.md#client-research-sweep-of-2026-10-05))
found 18 places where the engine differs from what is known about the client. ADR 0035 adopted the
nine with official evidence (D1–D9). The other nine rest on weaker evidence:

| # | Evidence | Suggested client behaviour |
|---|---|---|
| D10 | community (Steam 2024; a 2020 thread disagrees) | A passed player still gets automatic turns while the opponent plays: turn start and turn end, no actions. None after the second pass |
| D11 | community (Steam 2020–21) | No pass after the leader ability or another action this turn |
| D12 | community (Steam 2020) | Reactions wait until the whole triggering ability has resolved |
| D13 | fan site | Each Shupe form offers 3 of its 5 abilities at random |
| D14 | beta rule (2016–17) | Single-target "highest/lowest" ties are broken at random |
| D15 | inference | Bleeding and Vitality are statuses everywhere |
| D16 | none (the research brief assumed it) | Halves round up |
| D17 | indirect (patch 10.9, Veteran) | Lock doesn't stop round-transition abilities |
| D18 | official (patch 10.11), Spotter only | Looking at deck units respects Immunity |

The research recommended keeping each one behind a switch until it is checked in the client. D18
has an official source, but it names one card, and the engine has no "Immunity in the deck" until a
card is on the board. So it gets a switch too.

## Decision

1. **`ruleset.RuleVariant`**, an enum with one constant per item:
   - `PASSED_PLAYER_TURNS`
   - `NO_PASS_AFTER_ACTION`
   - `REACTIONS_AFTER_ABILITY`
   - `SHUPE_THREE_OF_FIVE`
   - `RANDOM_TIES`
   - `BLEEDING_AND_VITALITY_ARE_STATUSES`
   - `HALVES_ROUND_UP`
   - `LOCKED_ROUND_END`
   - `IMMUNITY_IN_DECK`

   `RuleSet` gains a last component `Set<RuleVariant> variants` (an immutable copy) with `has(variant)` and `with(variants…)`. The old 17-argument constructor stays and means "no variants". `RuleSet.STANDARD` has none, so the standard rules and every reference batch are unchanged. `RuleVariant.parseList` reads `none`, `all` or labels such as `random-ties,halves-round-up`.
2. **D10 (`Engine.beginTurn`, `settle`).** With the variant, the turn of a passed player still starts: the turn counter, cooldown ticks, `TURN_STARTED` reactions, row effects and "at the start of your turn" abilities all run. `settle` then ends it at once, with the full turn end (Timers, `TURN_ENDED`, Vitality/Bleeding, Patience, end abilities). Choices those abilities ask for work as usual. When the second player passes, the round ends without another turn.
3. **D11 (`check`, `legalActions`).** With the variant, `Pass` is illegal once an Order or the leader ability was used this turn (`GameState.orderUsed`), as long as a hand card can be played. If none can, the pass stays legal, so the player is never stuck.
4. **D12 (`Engine.enqueue`).** With the variant, an effect that runs a card's ability closes its products with an `AbilityEnd` marker. Those effects are `Fire`, `React`, `ReactInZone`, `GraceReached`, `Continue` and a choice's answer. The marker is a no-op effect. The reactions (and Graces) caused by any effect go right behind the first marker in the queue (`ResolutionQueue.insertAfter`), that is behind the innermost ability still resolving, instead of in front of the rest of it. Deathwishes and Deathblows are part of the killing effect, not reactions, and keep their order (the evidence names Berserk-style reactions only). `TARGETED` reactions still come before the answer they react to.
5. **D13 (Shupe's adventures).** With the variant, the adventure's question is a `Create` of exactly 3 random offers among its 5 Shupe units (`ctx.create(step, offers)`, which ignores `createOffers`). Shupe's Day Off still offers all three adventures.
6. **D14 (`Board.pickTied`, `highestOne`, `lowestOne`).** Every single-target pick among tied highest- or lowest-power units goes through `pickTied`. That covers Frost and Fog, Curse of Corruption, Count Caldwell, Alzur's Double-Cross, Marching Orders, Francis Bedlam, Lubberkin, Shilard, the infusions and `Targets.highestEnemy` users. Warritt's cost ties go through it as well. Without the variant the first tied unit is picked and the PRNG is not touched. With it, the match PCG32 picks, but only when there is a real tie. Effects on *all* highest units are unchanged. Beauclair's "is there an enemy" check no longer calls the pick.
7. **D15 (`cards.script.common.Statuses`).** `count`, `any` and `bleedingOrVitality` add Bleeding/Vitality (one signed counter, one status) under the variant. Tesham Mutna Sword, Admiral Rompally, The Catriona, Vincent Van Moorlehem, Alba Spearman and Philippe Van Moorlehem (Doomed, Lock or Poison by count) use them. With the variant, Guillaume's Order also moves Bleeding/Vitality. Cards that already count them stay as they are: Imposter, Deithwen Arbalest, Redanian Secret Service and the Nilfgaard leader.
8. **D16 (`Abilities.half`).** Rounds down, or up with the variant. Used by Triss: Meteor Shower and Guillaume de Launfal.
9. **D17 (`queueRoundEnd`).** With the variant, Locked board cards run their "at the end of the round" abilities too.
10. **D18 (`Targets.respectingImmunity`).** With the variant, Spotter's two looks at deck units drop cards whose script has a printed Immunity.
11. **Tools.** `:sim:batch` takes a sixth argument (`all` or a list), and the console takes `--variants`. Replays don't store the ruleset (format version 1), so a replay recorded with variants must be run with the same `RuleSet`.

## Consequences

- Tests:
  - `RuleVariantMechanicsTest` (rules) checks D10, D11, D12, D14 and D17, each with the variant off and on.
  - `RuleSetTest` checks the variant set and the label parsing.
  - `RuleVariantCardsTest` (cards) checks D15, D16 and D18, and `ShupeCardsTest` checks D13.
  - 1,302 tests in all.
- With every variant off, the reference batches are unchanged (scripted 5,549 / 4,205 / 246, progress 6,091 / 3,634 / 275, last-cards 4,625 / 5,168 / 207, seed 1).
- With every variant on, all 15 deck sets ran 10,000 random matches each with 0 failures. Tier 1 batches also had 0 failures: starter and last-cards mirrors (300 each) and progress tier 1 vs. random (300).
- Once a variant is confirmed in the client, it becomes the rule: the constant goes and its branch stays. Once it is refuted, the constant and its branch both go. Each needs an ADR.
