# ADR 0180 — M12 planned, and slice 1: the Modern deck rules

Status: Accepted (2026-10-10). Plans M12 (Modern) of [ADR 0086](0086-game-flow-adopted-milestones-replanned.md) and builds its first slice. M11 and its follow-ups are done (ADR 0166–0179).

## Context

Plan v1.0, M12:

> Rules: the Home faction for "your faction" text and Devotion, the `off-faction` values in the validator, a per-entrant provision limit. Starter pool, Conscripts, Bound and Unbound cards, Collections in the Run, Stakes and the Pot in escrow, allowance growth, deck repair flags. The Deck builder (AI): greedy pass, search pass, tech slots, seeded and in the background. The Modern Random game.
> *Exit:* game-flow scenarios 2 and 3 run as tests, and a whole Modern Cup runs headless. The starting allowance is checked against the Starter pool.

Game-flow 3.2 gives the deck rules: one deck may mix every faction; the leader ability sets the Home faction; `off-faction` is `free` (the default), `limited` (at most 6 Off-faction cards, +1 provision each) or `none` (one faction plus neutrals); "your faction" reads the Home faction; Devotion fails with any Neutral or Off-faction card. Game-flow 4.4 makes the provision limit the entrant's Provision allowance plus the leader bonus, `S` outside a Run. rules.md lists these as planned rule changes for M12.

## Decision

### M12 in five slices

| Slice | What |
|---|---|
| 1 (this ADR) | The Modern deck rules: `off-faction`, the entrant's allowance in the provision limit, Devotion on the Home faction. |
| 2 | The Deck builder (AI), greedy pass: card ratings, the Characters' Unbound pools and tastes, decks built from a Collection under an allowance. The Modern Random game: the Mode chosen on its page, the player's random deck and the Character's built deck at `S`, the Modern ladder. The belief in Modern (Home faction and neutrals, Off-faction cards once seen) and the neutral card back. |
| 3 | Collections in a Modern Run: the Starter pool, the player's starting deck built under `S − 20`, Bound and Unbound cards, Conscripts, the Characters' Collections and allowances by Tier, allowance growth, the Mode and Modern rules on the Tournament's setup. |
| 4 | Stakes and the Pot: bands, escrow in the Match Host, trade-up, the Characters' staking order, declining at half Score (`F`), the payout split, deck repair flags and the repair in the Run hub, the Characters' rebuilds between Series. |
| 5 | The Deck builder's search pass and tech slots, in the background and seeded. A whole Modern Cup headless, game-flow scenarios 2 and 3 as tests, and the starting allowance checked against the Starter pool: M12's exit. |

Each slice gets its own ADR and commit. Content (pools, tastes, ratings, bands) is decided in the slice that needs it and recorded there.

### Slice 1: the Modern deck rules

1. **`rules.deck.OffFaction`**:
   - `FREE`, `LIMITED`, `NONE`, with `word()` and `parse` for the rule setting.
   - `LIMITED`'s numbers are `LIMIT` (6) and `COST` (+1 provision per card).
   - An Off-faction card belongs to neither the Home faction (the leader ability's) nor Neutral. The stratagem counts like a main card.
2. **`rules.deck.DeckRules(offFaction, allowance)`** holds one entrant's deck rules:
   - `classic(rules)` is `none` at the rule set's base `S`;
   - `modern(rules)` is `free` at `S` (the Random game and open multiplayer);
   - `withAllowance` sets the allowance for a Run's entrant.
3. **`DeckValidator.validate(deck, deckRules)`**:
   - **Factions:** `none` reports each Off-faction card as `ForeignFaction`, as before. `limited` reports `TooManyOffFaction(count, 6)` past six. `free` allows any mix.
   - **Provisions:** the provision limit is the allowance plus the leader's bonus. Under `limited` each Off-faction card adds one provision.
   - `validate(deck)` keeps Classic's rules, so the deck builder, the pool's tests and the sim are unchanged.
   - A Neutral leader is still refused under every value: a deck needs a Home faction.
4. **Devotion** (`Conditions.devotion`): the controller's starting deck has no card outside the Home faction, so a Neutral card or an Off-faction card breaks it.

   **"Your faction"** needed no change. The cards read `GameState.leader(side)`, which is the deck's starting leader ability: the Home faction, even after a curse replaces the leader in play.

   Classic decks never hold an Off-faction card, so every Classic match plays as before.
5. **The deck builder's texts:** "8 Off-faction cards of at most 6" (`VIOLATION_OFF_FACTION`, English and Russian).
6. **Tests of other factions' Devotion:**
   - Many card tests seat a Skellige or Scoia'tael card under the default Northern Realms test leader, with Northern Realms filler units. Under the new rule, those decks are not devoted.
   - `Given.home(player, faction)` (rules' test fixtures) gives a player a leader of a faction (`TestCards.leaderOf`), and turns that player's synthetic Northern Realms cards (ids under 10 000, `TestCards.inFaction`) into that faction.
   - The 16 card tests whose devoted case needed it use it.

## Consequences

- A Modern deck can be checked for any entrant. Nothing builds or plays one yet; slice 2 does.
- rules.md's planned rule changes for M12 are done, except the belief, which comes with slice 2.
- Tests:
  - `DeckValidatorTest`: `free` takes any mix at no cost, `limited` allows six at one provision each, the provision limit from the allowance, Classic unchanged, the words;
  - `SkelligeMasterMirrorCardsTest.anOffFactionCardBreaksDevotionAsANeutralOneDoes`;
  - the 16 Devotion tests on `Given.home`;
  - `DeckTextsTest`.
- Next: slice 2, the Deck builder's greedy pass and the Modern Random game.
