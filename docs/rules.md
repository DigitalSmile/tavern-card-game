# Rules engine (M1 core, M2 effect engine)

How the headless rules core in `:rules` works, what actions and events it has, and which rule details still need checking against the original client. Design rationale: [ADR 0004](adr/0004-rules-core.md) (core), [ADR 0006](adr/0006-effect-engine.md) (effects, scripts, orders, choices) [ADR 0007](adr/0007-turn-end-counters-and-placement.md) (turn end, Vitality/Bleeding, timers, Disloyal, Summon, multi-target choices) and [ADR 0008](adr/0008-command-zone-reactions-and-deck-plays.md) (leaders, stratagems, reactions, plays from the deck). Card values come from the dump (14.4.0), as decided on 2026-10-03. The [client research](#client-research-sweep-of-2026-10-05) section compares the engine with what patch notes and tooltips say about the client; [ADR 0035](adr/0035-client-rules-from-patch-notes.md) adopted the officially backed differences (D1–D9), and [ADR 0036](adr/0036-rule-variants.md) put the others (D10–D18) behind rule variants. Rule constants: plan section 3 and `ruleset.RuleSet`.

## Planned rule changes (game-flow)

[game-flow.md](game-flow.md) changes these rules; [ADR 0086](adr/0086-game-flow-adopted-milestones-replanned.md) plans them for M12 (Modern) and M13 (multiplayer). The M12 deck rules are done ([ADR 0180](adr/0180-m12-plan-and-slice-1-the-modern-deck-rules.md)).

| Rule | Before | Now / planned | Milestone |
|---|---|---|---|
| "Your faction" | The leader's faction | The Home faction, the faction of the deck's leader ability: `GameState.leader(side)` is the starting leader ability, so the cards read it already (done) | M12 |
| Devotion | Fails with any Neutral card in the starting deck | Fails with any Neutral or Off-faction card (`Conditions.devotion`, done) | M12 |
| `off-faction` | `ForeignFaction`: one faction plus Neutral | A rule setting, `deck.OffFaction`: `free` (default, any card), `limited` (at most 6 Off-faction cards, +1 provision each), `none` (Classic's rule) (done) | M12 |
| Provision limit | 150 + the leader's provision value for every deck | Per entrant, `deck.DeckRules`: its Provision allowance + the leader bonus; 150 outside a Run (done) | M12 |
| Timers | None | In multiplayer: turn timer (off, 60 s or 90 s), mulligan timer 45 s, kept by the Match Host, not the engine: a timeout plays an ordinary action (keep the hand, a random option, end the turn, a random card, else pass) that the replay records (`host.clock`, [ADR 0198](adr/0198-m13-slice-2-reconnects-timers-and-no-shows.md), done); the deck-building timer comes with the lobby | M13 |

## Packages

| Package (`io.github.digitalsmile.tavern.rules.…`) | Contents |
|---|---|
| `card` | `CardDef` and its enums (static card data) |
| `ruleset` | `RuleSet` record with every constant, `RuleSet.STANDARD`; `RuleVariant`, the switches for weakly sourced client rules (ADR 0036) |
| `random` | `Pcg32`, the match PRNG |
| `hash` | `Fnv1a64`, the stable state hash |
| `state` | `GameState` (over package-private column stores, ADR 0227), `GameView` (the scripts' read-only view of it), `CardInstance` (snapshot), `Zone`, `Row`, `Phase`, `Outcome` |
| `resolution` | `ResolutionQueue` of `effect.Effect`s (depth-first via `pushFront`), `PendingChoice` |
| `status` | `Status` (`SHIELD`, `LOCK`, `DOOMED`, `ZEAL`, `VEIL`, `RESILIENCE`, `SPYING`), stored as a bit mask per instance |
| `effect` | sealed `Effect` primitives, `Trigger` (Deploy, Order, Deathwish, turn end, Timer, Summoned, Exposed, Deathblow, Grace, turn start, round start, game start, top of deck), `DeckPosition`, `EffectResolver` (a facade over package-private parts, [ADR 0222](adr/0222-refactoring-phase-6-1-the-effect-resolver-as-a-facade.md)) |
| `roweffect` | `RowEffect` (Frost, Fog, Rain, Storm, Cataclysm, Dragon's Dream, Blood Moon) and its expected damage |
| `script` | `TriggerAbilities` (a script's abilities by trigger), `MatchScripts` (what a match's cards hear, memoized per state), `CardScript` (builder: statuses, disloyal, deploy, order, deathwish, turn end, timer, summoned, `whenever` reactions, choices), `CardScripts`, `EffectContext` (its `state()` a read-only `GameView`; incl. `random` and the random tie picks `highestOne`, `lowestOne`, `pickTied`), `OrderSpec`, `Choice`, `Ability`, `Reaction`, `ReactionAbility` |
| `query` | `Board`: units, rows, adjacency, highest/lowest power, boosted |
| `action` | sealed `Action` hierarchy |
| `event` | sealed `Event` hierarchy, `PowerChangeCause` |
| `engine` | `Engine`, `MatchSetup`, `NewMatch`, `IllegalActionException` |
| `deck` | `Deck`, `DeckValidator`, `DeckViolation`, `CardCatalog`, `DeckRules` and `OffFaction` (an entrant's deck rules, ADR 0180) |
| `replay` | `Replay`, `DeckList`, `ReplayRecorder`, `ReplayFormat`, `ReplayRunner`, `ReplayResult` |
| `invariant` | `InvariantChecker`, `InvariantViolation`, `InvariantViolationException` |

`:cards` adds the scripts: `cards.script.ScriptRegistry` (implements `CardScripts` and the coverage gate's `AbilityScripts`; its script classes are listed once, in `ScriptSources`), one class per faction and card set (`neutral.NeutralBaseSetCards`, `…CrimsonCurseCards`, `…MerchantsOfOfirCards`, …, with `…StarterCards` and `…LeaderCards`; likewise for every faction, ADR 0230) and shared pieces in `common` (`Targets`, `Sources`, `Conditions`, `Statuses`, `Abilities`: Formation, row conditions, Inspired, row-effect specials, Echo). `cards.starter.StarterDecks` holds the frozen starter decks ([ADR 0013](adr/0013-starter-decks-start-triggers-row-effects.md)).

`:ai` holds the player controllers ([ADR 0009](adr/0009-ai-tier-1.md)): `agent` (`Agent`, `Tier`, `RandomAgent` = tier 0, `LookaheadAgent` = tier 1), `search` (`TurnSearch`, `Line`, `Branching`), `eval` (`Evaluator`, `Weights`), `policy` (`PassPolicy`, `MulliganPolicy`) and `sampling` (`Determinizer`).

`:sim` adds `batch` (`BatchRunner`: AI-vs-AI batches of any two tiers, in parallel), `console` (`ConsoleMatch` human vs. a tier 1 or tier 0 AI) and `demo` (`DemoDecks`, two synthetic vanilla decks; `ScriptedDecks`, two legal decks of scripted cards; further deck pairs; `DeckSet` to pick one, `STARTER` for the starter decks).

Test fixtures (`Given`, `TestCards`, `TestScripts`, `RandomPlay`) live in the `:rules` `testFixtures` source set and are shared with the `:cards`, `:ai` and `:sim` tests.

## Using the engine

```java
var registry = ScriptRegistry.standard();                       // :cards
var engine = new Engine(registry, catalog);                     // new Engine() = no scripts (M1)
var match = engine.newMatch(new MatchSetup(RuleSet.STANDARD, seed, deck0, deck1));
GameState state = match.state();          // waiting for the first mulligan action
while (!state.isOver()) {
    List<Action> legal = engine.legalActions(state);   // for state.activePlayer()
    Action action = chooseSomehow(state, legal);
    List<Event> events = engine.apply(state, action);  // mutates state, returns what happened
}
```

- Actions never name a player; they always belong to `state.activePlayer()`.
- `apply` validates first. An illegal action throws `IllegalActionException` (with `reason()`) and leaves the state unchanged. `isLegal(state, action)` gives the same answer without throwing.
- Rules resolve instantly. One `apply` runs every automatic consequence: effects and triggers, auto end of turn, auto-pass, round end, board clearing, next-round draws, mulligan auto-end, match end. It stops early only when an effect needs a choice; then `legalActions` lists one `Choose` per option.
- To explore without committing (AI), apply to `state.copy()`.
- `state.hash()` is stable across runs and JVMs; replays use it.

## Match flow

1. **Setup.** `GameState.create` puts each deck's main cards into its owner's deck zone in list order. Player 0's instance ids come first. Then each player's leader ability and stratagem become instances in their command zone (`Zone.COMMAND`).
2. **Start** (`Engine.newMatch`). "At the start of the game" abilities of the starting decks' cards resolve first (player 0 first; no choices allowed), e.g. Daerlan Soldier spawning a copy into the deck. Then both decks are shuffled with the match PCG32. A coin flip (`nextInt(2)`) picks the first player (`CoinFlipped`). Both leaders get their charges. The coin flip winner's stratagem (Tactical Advantage by default) moves to the left end of their melee row (`CardMoved`); its Order is usable from the first turn, it takes a row slot and does not score. Round 1 starts.
3. **Round start.** Pass flags, mulligan flags and the mulligan blacklists are reset (`RoundStarted`). "At the start of the round" abilities resolve next, wherever the cards are (the round starter's cards first, then instance order; no choices allowed): Echo returns a card from the graveyard to the top of its deck, Phoenix is reborn. Then each player draws, round starter first: `initialDraw` (10) in round 1, `roundDraw` (3) before rounds 2 and 3. A card that does not fit under the hand limit stays in the deck (`DrawSkipped(HAND_FULL)`), and so does a draw from an empty deck (`DrawSkipped(DECK_EMPTY)`). Mulligans:
   - round 1: 3 for the starter, 2 for the other player;
   - rounds 2 and 3: 2 each, plus 1 for every round-start card skipped because of the hand limit.
4. **Mulligan phase.** The round starter mulligans first, then the other player (`MulliganStarted`).
   - `Mulligan(id)` takes the topmost deck card whose card id is neither blacklisted nor the mulliganed card's own id. That card goes into the same hand position. The mulliganed card goes back into the deck at a random position (PCG32), and its card id is blacklisted for this phase (`MulliganSwapped`).
   - A mulligan is legal only if such a replacement exists.
   - `EndMulligan` gives up the remaining mulligans. A player with no usable mulligan left (count 0, empty hand, or no eligible replacement) finishes automatically (`MulliganEnded`).
   - When both have finished, the round starter's first turn begins.
5. **Turns.** `TurnStarted(player)` counts the turn (`state.turn()`), clears the card-played and order-used flags and ticks the player's order cooldowns (`CooldownTicked`, which "whenever a cooldown decreases" reactions see). Then the turn start resolves: the row effects on the player's melee and ranged rows act and count down, and the player's board cards' "at the start of your turn" abilities run (board order, not Locked). A player whose hand is then empty and who has not played a card is passed automatically (`Passed(automatic = true)`). Otherwise the player:
   - may use any number of usable **orders** (`UseOrder`, `OrderUsed`) and **leader ability** charges (`UseLeader`, `OrderUsed`) before and after the card;
   - plays **one card**: a unit to a row of their own side at any position 0..row size, if the row holds fewer than `rowLimit` (9) cards (`CardPlayed`), or a scripted special card (`SpecialPlayed`; it goes to the graveyard, or is banished when Doomed, before its effect resolves);
   - or **passes** instead of playing (`Passed`, `TurnEnded`). A passed player gets no more turns this round (the client may still run a passed player's turn starts and ends: D10, rule variant `passed-player-turns`).

   After the card, its Deploy resolves. The turn ends by itself unless an order or the leader ability is still usable; then the player ends it with `EndTurn`. **Ending a turn** (also by passing or by the automatic pass) first counts down the Timers of the player's board units and fires those at 0 (patch 10.5: before every other turn-end effect). Then come the `TURN_ENDED` reactions and the turn-end effects of the units on the board at that point, a unit a Timer Summoned included, in board order: Vitality/Bleeding tick, Patience, "at the end of your turn" abilities. These may ask for a choice, which holds the turn half-ended (`state.endingTurn()`). Then `TurnEnded` follows, and the turn goes to the opponent, or back to the same player if the opponent has passed.
6. **Round end** (both passed). Each side's score is the total power of the units on its two rows. The higher score wins the round. A tie gives both players a round win (`tieGivesBothRoundWin`). Then `RoundEnded(round, scores, outcome, round wins)` is emitted. All board cards go to their owner's graveyard (Doomed ones are banished; Resilient ones stay, see Effects): side 0 first, melee before ranged, left to right (`CardMoved`). This is no destruction, so no Deathwish. Power and armor reset to base (`PowerChanged` / `ArmorChanged` with cause `RESET`, only if they differ), and statuses, charges and cooldowns are cleared. Every row effect ends (`RowEffectEnded`).
7. **Next round or match end.** The match ends (`MatchEnded(result)`, phase `MATCH_OVER`) when a player has `roundsToWin` (2) round wins or `maxRounds` (3) rounds have been played. The result compares round wins, so both players at 2 is a draw. Otherwise the round winner starts the next round. After a tied round, the player who did **not** start the tied round starts.
8. **Concession** (ADR 0095). Either player may concede at any time, also on the other's turn or with a choice open (`Engine.concede`, not an action). The match ends at once, the other player wins, and the round wins stay as they are (`Conceded`, `MatchEnded`).

## Effects (M2)

Abilities are `CardScript`s registered by card id. A script has statuses the card gets on entering the board, and optional Deploy, Order and Deathwish abilities that queue effects through an `EffectContext`:

```java
// Ballista: Deploy: Damage an enemy unit by 1. Order: Damage an enemy unit by 2.
CardScript.builder()
        .deploy(ctx -> ctx.choose(1))
        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 1))
        .order(OrderSpec.once(), ctx -> ctx.choose(2))
        .choice(2, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 2))
```

- **Resolution queue, depth-first.** Playing a card queues `Fire(DEPLOY)`; an order queues `Fire(ORDER)`. The engine pops one effect at a time. The effects it produces go to the **front** of the queue, so a Deathwish resolves before the rest of the ability that caused it.
- **Choices.** `ctx.choose(step)` queues `Choose`. On resolution the script lists the options for that step. With none the ability fizzles; otherwise the state gets a `PendingChoice` (`ChoiceRequested`) and the only legal actions are `Choose([option])`. The answer goes back to the script with the same step (`Chosen`). The pending choice records the chooser and the turn player: a Deathwish of the other player's unit asks that player, then the turn goes back.
- **Primitives** (`Effect`): `Damage` (a Shield blocks the whole instance and is lost; armor absorbs first unless `ignoreArmor`; power 0 destroys), `Boost`, `GainArmor`, `SetPower` (Reset = set to base power; 0 destroys a board unit), `Destroy` (graveyard and Deathwish; Doomed → banished, the Deathwish still runs — Harald's Pal; Locked → no Deathwish), `Banish` (no destruction), `Move` (to the other row's right end; fizzles on a full row), `GiveStatus`, `RemoveStatus`, `Spawn` (a new instance on a row, not played: no Deploy; fizzles on a full row), `Draw`, `Purify` (every status and Vitality/Bleeding), `Heal` (back to base power if below), `ChangeVitality`, `Summon` (deck → row, not played: no Deploy, fires `SUMMONED`), `TurnEnd` (one unit's end of turn), `TurnEndTimers` and `TurnEndUnits` (the two steps of a player's turn end, ADR 0035).
- **Reactions** ("Whenever …", `CardScript.whenever`): after each resolved effect, and after a play or an order, every card on the rows (board order) that reacts to the new events and is not Locked gets a `React` effect: `UNIT_PLAYED`, `SPECIAL_PLAYED`, `ORDER_USED`, `BOOSTED`, `STATUS_GAINED`, `SHIELD_LOST`, `CARD_DRAWN`, `ARTIFACT_PLAYED`, `COOLDOWN_REDUCED`, `PATIENCE_TRIGGERED`, `GRACE_TRIGGERED`. Reactions to a play resolve before its Deploy; a card does not react to its own play.
- **Random picks** (`ctx.random(options)`) use the match PCG32, so replays stay exact.
- **Plays from the deck** (`ctx.playFromDeck`): a special resolves from the graveyard; a unit asks its player for a row (`PlacementRequested`, a choice whose options are `Row` ordinals; `PendingChoice.placement()`), then is played to that row's right end with its Deploy. It is not the turn's card. `ctx.shuffleIntoDeck` puts a card at a random deck position, reset.
- **Leader abilities and stratagems** are Orders of cards in the command zone and on the melee row. A leader needs no Zeal, cannot be Locked, may spend charges back to back and never ends the turn. Since ADR 0020 a leader ability is a full card:
  - it reacts from the command zone (`wheneverIn(Zone.COMMAND, …)`);
  - Transform replaces it, with the new ability's charges (`GameState.leader(p)` keeps the deck's leader and faction);
  - it gains charges, is reset (`ctx.resetOrder`) and goes on Cooldown (`ctx.increaseCooldown`);
  - it can be Infused: its infusions act at the end of its controller's turn and, with an Order part, right after its own Order ("After using your leader ability").

  `GameState.leaderUses(p)` and `leaderUsedThisTurn(p)` record its use; `ctx.leader()` is the controller's leader instance.
- **Multi-target texts.** `ctx.chooseUpTo(step, n)` ("damage 3 enemy units") asks up to `n` times with distinct answers; each answer resolves before the next pick, and it stops when no option is left.
- **Vitality and Bleeding** share one signed counter (`state.vitality(id)`: positive Vitality, negative Bleeding; they cancel). At the end of its controller's turn the unit is boosted by 1 or damaged by 1 ignoring armor, and the counter moves one step towards 0.
- **Timers.** `Timer n` starts when the unit enters the board, counts its controller's turn ends and fires once at 0, before every other turn-end effect (ADR 0035). Only text that says "reset the Timer" restarts it (`ctx.setTimer`).
- **Disloyal.** The unit is played onto the opponent's row and gains Spying; its power counts there. Its abilities belong to the player who played it.
- **Fizzling.** Effects on a unit that left the board do nothing. Boost, set power and armor also work on hand and deck cards; armor given in the hand stays when the card is played.
- **Orders.** `OrderSpec.once()` (plain `Order:`), `charges(n)`, `cooldown(n)`. An order is usable when the unit is on the active player's side, has a script order, is not Locked, has charges left (−1 = unlimited) and no cooldown, its extra condition holds (`Order (Melee)`; `Order (Grace n)` through `CardScript.Builder.graceOrder`: once the unit's Grace n has triggered during its stay on the board, even if its power drops again, ADR 0035), and it was not placed this turn, unless it has Zeal. Using one spends a charge, sets the cooldown (ticked at the start of the owner's turns) and never ends the turn.
- **Statuses** (`status.Status`): Shield, Lock, Doomed, Zeal, Veil (blocks every other status, Bleeding and Vitality included), Resilience (stays on the board at round end, losing Resilience; power and armor go back to base), Spying, Poison (a second Poison destroys the unit), Immunity (never an option of a choice; random picks and "all units" still hit it), Defender (the opponent can't pick the other cards on its row). Statuses, charges, cooldown, the entered turn, the timer, Vitality/Bleeding and the marks of triggered Graces are board data and are cleared when a card leaves the board.
- **Seize** (`ctx.seize`): the unit moves to the right end of the same row on the other side and gains Spying; a unit that already had Spying loses it instead (a seized spy, or a Disloyal unit taking itself back). Fizzles on a full row.
- **Duel** (`ctx.duel`): the two units deal damage equal to their power to each other in turns, the card's side first, until one leaves the board. Shields and armor work as for any damage.
- **Deathblow** (`CardScript.deathblow`): whenever a card's damage, Duel or `Destroy` destroys a unit, its Deathblow runs with a `Kill`: the victim, the side and row it stood on, the units that stood left and right of it, and the damage beyond its power. It runs after the victim's Deathwish. A Locked board card's Deathblow does not run. Destruction by a second Poison, by Bleeding or by setting power to 0 credits nobody.
- **Grace n** (`CardScript.grace`): after every effect and every play, a board unit whose power is `n` or more for the first time during its stay on the board fires that Grace once (a card may have several; a Locked unit waits). A unit that enters with enough power fires it right away, before its Deploy.
- **Exposed** (`CardScript.exposed`): fires when damage takes the unit's last armor and the unit survives the hit. Not for Locked units.
- **Order charges** can be gained (`ctx.gainCharges`, event `ChargesChanged`), not for unlimited (cooldown) orders.
- **Starting deck.** `GameState.fromStartingDeck(id)` is true for the main cards both decks had at match creation (not spawned cards, leaders or stratagems). Devotion ("your starting deck has no Neutral cards") and Assimilate ("a card not from your starting deck") use it.
- **Keyword conditions** are script helpers (`cards.script.common.Conditions`): Crew (between two Soldiers, or next to Odrin), Adrenaline n (n or fewer cards in hand), Bonded (another copy on the controller's board), Barricade (the unit has armor), Conspiracy (the target has Spying), Devotion, Assimilate.
- **Banish** also takes a card from a graveyard ("Deathblow: Banish it").
- **Artifacts** with a script are played like units (`PlayCard` onto a row, a slot taken, the turn's card) but have no power and don't score; unit effects don't target them. They have Orders, turn-end abilities and reactions like units, leave the board at round end unless Resilient, and playing one fires `ARTIFACT_PLAYED` reactions (not `UNIT_PLAYED`).
- **Plays from other zones**: `ctx.playFromHand`, `ctx.playFromDeck`, `ctx.playFromGraveyard` (either graveyard; the card is played for the ability's controller and keeps its owner). Not the turn's card; a unit or artifact asks for a row (placement), a special resolves.
- **Cooldowns** can be reduced (`ctx.reduceCooldown`, event `CooldownChanged`), except a Locked card's (patch 10.8, ADR 0035); `Abilities.resupply` reduces a card's own cooldown by 1 whenever its controller plays a Warfare special or artifact.
- **Create into the hand, deck or graveyard** (`ctx.createInHand` — lost when the hand is full —, `ctx.createInDeck` — at a random deck position —, `ctx.createInGraveyard` — "Spawn the other in your graveyard", Delirium); `ctx.chooseCard(step)` offers every candidate in order ("a bronze Soldier from your starting deck").
- **Transform** (`ctx.transform(target, cardId)`, event `CardTransformed`): the instance becomes a base copy of the card where it is (power, armor and, on the board, statuses, charges and timer of the new card; it counts as entering this turn). "Without changing power" scripts set the power back afterwards.
- **Initiative**: `GameState.orderUsed()` is set when the active player uses an Order or the leader ability and cleared at the start of each turn.
- **Choice kinds** (`PendingChoice.kind()`): `TARGET` (instance ids), `ROW` (the engine's placement question with `Row` ordinals, or a script's row question with `RowRef` codes `side * 2 + row`), `CARD` (card ids offered by Create). Immunity only filters targets.
- **Row choices** (`ctx.chooseRow(step)`): the script's choice lists row codes (`ctx.rows(side)`, `ctx.allRows()`); `ctx.unitsOn(code)` reads the row. Event `RowChoiceRequested`.
- **Create** (`CardScript.creation`, `ctx.create(step)`): the candidates (deduplicated, catalog order) come from the script, usually `catalog.creatable()` (implemented, collectible units and specials) or a starting deck; up to 3 distinct offers are drawn with the match PRNG and the player picks a card id (`CreateRequested`). `ctx.createAndPlay(cardId[, power])` adds a new instance (`CardCreated`) and plays it like a card from the deck (a unit asks for its row). The play waits behind everything already queued, the rest of the ability included, and so does a `ctx.then` queued after it (patch 10.8: Spawned cards no longer jump to the top of the play stack; ADR 0035). It is not from the starting deck. If it cannot be played it stays banished.
- **Start triggers** (`turnStart`, `roundStart`, `gameStart`): see the match flow. A round-start or game-start ability that asks for a choice throws.
- **Row effects** (`roweffect.RowEffect`, `ctx.spawnRowEffect(rowCode, effect, turns)`): one per row of each side, replacing the previous one (`RowEffectSpawned`, `RowEffectEnded`). At the start of the row owner's turn it acts (`RowEffectTriggered`) and loses a turn; at 0 it ends. Frost: 2 damage to the highest-power unit; Fog: 2 to the lowest; Rain: 1 to each of 2 random units; Storm: 1 to every unit; Cataclysm: 3 damage split randomly; Dragon's Dream: 3 to every unit when it runs out; Blood Moon (ADR 0111): a random unit gets Bleeding (2), or 2 damage if it already bleeds. Ties go to the first unit in board order; the damage is credited to nobody.
- **Deck manipulation:** `ctx.putOnTop` / `ctx.putOnBottom` (`PutInDeck`, `CardPutInDeck`; from a hand, the deck, a row or a graveyard; from a row the card is reset). Moving a card to the top fires its "when moved to the top of your deck" ability (`topOfDeck`). `ctx.createInDeck(cardId, player, DeckPosition)` creates at the top, bottom or a random position. `ctx.banish` also takes hand and deck cards. `ctx.reveal` shows a card (`CardRevealed`).
- **Two-step choices:** `ctx.choose(step, memo)` attaches a value to the question (`PendingChoice.memo`, hashed); the option list and the answer read it as `ctx.memo()`.
- **Continuations:** `CardScript.step(n, …)` with `ctx.then(n[, memo])` runs a "then …" part after everything queued before it (Slave Hunter checks the target's power after the damage).
- **Flanking** (`CardScript.flanking`): next to exactly one card, the turn-end ability runs twice on the melee row; on the ranged row the unit gains 1 armor at the end of its turn.
- **Other primitives:**
  - `ctx.swap` (two board cards trade places, `CardsSwapped`);
  - `ctx.triggerTurnEnd` (a unit's turn-end ability once, not when Locked);
  - `ctx.setTimer` (`TimerChanged`; 0 fires a running timer now);
  - `ctx.splitDamage(side, n)` (one random unit per point);
  - `ctx.summonFrom(id, zone, row, index)` (from a hand, deck or graveyard, at a position);
  - `ctx.spawnAt(cardId, side, row, index, power, statuses…)`;
  - `ctx.createAndPlay(cardId, power, statuses…)` (the statuses come once the card is on the board).
- **Hand, deck and graveyard reactions** (`CardScript.wheneverIn(zone, reaction, …)`, effect `ReactInZone`), e.g. Siege Master summoning itself from the hand. Reaction `COOLDOWN_REDUCED` covers effect reductions and turn-start ticks.
- **"Charges: 0"** (`OrderSpec.charges(0)`): the order is usable once the card gains charges.
- **Doomed off the board** (Echo): Doomed given to a card in a hand, deck or graveyard marks it for good (`GameState.doomedOffBoard`, `MarkedDoomed`). It is banished instead of going to the graveyard and gains the Doomed status whenever it enters the board.
- **Card counter** (`GameState.counter(id)`, ADR 0018): one number per card for Patience, Counter and Scenario chapters, 0 for a fresh card. It is kept wherever the card goes (not board data) and reset only by Transform. `ctx.counter()` reads it, `ctx.addCounter(target, delta)` changes it (`ChangeCounter`, `CounterChanged`; never below 0).
- **Patience** (`CardScript.patience([condition])`): at the end of its controller's turn, a unit that is not Locked, whose Order was not used this turn (`GameState.orderUsedThisTurn`; a spent Order still grows, ADR 0035) and that meets the condition (`Patience (Melee)`) adds 1 to its counter, or the side's growth for the turn (`ctx.setPatienceGrowth`, `GameState.patienceGrowth`: Leticia Charbonneau) (`PatienceTriggered`, reaction `PATIENCE_TRIGGERED`). The script reads the value as base + `ctx.counter()`.
- **Counter n** is the counter counting removed Counters; the script stops (or acts) once it reaches `n`.
- **Order reset** (`ctx.resetOrder`, `ResetOrder`): a board card's Order gets its full charges back and its cooldown ends (`ChargesChanged`, `CooldownChanged`).
- **Random creation** (`ctx.createRandom(step, memo)`, `CreateRandom`): one candidate of the creation step, drawn with the match PRNG, goes straight to its callback ("Spawn a random unit with the same provision cost").
- **Grace reactions:** reaction `GRACE_TRIGGERED` fires for every Grace a unit triggers.
- **Evolve** (`Abilities.evolve`, `evolveWithDevotion`): at the start of rounds 2 and 3, a card in its owner's hand or deck transforms into its next form.
- **Scenarios** (`Scenarios.scenario(progress, prologue, chapter1, chapter2)`): Doomed artifacts. The Prologue is the Deploy; each unit its controller plays that meets `progress` runs the next chapter (the counter is the chapter reached); after the last chapter the Scenario is destroyed and banished.
- **Infused** (ADR 0019): a card on the board, in a hand or in a deck can gain infused abilities (`ctx.infuse(target, infusion)`, `Infuse`, event `Infused`) and categories (`ctx.infuseCategory`, `AddCategory`, `CategoryAdded`; `ctx.spawnWithCategory`). Infusions are numbered scripts (`CardScripts.infusions()`, up to 32, a bit mask per card); they react (on the board and, if they say so, from the hand or deck), act at turn end, on Deathwish and after the card is played or summoned, and never ask questions. Lock disables them; Purify removes them with the added categories (`InfusionRemoved`); leaving the board, being shuffled or put into a deck from the board, and Transform lose them. `GameState.hasCategory(id, name)` counts added categories; scripts check categories through it. A Veiled board unit can't be Infused.
- **Pass and deck reactions:** `PLAYER_PASSED` after a pass (also an automatic one), before the turn-end effects; `DECK_CHANGED` when a card enters or leaves a deck through an effect draw, a shuffle or put-in, a creation into the deck or a move out of it.
- **Script lookups:** `ctx.script(id)` returns the script of a card, for "a unit with an Order" or "an active Flanking unit", where the dump keyword also marks cards that only mention the ability.
- **Drawing a chosen card** (`ctx.drawCard(id)`, `DrawCard`): "Draw a card of your choice" moves that deck card to the hand like a draw (`CardDrawn`); with a full hand it stays (`DrawSkipped`).
- **Back to the hand and Discard** (ADR 0021): `ctx.returnToHand(id)` (`ReturnToHand`: from the board — reset —, a graveyard or a deck; not into a full hand). A Doomed board card that an effect sends to a hand, a deck or a graveyard is banished instead (patch 10.8, Replay; ADR 0035), `ctx.discard(id)` (`Discard`: hand → graveyard, banished when Doomed). Both report `CardMoved`.
- **Row-effect durations** (`ctx.changeRowEffect(rowCode, delta)`, `ChangeRowEffectTurns`, event `RowEffectChanged`): longer or shorter; at 0 the effect ends.
- **More reactions** (ADR 0021):
  - `TURN_ENDED`: a player's turn is ending, after their Timers and before their board's other turn-end effects; it comes from an internal `TurnEnding` event that is not in an action's events;
  - `UNIT_DESTROYED`: any destruction;
  - `UNIT_BANISHED`: an effect's Banish of a board card, event `CardBanished`.
- **Summoning for a player** (`ctx.summonFor(id, player, row)`), and Transform of graveyard cards.
- **Opposite row and other decks** (ADR 0023): `ctx.moveAcross(id)` (`MoveAcross`: the same row on the other side, statuses kept, fizzles on a full row); `ctx.moveToDeck(id, player, at)` (`MoveToDeck`: into `player`'s deck at the top, bottom or a random position; the card becomes `player`'s, `GameState.setOwner`).
- **Heal by an amount and losing armor** (ADR 0023): `ctx.heal(id, amount)` (`Heal` with an amount, `Heal.FULL` for the old full heal), `ctx.loseArmor(id, amount)` (`LoseArmor`: not damage, no Exposed).
- **"At the end of the round"** (`CardScript.Builder.roundEnd`, trigger `ROUND_END`, ADR 0023): board cards that are not Locked, after the scores are recorded and before the board is cleared, the round starter's side first; like the start-of-game and start-of-round abilities they may not ask for a choice.
- **Start placement** (`CardScript.Builder.startPlacement`, trigger `START_PLACEMENT`, ADR 0024): where a starting deck card starts, after the decks are shuffled and before the coin flip and the opening draws, player 0 first; no choices. "Starts in your hand" puts the card on top of the deck, so the opening draw takes it.
- **Moves inside a deck or hand, sorting a deck** (ADR 0024): `ctx.moveInDeck(id, delta)` (`MoveInDeck`, towards the top), `ctx.moveInHand(id, delta)` (`MoveInHand`, to the right), both stopping at the ends; `ctx.sortDeck(player)` (`SortDeck`, event `DeckSorted`: highest provision cost on top, ties keep their order).
- **Deck to graveyard** (ADR 0029): `ctx.moveToGraveyard(id)` ("move 1 to your graveyard") takes a hand or deck card to its owner's graveyard, the same `Discard` effect (`CardMoved`, a `DECK_CHANGED` from the deck).
- **Defender, Bonded units, Replay** (ADR 0028): `Status.DEFENDER` keeps the opponent's choices off the other cards on the Defender's row (the Defender itself, random picks and row-wide effects still reach them). `Targets.bondedUnit` is a unit with the `bonded` keyword. `Abilities.replay(ctx, id)` returns a unit to the hand and plays it from there (not the turn's card).
- **Spawn reaction** (ADR 0027): `UNIT_SPAWNED` after a Spawn effect (`CardSpawned`), for the side the card landed on; the new card sees its own Spawn. "Spawn and play" is a play (`UNIT_PLAYED`), not a Spawn.
- **Discard reaction**: `CARD_DISCARDED` after an effect moves a card from a hand to its owner's graveyard (or banishes it when Doomed: `Discard`, `SendToGraveyard` from a hand), for the owner; the card sees its own discard from the graveyard ("When this unit is Discarded", Tuirseach Skirmisher). A mulligan is no Discard ("Whenever you Discard", Coral).
- **Ambush and Spring** (ADR 0111): a script with `ambush()` is played face down (`FacedDown` before its `CardPlayed`, no Deploy; `GameState.faceDown`, board data in the hash). Its conditions are its own reactions or Timer, which check `ctx.faceDown()` and call `ctx.flip(step[, memo])`: the `Flip` effect turns it face up (`CardFlipped`), runs the step, then the reaction `CARD_FLIPPED` (subject: the card, for its side); a card already face up does not flip again. Its Spring is an Order available while face down (`Availability.SPRING`); played next to an artifact, the engine fires that Order at once. A Transform shows a face-down card first (`CardFlipped`, no `CARD_FLIPPED`). The host hides a face-down card from the other player until it flips or reaches a public zone; the AI's samples deal it among the opponent's hidden Ambush cards.
- **Bleeding applied, damage as Bleeding, steps along a row** (ADR 0112): `BLEEDING_APPLIED` after a board unit got Bleeding and still bleeds (amount: the turns applied; not a tick, a Purify or a Vitality that cancels it all). A script with `bleedsInstead()` takes damage from another card's ability that reaches its power as Bleeding of as many turns (Shield and armor first; damage from nobody or from itself still hurts; not while Locked). `ctx.moveInRow(target, delta)` (`MoveInRow`) moves a board card along its row, stopping at the ends; such a step is no `UNIT_MOVED`, which needs another row or side.
- **Hits by cards, transforms, graveyards, early play reactions, hearing again** (ADR 0115): `DAMAGED_BY_CARD` after damage from a card's ability took armor or power (amount packs the source and the damage, `Effect.Damage.sourceOf/dealtOf`); `UNIT_TRANSFORMED` for a board card's transform; `GRAVEYARD_CHANGED` when a card enters (+1) or leaves (−1) a graveyard (a shuffle into a deck is not seen); `UNIT_PLAYED_EARLY` is heard by every card before any hears `UNIT_PLAYED`. `ctx.hearAgain(target, reaction, …)` makes a card hear an event once more (its infusions too); `ctx.playFromGraveyard(target, player)` plays a graveyard card for a given player. Infusion ids reach 31: the per-card `int` mask is full.
- **Rupture, Heals, row-effect hits, summon sources, row-effect bonuses, Doomed created specials** (ADR 0114): `Status.RUPTURE`: at the end of its controller's turn the unit takes damage equal to its base power from nobody, then loses it. `HEALED` after a Heal restored power (player: the healer's side; amount: the power restored). Row effects damage through `RowEffectHit` and then `ROW_EFFECT_DAMAGED` (amount packs the effect and the damage dealt; Cataclysm's split is not reported); `ctx.triggerRowEffect(rowCode)` makes a row effect act once more. A Summoned ability reads `ctx.summonedFrom()`. A script's `rowEffectBonus` adds to every hit of a row effect while the card is on the board and not Locked (Eredin: Frost). A special created and played with Doomed is Doomed before its play, so it is banished.
- **Armor lost, boost blocks** (ADR 0113): `ARMOR_LOST` after a board unit lost armor to damage or `LoseArmor` (not a reset); amount: the armor lost. A script with `blocksBoosts(block)` keeps the board units its `BoostBlock` names from being boosted while it is on the board and not Locked (Dire Bear); hand and deck boosts are never blocked. The script table's reaction masks are `long`s (up to 64 reactions).
- **Excess damage reaction** (ADR 0111): `EXCESS_DAMAGE` after damage destroyed a board unit with damage to spare, for the side it was on; amount: the excess.
- **Move reaction**: `UNIT_MOVED` after a board unit changes row (`Move` to the other row of its side, `MoveAcross`, `Seize`; a `CardMoved` between two row zones), for the side the unit is on after the move; the moved unit sees its own move ("Whenever moved"). Moves inside a deck or hand and a unit leaving or entering the board are no moves.
- **Turn-start reaction and repeated Deploys** (ADR 0024): `TURN_STARTED` before the board's turn-start abilities (hand cards can react); `ctx.repeatDeploy(id)` runs another unit's Deploy again for the ability's controller. A deck card sees its own `DECK_CHANGED` ("when moved to the deck").
- **Several random picks** (ADR 0022): `ctx.random(options, count)` draws up to `count` distinct options with the match PRNG ("damage 3 random enemy units"); `ctx.random(options)` draws one.
- **Blessings** (ADR 0020) are infusions 11–17 on a leader ability (`Infusions.blessing(cardId)`); a blessing card Infuses its controller's leader ability when it resolves, and Renfri does the same without playing one.
- **Boost sources, damage, the turn's totals and Create offers** (ADR 0031): `PowerChanged` carries the instance whose ability boosted or damaged the card (`-1` for Vitality, Bleeding, row effects). Reaction `BOOSTED_BY_OTHER` follows a boost from another card's ability or from Vitality, never from the card's own abilities or infusions; the boosted card hears it on the board, in the hand and in the deck. Reaction `UNIT_DAMAGED` follows a board unit's power loss to damage (armor that absorbs all of it, or a Shield, doesn't count). `GameState.damageThisTurn(side)` and `boostThisTurn(side)` total the damage (armor included) and the board boosts the units on a side took during the current turn, by anyone; they reset when a turn starts. `GameState.createOffers(player)` (3 by default) is how many cards `ctx.create` offers; `ctx.setCreateOffers(n)` (`SetCreateOffers`) changes it for the rest of the match. `Abilities.evolveAfterWin` evolves a hand or deck card at the start of the round after its controller won one (`Conditions.wonLastRound`: a tie counts when it gives both players the round). The engine skips the listener scan for a reaction no script or infusion hears (`ScriptTable.heard`).
- **Play history and cards given away** (ADR 0032): `GameState.plays(player)` lists the card ids a player played this match in order (from any zone, created cards included; Spawns are no plays), `timesPlayed(player, cardId)` counts one of them, `playsThisRound(player)` counts the round's plays and restarts with each round. `ctx.moveToHand(id, player)` (`MoveToHand`) moves a deck card to the end of `player`'s hand, where it becomes theirs (`CardMoved`, a `DECK_CHANGED`); a full hand keeps nothing.
- **The rightmost hand card** (ADR 0033): `GameState.rightmostPlay(player)` is the instance a player last played from the right end of their hand, or -1 when that play took another hand card. It is noted for the turn's card and for plays from the hand by effects, before the card leaves the hand; a reaction to the play compares it with the played card.
- **The last primitives** (ADR 0034):
  - **Banked charges.** Charges given to a hand or deck card with a charged Order wait in `GameState.bankedCharges` (`ChargesChanged`) and join its Order when it enters the board; charges left on the board are lost when it leaves.
  - **Targeted.** Reaction `TARGETED` follows every answered target question, before the answer resolves (subject: the chosen card; amount: the instance that asked).
  - **Optional questions.** `ctx.chooseOptional` and `ctx.chooseUpToOptional` add `PendingChoice.DECLINE` (-1) to the options: it picks nothing and ends the question. `ctx.ask(step)` asks a yes/no question (`ChoiceKind.OPTION`, options `EffectContext.YES_NO` = 1, 0; event `OptionRequested`).
  - **Deck shuffle.** `ctx.shuffleDeck(player)` (`ShuffleDeck`, `DeckShuffled`).
  - **Remembered cards.** `ctx.remember(card)` and `ctx.forget(card)` (`Remember`, `Forget`, `MemoryChanged`) keep instance ids per card in `GameState.remembered(id)`, wherever it goes.
  - **Power rules.** `CardScript.fixedPower` ignores boosts, damage to power, set and healed power from other cards and from nobody (armor still takes damage). `CardScript.powerIsArmor` sets a board unit's power to its armor whenever either changes, and on entering the board; with no armor it is destroyed.
  - **Moves across ownership.** `ctx.sendToGraveyard(id, player)` (`SendToGraveyard`) moves a board, hand or deck card to `player`'s graveyard; from the board it leaves without a Deathwish. `ctx.moveToHand` also takes graveyard cards. `ctx.summonFrom(id, from, player, row)` Summons onto either side.
  - **Histories.** `GameState.spiedBy(player)` lists the units a player's abilities gave Spying (status, Seize, Spawn with Spying, a deck card's pending Spying). `GameState.ordersThisTurn()` lists the cards whose Order was used this turn.
  - **Create offers.** A Create's callback reads `ctx.offers()` ("the rest"); `ctx.createInHand(cardId, player)` creates into either hand.
  - **Statuses off the board.** A status given to a hand or deck card waits in `GameState.pendingStatuses` (`PendingStatusChanged`, no reactions) and is gained when the card enters the board. A unit that enters Locked runs no Deploy and no Summon ability. A Lock waiting in the hand ends with the round. Doomed off the board keeps its own rule.
  - **Transformed sources.** A queued question, Create or continuation whose card has transformed since (its script has no such step) fizzles.
- **Rule variants** (ADR 0036): `RuleSet.variants()` holds the `RuleVariant` switches for the weakly sourced client rules D10–D18 (see the client research). None is on in `RuleSet.STANDARD`. They cover:
  - turns of a passed player;
  - no pass after an action;
  - reactions after the whole ability (`AbilityEnd` markers in the queue);
  - Shupe's 3 of 5;
  - random ties (`Board.pickTied`, `highestOne`, `lowestOne`, which scripts reach through `EffectContext`'s methods of those names);
  - Bleeding and Vitality as statuses, and the reads of Bleeding and Frost the scripts share (`common.Statuses`);
  - halves rounded up (`Abilities.half`);
  - Locked round-end abilities;
  - Immunity in the deck (`Targets.respectingImmunity`).
- **Safety net.** More than 100,000 effects in one action throws: a script loops.

### Current limits

- Artifacts without a script are not playable.
- Choices in round-start and game-start abilities are not supported. Every in-scope card (Neutral, Northern Realms, Nilfgaard) has a script since ADR 0034; Monsters, Skellige and Scoia'tael cards fail the coverage gate.

## Actions

| Action | Legal when | Effect |
|---|---|---|
| `Mulligan(instanceId)` | Mulligan phase, card in the active player's hand, mulligans left, eligible replacement exists | Swap with the topmost eligible deck card; blacklist the card id for this phase |
| `EndMulligan()` | Mulligan phase | Finish the active player's mulligan |
| `PlayCard(instanceId, row, index)` | Turn phase, no card played yet, unit in the active player's hand, row not full, `0 ≤ index ≤ row size` | Card to the row at `index`; Deploy resolves; the turn ends unless an order is usable |
| `PlaySpecial(instanceId)` | Turn phase, no card played yet, scripted special card in the active player's hand | Card to the graveyard; its effect resolves; the turn ends unless an order is usable |
| `UseOrder(instanceId)` | Turn phase, usable order (see Effects) | Order resolves; the turn goes on |
| `EndTurn()` | Turn phase, a card was played this turn | Turn ends |
| `Pass()` | Turn phase, no card played this turn | Pass for the round; turn ends |
| `UseLeader()` | Turn phase, the leader script has an Order with charges left and no cooldown | Leader ability resolves; the turn goes on |
| `Choose([option])` | A choice is pending (then it is the only legal action); exactly one listed option | The ability continues with that option |

`legalActions` order is deterministic. In the mulligan phase it lists the hand cards in hand order, then `EndMulligan`. With a pending choice it lists one `Choose` per option, in the script's order. In a turn it lists, before the card is played, for each hand card: a unit's melee positions 0..n, then ranged positions 0..n, or a playable special's `PlaySpecial`; then `UseOrder` for each usable order of a board card in board order; `UseLeader` if usable; and `Pass` (before the card) or `EndTurn` (after it) last.

## Events

| Event | Meaning |
|---|---|
| `CoinFlipped(firstPlayer)` | Coin flip result |
| `RoundStarted(round, firstPlayer)` | Round begins; `firstPlayer` mulligans and plays first |
| `CardDrawn(player, instanceId, cardId)` | Top deck card to the end of the hand |
| `DrawSkipped(player, reason)` | No draw: `HAND_FULL` (card stays in the deck) or `DECK_EMPTY` |
| `MulliganStarted(player, mulligans)` | Player starts mulliganing |
| `MulliganSwapped(player, returnedInstanceId, drawnInstanceId, handIndex, mulligansLeft)` | One mulligan |
| `MulliganEnded(player)` | Player finished mulliganing |
| `TurnStarted(player)` | Turn begins |
| `CardPlayed(player, instanceId, cardId, row, index)` | Card from hand to a row |
| `SpecialPlayed(player, instanceId, cardId)` | Special card from hand (already in the graveyard) |
| `OrderUsed(player, instanceId, chargesLeft)` | Order or leader ability activated; −1 = unlimited |
| `AbilityTriggered(instanceId, trigger)` | An ability starts resolving: Deploy, Order, Deathwish, turn end, Timer, Summoned, Exposed, Deathblow, Grace |
| `ChoiceRequested(player, source, options)` | An ability waits for a choice |
| `Chosen(player, source, selection)` | The choice was answered (not for placements; the `CardPlayed` tells the row) |
| `StatusChanged(instanceId, status, gained)` | Status gained or lost (Shield lost to damage included) |
| `CardDestroyed(instanceId, side, from)` | A board unit was destroyed; a `CardMoved` follows |
| `CardSpawned(instanceId, cardId, side, row, index)` | A new instance appeared on a row |
| `CardSummoned(instanceId, cardId, side, row, index)` | A deck card was summoned onto a row |
| `CardKept(instanceId, side, zone)` | A Resilient unit stayed on the board at round end |
| `PlacementRequested(player, instanceId, rows)` | A unit played from the deck waits for its row |
| `ShuffledIntoDeck(instanceId, owner)` | A card was shuffled into its owner's deck |
| `VitalityChanged(instanceId, oldTurns, newTurns)` | Vitality (positive) / Bleeding (negative) changed |
| `ChargesChanged(instanceId, oldCharges, newCharges)` | An effect added Order charges |
| `RowChoiceRequested(player, source, rows)` | An ability waits for a row; options are `RowRef` codes |
| `CreateRequested(player, source, cardIds)` | A Create effect offers these card ids |
| `CardCreated(instanceId, cardId, player, zone)` | A new instance was created for `player` in `zone`: the hand or the deck, or banished, to be played next (ADR 0093) |
| `CooldownChanged(instanceId, oldCooldown, newCooldown)` | An effect changed an Order's cooldown |
| `CardTransformed(instanceId, oldCardId, newCardId)` | An instance became another card |
| `RowEffectSpawned(side, row, effect, turns)` | A row effect was put on a row |
| `RowEffectTriggered(side, row, effect, turnsLeft)` | A row effect acted at the start of its owner's turn |
| `RowEffectEnded(side, row, effect)` | A row effect ran out, was replaced or was cleared at round end |
| `CardsSwapped(first, second)` | Two board cards traded places |
| `CardPutInDeck(instanceId, owner, from, top)` | A card went to the top or bottom of its owner's deck |
| `TimerChanged(instanceId, oldTurns, newTurns)` | An effect set a unit's Timer |
| `CardRevealed(instanceId, cardId, owner)` | A card was shown to both players |
| `FacedDown(instanceId)` | The hand card about to be played lies face down (`Ambush`, ADR 0111); its `CardPlayed` follows |
| `CardFlipped(instanceId, cardId)` | A face-down board card turned face up (ADR 0111) |
| `CooldownTicked(instanceId, oldCooldown, newCooldown)` | An Order cooldown went down at the start of its owner's turn |
| `MarkedDoomed(instanceId)` | A card off the board was given Doomed |
| `PendingStatusChanged(instanceId, status, gained)` | A hand or deck card gained or lost a status it will enter the board with |
| `OptionRequested(player, source, options)` | A yes/no question waits (1 = yes, 0 = no) |
| `DeckShuffled(player)` | An effect shuffled a deck |
| `MemoryChanged(holder, card, remembered)` | A card started or stopped remembering another |
| `CardMoved(instanceId, fromSide, from, toSide, to, toIndex)` | Any other zone change: board to graveyard or banished, row to row |
| `PowerChanged(instanceId, old, new, cause, source)` | Power change; cause `DAMAGE`, `BOOST`, `SET`, `HEAL` or `RESET`; `source` is the instance whose ability boosted or damaged it, else `-1` |
| `ArmorChanged(instanceId, old, new, cause)` | Armor change; cause `DAMAGE`, `BOOST` (gain) or `RESET` |
| `Passed(player, automatic)` | Player passed; `automatic` when the hand was empty |
| `TurnEnded(player)` | Turn over |
| `RoundEnded(round, score0, score1, outcome, roundWins0, roundWins1)` | Round scored |
| `Conceded(player)` | `player` gave the match up (`Engine.concede`, not an action: either player, at any time; ADR 0095); a `MatchEnded` for the other player follows |
| `MatchEnded(result, roundWins0, roundWins1)` | Match over |

Events include hidden information (drawn card ids). Hiding the opponent's cards is the view's job; the console's `EventNarrator` does it.

## Deck validation

`DeckValidator(rules).validate(deck)` returns a list of `DeckViolation`s, empty if the deck is legal:

- `WrongCardType` — a slot holds the wrong card type;
- `NeutralLeader` — the leader belongs to Neutral;
- `ForeignFaction` — a card is neither the leader's faction nor Neutral;
- `TooFewCards` — fewer than 25 main cards;
- `TooFewUnits` — fewer than 13 units;
- `ProvisionsExceeded` — main cards plus stratagem cost more than 150 + the leader's provision value;
- `TooManyCopies` — more than 2 copies of a bronze or 1 of a gold;
- `NotImplemented` — the card fails the coverage gate.

"One stratagem" is structural: `Deck` has exactly one stratagem slot.

## Replays and invariants

A replay is the ruleset, a seed, both decks as card ids, the action list and a concession, if any (ADR 0095). The text format (`ReplayFormat`), version 2:

```
tavern-replay 2
seed 2026
rules rounds-to-win 2 max-rounds 3 row-limit 9 hand-limit 10 initial-draw 10 round-draw 3 first-mulligans 3 second-mulligans 2 later-mulligans 2 extra-mulligans 1 tie-gives-both true min-deck-size 25 min-units 13 base-provisions 150 bronze-copies 2 gold-copies 1 stratagems 1 variants none
deck 0 leader 100 stratagem 101 cards 1000 1000 1001 …
deck 1 leader 200 stratagem 101 cards 2000 2000 2001 …
action mulligan 4
action end-mulligan
action play 12 melee 0
action choose 31
action order 12
action special 7
action end-turn
action pass
concede 1
end
```

The `rules` line names every number of the `RuleSet` and its variants (`none`, or labels separated by commas). A `concede <player>` line may follow the last action. Version 1 had neither; it reads as the standard ruleset. `ReplayRunner.run(replay)` re-applies the replay under its own ruleset, then the concession, and returns the final hash; replays of scripted matches need an engine with the same scripts. The golden replay `rules/src/test/resources/golden/m1-vanilla.replay` must reach the hash in `ReplayRunnerTest.GOLDEN_HASH` (changed twice on 2026-10-03 when the hash gained the turn counter, board data, timers, Vitality/Bleeding and the turn-ending flag; and a third time when leaders and stratagems became instances and the coin flip winner's stratagem started taking a melee slot).

`InvariantChecker.check(state)` verifies:

- every row holds at most 9 cards and every hand at most 10;
- every instance is in exactly one zone, and its recorded location matches;
- cards off the board (outside the command zone) carry no board data (statuses, charges, cooldown, entered turn, timer, Vitality/Bleeding);
- a turn is half-ended (`endingTurn`) only while a choice is pending;
- the queue is empty unless a choice is pending;
- the flow is consistent: a pending choice belongs to the active player; otherwise the active player has not passed and has cards (or already played a card this turn), and a result exists exactly when the match is over.

## Running

- Console match: `./gradlew :sim:run --console=plain -q --args="--seed 42 --save /tmp/match.replay"` (scripted decks; `--variants all` or a label list for rule variants; `--decks vanilla` for the M1 decks, `--decks keywords` / `--decks standard` for the batch 4 and 5 decks). Commands: `mull <hand#>`, `done`, `play <hand#> <melee|ranged> [pos]`, `play <hand#>` (special), `order <melee|ranged> <pos>`, `leader`, `choose <n>` (also picks the row of a unit played from the deck), `end`, `pass`, `board`, `help`, `quit`. Numbers are 1-based, as printed. The board shows armor and statuses (`Ballista 4 +2a [Shield]`).
- Batch: `./gradlew :sim:batch --args='10000 1'` (third argument `vanilla`, `keywords` or `standard` for the other deck sets, then the AI tier of each player, then the rule variants: `none`, `all` or labels such as `random-ties,halves-round-up`). It reports wins, actions, rounds and failures, and exits with status 1 on any failure. 10,000 scripted matches take about 5 s.

## Client research (sweep of 2026-10-05)

The October 2026 sweep checked open items against the publisher's patch notes (9.3–11.10), card tooltips available for the 14.x client, the community glossary and Steam threads. Its source list records article and card IDs. [Research sweep](research/client-rules-sweep-2026-10-05.md#sources)

- **official**: CDPR patch notes, or current card text and tooltips;
- **community**: Steam threads, the fandom glossary or fan sites;
- **beta**: a 2016–17 rule with no later source;
- **inference**: follows from the definitions, but no source says it;
- **not found**: no source at all.

The items it settled carry a "Sweep:" note in the table of the next section. Rows 265–267 are new. "Not found" items stay open; they need a test in the client itself.

### Settled, and the engine already agrees

| Rule | Evidence | Rows |
|---|---|---|
| Plays from the deck or graveyard, and Spawn-then-play, count as plays; exceptions are per card (Mutagenerator ignores Disloyal units, Boholt ignores Soldiers the opponent Spawns on your side) | official: 9.3, 10.8, 10.10, 10.11 | 54, 213, 215, 225, 232, 238 |
| A Timer restarts only when its text says "reset the Timer" | official: Queen Meve 14.9 | 22 |
| Row hazards end at round transition | official: 10.11 (Tir ná Lia re-Spawns "the amounts lost during the last round transition") | 61 |
| Infused abilities don't work from the graveyard; Lock disables them | official: 10.7, 10.8 | 83, 84 |
| Seize and opposite-row moves go to the same row type on the other side; on a full row the move fails and the rest of the ability still resolves | official: 10.5 (Cat Witcher Saboteur); community: glossary | 37, 114 |
| "Draw a card, then …" skips the second step if nothing was drawn | official: 10.5 | 104 |
| Doomed also applies to non-units | official: 10.5 | — |
| Patience keeps growing for the rest of the game; Alumni reads the highest value reached | official: tooltip, Price of Power page | 70 |
| A Grace met while Locked fires once the unit is Purified | official: 10.8 | — |
| Initiative = no Order used this turn (the glossary's "first action" is older) | official: 10.1 | 58 |
| The starting player gets the stratagem (Tactical Advantage by default) | community: glossary | 2 |
| Deithwen Arbalest damages one unit at a time when several statuses arrive at once | official: 11.10 | 75 |
| Princess Adda ignores moves between rows on the same side | official: 11.10 | 199 |
| Ornate Censer counts the turn's totals with no "you" | official: 10.7 text | 204 |
| Hen Gaidth Sword banishes on Deathblow even with a soul stored | official: 10.8 | 128 |
| Olgierd: Immortal loses armor to damage that exceeds it | official: 9.6 | 251 |
| Damien resets a leader ability on Cooldown; Van Moorlehem Servant can't copy Infused; Rosa and Edna's Deathblow copies are Doomed; Affan respects Immune Soldiers; Emhyr's Devotion refreshes his Order at turn end; Guillaume's self-boost works with no enemy target | official: 10.8–11.10 | 99, 123, 193, 223 |
| Shield vs. a Bleeding tick: Shield blocks the next damage and Bleeding is damage, so the engine's reading (Shield blocks it) is the likely one | inference | 23 |

### Where the engine differs from the evidence

D1–D9 (official evidence) are done: [ADR 0035](adr/0035-client-rules-from-patch-notes.md). For them the engine column gives the behaviour before it. D10–D18 are rule variants ([ADR 0036](adr/0036-rule-variants.md)). The engine column is the standard behaviour; a `RuleSet` with the variant (`RuleSet.STANDARD.with(…)`, batch argument 6, console `--variants`) switches to the client behaviour column.

| # | Evidence | Client behaviour | Engine (D1–D9: before ADR 0035) | Rows |
|---|---|---|---|---|
| D1 (done) | official: 10.5 | Timers trigger before **all** other end-of-turn effects. A unit that a Timer Summons (Portal, Megascope) still gets its own turn end that turn | `queueTurnEnd` runs each unit in board order (Vitality/Bleeding, Timer, ability), so another unit's turn end can come before a Timer. The list is fixed when the turn end is queued, so a Summoned unit misses its turn end | 21, 57 |
| D2 (done) | official: tooltip (the card database 202990) | Patience: at the end of your turn, if the Order **was not used this turn**, +1 | Grows while `charges != 0`. A spent single-use Order stops growing. A Cooldown Order (charges −1) grows even on the turn it was used | 69 |
| D3 (done) | official: tooltip; 9.6 | Leticia's extra Patience is applied **at the end of the turn**. Her reset Order doesn't raise her own Patience | The extra value is given at once, only to allies whose Order is unused at that moment. Excluding herself already matches | 71 |
| D4 (done) | official: 10.8; Grace definition (10.7) | An `Order (Grace n)` can't be used before the Grace is met. Grace fires "the first time", so once met the Order should stay usable (inference) | `Abilities.grace(n)` checks the current power, so the Order is locked again when the power drops below n. The triggered-Grace marks could carry this instead | 134, 212, 223, 232 |
| D5 (done) | official: 10.8 | Stockpile doesn't reduce the Cooldowns of Locked units | `changeCooldown` ignores Lock (Stockpile, Resupply, every `reduceCooldown`) | 265 |
| D6 (done) | official: 10.8 | Replay resets a card only after it leaves the battlefield, so a Doomed unit is banished (Teleportation). A Purified token is not | `returnToHand` from a row never checks Doomed, so a Doomed unit goes back to the hand | 153, 168 |
| D7 (done) | official: 10.8, 10.12 | Cards that Scenarios, Locations and units Spawn onto the play stack queue **behind** what is already there | Effects an effect produces go to the front (depth-first), `createAndPlay` included | 14 |
| D8 (done) | official: 11.1 | Vandergrift's Blade doesn't destroy itself without boosting when the played unit was killed after being played | It always destroys itself, even when the boost fizzled | 266 |
| D9 (done) | official: card text (Homecoming; the card database 112101) | Ciri: "when you lose a round, move self back to your hand", from the battlefield | She returns from the graveyard at the start of the next round, even if she was destroyed earlier in the round | 101 |
| D10 (variant `passed-player-turns`) | community: Steam 2024 (a 2020 thread disagrees) | A passed player still gets automatic turns each cycle while the opponent plays: turn start (row hazards, start abilities) and turn end (Vitality/Bleeding, Timers, end abilities), with no actions. After the second pass no extra turn follows. The Sangreal hook "once both players have passed" fits this model | A passed player gets no more turns: their turn-start and turn-end effects stop, and so do the row effects on their side | 27, 60 |
| D11 (variant `no-pass-after-action`) | community: Steam 2020–21 | You can pass only if you haven't played a card, used the leader ability or triggered an action this turn | `Pass` is legal after Orders and the leader ability, as long as no card was played | 267 |
| D12 (variant `reactions-after-ability`) | community: Steam 2020 | Reactions (Berserk, Dagur) wait until the whole triggering ability has resolved, not just its first hit | Reactions follow each resolved primitive, in front of the rest of the ability | 14, 26 |
| D13 (variant `shupe-three-of-five`) | community: fan site (weak) | Each Shupe form offers 3 of its 5 abilities at random | All five are offered | 111 |
| D14 (variant `random-ties`) | beta: "Highest" keyword, the publisher's 2017 post; nothing for the live client | Single-target "highest/lowest" ties are broken at random. Effects that hit all highest units (Geralt: Igni) hit every tied unit | The first tied unit in board order (Frost, Fog, Curse of Corruption, Warritt, Count Caldwell). The sweep suggests random with the match PCG32 behind a switch | 44, 52, 59, 143, 229 |
| D15 (variant `bleeding-and-vitality-are-statuses`) | inference | Bleeding and Vitality are statuses in the client's status list | Scripts disagree with each other. They count for Deithwen, Imposter and Redanian Secret Service, but not for Tesham Mutna Sword, Admiral Rompally or Guillaume's Order | 75, 96, 135, 189, 195, 223 |
| D16 (variant `halves-round-up`) | no source (the sweep's brief assumes "fractions round up") | Halves round up? | Guillaume and Triss: Meteor Shower round down. No in-scope text says either way (only Coins say "rounded down") | 210, 223 |
| D17 (variant `locked-round-end`) | official, indirect: 10.9 | Locked Veteran units still change at round transition, so Lock may not stop round-transition abilities | "At the end of the round" skips Locked units | 116 |
| D18 (variant `immunity-in-deck`) | official: 10.11 | Spotter respects Immunity on the deck units it looks at | `Targets.topUnits` offers every unit. A printed Immunity is board data, so deck cards don't carry it | 120 |

### Still unknown

The sweep found nothing for these. They keep their current behaviour and stay on the list for a test in the client:
- stratagem row, position and lifetime (row 30; the only hint is that Radeyah's Melee mode Spawns it on the Melee row);
- row and position of effect plays (31);
- Deathwish vs. Deathblow order, Deathblow per kill, and kill credit for Poison, Bleeding and set-to-0 (34–36);
- Exposed on non-damage armor loss or on a lethal hit (40; ADR 0023's `LoseArmor` stays without Exposed);
- Meve's Timer set to 0 (64);
- spawned copies' statuses (19);
- mulligan details and mulligans as deck moves (3, 4, 87, 125, 214);
- Seize position (37);
- start-of-game hook timing (124, 127, 203);
- Tibor and Shackles order, and Eltibald's point of view (84, 85);
- Knighthood's count (33);
- Royal Inspiration's reset (98);
- Allgod chosen vs. random (236);
- Knickers (250: a weak community claim that he jumps from the deck at random after 3–4 plays);
- the long "nothing found" card list in section 3 of the sweep.

Card texts quoted from patch notes before 12.x may have changed since, in Balance Council patches. The dump (14.4.0) wins for card values and text.

## Discrepancies to verify against the client

These are decisions M1 made where the original's behaviour is unknown or uncertain. Each needs checking against the live client and a fix (or a `RuleSet` switch) if it differs. "Sweep:" notes give the result of the [client research](#client-research-sweep-of-2026-10-05); D1–D18 refer to its table of differences.

| # | Topic | M1 behaviour | To verify |
|---|---|---|---|
| 1 | Starter after a tied round | The player who did not start the tied round starts the next | Who starts after a tie |
| 2 | Coin flip and stratagem | The coin flip winner starts round 1, gets 3 mulligans (the other 2) and, from M2, Tactical Advantage | Which player gets the stratagem and the extra mulligan. Sweep (community): the glossary gives it to the starting player; the extra mulligan is not covered |
| 3 | Mulligan counts | Round 1: 3/2. Rounds 2–3: 2 each + 1 per round-start card skipped because of the hand limit | Exact numbers per round. Does an empty deck also grant extras? Do unused mulligans carry over? (M1: no). Sweep: not found |
| 4 | Mulligan replacement | Topmost deck card whose id is not blacklisted; the returned card goes to a random deck position | Random position or bottom? Is the replacement the top card or random? Sweep: not found |
| 5 | Mulligan order | Sequential: round starter first, then the other player (the client is simultaneous) | Rules-neutral for vanilla; check once effects react to mulligans |
| 6 | Overdraw | A card not drawn because of the hand limit stays in the deck (not burned) | Overdraw behaviour |
| 7 | Auto-pass | Only for an empty hand at turn start. A hand of only unplayable cards needs an explicit pass | Client behaviour with unplayable hands. Sweep (community): an optional client setting auto-passes when no action is left; a round also ends when both hands are empty. See D11 and row 267 |
| 8 | Graveyard order at round end | Side 0 first, melee before ranged, left to right | Order matters for Deathwish resolution in M2 |
| 9 | Stat reset | Power and armor reset to base when a card leaves the board for the graveyard | Armor reset; whether tokens are banished instead (M2) |
| 10 | Deck count and provisions | The stratagem does not count towards the 25 cards but its provisions count towards the limit; the leader's provision value is the bonus | Stratagem provision cost and counting |
| 11 | Match end without a winner | After round 3 the match ends even if nobody has 2 wins (only possible if ties give no round win) | Not reachable with standard rules |
| 12 | Row placement | Units may be played to either row at any position | Rows are free in the current client; check cards with row restrictions in M2 |
| 13 | Plain `Order:` | Without Charge or Cooldown an order can be used once while the unit stays on the board | Single use, or once per turn? |
| 14 | Resolution order | Depth-first: effects caused by an effect (Deathwish) resolve before the rest of the ability; a created play (`createAndPlay`) waits behind the queue (ADR 0035) | Order of a Deathwish against the remaining targets of a multi-damage ability. Sweep: official (10.8): Spawned plays queue behind the stack (D7, done); community: reactions wait for the whole ability (D12); variant `reactions-after-ability` (ADR 0036) |
| 15 | "a unit" | Any unit on either side except the card itself | Whether a unit's own Deploy may target itself |
| 16 | "a unit with a status" | Any status bit counts, Zeal included | Whether Zeal counts as a status |
| 17 | Auto end of turn | After the card the turn ends by itself unless an order is usable | The client may always wait for "end turn" when any order exists |
| 18 | Empty hand and orders | A player with an empty hand at turn start is auto-passed even with usable orders | Whether the client lets orders be used first. Sweep: not found |
| 19 | Spawned copies | A base copy enters with the card's statuses (Immortal Cavalry's copy has a Shield) | Base-copy statuses. Sweep: not found |
| 20 | Inspired targets | Landsknecht's and Royal Guards' Inspired is checked when the target is chosen | Checked at activation or at resolution |
| 21 | Turn-end order | Every Timer first (board order), then per unit in board order: Vitality/Bleeding, Patience, the turn-end ability (ADR 0035) | Order within a unit and across units. Sweep: official (10.5): Timers fire before all other turn-end effects; done (D1) |
| 22 | Timer repeat | `Timer n` fires once | Does it restart? Sweep: settled. Only text that says "reset the Timer" restarts it (Queen Meve, 14.9); matches |
| 23 | Bleeding and Shield | A Shield blocks a Bleeding tick (armor does not) | Whether Bleeding ignores Shield too. Sweep: not found; Shield blocks the next damage and Bleeding is damage, so the engine's reading is the likely one |
| 24 | Resilience | Power and armor go back to base; other statuses, charges and counters stay | What else a kept unit loses |
| 25 | Disloyal perspective | Abilities belong to the player who played the card ("allied" = theirs); "this row" is the row it sits on | Perspective of Disloyal abilities |
| 26 | Multi-target order | Pick, apply, next pick (distinct targets) | Pick all first, then apply? Sweep (community): reactions wait for the whole ability (D12); variant `reactions-after-ability` (ADR 0036) |
| 27 | Pass and turn end | Passing (and the automatic pass) runs the player's turn-end effects | Whether a pass is a turn end for these effects. Sweep (community, 2024): a passed player still gets automatic turns with turn-start and turn-end effects; the engine differs (D10); variant `passed-player-turns` (ADR 0036) |
| 28 | Reactions and Deploy | "Whenever you play …" reactions resolve before the played card's Deploy | Order in the client |
| 29 | Leader charges | Charges can be spent back to back in one turn | Once per turn? |
| 30 | Stratagem | The coin flip winner's stratagem sits at the left of their melee row, takes a slot and stays (spent) until round end | Slot, position and lifetime. Sweep: not found; Radeyah's Melee mode Spawns a stratagem on the Melee row (10.9), a hint only |
| 31 | Deck plays | A unit played from the deck goes to the right end of a chosen row (no position choice) | Position choice. Sweep: not found |
| 32 | Round-start draws | Do not trigger "whenever you draw" reactions | Client behaviour |
| 33 | Knighthood | Boost = allied Knights on the board when the Knight is chosen + 1 | Counted after the play? Sweep: not found |
| 34 | Poison credit | A unit destroyed by a second Poison is credited to nobody (no Deathblow for the poisoner) | Does it count as the poisoner's kill? Sweep: not found |
| 35 | Deathblow order | The victim's Deathwish resolves before the killer's Deathblow | Order in the client. Sweep: not found |
| 36 | Deathblow per kill | A card that destroys several units (Arachas Venom's adjacent damage, a Duel) runs its Deathblow once per kill | Once per kill or once per ability? Sweep: not found |
| 37 | Seize placement | The seized unit goes to the right end of the same row on the seizer's side; fizzles on a full row | Position; full-row behaviour. Sweep: same row type confirmed (glossary); on a full row the move fails and the rest resolves (10.5). Position not found |
| 38 | Duel order | The card's side strikes first; damage equals current power, armor and Shield apply | Who strikes first; armor in a Duel |
| 39 | Grace at entry | A unit that enters with enough power fires its Grace before its Deploy | Order against Deploy. Sweep: Grace fires at once if met on entry (10.7); its order against the Deploy is not found |
| 40 | Exposed and death | Exposed does not fire when the same hit also destroys the unit | Client behaviour. Sweep: not found |
| 41 | Crew and Odrin | "Between two Soldiers" means both direct neighbours are Soldiers; a unit next to Odrin is crewed | Odrin's exact rule; non-unit neighbours (stratagem) |
| 42 | Bonded | "You control a copy" means another copy on the controller's board (not hand or deck) | Client behaviour |
| 43 | Immunity | Only choices skip Immune units; random picks and "all units" effects still hit them | Whether random picks skip Immune units |
| 44 | "Highest-power" ties | The first in board order | Random on a tie? Sweep: nothing for the live client; the beta rule was random. "All highest" effects hit every tied unit. See D14; variant `random-ties` (ADR 0036) |
| 45 | Create offers | Up to 3 distinct cards; fewer when the source is smaller | Can offers repeat? Exactly 3 always? |
| 46 | Created unit without room | Stays out of the game (banished) | Client behaviour |
| 47 | "a row" | Any of the four rows; "an allied/enemy row" one side's two | Whether empty rows are offered |
| 48 | Inspirational Ballad | One random pick per category; the same unit may be picked twice | Distinct units? |
| 49 | Philippa: Blind Fury | The random 3/2/1 hits are drawn when the first target is chosen, among the enemy units then | Drawn one by one after each hit? |
| 50 | "if the Order is not used" | A charge is left (Kerack City Guard, Egmund) | Per turn or for the whole stay? |
| 51 | Coën | "all allied units with power equal to Coën" excludes Coën | Client behaviour |
| 52 | Curse of Corruption | On a tie the first unit in board order is destroyed | Random, or all tied units? Sweep: see D14; variant `random-ties` (ADR 0036) |
| 53 | Artifacts | Played like units onto a row slot; no power; leave at round end unless Resilient | Slot rules, interaction with "adjacent" |
| 54 | Plays from other zones | Not the turn's card; a graveyard card is played for the ability's controller and keeps its owner | Client behaviour. Sweep: settled. Plays from the deck or graveyard and Spawn-then-play count as plays (9.3, 10.8, 10.10); matches |
| 55 | Transform | A transformed board card counts as entering this turn (an Order without Zeal waits) | Whether Transform resets the entered turn |
| 56 | Cow Carcass | Its "end of your turn" runs at the end of the turns of the side it sits on (the opponent's) | Whose turn. Sweep: its turn-end timing was fixed and its Timer removed (10.8); whose turn is not stated |
| 57 | Portal | Summons go to the right end of the row, not left/right of the Portal | Position. Sweep: official (10.5): a unit a Timer Summons gets its own turn end (D1, done). Position not found |
| 58 | Initiative | Only Orders and leader abilities count (no Fee or Spring yet) | Sweep: the 10.1 wording (no Order used this turn) is newer than the glossary's "first action"; matches |
| 59 | Row effect ties | Frost and Fog hit the first of the tied units in board order | Random among the tied units? Sweep: see D14; variant `random-ties` (ADR 0036) |
| 60 | Row effects and passing | A row effect acts only at the start of its owner's turns, so it stops while the owner has passed | Does it still tick after a pass? Sweep (community): if a passed player still gets automatic turns (D10), their row effects keep acting; variant `passed-player-turns` (ADR 0036) |
| 61 | Row effects at round end | Every row effect ends with the round | Do they carry over? Sweep: settled. Row hazards end at round transition (10.11); matches |
| 62 | Round-start abilities | They run after the board is cleared and before the round's draws, so an Echo card is drawn at once | Before or after the draws and the mulligan? Sweep: not found |
| 63 | Flanking | "Adjacent to only one card" counts any card next to it (units, artifacts, the stratagem) | Only units? |
| 64 | Timer set to 0 | Reducing a running Timer to 0 fires it at once (Queen Meve) | Or at the next turn end? Sweep: not found |
| 65 | Joachim de Wett | The played unit is boosted after its Deploy | Before? |
| 66 | Smoke Them Out! | "Also boost the Volunteers by 1" spawns them at 3 power (no `BOOSTED` reactions) | A real boost after the spawn? |
| 67 | Echo | The returned card is Doomed for good, even after Purify on the board | Client behaviour |
| 68 | The Last Wish | With one card left in the deck it is played and nothing is banished | Client behaviour |
| 69 | Patience | Grows if the Order was not used this turn (a spent Order too), also on the turn the unit was played; not while Locked (ADR 0035) | Per turn ("this turn's Order unused") or for the whole stay? Sweep: official tooltip: grows if the Order was not used this turn; done (D2). On the turn played and while Locked: not found |
| 70 | Patience after the board | The value is kept when the unit leaves the board (Alumni reads "the highest Patience achieved") | Is it reset on leaving? Sweep: settled. The value persists, and Alumni reads the highest reached; matches |
| 71 | Leticia Charbonneau | At the end of the turn, allied Patience units whose Order is unused this turn grow by 1 + her value instead of 1 (units played later included; not herself) (ADR 0035) | At the end of the turn, units played later included. Sweep: official: applied at the end of the turn; since 9.6 her reset doesn't raise her own Patience. Done (D3) |
| 72 | Practice Makes Perfect | "Units with Patience you played" = own Patience units now on the board, in the graveyard or banished | A real count of plays |
| 73 | Counter | The counter counts removed Counters; the ability stops at 0 Counters left | Client display and reset rules. Sweep: reset rules not found |
| 74 | Hubert Rejk | Leader abilities count as "an Order ability" | Client behaviour |
| 75 | Deithwen Arbalest | Vitality and Bleeding count as statuses | Client behaviour. Sweep: one unit at a time for simultaneous statuses (11.10) matches; for Bleeding and Vitality see D15; variant `bleeding-and-vitality-are-statuses` (ADR 0036) |
| 76 | Evolve | At the start of rounds 2 and 3 only, not round 1 | Round 1? |
| 77 | Scenario | One chapter per progressing play; only played units (not summoned or spawned) progress; after the last chapter it is destroyed | Client behaviour |
| 78 | Dwimveandra | "Set to the final chapter": the next progress runs the final chapter | Does it run the final chapter at once? |
| 79 | Keira Metz | The unique Spells are picked at random | Does the player choose? |
| 80 | Istredd | Draws min(value, deck size); then the player picks that many hand cards to shuffle back | Exactly "the same number" when draws fail |
| 81 | Alzur | The spawned unit comes from the collectible, implemented units | Tokens and unimplemented cards too? |
| 82 | Viraxas | "An allied non-Neutral unit's Order" excludes Viraxas itself; a reset gives back all charges and ends the cooldown | Client behaviour. Sweep: 10.8: Viraxas can't bypass Grace; the Order's own Grace check covers it (D4) |
| 83 | Infused off the board | Infused abilities and categories go with a card from the hand or deck onto the board, and are lost when it leaves the board | Kept in the graveyard? Sweep: settled. Infused abilities don't work from the graveyard (10.8); matches |
| 84 | Infused and Lock | Lock stops an infused reaction even when the Lock is the status that triggered it (Tibor's infusion and Dimeritium Shackles) | Order of Lock and the reaction. Sweep: Lock disables Infused abilities (10.7); the order with Shackles is not found |
| 85 | "Your" in infused text | The infused card's controller ("your opponent plays a card" for an enemy unit Eltibald infused means Eltibald's side) | Client behaviour. Sweep: not found |
| 86 | Toxicologist's copy | Creating the copy in the opponent's deck already triggers the infusion (1 damage) | Client behaviour |
| 87 | Deck changes | Mulligans, round draws, summons and plays from the deck don't count as "a card enters or leaves your deck" | Which moves count. Sweep: not found |
| 88 | Initiate's Deathwish | The copy's power counts the copy itself among "the Cultists your opponent controls" | Count before or after the copy |
| 89 | Squire | "The next unit you play" waits on the Squire (its counter) until a unit is played, even in a later turn; lost if the Squire leaves or is Locked | Client behaviour |
| 90 | Master of Ceremonies | Picks among gold units still in the deck at the start of the game | Client behaviour |
| 91 | Curses | A curse (`Order:` without charges) has one use; replacing a spent leader ability gives the curse its charge | Does the replacement keep the old ability's charges or use state? |
| 92 | Blessing of Chastity | "If your leader ability is not used" means not used during that turn | Never used this game? |
| 93 | Blessing of Patience | "Cooldown: 8": once the leader ability's charges are used up it gets one back and waits 8 of its controller's turns | How the client turns a charge ability into a Cooldown one |
| 94 | Blessing of Kindness | "The first time you play a unit each turn" counts plays from the hand and from effects; parity is read when the unit lands (before its Deploy) | Client behaviour |
| 95 | Toussaintois Hospitality | One boost of a random ally per boosted enemy unit, also for enemy self-boosts during the controller's turn | "One or more": once per ability? |
| 96 | Imposter | "Different statuses" count every status (Doomed and Zeal included) plus Vitality and Bleeding; the Locked unit counts among "enemy units with a status" | Which statuses count. Sweep: which statuses count is not listed (D15); variant `bleeding-and-vitality-are-statuses` (ADR 0036) |
| 97 | Morvran Voorhis | "Draw up to 3" draws as many as the deck and the hand allow, then returns that many | Can the player draw fewer? |
| 98 | Royal Inspiration | "If it triggered an allied unit's Grace" means the boosted unit's own Grace; the reduction (-1 per refresh) lasts the game | Does the reduction reset per round? Sweep: not found |
| 99 | Affan Hillergrand | "Play self instead" plays him from the deck (a placement) and gives Zeal after he lands | Client behaviour. Sweep: 11.10 text; respects Immune Soldiers (10.10); matches |
| 100 | Anna Henrietta | The copy is of the opponent's current leader ability (a replaced one included), with full charges | Their deck's leader instead? |
| 101 | Ciri | At the end of a round her controller lost, she goes from the board back to the hand (a round-end ability, so not while Locked); not from the graveyard (ADR 0035) | Client timing. Sweep: official text: from the battlefield when you lose; done (D9) |
| 102 | Regis | With Initiative the ability repeats until a pass destroys nothing | Once only? |
| 103 | Constructs played | "Each Construct you played this game" counts the controller's other Construct units on the board, in the graveyard or banished | A real count of plays |
| 104 | Sihil, Masterful Sihil | They go back to the hand only after a bronze card was played ("then" stops when the part before it did nothing) | Does the return happen without a bronze card? Sweep: 10.5 "Draw a card, then …" supports the "then" rule; no-bronze case not found |
| 105 | Sihil's transformation | At 3 damage with Initiative it transforms after the damage and its Deathblow, wherever it is then (graveyard or hand) | Client behaviour |
| 106 | Commander's Horn | The 5 units are an allied unit and up to two on each side of it on its row; the extra boost counts gold units adjacent before the boosts | Any unit as the centre? |
| 107 | Eskel: Pathfinder | "A primary category that is not in your starting deck": no card of the starting deck has that category | Only primary categories of the deck? |
| 108 | Doppler | A unit's primary category is the first of its definition's categories; units without one don't count | Client behaviour |
| 109 | Stregobor | "Each player draws a unit" draws the topmost unit of each deck, own first; a full hand draws nothing | Random unit? |
| 110 | Lineage | The card counts itself among the Dragons of the starting deck | Client behaviour |
| 111 | Shupe's Day Off | All three adventures are offered; the chosen adventure offers all five of its Shupe units, which is created and played. "No duplicates" compares the starting deck cards' current definitions | Three random abilities of five? Sweep (fan site, weak): 3 of the 5 abilities at random (D13); variant `shupe-three-of-five` (ADR 0036) |
| 112 | "A random row effect" (Shupe: Mage, Shupe: Hunter) | Any of the engine's row effects (Frost, Fog, Rain, Storm, Cataclysm, Dragon's Dream, since ADR 0111 Blood Moon), also on the player's own rows; boons are not modelled yet. Shupe: Hunter's enemy row is chosen | Hazards only? A random enemy row? |
| 113 | Shupe: Mage's random picks | "A random unit" (move) and "all other units" (split) exclude Shupe; the split deals 1 point at a time to a unit still on the board. The moved unit goes to the opposite row (item 114; ADR 0022 first moved it to the other row of its own side, fixed in ADR 0023). Spawned units come from the collectible units, specials of the transform from the collectible specials | Client behaviour |
| 114 | "The opposite row" | The same row on the other side of the board (as for Ocvist's Cataclysm). Moving there keeps every status, Spying included; only Seize toggles Spying | Client behaviour. Sweep: same row type on the other side confirmed; a full row fails the move and the rest resolves |
| 115 | A card moved into the other player's deck | It becomes that player's card: they draw and play it, and it goes to their graveyard (Infiltrator, Yennefer's Invocation) | Does the original owner get it back? |
| 116 | "At the end of the round" | Board cards that are not Locked, after the round's scores are recorded and before the board is cleared; the round starter's side first | Order between the sides; Locked units. Sweep: 10.9: Locked Veteran units still change at round transition (D17); variant `locked-round-end` (ADR 0036) |
| 117 | Ban Ard Tutor | A "unique special card" has no other copy in the controller's starting deck (created specials count as unique) | Not played before this game? |
| 118 | Sabrina's Inferno | "If any were destroyed" means fewer non-Specter units on the board after the pass than it hit | A real count of destroyed units |
| 119 | King Foltest | "The first time … each turn" counts both players' turns; the copy goes to the bottom of the deck, and with Devotion the bottom card is boosted by 1 | Client behaviour |
| 120 | Spotter | Its Order is used once; it looks at as many top units of the deck as the armor it lost, and a bronze Soldier boosts it instead of giving Vitality | Client behaviour. Sweep: 10.11: respects Immunity on deck units (D18); variant `immunity-in-deck` (ADR 0036) |
| 121 | Priscilla | "Reset its Cooldown" ends the cooldown and leaves the charges; heal by 4 stops at the base power | Client behaviour |
| 122 | Slave Driver | The Soldier's copy is spawned and played, so its row is chosen (not necessarily "this row") | Client behaviour |
| 123 | Emhyr var Emreis | "Order:" without charges is used once; with Devotion it is refreshed at the end of each of the controller's turns | Client behaviour. Sweep: 10.9 text matches |
| 124 | Start placement | After the shuffle, before the coin flip: "starts in your hand" is the top of the deck, so the card is in the opening hand; with two such cards the last placed is drawn first (leftmost). A mulligan can still return it to the deck | Client behaviour |
| 125 | Ring of Favor | A mulligan is no move "to the deck" (item 87), so it does not Banish the Ring | Client behaviour. Sweep: not found |
| 126 | Musicians of Blaviken | "Start on your Ranged row" is a Summon before round 1 (no Deploy); like any unit it leaves at the end of round 1 | Does it count as played? |
| 127 | Jan Calveit | The sort keeps the order of equal costs; "move up" happens after the shuffle and stops at the top | Client behaviour |
| 128 | Hen Gaidth Sword | The copy is of the unit stored before this play; the unit it kills now is stored for the next play (the counter keeps the card id) | Spawn the new soul at once? Sweep: banishes even with a soul stored (10.8); matches |
| 129 | Syanna | Her Order waits for the next unit played this turn, with or without a Deploy; the repeat is a reaction to the play, so it runs before the unit's own Deploy | Repeat after the Deploy? Sweep: the trigger order with Arachas Queen and Weavess was fixed (10.12); no rule stated |
| 130 | Regis: Bloodlust | Checked at the start of the next round, where a unit destroyed by the round end is in the graveyard | Client timing |
| 131 | Milton de Peyrac-Peyran | "The last boost you gave to an enemy unit this round" is the last boost of an enemy unit during his controller's turn this round | Boosts from the enemy's own cards? |
| 132 | Palmerin de Launfal | With Milton the choice among the top 3 cards includes the top card, so it covers "you may"; the boost comes before the play | Client behaviour |
| 133 | Tourney Shaelmaar | "Your starting faction" is the leader ability's faction; Shaelmaar does not count itself | Client behaviour |
| 134 | Windhalm of Attre | "Order (Grace 10)" is an Order used once, available once its Grace 10 has triggered during the stay on the board, also below 10 later; reaching it counts as a Grace (ADR 0035) | Usable again later? Sweep: official (10.8): no Order before the Grace is met; once met it should stay usable (inference, D4, done) |
| 135 | Tesham Mutna Sword | The statuses are counted before the first hit; Vitality and Bleeding are not statuses here | Client behaviour. Sweep (inference): Bleeding and Vitality are statuses, so they would count (D15); variant `bleeding-and-vitality-are-statuses` (ADR 0036) |
| 136 | Land of a Thousand Fables | "From the same faction" is the special card's faction | The player's faction? |
| 137 | Snowdrop | "Whenever you draw a card" counts effect draws (`CARD_DRAWN`), her own included; "the same number" is the cards that arrived in the hand (none past a full hand) | Do round-start draws count? |
| 138 | Cosimo Malaspina | The random units come from every faction's creatable cards with exactly 1 provision more; without one the unit stays | Same faction only? |
| 139 | Idarran of Ulivo | Only Spawn effects count ("Spawn and play" is a play); "the first time each turn" is per turn of either player; the copy is a 1-power base copy | Spawns during the opponent's turn? |
| 140 | Selective Mutation | "A card with Adrenaline" is a card whose text has the keyword; without one it still shuffles a card back and spawns the Students | Client behaviour |
| 141 | Madoc | A Bomb is a card of the Bomb category; he comes from the deck or graveyard to a random row; the 1-turn Cataclysm acts once, at the start of the opponent's next turn | Client behaviour |
| 142 | Ivar Evil-Eye, Viper Witcher, Griffin Witcher Mentor, Erland | Adrenaline is checked when the Deploy runs, with the played card already out of the hand | Client behaviour |
| 143 | Warritt the All-Seeing | Ties for the highest or lowest cost go to the card nearest the top | Client behaviour. Sweep: see D14; variant `random-ties` (ADR 0036) |
| 144 | Viper Witcher, Coated Weapons | "A Token" is a card of the Token category; the base copy is created on top of the opponent's deck | Client behaviour |
| 145 | Viper Witcher Mentor | A 0-cost top card sets his power to 0, which destroys him | Client behaviour |
| 146 | Viper Witcher Alchemist | The boost is the revealed unit's current power in the deck | Base power? |
| 147 | Erland of Larvik | "Remove boosts" resets the deck units above their base power; he gains the sum | Client behaviour |
| 148 | Archgriffin | "Keeping its boost": a power above base stays on the deck card; a damaged Archgriffin goes back at base power | Client behaviour |
| 149 | Griffin Witcher Ranger | "An enemy row" is a row choice; "transfer all boost" moves the power above base and resets the Ranger | Client behaviour |
| 150 | Keldar, Kolgrim | Their Adrenaline turn-end abilities check the hand at the end of the turn | Client behaviour |
| 151 | Defender | It shields the other cards on its row from the opponent's choices only; random picks and row-wide effects still hit them; it doesn't act against its owner; Lock doesn't switch it off (a status) | Does Lock disable Defender? |
| 152 | Bonded units | "A Bonded unit" is a unit with the Bonded keyword, also when its text only mentions it (One-Eyed Betsy, Free Company) | Client behaviour |
| 153 | Replay | The unit goes back to the hand (reset) and is played from there, not as the turn's card; with a full hand nothing happens; a Doomed unit is banished (ADR 0035) | Client behaviour. Sweep: official (10.8): a Doomed unit is banished on Replay; done (D6) |
| 154 | One-Eyed Betsy | "Draw up to 2 Bonded units" draws the topmost ones; "the same number" is the cards that arrived | Bonded units of your choice? |
| 155 | Geralt: Axii | "A unit" is an enemy unit (Seize); the Witchers on his row include himself | Client behaviour |
| 156 | Vlodimir von Everec | A unit without Armor gets power 0 and is destroyed | Client behaviour |
| 157 | Free Company | Only Bonded allies with a copy left in the deck can be chosen | Client behaviour |
| 158 | Armorer's Workshop | "3 adjacent units" is a chosen allied unit and its neighbours; the other Workshop must be in the graveyard besides this one | Client behaviour |
| 159 | Wagon | Without a bronze unit to its right it still gains Resilience and has no Order; Purify on Exposed also removes the Resilience | Client behaviour |
| 160 | Sapper | The Bomb played by his own Deploy triggers his Barricade | Client behaviour |
| 161 | Highwaymen | "A copy you already control" is another copy on your board besides the unit just played | Client behaviour |
| 162 | Ard Feainn Crossbowman | The Crossbowman counts as the Soldier you played this turn | Client behaviour |
| 163 | Ard Feainn Light Cavalry | "The last unit played by your opponent" is the last enemy play it saw while on the board; nothing if that unit left the board | Plays before it arrived? |
| 164 | Ard Feainn Heavy Cavalry | The move to the Melee row is checked after its own armor gain; the Barricade (Melee) needs armor and Locks it | Client behaviour |
| 165 | Ramon Tyrconnel | The copy's 2 Armor comes after the copy's Deploy | Client behaviour |
| 166 | Trollololo | Only Orders of allied board units count, not the leader ability | Client behaviour |
| 167 | Shani | The summoned unit gets Doomed once it is on the board | Client behaviour |
| 168 | Teleportation | A bronze unit is replayed (item 153), any other one reset | Client behaviour. Sweep: official (10.8): Doomed is respected, replayed Doomed units are banished (D6, done) |
| 169 | Megascope | It keeps the chosen card's id, so it copies the card even if that unit has left the board | Client behaviour |
| 170 | Bearification | The artifact may be on either side; only one on your side is boosted | Client behaviour |
| 171 | The Mushy Truffle | The options are the Bonded units of your starting deck, by definition | Client behaviour |
| 172 | Alissa Henson | The additional copy is created at a random position of your deck | Client behaviour |
| 173 | Rience | "The top 3 units" skip other cards; the kill needs exactly that power; his Order's "a unit" is any unit but himself | Client behaviour |
| 174 | Dead Man's Tongue | If no other bronze card is left, the boost uses the first card's cost alone | Client behaviour |
| 175 | Blightmaker | The card is moved to the top even if it is already there, so a Mage Assassin there jumps out | Client behaviour |
| 176 | Mage Assassin | "During your turn" means its owner is the active player | Client behaviour |
| 177 | Master of Puppets | "The opposite row" is the row across the board (as in ADR 0023), so he ends up on the enemy side | Client behaviour |
| 178 | Thanedd Turncoat | Order (Conspiracy) targets enemy units with Spying and needs one; any enemy unit gaining Spying cools him down, his own Deploy's included | Client behaviour |
| 179 | Lydia van Bredevoort | The opponent's faction is their leader's | Client behaviour |
| 180 | Imperial Practitioner | "The last card that went to your opponent's graveyard" is the newest card in it | Client behaviour |
| 181 | Illusionist | The copy goes to her right; Bonded is another Illusionist on your board | Client behaviour |
| 182 | Casting Contest | "Reset its Order" gives all charges back and ends the cooldown | Client behaviour |
| 183 | Chapter of Wizards | "The last bronze allied Mage you played" is the last one it saw played (Runeword's Mage included) | Plays before it arrived? |
| 184 | Raffard's Vengeance | Crew counts Soldiers or Mages on both sides (or Odrin); "a unit next to this card" is checked after the play | Client behaviour |
| 185 | Abduction | "Not from your opponent's starting deck": cards created or spawned into their deck; the unit is boosted in the deck, then played for you (its owner stays) | Client behaviour |
| 186 | Sandor de Baccalà | Every card entering or leaving the opponent's deck boosts him, his own shuffle and Drone included; the Drone's power is the absolute difference once it is in the deck | Client behaviour |
| 187 | Contaminator | The base copy goes to the bottom; "a Token" is the Token category | Client behaviour |
| 188 | Baccalà | Fleet to its left, Marine to its right; on a full row the later Spawn fizzles | Client behaviour |
| 189 | Admiral Rompally | The first pick gets Lock, the second Poison, the third Spying; the statuses counted at turn end exclude Bleeding and Vitality | Each unit all three? Sweep: see D15; variant `bleeding-and-vitality-are-statuses` (ADR 0036) |
| 190 | The Catriona | "A unit" is any unit on either side; Flanking doubles the turn-end Charge next to exactly one card | Client behaviour |
| 191 | Battle Stations! | The bronze cards are played one at a time; it stops early when none is left; it draws as many as were played | Client behaviour |
| 192 | Imperial Marine | It remembers the chosen deck card itself; once it has left the deck nothing happens | Client behaviour |
| 193 | Rosa and Edna var Attre | The created unit is spawned on the enemy side's row facing hers, with Spying; unique Aristocrats by card id, herself included | Client behaviour |
| 194 | Drakenborg | The boost is measured when the unit is Summoned; without one the Order can't be used | Client behaviour |
| 195 | Redanian Secret Service | Any status counts, Bleeding and Vitality included; it comes from the deck to that ally's row | Client behaviour. Sweep: see D15; variant `bleeding-and-vitality-are-statuses` (ADR 0036) |
| 196 | Ravanen Kimbolt | The 3 bronze units are random; the Summon matches the unit's current power; only allied board units' Orders count, not the leader ability | Client behaviour |
| 197 | Flotsam | "With an Order ability" is the Order keyword; Create offers 3 and plays the pick | Client behaviour |
| 198 | Ship Ballista | Orders are counted from when it is on the board, its own included (reactions to an Order resolve before it); there is excess only when the target dies | Its own Order included? |
| 199 | Princess Adda | "Enters the battlefield" is a play or a Spawn (not a Summon), on either side, during your turn | Summons too? Sweep: same-side row moves don't trigger her (11.10); matches |
| 200 | Drone | Doomed; a Monsters token scripted only because Sandor creates it | Client behaviour |
| 201 | Aerondight | The excess is the damage beyond the target's armor and power (none through a Shield); it grows at the end of its owner's turn in the hand, deck or graveyard (not banished), comparing the scores before the board's turn-end effects | When the scores are compared |
| 202 | Arcane Tome | "The opposite row" is the same row on the other side (ADR 0023): the opponent controls it there and may use its Order; it is destroyed at the end of its controller's turn while off Cooldown, also the turn it is played | Client behaviour |
| 203 | Vial of Forbidden Knowledge | "Both players have this card in their deck": their starting decks (the other Vial may have unsealed already); Summoned before the shuffle; Unsealed's Order only shows information, so it changes nothing here | Client behaviour |
| 204 | Ornate Censer | The totals of the current turn by anyone, Bleeding and row effects included; damage counts armor, boosts only count on the board | Only your own damage and boosts? Sweep: the text counts the turn's totals with no "you"; matches |
| 205 | Troll Porter | Draws as many as it banished, from the top; the hand limit applies | Client behaviour |
| 206 | Runemage | Five offers for its own Runestone's Create too; the scripted Runestones of any faction are offered | Only your faction's Runestone? |
| 207 | Golden Nekker | The topmost unit, special and artifact, played in that order | Client behaviour |
| 208 | Yennefer: Illusionist | "You Spawn" is a Spawn onto your side during your turn, her own Illusion included; the damage is the Spawned card's printed power | Client behaviour |
| 209 | Yennefer's Illusion | Power lost to damage destroys it; armor that absorbs all of it doesn't | Client behaviour |
| 210 | Triss: Meteor Shower | Half the base power, rounded down; the ranged Deploy may choose her own row | Client behaviour. Sweep: rounding not found (D16); variant `halves-round-up` (ADR 0036) |
| 211 | The Maiden's Shield | Bronwen goes to her right; Grace 14 and the Deathwish reach every allied Bronwen the Bold | Client behaviour |
| 212 | Bronwen the Bold | "Order (Grace 5)" is usable once Grace 5 has triggered (like other `Order (Grace n)`, item 134); the infused unit also echoes Vitality, never its own boost | Client behaviour. Sweep: see D4 (done) |
| 213 | Mutagenerator | The played unit counts among "units on your side with the same provision cost"; artifacts don't; 5 random | Client behaviour. Sweep: no trigger on Disloyal units (10.11); matches |
| 214 | Traveling Priestess | Every arrival in her owner's deck banks 2 Charges (banked charges since ADR 0034; a mulligan doesn't); she gets them when she enters the board, and Deploy gains 1; Charges left on the board are lost when she leaves; "Inspired" is checked on each boost | Charges that survive leaving the board? Sweep: Order stays enabled when boosted from injured to non-boosted (11.3); mulligans not found |
| 215 | Boholt, Kennet and Gar | "You Spawn a Soldier" is a Soldier Spawned onto your side during your turn, not themselves | Client behaviour. Sweep: not boosted by Soldiers the opponent Spawns on your side (10.11); matches |
| 216 | Reaver Hunters | The copy enters with 1 less than her current power (none at 0) and keeps its printed base power for resets; Bonded (Melee) is checked at the end of the turn | A real base power change? |
| 217 | Melitele | The cycle is Maiden, Mother, Crone, then again; the Crone raises every number of her abilities but the provision cost (Deploy 5, Maiden 0, Crone 1); Mother picks a random row with an allied unit; any arrival in her owner's deck triggers it | Which values grow |
| 218 | Temple of Melitele: Congregation | "Legendary" is the Legendary rarity, "your faction" the leader's; three separate Creates; it evolves at the start of the round after its controller won one (a tie counts) | Client behaviour |
| 219 | Temple of Melitele: Pilgrimage | The enemy's limit is the ally's power before the shuffle; the Order plays that ally only while it is in your deck | Client behaviour |
| 220 | Sigismund Dijkstra | The echo works in the deck only; the Order picks any unit above its base power in your deck | Client behaviour |
| 221 | Obsidian Mirror | Three chosen (not random) bronze enemies; each copy goes to your row facing it | Random targets? |
| 222 | Beauclair | The ally is set when chosen; the Order resets any unit on either side | Client behaviour |
| 223 | Guillaume de Launfal | Knights on his row without himself; "half of both units' power" is half their sum, rounded down, for each; the Order moves the status flags (not Vitality or Bleeding) | Half of each unit's own power? Sweep: rounding not stated (D16); self-boost without an enemy works (11.3, matches); statuses see D15; Order (Grace 14) see D4 (done); variants `halves-round-up` and `bleeding-and-vitality-are-statuses` (ADR 0036) |
| 224 | Ard Feainn | An Agent that is also an Aristocrat gives both; any Aristocrat unit played refreshes the Order; a gold Aristocrat unit Summons it from the deck | Client behaviour |
| 225 | Gimpy Gerwin | Every unit its controller plays, from any zone, Disloyal ones too; enemy units of exactly that provision cost | Client behaviour |
| 226 | Elf and Onion Soup | Two chosen allied units (not artifacts); "your faction" is the leader's; nothing happens without a pair | Client behaviour |
| 227 | Ivo of Belhaven | Every card his controller played this round, from any zone (created cards too), without himself | Cards played by other cards' abilities? |
| 228 | Gascon | "The second copy" is the second play of that card id by you this match (Spawns aren't plays); a Bonded unit has the Bonded keyword (ADR 0028) | Client behaviour |
| 229 | Count Caldwell | Ties go to the first unit in board order, player 0's rows first; he moves across, then to the row; a full row stops him; Spying changes only when his side did | Client behaviour. Sweep: see D14; variant `random-ties` (ADR 0036) |
| 230 | Isbel of Hagge | The kept card joins your hand and becomes yours, the other joins the opponent's and becomes theirs; with one deck empty there is one option | Client behaviour |
| 231 | Traheaern var Vdyffir | The opponent's top 3 cards, top first; the chosen one goes to their graveyard | Client behaviour |
| 232 | Reynard Odo | Units his controller plays from any zone, Disloyal ones too; "Order (Grace 12)" is usable once Grace 12 has triggered (item 134); "boosted" is above base power, himself included | Client behaviour. Sweep: see D4 (done) |
| 233 | Strays of Spalla | Bonded replaces the whole ability; without a gold card in hand the topmost bronze card is still drawn and the boost still happens | Does the draw need the shuffle? |
| 234 | Master Mirror | "A random legendary card from your faction" is a creatable card of the Legendary rarity from the leader's faction whose id wasn't in your starting deck; the leftmost hand card transforms. The repeat follows every play of the hand's rightmost card, by the turn's play or an effect | Client behaviour |
| 235 | Oneiromancy | Any card of your deck, chosen; a unit asks for its row | Client behaviour |
| 236 | Allgod | Chosen deck units; Offerings counted by card id in the starting deck | Random targets? Sweep: not found |
| 237 | Amphibious Assault | Chosen; the unit is boosted in the deck, then played (as Abduction) | Client behaviour |
| 238 | King Belohun | Units his controller plays from any zone, Disloyal ones too; their power is set, not boosted | Client behaviour |
| 239 | Urcheon of Erlenwald | "A random allied unit" excludes himself; the Transform into Duny is no play, so his Order adds Duny's boost for the Spying enemies; a played or Summoned Duny boosts itself | Client behaviour |
| 240 | Radeyah | "No duplicates" compares card ids; the faction stratagem is the leader's faction's Merchants of Ofir stratagem (Engineering Solution, Collar), spawned with its Order; the Create offers the six Neutral Merchants of Ofir stratagems (not Tactical Advantage) | Client behaviour. Sweep: 10.9: the Melee mode Spawns the stratagem on the Melee row; matches |
| 241 | Matta Hu'uri | Each player draws from their own deck, the opponent first; ties go to the topmost card | Client behaviour |
| 242 | Dulla kh'Amanni, Runewright | "Control" is a unit on your rows | Client behaviour |
| 243 | Desert Treasure | "Any faction" is the creatable cards (scripted factions only); "Spawn and play" creates and plays | Client behaviour |
| 244 | Ofiri Merchant | Only when both decks have a card; each top card changes owner | Client behaviour |
| 245 | Combat Engineer | "Allied Machines" are units with the Machine category on your rows, in your hand and in your deck; a hand or deck card banks the Charge only if its Order has charges | Client behaviour |
| 246 | Summoning Circle | The chosen unit is any unit of your deck (shown top first); the Counter drops by the adjacent units (not artifacts) at the end of your turn; at 0 the unit is Summoned if still in your deck and the Circle is destroyed either way | Client behaviour |
| 247 | Ale of the Ancestors | "A unit" is any unit on either side; "targeted" is being chosen as the target of Mahakam Ale's or Golden Froth's question | Golden Froth's other units? |
| 248 | Ronvid the Incessant | Any Soldier you play from any zone Summons him from your graveyard | Client behaviour |
| 249 | Cintrian Envoy | The 3 cards are drawn when the Order resolves; the moved card goes to the very top | Client behaviour |
| 250 | Knickers | The text names no mechanic: a unit without ability | What "raid" does. Sweep (community guide, weak): he jumps from the deck on his own at random, often after 3–4 plays |
| 251 | Olgierd: Immortal | Other cards' boosts, damage, set and healed power, Vitality and Bleeding leave his power; his armor still takes damage; Destroy and Banish still work | Client behaviour. Sweep: 9.6 matches |
| 252 | Living Armor | On the board her power is her armor (10 when played), after every armor or power change; at 0 armor she is destroyed; boosts don't hold | Client behaviour |
| 253 | Maxii van Dekkar | A yes/no question for the shuffle, then a card chosen from the deck (top first) to the bottom | Client behaviour |
| 254 | Vypper | "Your" means the graveyard's owner, whom he belongs to after moving; he banishes the lowest-cost other card (oldest first) at the end of that player's turns; alone, he is Doomed, Summoned to a random row of that player's opponent and given Spying there | Whose turn? |
| 255 | Artaud Terranova | The units your abilities gave Spying this match (statuses, Seize, Spawns with Spying, Spying in the deck), by card id, without Disloyal units and Artaud; a Create offering every one | Client behaviour |
| 256 | Tissaia de Vries | At the end of the turn she was deployed, allied Mages on the board whose Order was used that turn get it back (all charges, no cooldown) | Client behaviour |
| 257 | Vilgefortz: Renegade | Any card of the opponent's graveyard joins your hand and becomes yours; your chosen hand card goes to their graveyard and becomes theirs; nothing without a hand card | Client behaviour |
| 258 | Mysterious Puzzle Box | Disloyal: the Djinn spawns on its player's row facing the Box; that player chooses from their hand; the Order belongs to the opponent, who picks from their own hand; at the end of the opponent's turn the highest-provision chosen cards still in a hand transform | Whose hand does the Order pick from? |
| 259 | Thing from the Box | Doomed; a token only the Puzzle Box makes | Client behaviour |
| 260 | Prophet | The opponent's hand units at that moment get a waiting Lock; a unit played Locked runs no Deploy; Prophet (on the board) lifts the rest at the first Locked play; the round end lifts it anyway | Client behaviour |
| 261 | Torres var Emreis: Founder | The 3 units are chosen from the opponent's deck; their Spying waits for the board; the copies go to random positions of your deck; the Order may stop before 3 picks | Random units? |
| 262 | Torres var Emreis: Highest Priest | "Not from your starting deck" is by instance; the returned unit keeps the boost and is Doomed off the board; any hand card may be played; the created unit is boosted after its Deploy | Client behaviour |
| 263 | King Demavend III | The 3 cards are chosen; he remembers them; the Order offers the remembered banished cards and needs at least one | Random cards? |
| 264 | Henry var Attre | "Your faction" is the leader's; the 3 offers of each Create: the picked one to a hand, "the rest" to the bottom of that player's deck | Client behaviour |
| 265 | Locked cooldowns | A Locked card's cooldown can't be reduced; increases and turn-start ticks still apply (ADR 0035) | Sweep: official (10.8): Stockpile no longer reduces Locked units' Cooldowns; done (D5) |
| 266 | Vandergrift's Blade | The next unit played is boosted, then the Blade destroys itself; a played unit already gone from the board is skipped and the Blade waits (ADR 0035) | Sweep: official (11.1): it no longer destroys itself without boosting; done (D8) |
| 267 | Pass after an action | `Pass` is legal until a card is played, also after Orders and the leader ability | Sweep (community): no pass after the leader ability or another action this turn (D11); variant `no-pass-after-action` (ADR 0036) |
| 268 | Thrive | Compares the played unit's power with own current power when the play is reacted to, before the played unit's Deploy; a Spawned copy is not played (ADR 0109) | Client behaviour |
| 269 | Consume | On the board: destroy, boost self by the unit's current power; in a graveyard: banish, boost by its base power; a consumed Doomed token is banished by its Doomed (ADR 0109) | Client behaviour |
| 270 | Dominance | "The highest unit" counts a tie: one of the highest-power units on the battlefield is yours (ADR 0109) | Client behaviour |
| 271 | Abaya | "Trigger an allied unit's Deathwish" offers allied units with a Deathwish of their own, not Locked, not infused; the Deathwish runs from the unit's row and it stays (ADR 0109) | Client behaviour |
| 272 | Werecat | Its Deathwish damages the row opposite the one it died on (its Deploy's row), not a row of a graveyard (ADR 0109) | Client behaviour |
| 273 | Celaeno Harpy | Bonded is judged when the Deploy starts, before the meal; the Egg is spawned after it, never eaten by it (ADR 0109) | Client behaviour |
| 274 | Vran Warrior, She-Troll | "A unit destroyed during your turn" is any unit of either side while you are the active player (ADR 0109) | Client behaviour |
| 275 | Kayran | "Consume 3 allied units": three picks in turn, each eaten before the next, stopping when no ally is left (ADR 0109) | Client behaviour |
| 276 | Bloodthirst | A damaged enemy is one whose power is below its base; counted when the ability resolves (An Craite Warcrier at the turn's end) (ADR 0109) | Client behaviour |
| 277 | Berserk | Reacts to damage alone (not to a set or lost boost), on the board; an Order (Berserk N) is usable while power is N or less (ADR 0109) | Client behaviour |
| 278 | Jutta an Dimun | "The highest-power unit" counts a tie (ADR 0109) | Client behaviour |
| 279 | Drummond Warmonger | "3 adjacent enemies": a chosen enemy and its two neighbours; Bloodthirst 5: a chosen enemy row (ADR 0109) | Client behaviour |
| 280 | Hjalmar an Craite, Hemdall | Hjalmar: the banished unit's base power, the enemy asked after the banish; Hemdall: the chosen row's unit count when answered, split among its units (ADR 0109) | Client behaviour |
| 281 | Reckless Flurry | Four random 1-point hits ignoring armor; a Shield still absorbs one (ADR 0109) | Client behaviour |
| 282 | Played from the graveyard | The zone a unit was played from (hand, deck, graveyard) is kept on it while it is on the board (An Craite Warrior) (ADR 0109) | Client behaviour |
| 283 | Guerilla Tactics, Vrihedd Dragoon | The unit moves first; enemy or ally is judged by its side against the ability's controller; the damage or boost applies even when the move fizzles on a full row (ADR 0109) | Client behaviour |
| 284 | Dol Blathanna Bowman | The rows strictly between the Bowman and the target on the line own ranged, own melee, enemy melee, enemy ranged: 0 to 2 damage (ADR 0109) | Client behaviour |
| 285 | "Whenever moved", "whenever a unit moves" | A move between two rows (Move, MoveAcross, Seize), counted for the side the unit lands on; entering or leaving the board is no move (ADR 0109) | Client behaviour |
| 286 | Blue Mountain Elite | Any enemy may be targeted; the damage happens only if it is alone on its row (ADR 0109) | Client behaviour |
| 287 | Toruviel | One enemy row choice; with a Deadeye the row's ends by 2, then all of it by 1 (ADR 0109) | Client behaviour |
| 288 | "Already boosted" | Power above base when the target is chosen, a hand card's boost included (Elven Wardancer, Hawker Support) (ADR 0109) | Client behaviour |
| 289 | Dol Blathanna Archer | Ranged: any 2 units, allied too; the Deathblow's Deadeye on the Archer's current row (ADR 0109) | Client behaviour |
| 290 | Base power | A unit's base power is its own once changed ("increase own base power"); healing, resetting, damaged and boosted read it; a Transform takes the new card's (ADR 0110) | Client behaviour |
| 291 | Doomed and Deathwish | A Doomed unit's Deathwish runs when it is destroyed, then it is banished (Harald's Pal, Skellige Wolves, Dagon: Risen); ADR 0006's rule is replaced (ADR 0110) | Client behaviour; the glossary's note speaks of banished units |
| 292 | The Crones | "Whenever you play a Crone" counts while in hand or deck, not the Crone itself; Brewess turns the count into Charges on Deploy (ADR 0110) | Client behaviour |
| 293 | Old Speartip: Asleep | "Takes damage" is damage that lowers its power or removes its last armor; the summoned Speartip lands at the right end of its row with +6 base power (ADR 0110) | Client behaviour |
| 294 | Nekker Warrior | "Would not trigger any of your Thrive units": no allied Thrive unit (printed or infused) has lower power than the Warrior at its Deploy (ADR 0110) | Client behaviour |
| 295 | Overwhelming Hunger | The destroyed unit's Deathwish resolves before the Ekimmara appears; the boost is the destroyed unit's current power (ADR 0110) | Client behaviour |
| 296 | Siren, Deathwish neighbours | "Adjacent allied units" of a Deathwish are the units beside it when it died, still on the board (ADR 0110) | Client behaviour |
| 297 | Unseen Elder, Regis: Reborn | Devotion ticks every bleeding enemy at your turn's end (the Bleeding given that turn end not yet); Drain boosts by the damage dealt (ADR 0110) | Client behaviour |
| 298 | Deathwish units | "A Deathwish unit" is one whose own script has a Deathwish; a Locked one is not triggered; Weavess: Incantation triggers after the Deploy (ADR 0110) | Client behaviour |
| 299 | Golyat | The opponent Summons the highest-power unit of their deck to the row facing Golyat's (ADR 0110) | Client behaviour |
| 300 | Frightener: Dormant | Counts allied units destroyed while it lies on a row, any cause; awakens in place (ADR 0110) | Client behaviour |
| 301 | Ge'els, Devana Runestone | Without Devotion only Wild Hunt specials; Devana offers bronze Monsters units and specials of the catalog (ADR 0110) | Client behaviour |
| 302 | Battle Trance | "Heal a random allied unit by 1" picks a damaged ally; nothing when none (ADR 0110) | Client behaviour |
| 303 | Onslaught | "Becomes damaged" is damage taking a unit below base while it stays; Pirates and Ships in hand keep the armor when played (ADR 0110) | Client behaviour |
| 304 | Rage of the Sea, Blaze of Glory | The Siren on your row facing the rained row; Blaze damages by the milled unit's base power (ADR 0110) | Client behaviour |
| 305 | Crach an Craite | The 3 hand cards are chosen; a Clash is simultaneous, both read power before damage (ADR 0110) | Client behaviour |
| 306 | Delirium | A random bronze Beast and a random bronze Human of the catalog not in the starting deck (gold when Doomed); the pick is created and played, the other spawned in the graveyard first (ADR 0110) | Client behaviour |
| 307 | Morkvarg | Returns once per round: a destroyed Morkvarg comes back Doomed from the graveyard (Locked: no; Doomed: banished); the round's end does not count (ADR 0110) | Client behaviour |
| 308 | Svanrige, Cerys: Fearless | Svanrige remembers the last non-Neutral unit into your graveyard this round while in hand or deck; Cerys counts every allied unit damaged during your turn while in the deck (ADR 0110) | Client behaviour |
| 309 | Birna Bran, Kambi | Birna: up to two yes/no draws, then as many chosen discards; Kambi: each hand's rightmost card, the controller's first (ADR 0110) | Client behaviour |
| 310 | Whale Harpooner, Armorsmith | The damage counts the row after the move, the moved unit included; Armorsmith reads the highest armor among hand units (ADR 0110) | Client behaviour |
| 311 | Gremist, "Order:" alone | An Order without charges or cooldown is once; an Alchemy card refreshes Gremist's (ADR 0110) | Client behaviour |
| 312 | Symbiosis | A Nature card is a special or artifact with the Nature category played by the controller; each Symbiosis holder spawns its own Treant, whose power counts allied Symbiosis units (Locked included) and the leader ability (ADR 0110) | Client behaviour |
| 313 | Harmony | Judged after the play: the played non-Neutral unit is the only one of its primary category among your board units; a Disloyal unit does not count (ADR 0110) | Client behaviour |
| 314 | Mahakam Forge | The Dwarves of the starting deck get their armor at the game's start, from the leader's command zone; it stays until the card leaves the board; the Order is once (ADR 0110) | Client behaviour |
| 315 | Precision Strike, Invigorate | The charge is spent before the Order, so the third use plays the Sentinel after its damage; Invigorate's four hand units are chosen (ADR 0110) | Client behaviour |
| 316 | "If you control a Dwarf", counting self | Another Dwarf is needed (Mahakam Volunteers); Mahakam Guard, Braenn, Barclay Els and Brouver Hoog count themselves (ADR 0110) | Client behaviour |
| 317 | Saskia, Saskia: Commander | Saskia's Order is set by the spawned token and is once; the Commander counts primary categories of every card of the starting deck and Summons a bronze whose primary category no allied board unit has (ADR 0110) | Client behaviour |
| 318 | Milva: Sharpshooter, Aglaïs, Saesenthessis | Sharpshooter summons to your row facing the enemy's new row, Seize is no enemy move; Aglaïs doubles at the end of the turn she was played; Saesenthessis's Immunity returns at her controller's turn start (ADR 0110) | Client behaviour |
| 319 | Ruehin | "Excluding self" excludes any Ruehin: a base copy of him (Arachas Queen's Deathwish) and he would otherwise return and eat each other without end (ADR 0110) | Client behaviour; what the client does with two Ruehins |
| 320 | Ambush | A face-down card runs no Deploy; the other player sees that a card lies there, not which; it is an artifact for every effect (it can be destroyed or transformed face down); each condition is a reaction of the card on the board, Locked ones do not trigger; it flips once (ADR 0111) | Client behaviour |
| 321 | Spring | An Order usable once while face down: not on the turn it was played (no Zeal), it counts for Initiative and keeps the turn open after the turn's card; played directly next to any artifact of its row (a face-down one too), the Spring runs at once without spending the Order (ADR 0111) | Client behaviour |
| 322 | Pitfall Trap | "Plays a card face up": a unit, special or artifact the opponent plays that does not lie face down; the damage is the card's provision cost of the dump (ADR 0111) | Client behaviour |
| 323 | Crushing Trap | The Timer counts the controller's turn ends while the Trap is on the board (after a Spring it runs out doing nothing); "the enemy row with the most units": melee on a tie (ADR 0111) | Client behaviour; the tie |
| 324 | Mahakam Horn | "Adjacent units" of an artifact: the units directly next to it in its row (ADR 0111) | Client behaviour |
| 325 | Incinerating Trap | "A unit on their side": a unit the opponent plays onto their own side, not a Disloyal one landing on yours; it is damaged after its play, before its Deploy (ADR 0111) | Client behaviour |
| 326 | Iorveth | Any allied Trap on the board goes back, face up or down; then any Trap of the hand is played (the returned one too), face down; with no Trap on the board one is still played (ADR 0111) | Client behaviour |
| 327 | Iorveth's Gambit | The Traps of the starting deck are counted by category; they are played from the deck; with 6 or more both are chosen, one after the other; with fewer than 4 nothing happens (ADR 0111) | Client behaviour |
| 328 | Eldain | Face-up allied Traps transform; with Devotion every allied artifact, face-down Traps too (they show themselves first) (ADR 0111) | Client behaviour |
| 329 | Veteran, King Bran, Draig Bon-Dhu | Veteran grows the base power wherever the card is but banished (a hand, deck or graveyard card, a Resilient unit); King Bran triggers it at the game's start for every Veteran of the starting deck, himself included; his value grows in the hand and the deck; Draig triggers a Veteran unit of your graveyard and buries a bronze Warrior unit (ADR 0111) | Client behaviour |
| 330 | Eist Tuirseach | Counter 2: two Summons at most; Devotion adds units destroyed into your graveyard during your turn (a deck card moved to the graveyard does not count); the unit returns to Eist's row (ADR 0111) | Client behaviour |
| 331 | Dettlaff, Blood Moon | The adjacent Vampires are counted when the row is chosen; Blood Moon picks a random unit of the row with the match PRNG; a unit with Vitality is "not Bleeding" and its Vitality goes down by 2; the Deathblow's Ekimmara appears on Dettlaff's row (ADR 0111) | Client behaviour |
| 332 | Elven Scout | "Triggered": an Ambush or a Spring; a face-down card shown by a Transform is not triggered (ADR 0111) | Client behaviour |
| 333 | "Bleeding is applied" (Katakan, Fleder) | Counts when the unit still bleeds afterwards; the amount is the turns applied; a Vitality that cancels it all applies nothing; a Veiled unit gets none (ADR 0112) | Client behaviour |
| 334 | Katakan | The Ekimmara spawns on the row Katakan stands on when the Order is used (ADR 0112) | Client behaviour |
| 335 | Crimson Curse | The two Ekimmaras go on your row facing the chosen enemy row (ADR 0112) | Client behaviour |
| 336 | Orianna | "Allied Vampires" counts Orianna herself (ADR 0112) | Client behaviour |
| 337 | Protofleder | Boosts by the target's Bleeding after the application (a cancelled Vitality lowers it, a Veiled target gives 0) (ADR 0112) | Client behaviour |
| 338 | Gael | The Deathblow boosts by the destroyed unit's base power, read in its graveyard (ADR 0112) | Client behaviour |
| 339 | Feast of Blood | Purify, then 3 damage, then Bleeding (3) if you control a Vampire when it resolves (ADR 0112) | Client behaviour |
| 340 | Fleder | "Counter: 1": one boost between two of your turn starts, on either player's turn; a Fleder that re-enters with a spent counter waits for your next turn start (ADR 0112) | Client behaviour |
| 341 | Plumard | Bonded: Bleeding equal to the enemy unit's base power (ADR 0112) | Client behaviour |
| 342 | Nekurat | Every Vampire you play lowers its cooldown by 1, one played from the deck too (ADR 0112) | Client behaviour |
| 343 | Dettlaff: Higher Vampire | The two uses are the card's match-long counter (reset only by a Transform); a banished Dettlaff uses none; a use counts though a full row stops the Summon (ADR 0112) | Client behaviour |
| 344 | Keltullis | Counts the units of both sides, himself included, and may destroy himself or an ally; on a tie in unit counts nothing; ties in power as `Board.lowestOne`; melee row only (ADR 0112) | Client behaviour |
| 345 | Glustyworp | The 1-power units (not Glustyworp) are fixed at the Deploy, both sides; +2 for each one actually destroyed (ADR 0112) | Client behaviour |
| 346 | Blood Scent | The use that spends the last charge spawns the Ekimmara on a random allied row after its Bleeding (inside the Order: a leader does not hear its own `ORDER_USED`) (ADR 0112) | Client behaviour |
| 347 | Fruits of Ysgith | At the start of your turn the ability resets if no Gernichora's Fruit is on your side; resetting an unused ability changes nothing (ADR 0112) | Client behaviour |
| 348 | Gernichora's Fruit | Doomed, Thrive as other Thrive units (ADR 0112) | Client behaviour |
| 349 | Sigvald | Damage from another card's ability that reaches his power becomes Bleeding; Shield and armor as usual; Bleeding, row effects and his own self-damage hurt him; Locked, he is damaged. His Order is once, usable with no Bleeding: X is his Bleeding, any unit but himself, then Purify self; an enemy target: self-damage X, an allied one: boost self X (ADR 0112) | Client behaviour |
| 350 | Svalblod Priest, Svalblod Butcher | "Then": without a unit to the Priest's right no boost; without an allied unit for the Butcher to damage no Bleeding (ADR 0112) | Client behaviour |
| 351 | Svalblod Ravager | Bloodthirst 2 is counted before its own damage, as Champion's Charge (ADR 0112) | Client behaviour |
| 352 | Disgraced Brawler | Locking himself (Bloodthirst 1) turns off his Berserk 3 (ADR 0112) | Client behaviour |
| 353 | Berserk (Vildkaarl, Fanatic, Brawler) | Damage only triggers it; a set power does not (ADR 0112) | Client behaviour |
| 354 | Knut the Callous | "An allied unit" is not Knut; half of the current power, rounded down; 0 does nothing; Berserk 5 is checked at his turn end and refreshes the Order (ADR 0112) | Client behaviour |
| 355 | Svalblod Totem | The Fanatics are spawned at its left and right; on a full row the second fizzles; its Order targets allied units (ADR 0112) | Client behaviour |
| 356 | Artis | Plays a Cultist of exactly 4 printed provisions; on the ranged row halves (down) every unit either player plays, from any zone, the Cultist he plays too (ADR 0112) | Client behaviour |
| 357 | Corrupted Flaminica | Unique Beasts by card id in your graveyard (ADR 0112) | Client behaviour |
| 358 | Champion of Svalblod | Heals only if an ally was destroyed (ADR 0112) | Client behaviour |
| 359 | Ursine Ritual, Patricidal Fury | The use that spends the last charge also spawns the Bear (a random allied row) or plays Arnjolf, after its own effect, as Precision Strike (ADR 0112) | Client behaviour |
| 360 | Patricidal Fury, Arnjolf | The Siren is spawned on the opponent's side, Doomed, damaged by 1: it counts for Bloodthirst (ADR 0112) | Client behaviour |
| 361 | Lippy Gudmund | Ranged only; the graveyard cards are shuffled into the deck (reset), the old deck goes to the graveyard bottom first; a deck move (`DECK_CHANGED`), not a Discard (ADR 0112) | Client behaviour |
| 362 | Dagur Two Blades | Melee only; +1 for each damage event that takes an enemy unit's power, a Bleeding tick included, an armor-only hit not (ADR 0112) | Client behaviour |
| 363 | Primal Savagery | The Deathblow's Bear goes on a random allied row; a full row stops it (ADR 0112) | Client behaviour |
| 364 | Dryad Matron | "The unit to the left" is read after the step: the card to her left; an artifact is not boosted; the step is no move (ADR 0112) | Client behaviour |
| 365 | The Great Oak | "Cards" are every card of its row, artifacts and face-down Traps too; left counted at the damage, right after it; with 0 to the left no target, the boost still happens (ADR 0112) | Client behaviour |
| 366 | Sirssa | With no enemy to damage the random hand boost still happens; after a Deathblow the player picks the hand unit instead (ADR 0112) | Client behaviour |
| 367 | Treant Boar | One Order, Cooldown 1; the row it is used from decides the effect; a move stopped by a full row still heals or damages (ADR 0112) | Client behaviour |
| 368 | Weeping Willow, Forest Whisperer | Orders without Charges or Cooldown are once; Willow counts distinct primary categories of all allied units, Neutral and herself included; Whisperer's "allied unit" is not itself (ADR 0112) | Client behaviour |
| 369 | Barnabas Beckenbauer | Three questions, Elf, Dwarf, Dryad; a unit picked once is not offered again; a missing category is skipped (ADR 0112) | Client behaviour |
| 370 | Treant Mantis: Stalk | Triggers as Incinerating Trap; Poison before the transform; the Strike keeps the Trap's place (ADR 0112) | Client behaviour |
| 371 | Fauve | "A Nature card": any deck card with the Nature category, played from the deck (ADR 0112) | Client behaviour |
| 372 | Water of Brokilon | Two Spawns, not plays: the Fledglings' Harmony does not see each other (ADR 0112) | Client behaviour |
| 373 | Gabor Zigrin | Resilience or Immunity by the row he is played on; his own play is no Dwarf played (ADR 0112) | Client behaviour |
| 374 | Dana Méadbh | A Spawn and play from the leader, so her own Harmony does not see it; she is a Relict for other Harmony units (ADR 0112) | Client behaviour |
| 375 | Deadeye Ambush | A row question over your two rows; a plain Spawn (ADR 0112) | Client behaviour |
| 376 | Thrive N, "Thrive is triggered" | Thrive N boosts by N; "triggered" runs after the boost, from a higher-power play or "trigger own Thrive" (Phooca, Koshchey, Kikimore Queen) (ADR 0113) | Client behaviour |
| 377 | Kikimore Queen | Organic cards are the specials you play; "all allied Insectoids on this row" includes the Queen (ADR 0113) | Client behaviour |
| 378 | Yghern | The hand is counted after his play; with 0 cards he destroys himself (ADR 0113) | Client behaviour |
| 379 | Endrega Queen | Armor = the eaten unit's printed provision (tokens 0); Barricade = armor > 0; the Drone spawns even if the hit took the last armor (ADR 0113) | Client behaviour |
| 380 | Armored Arachas | "Another card" is any card, artifacts too; a full row is the row limit when the Timer ends (ADR 0113) | Client behaviour |
| 381 | Endrega Warrior | Each adjacent unit is checked for Insectoid before being eaten; +1 charge per Insectoid on top of Charge 1 (ADR 0113) | Client behaviour |
| 382 | Natural Selection | The excess is the Deathblow's; each Drone on its own random allied row (ADR 0113) | Client behaviour |
| 383 | Kikimore Worker | A spawned copy is not played; Exposed destroys it (ADR 0113) | Client behaviour |
| 384 | Urn of Shadows | Allied units whose own script has a Deathwish, not Locked (as Maerolorn); Radeyah's Monsters stratagem (ADR 0113) | Client behaviour |
| 385 | Plague Maiden | "A Rat" is a Rat token on either side; the Order needs one on the board; the Poison is asked after the Rat is destroyed (ADR 0113) | Client behaviour |
| 386 | Penitent | A random unit of exactly 7 printed provisions (ADR 0113) | Client behaviour |
| 387 | The Beast | Tied for the highest power counts as the highest: no boost (ADR 0113) | Client behaviour |
| 388 | Haunt | Progress: you play a unit whose script has a Deathwish (not Locked); the Banshee on Haunt's row; Barghest and Nightwraith created and played (ADR 0113) | Client behaviour |
| 389 | Barghest | Dominance: one of the highest-power units is yours, a tie counts; the Order is once (ADR 0113) | Client behaviour |
| 390 | Desert Banshee | +1 for each unit with a real Deathwish you play (ADR 0113) | Client behaviour |
| 391 | Noonwraith | Both Rats on one random enemy row (ADR 0113) | Client behaviour |
| 392 | Viy | Shuffled into the owner's deck from the graveyard (reset), then +3 base power; a Doomed or banished Viy does not return (ADR 0113) | Client behaviour |
| 393 | Koshchey | Adrenaline 4 is checked when Thrive triggers; the Larva is spawned, not played (ADR 0113) | Client behaviour |
| 394 | Dol Dhu Lokke | The Deploy offers all four beasts; the Order (once) takes the highest-power unit of either side to the top of your deck as yours, then a Drone on each side of the artifact (ADR 0113) | Client behaviour |
| 395 | Idr | Units the opponent plays onto their own side: 1 damage and +1 charge (ADR 0113) | Client behaviour |
| 396 | Wererat | The boost is the power above base; a full row spawns fewer Rats and the power drops by the Rats spawned; "before the end of your turn" eats the next unit to the right, artifacts skipped (ADR 0113) | Client behaviour |
| 397 | Succubus | The Deathwish marks the card; at its controller's next turn end, with another Succubus in their graveyard, it returns to a random row, then Doomed; Adrenaline 4 checked then (ADR 0113) | Client behaviour |
| 398 | Chimera | Copies by card id on the eaten unit's row, read before eating; Adrenaline 5 at the Deploy (ADR 0113) | Client behaviour |
| 399 | Spontaneous Evolution | A unit with several categories gets every matching effect; a Beast +9 instead of +5; Drones or Nekker on the boosted unit's row (ADR 0113) | Client behaviour |
| 400 | Hybrid | A unit of either side destroyed this turn, either player's turn; tracked by the Hybrids (board, hand, deck, graveyard) and Dol Dhu Lokke remembering the last turn a unit died; known gap: a Hybrid created while no tracker is in the match misses it (ADR 0113) | Client behaviour |
| 401 | Arnaghad | "Each damaged unit": both sides, himself included; Clash only with a unit the opponent plays onto their side; Adrenaline 4 from his controller's hand then (ADR 0113) | Client behaviour |
| 402 | Dire Bear | Berserk 7 is power 7 or lower: at base he blocks boosts on the opposite row, above 7 on his own row too; Locked he blocks nothing; Vitality boosts are blocked too (ADR 0113) | Client behaviour |
| 403 | Haern Caduch | The Order is once; heals the units next to it by card order, an artifact neighbour skipped (ADR 0113) | Client behaviour |
| 404 | Gerd | The Siren on the enemy row facing Gerd, then every unit there takes 1, the Siren too; Adrenaline 3: only the Siren (ADR 0113) | Client behaviour |
| 405 | Bear Witcher Mentor | Allied units count himself; Adrenaline 3 counts both sides (ADR 0113) | Client behaviour |
| 406 | Bear Witcher Quartermaster | "An allied unit" is not himself; the Student only after an ally was damaged, on his row (ADR 0113) | Client behaviour |
| 407 | Bear Witcher Adept | At turn end: damaged, heal 1; not damaged, 1 Armor (ADR 0113) | Client behaviour |
| 408 | Armor Up | The Students on the allied row facing the target's, read before the damage; no enemy unit, nothing; each Student spawned takes 1, then gets 1 Armor (ADR 0113) | Client behaviour |
| 409 | Raiding Fleet | A random bronze Ship unit of the deck, played after the Bleeding; no enemy unit, no Ship (ADR 0113) | Client behaviour |
| 410 | Stunning Blow | 7 when the target has armor at the hit, else 5 (ADR 0113) | Client behaviour |
| 411 | Terror of the Seas | The Order is once; without armor it does nothing; "a Pirate" counts units only (ADR 0113) | Client behaviour |
| 412 | Boatbuilders | Zeal if another allied Ship is on the board at the Deploy; the target is not itself (ADR 0113) | Client behaviour |
| 413 | Terror Crew Plunderer | "Allied" is read before the damage, so +4 even if the ally dies (ADR 0113) | Client behaviour |
| 414 | Covenant of Steel | Berserk 6 checked at its own turn end (ADR 0113) | Client behaviour |
| 415 | Dracoturtle | Any armor loss boosts it by as much (damage absorbed, lose-armor); a reset does not (`ARMOR_LOST`) (ADR 0113) | Client behaviour |
| 416 | Morkvarg: Heart of Terror | At least one hit, repeated while the target stays and is not below base; at most 100 hits (ADR 0113) | Client behaviour |
| 417 | Mask of Uroboros | The Order is once; the drawn card may be the one discarded; the 2 Crows come with an empty hand too; Radeyah's Skellige stratagem (ADR 0113) | Client behaviour |
| 418 | In Gedyneith's Shadow | Progress on Druid units you play; the Prologue's Preacher is a Spawn; Chapter 2 also ends the Scenario (ADR 0113) | Client behaviour |
| 419 | Crowmother | Reacts from your graveyard to your Alchemy specials and artifacts; summoned to a random allied row (ADR 0113) | Client behaviour |
| 420 | Gigascorpion Decoction | The mode is chosen among its two mode cards and runs inline, neither played (one Alchemy card counts); Condense: 6 hits of 1 on any unit; Spread: 6 random single points on an enemy row (ADR 0113) | Client behaviour |
| 421 | Crow's-eye Rhizome | "Control a Druid": any allied Druid unit when it resolves; Axel and the Scenario create and play it (ADR 0113) | Client behaviour |
| 422 | Crow Clan Druid | The Order is once; an allied Crow is banished, then an Alchemy card of exactly 4 printed provisions is played from the graveyard, Doomed (ADR 0113) | Client behaviour |
| 423 | Crow Clan Preacher | Alchemy specials and artifacts you play, created ones too; Bonded: another copy on your board, +2 (ADR 0113) | Client behaviour |
| 424 | Crow Messenger | Copies by card id: from the graveyard always, from the deck with an Alchemy card in hand at the Deploy (ADR 0113) | Client behaviour |
| 425 | Axel Three-Eyes | Melee plays a Rhizome; Ranged transforms the adjacent Crows (units next to him) into Crow Messengers (ADR 0113) | Client behaviour |
| 426 | Harmony 2 (Percival) | As Harmony, boosting self by 2 (ADR 0113) | Client behaviour |
| 427 | Zoltan: Warrior | Up to 2 picks of 3 damage; a Rowdy Dwarf on Zoltan's row per target still on the board after its damage (ADR 0113) | Client behaviour |
| 428 | Zoltan's Company | "Each Zoltan": starting deck cards Zoltan Chivay, Zoltan: Warrior and Zoltan: Scoundrel; the Company does not count (ADR 0113) | Client behaviour |
| 429 | Munro Bruys | Barricade checked when the Order is used: then its Cooldown 2 becomes 1; it targets allied Rowdy Dwarves; the Berserker is a base copy (no Doomed) (ADR 0113) | Client behaviour |
| 430 | Dwarf Berserker | Armor checked at the start; the 1 damage to self hits Armor first, then a random enemy takes 1 (ADR 0113) | Client behaviour |
| 431 | Orders without Charges or Cooldown (Figgis, Miner, Stygga Castle, Saber-Tooth Tiger) | Once (ADR 0113) | Client behaviour |
| 432 | Vernossiel | Melee: one shot per allied Elven Deadeye at the Deploy, each enemy drawn when its shot fires, Vernossiel the source; her Commando: "only Elf units" includes itself, controlling Vernossiel skips the check (ADR 0113) | Client behaviour |
| 433 | Feign Death | Progress on any Elf you play, Spawns not; chapters Spawn on the Scenario's row (ADR 0113) | Client behaviour |
| 434 | Vrihedd Saboteur | "An artifact": any artifact on your rows, a face-down Trap too; a stratagem not (ADR 0113) | Client behaviour |
| 435 | Muirlega, Etriel | Adjacent units are taken when the target is picked, before its damage (ADR 0113) | Client behaviour |
| 436 | Aen Seidhe Saber | Radeyah's Scoia'tael stratagem (ADR 0113) | Client behaviour |
| 437 | Gezras | "This row" / "opposite row": the row he lands on (or stays on); allies exclude him; Adrenaline checked before the move hits every unit instead of a random one (ADR 0113) | Client behaviour |
| 438 | Cat Witcher | The enemy row facing the row it landed on; Adrenaline at turn end (ADR 0113) | Client behaviour |
| 439 | Cat Witcher Mentor | The Deploy counts the other cards of the row, artifacts too; "a card enters this row": played, spawned or moved onto it on its side, artifacts too, not a Summon; Adrenaline 4 as each enters (ADR 0113) | Client behaviour |
| 440 | Cat Witcher Saboteur | "Cards passed": every card left of the target, artifacts too; damage 1 + that (ADR 0113) | Client behaviour |
| 441 | Cat Witcher Adept | Bleeding or Vitality equal to the units (not cards) on the target's row (ADR 0113) | Client behaviour |
| 442 | Making a Bomb | After the move, a target alone on its row takes 4, else Bleeding (4); a move stopped by a full row: Bleeding (ADR 0113) | Client behaviour |
| 443 | Brehen | An enemy row with 5 units (3 with Adrenaline 3) is chosen; its rightmost unit is destroyed; none, no question (ADR 0113) | Client behaviour |
| 444 | Gaetan | The other cards (artifacts too) move left to right until the other row is full, then 1 damage to a random enemy per card moved (ADR 0113) | Client behaviour |
| 445 | Stygga Castle | Resilience on the artifact; the Deploy offers all four Cat Witchers; the Order: up to 3 distinct allied units (ADR 0113) | Client behaviour |
| 446 | Saber-Tooth Tiger: Stealth | At its controller's turn start, 2 damage to every enemy unit alone on its row, then it becomes Saber-Tooth Tiger again (fresh Zeal and Order) (ADR 0113) | Client behaviour |
| 447 | Sabbath | One of your rows has units of 25 or more power in total, when the ability resolves (ADR 0114) | Client behaviour |
| 448 | Auberon: King | A random bronze Wild Hunt unit of the catalog is created and played; from round 2 it evolves in hand or deck into Auberon: Invader (ADR 0114) | Client behaviour |
| 449 | Auberon: Invader | Creates from 3 offered bronze Wild Hunt units; with Devotion it evolves into Auberon: Conqueror at a round's start (ADR 0114) | Client behaviour |
| 450 | Auberon: Conqueror | Every bronze Wild Hunt unit of your starting deck is offered (duplicates too); "whenever you play a Wild Hunt unit" boosts it by 1 while it is on the board (ADR 0114) | Client behaviour |
| 451 | Eredin Bréacc Glas | +1 to every Frost hit on either side while he is on the board, not Locked, and Dominance holds at the tick; several stack; the AI's row-effect estimate does not know it (ADR 0114) | Client behaviour |
| 452 | Ard Gaeth | Frost for 3 turns on both enemy rows; Echo as `Abilities.echo` (ADR 0114) | Client behaviour |
| 453 | Winter Queen | From the deck at her owner's turn end with Frost on both enemy rows she is Summoned to Ranged; Devotion: when the second player passes, +2 for each Frost turn left on the opponent's rows, before scoring (ADR 0114) | Client behaviour |
| 454 | The Apiarian Phantom | "Order not used": it still has its charge; Order (Melee) (ADR 0114) | Client behaviour |
| 455 | Red Riders | Choose one of three token specials, spawned and played as Avallach's: a played special (`SPECIAL_PLAYED`, a Serpent Trap springs); Charge then replays a chosen allied bronze Wild Hunt unit (ADR 0114) | Client behaviour |
| 456 | Wild Hunt Bruiser | 2 damage only if the target really moved and its new row has Frost (ADR 0114) | Client behaviour |
| 457 | Naglfar Crew | "The opposite row": the enemy row facing its current row at each of its turn ends (ADR 0114) | Client behaviour |
| 458 | Naglfar Taskmaster | Dominance, checked when the targets are listed, widens them to any other unit (ADR 0114) | Client behaviour |
| 459 | Aen Elle Conqueror | Destroys itself unless Devotion holds (ADR 0114) | Client behaviour |
| 460 | She Who Knows | At the round's end with Sabbath: Resilience to the allied unit of the highest base power, herself included (ADR 0114) | Client behaviour |
| 461 | Rat Catcheress | Each damage that takes her power costs 1 base power unless Sabbath holds then; a Relict you play gives +1 base power (ADR 0114) | Client behaviour |
| 462 | Gan Ceann | +2 base power per adjacent Relict at the Deploy (ADR 0114) | Client behaviour |
| 463 | Bloody Mistress, Gernichora | With Sabbath at turn end the Mistress spawns a Fruit right, then left (a full row fewer) and becomes Gernichora keeping her power; Gernichora with Sabbath +1 per allied Fruit, without it back to the Mistress; not on the turn she appears (ADR 0114) | Client behaviour |
| 464 | Mammuna, Bleeding Effigy | The boost is the banished unit's base power; Mammuna's copy is the topmost of your deck, Summoned to her row or played with Sabbath (checked after the boost); the Effigy lists golds too while you control the Mistress or Gernichora (ADR 0114) | Client behaviour |
| 465 | Selfeater | Halves down (up with HALVES_ROUND_UP); the copy is spawned with Selfeater's new base; no copy at 0; the Order is once (ADR 0114) | Client behaviour |
| 466 | Yaga | Consumes another board unit of either side of printed provision 4 + its counter; the counter grows per use; Zeal at the Deploy only with Sabbath (ADR 0114) | Client behaviour |
| 467 | Witches' Sabbath | An enemy row is chosen; up to 3 enemy graveyard units by base power (oldest first on ties, capped by room) are Summoned there; then as many of your non-Neutral graveyard units go to your same row, Doomed (ADR 0114) | Client behaviour |
| 468 | Incubus | Both chosen: an enemy bronze graveyard unit to the opposite row, then one of yours of provision up to the first's (ADR 0114) | Client behaviour |
| 469 | Lesser Witch | Bonded at the Deploy: the base copy spawns on this row; otherwise it is created in your graveyard (ADR 0114) | Client behaviour |
| 470 | Highest-power in graveyards | "Highest-power" and "its power" of graveyard units read the base power (ADR 0114) | Client behaviour |
| 471 | Blood Eagle, War of Clans | Bloodthirst 3 counted when the target is picked, before the damage; the Deathblow target is off the board; no enemy unit, no Warrior; a Warrior is a unit with the Warrior category; "4-provision" is exactly 4 printed, own graveyard (ADR 0114) | Client behaviour |
| 472 | Raised units' Doomed (Harald's forms, War of Clans, Fucusya) | Marked before the play, so a Veiled unit is Doomed too (ADR 0114) | Client behaviour |
| 473 | Harald an Craite | 2 self-damage with or without a Warrior to play; evolutions from round 2 in hand or deck, the Warmonger's with Devotion at the round's start; the Cripple counts Warriors he plays or that come from the deck or graveyard (ADR 0114) | Client behaviour |
| 474 | Skjordal Drummond | Devotion checked at each round's start; damage = his base power when queued (ADR 0114) | Client behaviour |
| 475 | Herkja | "If the Order is not used": its charge is left, over the whole stay; a ranged Herkja pings too; the Order: an enemy row, 3 random hits of 1 (ADR 0114) | Client behaviour |
| 476 | Drummond Villager | Bleeding to the unit at its right when played; none there: only the enemy bleeds (ADR 0114) | Client behaviour |
| 477 | Drummond Berserker | Damages itself first, then a random enemy; Berserk 3 transforms it into a Bear Abomination (ADR 0114) | Client behaviour |
| 478 | Rupture | At the end of its controller's own turn the unit takes damage equal to its base power from nobody (armor first, a Shield blocks), then loses it; a Locked unit ruptures; a Veiled one cannot gain it; a passed player's units never rupture (ADR 0114) | Client behaviour |
| 479 | Tears of Siren | The Siren on the allied row facing the Rain (ADR 0114) | Client behaviour |
| 480 | Offering to the Sea | "Allied targets": the allied units when cast; the Siren after the damage on a random allied row (ADR 0114) | Client behaviour |
| 481 | Melusine Cultist | Storm opposite beats Rain: adjacent units instead of the one to the right (ADR 0114) | Client behaviour |
| 482 | Havfrue Singer | The first Heal that restores power to an allied unit by its controller in their own turn; the counter keeps the turn; its own Deploy heal counts (ADR 0114) | Client behaviour |
| 483 | Hermit | Berserk 6 at turn end; then 1 damage to the unit at its right and heal self by 2 (ADR 0114) | Client behaviour |
| 484 | Messenger of the Sea | For each enemy unit hit by Rain or Storm (ticks or triggered), +armor and power taken; Cataclysm hits are not reported (ADR 0114) | Client behaviour |
| 485 | Little Havfrue | Bonded: another copy on its board; the Order damages itself, then asks for the Rain row (ADR 0114) | Client behaviour |
| 486 | Fulmar | The Order only while an enemy row has Rain; the Storm keeps the turns left (ADR 0114) | Client behaviour |
| 487 | Bride of the Sea | The limit is 4 plus the turns of Rain and Storm on both enemy rows; printed provisions; Alchemy category (ADR 0114) | Client behaviour |
| 488 | Melusine | Counts every adjacent unit she hits (Shield or armor too), not the damage landed; "refresh" gives the Order its charge back (ADR 0114) | Client behaviour |
| 489 | Fucusya | Unused provisions = 10 minus the raised unit's printed provision; no Rain without a unit or at 0 turns; the Rain opposite her row (ADR 0114) | Client behaviour |
| 490 | Rioghan | Moved from the deck to the graveyard at the start (no Discard); "from the graveyard" for played and Summoned; each Rain or Storm ticks once per turn left, melee first, then ends (ADR 0114) | Client behaviour |
| 491 | Symbiosis 3 (Eithné: Wrath of Brokilon) | Counts as 3 Symbioses in the Treant's power; her own reaction spawns one Treant (ADR 0114) | Client behaviour |
| 492 | Eithné's evolutions | Young Queen at every round's start in hand or deck; Mother likewise with Devotion (ADR 0114) | Client behaviour |
| 493 | Shaping Nature | One of its 3 mode cards is chosen and runs inside it (Echo, played once); the modes are playable cards too (ADR 0114) | Client behaviour |
| 494 | Hamadryad, Freixenet | "If this unit has Vitality" and Freixenet's Devotion cut are read as the turn ends, before Vitality ticks (ADR 0114) | Client behaviour |
| 495 | Dunca | "If the Order is not used": its charge is left over the stay; the hand boost also on the ranged row (ADR 0114) | Client behaviour |
| 496 | Circle of Life | The Deathblow lets the player pick a non-Neutral hand unit; without a kill a random one is boosted (ADR 0114) | Client behaviour |
| 497 | Oakcritters | Devotion: Bleeding (4) on an enemy and a base copy on its row, from either row (ADR 0114) | Client behaviour |
| 498 | Abandoned Girl | Her power is kept through the transform; Vitality = Dryads on her row before it, herself included (ADR 0114) | Client behaviour |
| 499 | Counters | The state counts the Counters removed (ADR 0114) | Client behaviour |
| 500 | Francesca Findabair | Fires once; copies the special that took the Counter to 0, resolving before that card (reactions first); a created special with Doomed is banished after it resolves (ADR 0114) (ADR 0114) | Client behaviour |
| 501 | Whisperer of Dol Blathanna | Each copy fires once; a copy spawned during a play does not react to that play (ADR 0114) | Client behaviour |
| 502 | Elven Seer | The first bronze special that targets it (`TARGETED`); the copy resolves before the original's effect (ADR 0114) | Client behaviour |
| 503 | Orb of Insight | Counts only in the graveyard, not its own play; a new play restarts; at 3 it is Doomed and played from the graveyard (ADR 0114) | Client behaviour |
| 504 | Saov Ainmhi'dh, Unity | Played, it resolves from the graveyard, then transforms into Unity; Discarded or milled it transforms at once; Unity: 2 own specials summon it to Ranged, the count resets, it can recur (ADR 0114) | Client behaviour |
| 505 | Vanadáin | Up to 2 optional hand picks go to the bottom of the deck; the Waylays come after, so a fresh one cannot be moved; any Waylay you play spawns a Deadeye on his row (ADR 0114) | Client behaviour |
| 506 | Simlas Finn aep Dabairr | A bronze special of the deck is chosen; it and every copy are played one after another (ADR 0114) | Client behaviour |
| 507 | Sorceress, Filavandrel | Power when the Order or Deploy runs; Filavandrel from Melee: provision = power, from Ranged: up to power, any colour; Sorceress bronze only (ADR 0114) | Client behaviour |
| 508 | Torque | Starts on top of the deck; "a different unit" excludes other Torques (ADR 0114) | Client behaviour |
| 509 | Bountiful Harvest | The pick's place among the offers decides: first = leftmost hand unit, last = rightmost, else random; the boost after the Elf's play; hand units only (ADR 0114) | Client behaviour |
| 510 | Watcher of the Valley | Boost = power above base at the Deploy; none, no target; Bonded = another copy on the board (ADR 0114) | Client behaviour |
| 511 | Thrive units | A card with the Thrive keyword whose script hears plays, or one Infused with Thrive; cards that only name Thrive do not count (ADR 0115) | Client behaviour |
| 512 | The Manor's Dark Secret | The Prologue's Damsel is boosted by 2; Chapter 1, until Chapter 2: a unit you play that triggers no allied unlocked Thrive is boosted by 2 first (`UNIT_PLAYED_EARLY`, Disloyal plays too); Chapter 2 plays the highest bronze non-Neutral deck unit, topmost on a tie (ADR 0115) | Client behaviour |
| 513 | Sir Scratch-a-Lot | Immunity from the game's start as a pending status; the boost value in his counter; on your board and not Locked, units played onto the other side by either player can trigger your Thrive (ADR 0115) | Client behaviour |
| 514 | Cursed Damsel | Halves her power (`Abilities.half`) and destroys an enemy of power up to the power removed; at 0 she is destroyed (ADR 0115) | Client behaviour |
| 515 | Orchard Mantrap | Melee: Consume, then every allied Thrive unit hears the play again, even if nothing was eaten; Ranged: up to 2 other allies without Thrive are Infused with it (ADR 0115) | Client behaviour |
| 516 | Necromancer's Tome | The Order is once, on bronze allies whose own script has a Deathwish; a bronze unit you play Summons a random graveyard copy to its row with Doomed, not onto a full row (ADR 0115) | Client behaviour |
| 517 | Giant Toad | From the graveyard, a Deathwish unit you play on your ranged row Summons it; it eats that unit if still there, then is Doomed (ADR 0115) | Client behaviour |
| 518 | Tir ná Lia | Boost = unique bronze Wild Hunt card ids of the starting deck; the Order is once; the Frost lost is recorded when the second player passes, as turns left on the opponent's rows (ADR 0115) | Client behaviour |
| 519 | Frost on a row with Frost | Tir ná Lia and Aen Elle Aristocrat lengthen the Frost there instead of replacing it (ADR 0115) | Client behaviour |
| 520 | Caranthir: Golden Child | Five slots of the Frost damage of the enemy's turns, kept across rounds; at your turn start, from hand or deck, reset and boost by the sum (ADR 0115) | Client behaviour |
| 521 | Aen Elle Aristocrat | "Frost applied this turn": a `ROW_EFFECT_APPLIED` whose turns match an enemy row's Frost (may misfire with equal turns on both rows); at turn end each recorded row gets 1 turn; the Order once, Dominance (ADR 0115) | Client behaviour |
| 522 | Aen Elle Slave Trader | Vitality = Frost turns on the enemy's rows; the Infused unit at its controller's turn end is set to 1 and Locked if an enemy Slave Trader has more power (ADR 0115) | Client behaviour |
| 523 | Dagon: Promised | Infuses 5 random deck units, creates Call of the Depths in the graveyard; the Order once, Consume; each worship adds 1 to every Call in your graveyard, the 4th spawns Dagon: Promised on your melee row and banishes the Call; evolves after a win (ADR 0115) | Client behaviour |
| 524 | Dagon: Risen | Counter = the Counter − 1, +1 per own turn end; abilities 2–5 run after the Summon; "2 lowest enemies" by power, board order on ties (ADR 0115) | Client behaviour |
| 525 | Lilit's Omen | An allied row, then up to 2 deck units one by one (non-Neutral, no printed Veil, while the row has room); Doomed and Rupture after each Summon (ADR 0115) | Client behaviour |
| 526 | Hive Mind | The three bronze Kikimores in order; the first Drone spawned on your side in your turn transforms into the next (ADR 0115) | Client behaviour |
| 527 | "Spawns one or more" (Acid Spit, Kikimore Stalker) | Counted per spawned unit, not per batch; Acid damages its unit while above 1 power when the opponent spawns, and spreads to adjacent units when it reaches 1 (ADR 0115) | Client behaviour |
| 528 | Kikimore Stalker | Predator narrows both options (enemy units and allied Drones); a Charge per Insectoid spawned on your side (ADR 0115) | Client behaviour |
| 529 | Kikimore Hatchling | The Order only while boosted; "remove 1 boost" sets power −1; Organic units and specials boost it (ADR 0115) | Client behaviour |
| 530 | King Chrum | Base power = Ogroids of the starting deck, himself too, set at the game's start (a created copy at its Deploy); Might checked after (ADR 0115) | Client behaviour |
| 531 | Tugo, Ogre Warrior | Tugo counts himself; the Ogre counts other allies of 10 power or more (ADR 0115) | Client behaviour |
| 532 | Lord Riptide | Clash as `SkelligeKeywords.clash`; the hand Might armor at `TURN_ENDED` (ADR 0115) | Client behaviour |
| 533 | Girdle of Giant Strength, Enraged Cyclops | The Girdle's Might checked with the Ogroid on the board, then Doomed and played from the graveyard; the Cyclops's Timer shortened by Ogroids in hand, "set base power to 10" also from above (ADR 0115) | Client behaviour |
| 534 | Lara Dorren | Counts Frost on the rows of her player's opponent; the Deathwish runs for the side she died on; a gold Wild Hunt unit the opponent plays makes them replay her from your graveyard, Doomed first (ADR 0115) | Client behaviour |
| 535 | Vereena | Blocks boosts to Bleeding units on the side opposite her, from anyone (ADR 0115) | Client behaviour |
| 536 | Kraken | 3 units of the other enemy row, moved and damaged one at a time; Storm on its row; its Deathwish Summons it at that turn's end to the same row on the other side; unique Beasts on its owner's side, itself too (ADR 0115) | Client behaviour |
| 537 | Kelpie | Rain 1 turn per 3 Beasts of the starting deck, herself too (0: no Rain, no question); a random unboosted allied Beast, herself too, +1 per enemy unit hit by Rain or Storm (ADR 0115) | Client behaviour |
| 538 | Sea Serpent | Counts the opponent's turns this round in which Rain or Storm damaged a unit, while in hand or deck; resets at the round's start; a tick hitting nothing does not count (ADR 0115) | Client behaviour |
| 539 | Anglerfish | At its owner's turn end: from the deck with Rain or Storm on both enemy rows it is Summoned to Ranged; on the board with neither it goes to the bottom of the deck (ADR 0115) | Client behaviour |
| 540 | Hjalmar: Seawolf | Each unit boosted by its own armor removed; "adjacent" Pirates or Ships, Hjalmar always (ADR 0115) | Client behaviour |
| 541 | Kaer Trolde | "An Craite unit": the 8 bronze units named an Craite; the Order once per stay (ADR 0115) | Client behaviour |
| 542 | Yustianna | Self-damage = her base power (armor first), the same split among enemies (ADR 0115) | Client behaviour |
| 543 | Naval Supremacy | Reacts to any player's unit, the Ship it created too; the 13 counts damage dealt to armor and power; the pings carry the Raid bonus (ADR 0115) | Client behaviour |
| 544 | Abordage, Funeral Boat | Abordage counts Bloodthirst before the hit and draws without a Pirate in hand; Funeral Boat: any card entering either graveyard while its owner is the active player (ADR 0115) | Client behaviour |
| 545 | Otkell, Heulyn | Otkell falls to 1 by damage ignoring armor, each Freya's Blessing Doomed before its play, the base power bonus set at the game's start; Heulyn includes herself, the 5 graveyard Humans random and may repeat (ADR 0115) | Client behaviour |
| 546 | Endless Voyage | Chapter 1's infusion on opponent units played between Chapter 1 and the end; with several Drakkars Chapter 2 asks which (ADR 0115) | Client behaviour |
| 547 | Bjorn Stormursson | The Order once: Discard, then back to the hand; Bloodthirst as the Order's availability (ADR 0115) | Client behaviour |
| 548 | Deranged Corsair, Cataclysm infusions | Cataclysm on the dead unit's row, on its side (ADR 0115) | Client behaviour |
| 549 | Seagull | 3 chosen units, each checked after its hit: damaged or destroyed spawns a Seagull; an enemy death Summons every graveyard Seagull to Ranged, then Doomed (ADR 0115) | Client behaviour |
| 550 | Magic Compass | The fallback legendary card (own faction, not in the starting deck, any type) is random (ADR 0115) | Client behaviour |
| 551 | Highland Warlord, Raid | Each Deploy adds 1 to its counter; the Raid bonus is the sum over the owner's Warlords, on Raid damage only (not destroy, Bleeding or Armor Up's Students) (ADR 0115) | Client behaviour |
| 552 | Brokvar Warrior | Earlier targets are excluded; the chain stops at 0 damage or an undamaged target (ADR 0115) | Client behaviour |
| 553 | Sove | The Beast is chosen and Summoned to the enemy row opposite; damage = damaged enemies as one hit; no Beast, no Immunity; the infusion boosts every Sove on the other side twice by the Beast's base power (ADR 0115) | Client behaviour |
| 554 | Ulula | Her own Order pings too; her ping does not echo (the unit is remembered until the echo); armor-only hits count; a Shield-blocked ping keeps the unit remembered (ADR 0115) | Client behaviour |
| 555 | Svalblod | "All units" includes himself; a Bear enters when spawned, played or transformed into; the 8 counts damage his side dealt this turn while he is on the board (ADR 0115) | Client behaviour |
| 556 | Tyr: Slayer, Tyr: Master | Slayer: the absolute difference of base and current power; Master: his own Deploy return counts, "leaves the graveyard" is played, Summoned, returned or put in the deck (not shuffled), once per own turn (ADR 0115) | Client behaviour |
| 557 | Skellige Wolves | A base copy on the same row of the other side (ADR 0115) | Client behaviour |
| 558 | Symbiosis trigger and keyword | A unit Infused with Nature (Aucwenn's Naiads) is a Nature card; Naiad Pondkeeper and Fledgling only name Symbiosis and do not have it; an Infused Symbiosis counts (ADR 0115) | Client behaviour |
| 559 | Infused Harmony, a unit gone | A unit Infused with Harmony has it; a played unit gone before Harmony resolves no longer triggers it (ADR 0115) | Client behaviour |
| 560 | Mysteries | The Prologue counts distinct primary categories of the non-Neutral starting deck units (0 keeps base power); Chapter 1 from its progress to the next, not boosting the unit that starts it but the one that ends it; printed and Infused categories (ADR 0115) | Client behaviour |
| 561 | Lake Guardian: Dusk Aspect, Antherion | The Dusk Aspect's Harmony also from hand and deck; Antherion may Infuse any other ally, one with Harmony too (ADR 0115) | Client behaviour |
| 562 | Chameleon | The Infused category becomes its primary (its counter holds the index), drawn among the 11 Scoia'tael primary categories you don't control, its own counted; its Replay carries the category; base power −1 after the replay (ADR 0115) | Client behaviour |
| 563 | Prism Pendant | When a question of your special card picks a board unit: Vitality or Bleeding equal to the special's provision (0 gives nothing) (ADR 0115) | Client behaviour |
| 564 | Giantslayer | Compares base powers; the chosen unit is damaged while on the board, either side (ADR 0115) | Client behaviour |
| 565 | Aucwenn | "Wherever they are": board, hand and deck; Vitality = Dryads you control when the Treant spawns; none, nothing (ADR 0115) | Client behaviour |
| 566 | Frog Mating Season, Frog | Up to 2 distinct allies, a Frog left then right of each (a full row fewer); a Frog's "trigger Vitality" ticks an adjacent unit with Vitality once (ADR 0115) | Client behaviour |
| 567 | Naiad Pondkeeper, Naiad Fledgling | Pondkeeper Melee: the Treant first, then the enemy, reset to base; Ranged: another ally without Symbiosis; the Fledgling: once per Nature card you play while you control a Symbiosis, the unit to its left (not an artifact) (ADR 0115) | Client behaviour |
| 568 | Dana Méadbh: Caretaker | Deploy: other allied non-Neutral units by primary category, the lowest of each +2; the reaction is the Harmony condition, +2 to the played unit (ADR 0115) | Client behaviour |
| 569 | Quarixis, Loc Feainn: Convergence | Quarixis plays a Convergence for every other Relict you play; it offers bronze Scoia'tael units whose printed primary category is not on your side, the pick played (ADR 0115) | Client behaviour |
| 570 | Telianyn aep Collen | Shuffles another ally of 9 provisions or less back; the "then" still plays the topmost deck Elf with "deploy" in its text; Doomed, the Order damages by allied Doomed units, herself too (ADR 0115) | Client behaviour |
| 571 | "Last unit played by your opponent" | Among enemy-side played units not Spying, the one that entered last (ties: played later); the engine keeps no record of gone units, so it may pick an earlier one (ADR 0115) | Client behaviour |
| 572 | Trickster, Backup Plan | The Infused unit does not hear the Trickster's own play; Backup Plan: bronze Scoia'tael Elf units with "deploy" in the text not in your starting deck (ADR 0115) | Client behaviour |
| 573 | Cargo | Allied non-Neutral Agent, Bandit or Soldier not played this turn (spawned ones too), replayed, then Doomed (ADR 0115) | Client behaviour |
| 574 | Angus Bri Cri | The counter counts his Deploys; reacts from board, hand, deck and graveyard (not banished, not Locked on the board); "enters": played or Spawned on your side; with 4 distinct Trap ids in the starting deck he starts on top of the deck (ADR 0115) | Client behaviour |
| 575 | Riordain, Sticky Situation | Riordain checks neighbours (artifacts too) at the Deploy, both effects with both kinds; Sticky Situation: counter = opponent passes, boosts not below 0, face down it boosts nothing, Locks itself on a pass only face up; Spring: a hand unit, then Lock (ADR 0115) | Client behaviour |
| 576 | Hostage Taker | "Traps played this round": Trap ids among the round's plays; the limit is that count; transformed only if the Seize landed, keeping its power (ADR 0115) | Client behaviour |
| 577 | Mahakam Pass, Eudora Breckenriggs | The Pass creates a Scoia'tael Dwarf of any colour, the 4 Armor after its play, the Order once; Eudora Infuses a random Zoltan in the deck and banishes herself even without one; the infusion fires on Deploy and Summon; the spawned Eudora's power = printed + Zoltans of the starting deck (ADR 0115) | Client behaviour |
