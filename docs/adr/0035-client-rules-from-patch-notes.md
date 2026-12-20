# ADR 0035 — Client rules from patch notes (D1–D9)

Status: Accepted (M2, 2026-10-05)

## Context

The client research of 2026-10-05 ([rules.md, "Client research"](../rules.md#client-research-sweep-of-2026-10-05))
checked the open "to verify" items against CDPR patch notes (9.3–11.10), current tooltips (the card database,
client 14.x), the glossary and Steam threads. It found 18 places where the engine differs from the
evidence. Official sources (patch notes or current card text) back nine of them, D1–D9:

| # | Evidence | The client | The engine before |
|---|---|---|---|
| D1 | patch 10.5 | Timers trigger before all other end-of-turn effects, so a unit a Timer Summons (Portal, Megascope) gets its own turn end | Each unit in board order: Vitality/Bleeding, Timer, ability; the unit list was fixed before any Timer fired |
| D2 | Patience tooltip | Patience grows "if the Order was not used" this turn | It grew while the Order had a charge left |
| D3 | Leticia's tooltip, patch 9.6 | Her extra Patience applies at the end of the turn; her reset Order doesn't raise her own | Applied at once, to allies whose Order was unused then |
| D4 | patch 10.8, Grace (10.7) | No `Order (Grace n)` before the Grace is met; Grace triggers "the first time" | The Order was usable while the power was n or more |
| D5 | patch 10.8 | Stockpile doesn't reduce a Locked unit's Cooldown | Cooldown reductions ignored Lock |
| D6 | patch 10.8 | Replay (Teleportation) banishes a Doomed unit; a Purified token is not | A Doomed unit went back to the hand |
| D7 | patches 10.8, 10.12 | Cards that Scenarios, Locations and units Spawn onto the play stack no longer jump to the top | `createAndPlay` resolved before the rest of the ability |
| D8 | patch 11.1 | Vandergrift's Blade doesn't destroy itself without boosting if the played unit was killed after being played | It destroyed itself anyway |
| D9 | Ciri's text (Homecoming, the card database 112101) | "When you lose a round, move self back to your hand", from the battlefield | From the graveyard at the start of the next round, even if destroyed earlier |

D10–D18 rest on community posts, a beta rule or inference. They stay as they are until the client is
checked.

## Decision

1. **Timers first (D1).** `EffectResolver.queueTurnEnd` now queues two effects:
   - `TurnEndTimers(player)` counts down the Timers of the player's board units that are not Locked, in board order, and fires those that reach 0.
   - `TurnEndUnits(player)` runs once those have resolved. It queues the `TURN_ENDED` reactions, then `TurnEnd` for every unit on the board *at that moment*, then the leader ability's turn end.

   `TurnEnd` no longer touches the Timer. The `TURN_ENDED` reactions moved from `Engine.endTurn` into `TurnEndUnits`, after the Timers, because the patch puts Timers before *all* end-of-turn effects.
2. **Patience per turn (D2).** A Patience unit grows at the end of its controller's turn if its Order was not used this turn (`GameState.orderUsedThisTurn`), is not Locked and meets its condition. A spent single-use Order still grows. A Cooldown Order used this turn does not. This replaces ADR 0018 decision 3's "a charge left".
3. **Turn-scoped Patience growth (D3).** `GameState.patienceGrowth(side)` is cleared when a turn starts and hashed only when set. Effect `SetPatienceGrowth` (`ctx.setPatienceGrowth(n)`) sets it, and the larger value wins. Patience then grows by that value instead of 1. Leticia's Order sets `1 + her Patience`. She used her Order, so she doesn't grow herself, which matches 9.6. Units played later in the turn grow too.
4. **Grace-gated Orders (D4).** `CardScript.Builder.graceOrder(n, spec, ability)` registers a Grace n with no ability, and the Order is available once that Grace's mark is set. The mark is the usual triggered-Grace mark: set once per stay on the board, kept below the threshold, cleared on leaving. Reaching the threshold is a Grace of the card: it emits `AbilityTriggered(GRACE)` and the `GRACE_TRIGGERED` reaction (Royal Inspiration). This assumes the client treats the `Order (Grace n)` keyword as a Grace. Windhalm, Bronwen, Reynard and Guillaume use it. `Abilities.grace(n)` is removed.
5. **Lock and cooldowns (D5).** A Locked card's cooldown can't be reduced (`ChangeCooldown` with a negative delta). Increases still apply, and so do the turn-start ticks (the patch only covers Stockpile).
6. **Doomed leaving the board (D6).** A Doomed board card is banished instead when an effect sends it to a hand (`ReturnToHand`, so Replay too), a deck (`ShuffleIntoDeck`, `PutInDeck`, `MoveToDeck`) or a graveyard (`SendToGraveyard`). This follows the Doomed glossary, "when the card leaves the battlefield, it is Banished". The check is the status, so a Purified token goes back normally. A full hand still stops the move before anything happens.
7. **Created plays wait (D7).** `Engine.enqueue` puts produced effects at the front (depth-first) as before, except that `PlayCreated` (`ctx.createAndPlay`) goes to the back of the queue. So does any `Continue` (`ctx.then`) queued after it in the same ability: `then` runs after everything queued before it, and Ramon's "give it 2 Armor" and Highest Priest's boost need the created card. Plays from the hand, deck or graveyard are not Spawns and stay immediate.
8. **Vandergrift's Blade (D8)** boosts the next unit you play and destroys itself only if that unit is still on the board. Otherwise it keeps waiting.
9. **Ciri (D9)** returns to her owner's hand at the end of a round her controller lost. This is a round-end ability: scores recorded, board not cleared yet, so it doesn't run while she is Locked (rules item 116). A Ciri in the graveyard stays there. `Conditions.lostThisRound` joins `lostLastRound`.

## Consequences

- rules.md: D1–D9 are marked done in the research table; the Effects section and items 21, 22, 57, 69, 71, 101, 134, 153, 168, 212, 223, 232, 265 and 266 describe the new behaviour.
- Tests:
  - `ClientRulesMechanicsTest` (rules) covers Timers first and the summoned unit's turn end, Patience per turn, Grace-gated Orders, Locked cooldowns, the Doomed moves and the deferred created play.
  - Card tests: Leticia at the end of the turn, Ciri from the board (and not from the graveyard), Vandergrift's Blade waiting.
  - The Grace-Order card tests set the Grace mark.
- The golden replay hash is unchanged: the vanilla match never sets the new state.
- Batches, random 10,000, seed 1, 0 failures each. These moved (before → after):
  - progress 6,016 / 3,695 / 289 → 6,091 / 3,634 / 275
  - shupe 5,083 / 4,660 / 257 → 5,013 / 4,722 / 265
  - faction-base 5,327 / 4,372 / 301 → 5,326 / 4,374 / 300
  - price-of-power 4,984 / 4,739 / 277 → 4,994 / 4,727 / 279
  - thronebreaker 5,686 / 4,081 / 233 → 5,689 / 4,077 / 234
  - last-cards 4,609 / 5,183 / 208 → 4,625 / 5,168 / 207
  - starter 5,091 / 4,605 / 304 → 5,095 / 4,600 / 305

  scripted, standard, crimson-curse, way-of-the-witcher, uroboros, cursed-toad and mirror-and-ofir are unchanged.
- Risk: D4's "reaching the threshold is a Grace" and D6's extension beyond Replay to every move off the board go further than the patch notes do. Both follow the keyword definitions and are listed in rules.md for a check in the client.
