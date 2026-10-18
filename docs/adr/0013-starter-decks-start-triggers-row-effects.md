# ADR 0013: Starter decks; turn, round and game start; row effects; deck manipulation; two-step choices

Status: Accepted (M2, seventh slice, 2026-10-03). Builds on [ADR 0012](0012-artifacts-zone-plays-cooldowns-transform.md).

## Context

- M0's exit criterion asks for the starter deck lists to be frozen; M2's goal is a scripted starter pool. The original client's starter lists weren't available, and the owner left the choice to the implementation (2026-10-03).
- 357 in-scope cards with ability text were unscripted. ADR 0012 named the missing primitives:
  - start-of-turn and start-of-round triggers;
  - looking at and moving cards within the deck;
  - two-step choices;
  - Create with a status;
  - Counter, Infused, Patience, Flanking, row effects, Scenarios;
  - more leader abilities.
- Building the starter decks first lets them decide which of these come first.

## Decision

### 1. Starter decks: house lists

Two decks in `cards.starter.StarterDecks`, as `StarterDeck(name, faction, DeckList)`:

| | Northern Realms "Siege Engineers" | Nilfgaard "Imperial Formation" |
|---|---|---|
| Leader | Stockpile (16) | Imperial Formation (16) |
| Pairs | Kaedweni Knight, Lyrian Scytheman, Aedirnian Mauler, Blue Stripes Scout, Siege Master, Temerian Infantry | Daerlan Soldier, Vicovaro Novice, Recruit, Slave Hunter, Magne Division, Nilfgaardian Knight, Alba Pikeman |
| Bronze singles | Reinforced Ballista, Kaedweni Cavalry, Bombardment, Biting Frost, Winch | Ointment, Assassination, Impenetrable Fog |
| Golds | Odrin, Ves, John Natalis, Foltest's Pride, Dandelion, Bloody Baron, Queen Meve, King Henselt | Peter Saar Gwynleve, Vreemde, Vrygheff, Menno Coehoorn, Leo Bonhart, Cahir Dyffryn, Shilard Fitz-Oesterlen, Joachim de Wett |
| Provisions | 142 of 166 | 139 of 166 |

The rules for both lists:
- Only base set cards (dump sets `BaseSet` and `Unmillable`).
- One plan per faction that a new player can read: Soldiers and Siege Engines with cooldowns for Northern Realms; Soldiers with turn-end abilities, Tactics and the top of the deck for Nilfgaard.
- 25 cards, 22 of them units, 8 golds.
- About 25 provisions below the limit, so won cards can be added.
- Tactical Advantage as the stratagem.
- Every card scripted.
- Roughly even against each other in the tier 1 mirror.

**Balancing.** The first lists had a Reinforced Ballista pair for Northern Realms, and Venendal Elite and Albrich for Nilfgaard. In the tier 1 mirror Northern Realms won 75% (2,000 matches; 53% with random agents). Statistics over 60 matches showed why: Northern Realms' repeatable damage (Reinforced Ballista's order about 6 times per match, Foltest's Pride about 3) against almost none for Nilfgaard.

Mirror runs of 400–800 matches, Northern Realms' share:

| Change | NR share |
|---|---|
| Nilfgaard leader Imprisonment | 71% |
| Northern Realms leader Shieldwall | 75% |
| Nilfgaardian Knight for Venendal Elite | 68% |
| Vattier for Albrich | 69% |
| Impera Enforcers or Mangonel for Venendal Elite | 73–77% |
| No Reinforced Ballista | 63% |
| One Ballista and one Kaedweni Cavalry, plus Nilfgaardian Knight | 61% |
| ... plus Leo Bonhart for Albrich (the final lists) | 54% (800 matches); 57% over 2,000 with seed 1 |

Albrich stays scripted (the top-of-deck trigger) but is not in a starter deck.

`StarterDecksTest` checks legality against the scripts' reference catalog and, when the dump is present, against the real pool (coverage gate, set membership).

`DeckSet.STARTER` (`--decks starter`) plays them, and the console uses them by default.

### 2. Start triggers

New triggers (appended to `Trigger`), with matching `CardScript.Builder` methods:

| Trigger | Builder | When | Order |
|---|---|---|---|
| `TURN_START` | `turnStart` | At the start of the turn player's turn, for their board cards that aren't Locked | Board order |
| `ROUND_START` | `roundStart` | Before the round's draws, for every card wherever it is (the script checks `ctx.zone()`); banished cards and leaders excluded | The round starter's cards first, then instance order |
| `GAME_START` | `gameStart` | Before the decks are shuffled, for the starting decks' cards | Player 0 first |

- Round-start and game-start abilities may not ask for a choice. The engine throws if one does.
- **Turn start**, in order:
  1. The cooldown ticks, now `CooldownTicked` events.
  2. The reactions to those ticks.
  3. The row effects on the player's rows.
  4. The `TURN_START` abilities.
  
  Then the engine resolves the queue as after an action.
- **Auto-pass** moved into the engine's settle step: a player who hasn't played a card and holds no cards passes. This is the same rule as before, now also applied after turn-start effects.

### 3. Row effects

- `rules.roweffect.RowEffect`:

  | Effect | Each tick |
  |---|---|
  | `FROST` | 2 damage to the highest-power unit |
  | `FOG` | 2 damage to the lowest-power unit |
  | `RAIN` | 1 damage to each of 2 random units |
  | `STORM` | 1 damage to every unit |
  | `CATACLYSM` | 3 damage split at random |
  | `DRAGONS_DREAM` | 3 damage to every unit, only when it runs out |

- Each row of each side holds at most one effect and its remaining turns, in `GameState`. They are hashed.
- `SpawnRowEffect` replaces the row's current effect.
- `RowEffectTick` acts at the start of the row owner's turn, then counts down; at 0 the effect ends.
- Row-effect damage is credited to nobody.
- Round end clears every row effect.
- Events: `RowEffectSpawned`, `RowEffectTriggered`, `RowEffectEnded`.
- The AI subtracts each effect's expected remaining damage (`RowEffect.expectedDamage`) from the engine value of the side it sits on.

### 4. Deck manipulation

| Effect | Script call | What it does |
|---|---|---|
| `PutInDeck` | `ctx.putOnTop`, `ctx.putOnBottom` | From a hand, the deck, a row (reset like a shuffle) or a graveyard. Moving a card to the top fires its `TOP_OF_DECK` ability ("When moved to the top of your deck"). Event `CardPutInDeck` |
| `CreateInto` | `ctx.createInDeck(cardId, player, at)` | Now has a `DeckPosition`: `RANDOM`, `TOP` or `BOTTOM` |
| `Banish` | `ctx.banish` | Now also takes hand and deck cards |
| `Reveal` | `ctx.reveal` | Emits `CardRevealed` and moves nothing |

The console narrator hides the opponent's hidden cards.

### 5. Two-step choices and continuations

- **Memo.** `ctx.choose(step, memo)` attaches an int to the question. `PendingChoice.memo` stores it (hashed). The option list and the answer read it as `ctx.memo()`.
  - Examples: Red Haze's "an adjacent unit of the chosen one", Imperial Formation's "a second ally", Mastercrafted Spear's excess damage.
- **Continuations.** `CardScript.step(n, ability)` plus `ctx.then(n[, memo])` queue a `Continue` effect. It runs after everything queued before it.
  - Example: Slave Hunter's "if the target is left at 1 power" sees the damage already resolved.

### 6. Smaller primitives

- **Flanking** (`CardScript.flanking`): when the unit is next to exactly one card, its turn-end ability runs twice on melee; on ranged it gains 1 armor at the end of its turn.
- **Charges: 0** is a valid `OrderSpec`: the order is usable once the card gains charges (Alba Pikeman).
- **Zone reactions:** `CardScript.wheneverIn(zone, …)` for the hand, deck or graveyard (`ReactInZone`). A registry reports the zones it uses (`CardScripts.reactionZones`), so the engine only scans those. Siege Master is the first user.
- **`Summon`** also takes a source zone and a position: `ctx.summonFrom`.
- **`Spawn`** takes a power and extra statuses ("a 1-power Locked copy").
- **`PlayCreated`** takes statuses, given once the card is on the board ("give it a Shield").
- **`Swap`** (`ctx.swap`): two board cards trade places.
- **`TriggerTurnEnd`** (`ctx.triggerTurnEnd`): runs a unit's turn-end ability once.
- **`SetTimer`** (`ctx.setTimer`): reaching 0 fires a running timer now.
- **Split damage** (`ctx.splitDamage`): one `DamageRandom` per point.
- **New reaction `COOLDOWN_REDUCED`**: fires on effect reductions and on turn-start ticks.
- **Doomed off the board** (Echo): giving Doomed to a card that isn't on the board marks it for good (`GameState.doomedOffBoard`, `MarkedDoomed`). It is banished instead of going to the graveyard, and it shows Doomed on the board.
- **Script helpers:**
  - `Abilities.rowEffect`, `Abilities.echo`
  - `Targets.keyword`, `Targets.topOfDeck`

### 7. Scripts

41 scripts, each with a behaviour test. That makes 325 in total, all matching the 14.4.0 pool.

- **`NorthernRealmsStarterCards`:** Stockpile, Blue Stripes Scout, Siege Master, Temerian Infantry, Bombardment, Dandelion, Bloody Baron, Queen Meve, King Henselt, Runeword, Smoke Them Out!
- **`NilfgaardStarterCards`:** Imperial Formation, Daerlan Soldier, Vicovaro Novice, Slave Hunter, Alba Pikeman, Ointment, Vrygheff, Albrich, Shilard Fitz-Oesterlen, Joachim de Wett, Alchemist, Kingslayer, Imperial Golem, Xarthisius, Coup de Grâce
- **`NeutralStarterCards`:** Biting Frost, Impenetrable Fog, Torrential Rain, Skellige Storm, Dragon's Dream, Avallac'h, Tempest, Berengar, Phoenix, Phoenix Hatchling, Red Haze, Fisher King, Traveling Merchant, The Last Wish, Mastercrafted Spear

## Consequences

- **Golden replay hash** changed (`0c1be2d2df591de5` → `457cbd5ab0b896cd`): row effects, off-board Doomed and the choice memo are hashed. The replay still runs action for action.
- **Unchanged results.** The scripted decks' random batch gives exactly the earlier numbers (seed 1: 5,549 / 4,205 / 246), so the refactored turn start and auto-pass changed nothing for the old scripts.
- **Hashes kept.** Effects that gained components (`Choose`, `Spawn`, `Summon`, `CreateInto`, `PlayCreated`) hash as before when the new components keep their defaults.
- **New "to verify" items** in docs/rules.md (59–68):
  - row-effect ties and round-end clearing;
  - ticks while the owner has passed;
  - when round-start abilities run;
  - Flanking neighbours;
  - timers set to 0;
  - Joachim's boost order;
  - Smoke Them Out!'s boost as a higher spawn power;
  - Echo's Doomed;
  - The Last Wish with a single card.
- **Still missing** (316 in-scope cards unscripted, 50 of them tokens):
  - Infused (21 cards)
  - Patience (12)
  - Counter (8)
  - Flanking cards that need Infused or more
  - evolve (6)
  - Scenarios (6)
  - the other Echo cards
  - optional choices ("you may")
  - choices at the start of a round
  - row-effect manipulation (Vaedermakar, Scepter of Storms)
  - more leaders

## Reference batches

The batches run when this was built, with their seeds and outcomes (player 0 wins / player 1 wins / draws), moved here from STATUS.md (ADR 0212).

- Batches with 0 failures: starter decks random 10,000 × 2 (seeds 1, 2026), tier 1 vs. random 1,000 per seat (992 and 978 wins), tier 1 mirror 2,000 (seed 1, 232 s); regressions: scripted random 10,000 gives the earlier numbers exactly (5,549 / 4,205 / 246), keyword, standard and utility random 10,000 with 0 failures
