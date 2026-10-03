# ADR 0007: Turn-end processing, Vitality/Bleeding, timers, Disloyal, Summon and multi-target choices

Status: Accepted (M2, second slice, 2026-10-03). Builds on [ADR 0006](0006-effect-engine.md).

## Context

After the first slice (Deploy, Order, Deathwish, four statuses), the histogram's next blockers are abilities that run **between** actions: Bleeding and Vitality ("at the end of its turn"), `Timer n`, "At the end of your turn, …". Next come placement rules (Disloyal, Summon), the statuses Veil, Resilience and Spying, and texts with several targets ("Damage 3 enemy units by 2"). A turn-end ability may itself ask for a choice, so ending a turn can no longer be one Java call.

## Decision

1. **A turn ends through the queue.** `endTurn` sets `GameState.endingTurn` and queues one `TurnEnd(unit)` effect per board unit of the player, in board order. `settle` resolves them like any other effect. Once the queue is empty and no choice is pending, it clears the flag, emits `TurnEnded` and starts the next turn. If a turn-end ability asks for a choice, the action returns with the turn half-ended; the next `Choose` resumes it. Passing and the automatic pass of an empty hand end the turn the same way. The invariant checker allows `endingTurn` only together with a pending choice.

2. **`TurnEnd(unit)` order:** Vitality/Bleeding tick first, then the Timer counts down (firing `Fire(TIMER)` at 0), then the turn-end ability (`Fire(TURN_END)`). A Locked unit's timer and abilities pause; Bleeding and Vitality are statuses and still tick.

3. **Vitality and Bleeding are one signed counter** per instance (`vitality > 0` Vitality turns, `< 0` Bleeding turns). That is how the client describes them: one turn of each cancels out. Bleeding damage ignores armor (a Shield still blocks it).

4. **Timers fire once.** `Timer n` starts when the unit enters the board and counts its controller's turn ends; it doesn't restart.

5. **New statuses** (appended, so existing ordinals keep their hash): `VEIL` blocks every other status, Bleeding and Vitality included. `RESILIENCE` keeps the unit on its row at round end; it loses Resilience, and power and armor go back to base ("boost and armor are not carried over"). Other board data stays. `SPYING` has no effect of its own.

6. **New primitives:** `Purify` (all statuses and the Vitality counter), `Heal` (back to base power if below; boosts stay), `ChangeVitality`, `Summon` (deck → row, not played: no Deploy, but the new `SUMMONED` trigger), `TurnEnd`.

7. **Disloyal** (`CardScript.disloyal()`): the unit is placed on the opponent's row and gains Spying, and its power counts for that side. Its abilities still belong to the player who played it ("an allied unit" = that player's unit), and "this row" means the row it actually sits on. Because control follows the side, the opponent could use a Disloyal unit's Order. No scripted Disloyal card has one yet.

8. **Multi-target choices.** `ctx.chooseUpTo(step, n)` asks the same question up to `n` times with distinct answers. Each answer's effects resolve before the next pick (pick → apply → pick). The ability stops early when no option is left. `Choose` and `PendingChoice` carry `remaining` and `picked`, so the state stays plain data.

## Consequences

- Golden replay hash changed again (`b9726cea0fcd825d` → `00d61a2dd173a225`): timer, vitality and `endingTurn` are hashed. The replayed vanilla match is unchanged.
- 26 more scripted cards (64 in total: 38 Neutral, 16 Northern Realms, 10 Nilfgaard). The demo decks were rebuilt around the new mechanics. Two 10,000-match batches (seeds 1 and 2026) ran with 0 failures.
- Items to verify against the client are in docs/rules.md (21–27): turn-end order, timer repeat, Shield against Bleeding, Resilience details, Disloyal perspective, pick order of multi-target texts, pass running turn-end effects.
- Still open: "whenever …" reactions (Peasant Militia, Onager, Thirsty Dame), categories-based conditions (Crew, Soldier), Adrenaline, Devotion, Assimilate, play-from-deck, artifacts, leader abilities, stratagems, AI tier 1.
