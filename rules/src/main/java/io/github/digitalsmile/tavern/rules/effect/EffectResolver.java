package io.github.digitalsmile.tavern.rules.effect;

import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.effect.Effect.AbilityEnd;
import io.github.digitalsmile.tavern.rules.effect.Effect.AddCategory;
import io.github.digitalsmile.tavern.rules.effect.Effect.Ask;
import io.github.digitalsmile.tavern.rules.effect.Effect.Banish;
import io.github.digitalsmile.tavern.rules.effect.Effect.Boost;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeBasePower;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeCooldown;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeCounter;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeRowEffectTurns;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChangeVitality;
import io.github.digitalsmile.tavern.rules.effect.Effect.Choose;
import io.github.digitalsmile.tavern.rules.effect.Effect.ChooseRow;
import io.github.digitalsmile.tavern.rules.effect.Effect.Continue;
import io.github.digitalsmile.tavern.rules.effect.Effect.Create;
import io.github.digitalsmile.tavern.rules.effect.Effect.CreateInto;
import io.github.digitalsmile.tavern.rules.effect.Effect.CreateRandom;
import io.github.digitalsmile.tavern.rules.effect.Effect.Damage;
import io.github.digitalsmile.tavern.rules.effect.Effect.DamageRandom;
import io.github.digitalsmile.tavern.rules.effect.Effect.Deathblow;
import io.github.digitalsmile.tavern.rules.effect.Effect.Destroy;
import io.github.digitalsmile.tavern.rules.effect.Effect.Discard;
import io.github.digitalsmile.tavern.rules.effect.Effect.Draw;
import io.github.digitalsmile.tavern.rules.effect.Effect.DrawCard;
import io.github.digitalsmile.tavern.rules.effect.Effect.Duel;
import io.github.digitalsmile.tavern.rules.effect.Effect.Fire;
import io.github.digitalsmile.tavern.rules.effect.Effect.FireInfusion;
import io.github.digitalsmile.tavern.rules.effect.Effect.Flip;
import io.github.digitalsmile.tavern.rules.effect.Effect.Forget;
import io.github.digitalsmile.tavern.rules.effect.Effect.GainArmor;
import io.github.digitalsmile.tavern.rules.effect.Effect.GainCharges;
import io.github.digitalsmile.tavern.rules.effect.Effect.GiveStatus;
import io.github.digitalsmile.tavern.rules.effect.Effect.GraceReached;
import io.github.digitalsmile.tavern.rules.effect.Effect.Heal;
import io.github.digitalsmile.tavern.rules.effect.Effect.Infuse;
import io.github.digitalsmile.tavern.rules.effect.Effect.LoseArmor;
import io.github.digitalsmile.tavern.rules.effect.Effect.Move;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveAcross;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveInDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveInHand;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveInRow;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveToDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.MoveToHand;
import io.github.digitalsmile.tavern.rules.effect.Effect.PlayCreated;
import io.github.digitalsmile.tavern.rules.effect.Effect.PlayFromDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.PlayFromZone;
import io.github.digitalsmile.tavern.rules.effect.Effect.Purify;
import io.github.digitalsmile.tavern.rules.effect.Effect.PutInDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.React;
import io.github.digitalsmile.tavern.rules.effect.Effect.ReactInZone;
import io.github.digitalsmile.tavern.rules.effect.Effect.ReactInfusion;
import io.github.digitalsmile.tavern.rules.effect.Effect.Remember;
import io.github.digitalsmile.tavern.rules.effect.Effect.RemoveStatus;
import io.github.digitalsmile.tavern.rules.effect.Effect.ResetOrder;
import io.github.digitalsmile.tavern.rules.effect.Effect.ReturnToHand;
import io.github.digitalsmile.tavern.rules.effect.Effect.Reveal;
import io.github.digitalsmile.tavern.rules.effect.Effect.RowEffectHit;
import io.github.digitalsmile.tavern.rules.effect.Effect.RowEffectTick;
import io.github.digitalsmile.tavern.rules.effect.Effect.Seize;
import io.github.digitalsmile.tavern.rules.effect.Effect.SendToGraveyard;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetCreateOffers;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetPatienceGrowth;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetPower;
import io.github.digitalsmile.tavern.rules.effect.Effect.SetTimer;
import io.github.digitalsmile.tavern.rules.effect.Effect.ShuffleDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.ShuffleIntoDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.SortDeck;
import io.github.digitalsmile.tavern.rules.effect.Effect.Spawn;
import io.github.digitalsmile.tavern.rules.effect.Effect.SpawnRowEffect;
import io.github.digitalsmile.tavern.rules.effect.Effect.Summon;
import io.github.digitalsmile.tavern.rules.effect.Effect.Swap;
import io.github.digitalsmile.tavern.rules.effect.Effect.Transform;
import io.github.digitalsmile.tavern.rules.effect.Effect.TriggerTurnEnd;
import io.github.digitalsmile.tavern.rules.effect.Effect.TurnEnd;
import io.github.digitalsmile.tavern.rules.effect.Effect.TurnEndTimers;
import io.github.digitalsmile.tavern.rules.effect.Effect.TurnEndUnits;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.tavern.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.tavern.rules.event.Event.MemoryChanged;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.CardScripts;
import io.github.digitalsmile.tavern.rules.script.Kill;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ScriptTable;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.Optional;

/// Applies [Effect]s to a state and reports what happened as events (plan section 4.1).
///
/// Also owns the primitives the engine shares with effects: entering and leaving the board,
/// destroying a unit and drawing a card, so that a unit destroyed by damage and one cleared at
/// round end follow the same rules.
///
/// A facade: [#resolve] switches over the effect and hands it to the package-private part that holds its rules,
/// and the engine's primitives delegate the same way. The parts share the script tables ([ResolverPart]):
///
/// - [ReactionDispatcher] queues the reactions events cause and the Graces reached;
/// - [AbilityRunner] runs abilities, infusions and reactions in an `EffectContext`;
/// - [BoardLifecycle] plays, summons and spawns cards, flips them, and destroys them or moves them off the board;
/// - [CombatOps] changes power, armor and Vitality: damage, boosts, heals, Duels;
/// - [StatusOps] gives and removes statuses, infusions and categories;
/// - [CounterOps] changes Order charges and cooldowns, counters and Timers;
/// - [ZoneOps] moves cards between and within hands, decks, graveyards, banishment and rows, creates and transforms
///   them;
/// - [ChoiceOps] asks a player (targets, yes/no, rows, Create) and hands the answer back;
/// - [RowEffects] spawns, ticks, changes and ends row effects;
/// - [TurnCycle] queues the game, round and turn starts and ends, and resolves a unit's turn end.
public final class EffectResolver {

    private final ScriptTable scripts;
    private final ReactionDispatcher dispatcher;
    private final AbilityRunner abilities;
    private final BoardLifecycle lifecycle;
    private final CombatOps combat;
    private final StatusOps statusOps;
    private final CounterOps counters;
    private final ZoneOps zones;
    private final ChoiceOps choices;
    private final RowEffects rowEffects;
    private final TurnCycle turnCycle;

    /// @param scripts card scripts by card id, and the infusions
    /// @param catalog card definitions, for spawned cards
    public EffectResolver(CardScripts scripts, CardCatalog catalog) {
        this.scripts = ScriptTable.of(scripts);
        var infusions = new CardScript[CardScripts.MAX_INFUSIONS];
        scripts.infusions().forEach((id, script) -> {
            CardScripts.checkInfusion(id);
            infusions[id] = script;
        });
        this.dispatcher = new ReactionDispatcher(this.scripts, catalog, infusions, scripts.infusions().values());
        this.abilities = new AbilityRunner(dispatcher);
        this.lifecycle = new BoardLifecycle(dispatcher);
        this.combat = new CombatOps(dispatcher, lifecycle);
        this.statusOps = new StatusOps(lifecycle);
        this.counters = new CounterOps(dispatcher);
        this.zones = new ZoneOps(lifecycle);
        this.choices = new ChoiceOps(lifecycle);
        this.rowEffects = new RowEffects(dispatcher, combat);
        this.turnCycle = new TurnCycle(dispatcher, combat);
    }

    /// The script of an instance's card, if it has one.
    public Optional<CardScript> script(GameState state, int id) {
        return scripts.find(state.def(id).id());
    }

    /// Whether the instance's card has an ability for `trigger` (false without a script).
    public boolean has(GameState state, int id, Trigger trigger) {
        return scripts.has(state.def(id).id(), trigger);
    }

    /// Applies one effect. Effects it causes (a Deathwish, a Deploy's damage) are appended to
    /// `produced`, which the engine queues in front of everything else (depth-first).
    ///
    /// @param turnPlayer whose turn it is, recorded in a choice this effect opens
    public void resolve(GameState state, Effect effect, int turnPlayer, List<Effect> produced, List<Event> events) {
        switch (effect) {
            case Fire(int source, Trigger trigger, int side, Zone zone, int memo) ->
                    abilities.fire(state, source, trigger, side, zone, memo, produced, events);
            case Choose(int source, int step, int side, Zone zone, int remaining, List<Integer> picked, int memo,
                        boolean optional) ->
                    choices.choose(state, source, step, side, zone, remaining, picked, memo, optional, turnPlayer, events);
            case Damage(int source, int target, int amount, boolean ignoreArmor) ->
                    combat.damage(state, source, target, amount, ignoreArmor, produced, events);
            case Boost(int source, int target, int amount) -> combat.boost(state, source, target, amount, produced, events);
            case GainArmor(_, int target, int amount) -> combat.gainArmor(state, target, amount, produced, events);
            case SetPower(int source, int target, int value) ->
                    combat.setPower(state, source, target, value, produced, events);
            case ChangeBasePower(int source, int target, int amount) ->
                    combat.changeBasePower(state, source, target, amount, produced, events);
            case Destroy(int source, int target) -> {
                if (ResolverPart.onBoard(state, target)) {
                    lifecycle.destroy(state, target, source, 0, produced, events);
                }
            }
            case Banish(_, int target) -> zones.banish(state, target, events);
            case SpawnRowEffect(int source, int side, Row row, RowEffect rowEffect, int turns) -> {
                RowEffects.spawnRowEffect(state, side, row, rowEffect, turns, events);
                if (source >= 0 && source < state.instanceCount()) {
                    dispatcher.listen(state, Reaction.ROW_EFFECT_APPLIED, state.sideOf(source), source, turns, produced);
                }
            }
            case RowEffectTick(_, int side, Row row) -> rowEffects.rowEffectTick(state, side, row, produced, events);
            case RowEffectHit(_, int target, int amount, RowEffect rowEffect) ->
                    rowEffects.rowEffectHit(state, target, amount, rowEffect, produced, events);
            case DamageRandom(int source, int side, int rows, int amount, boolean ignoreArmor) ->
                    combat.damageRandom(state, source, side, rows, amount, ignoreArmor, produced, events);
            case Continue(int source, int step, int side, Zone zone, int memo) ->
                    abilities.continueStep(state, source, step, side, zone, memo, produced, events);
            case Swap(_, int first, int second) -> ZoneOps.swap(state, first, second, events);
            case TriggerTurnEnd(_, int target) -> turnCycle.triggerTurnEnd(state, target, produced, events);
            case PutInDeck(_, int target, boolean top) -> zones.putInDeck(state, target, top, produced, events);
            case SetTimer(_, int target, int value) -> CounterOps.setTimer(state, target, value, produced, events);
            case Reveal(_, int target) -> events.add(new CardRevealed(target, state.def(target).id(), state.owner(target)));
            case ReactInZone(int source, Zone zone, Reaction reaction, int player, int subject, int amount) ->
                    abilities.reactInZone(state, source, zone, reaction, player, subject, amount, produced);
            case Move(_, int target, Row row) -> ZoneOps.move(state, target, row, events);
            case GiveStatus(int source, int target, Status status) ->
                    statusOps.giveStatus(state, source, target, status, produced, events);
            case RemoveStatus(_, int target, Status status) -> StatusOps.removeStatus(state, target, status, events);
            case Spawn(int source, int cardId, int side, Row row, int index, int power, int statuses, String category) ->
                    lifecycle.spawn(state, source, cardId, side, row, index, power, statuses, category, events);
            case Draw(_, int player) -> ZoneOps.draw(state, player, events);
            case DrawCard(_, int target) -> ZoneOps.drawCard(state, target, events);
            case ReturnToHand(_, int target) -> zones.returnToHand(state, target, events);
            case Discard(_, int target) -> zones.discard(state, target, events);
            case ChangeRowEffectTurns(_, int side, Row row, int delta) ->
                    RowEffects.changeRowEffectTurns(state, side, row, delta, events);
            case Purify(_, int target) -> StatusOps.purify(state, target, events);
            case Heal(int source, int target, int amount) -> combat.heal(state, source, target, amount, produced, events);
            case ChangeVitality(_, int target, int turns) -> CombatOps.changeVitality(state, target, turns, events);
            case Summon(_, int target, int side, Row row, int index, Zone from) ->
                    lifecycle.summon(state, target, side, row, index, from, produced, events);
            case TurnEnd(int source) -> turnCycle.turnEnd(state, source, produced, events);
            case TurnEndTimers(_, int player) -> turnCycle.turnEndTimers(state, player, produced);
            case TurnEndUnits(_, int player) -> turnCycle.turnEndUnits(state, player, produced);
            case React(int source, Reaction reaction, int player, int subject, int amount) ->
                    abilities.react(state, source, reaction, player, subject, amount, produced, events);
            case PlayFromDeck(_, int target, int player) ->
                    lifecycle.playFromDeck(state, target, player, turnPlayer, produced, events);
            case ShuffleIntoDeck(_, int target) -> zones.shuffleIntoDeck(state, target, events);
            case Seize(int source, int target) -> ZoneOps.seize(state, source, target, events);
            case Duel(int source, int attacker, int defender) ->
                    combat.duel(state, source, attacker, defender, produced, events);
            case GainCharges(_, int target, int amount) -> counters.gainCharges(state, target, amount, events);
            case Deathblow(int source, int victim, int side, Zone zone, int left, int right, int excess) ->
                    abilities.deathblow(state, source,
                            new Kill(victim, side, zone.row().orElseThrow(), left, right, excess), produced, events);
            case GraceReached(int source, int index) -> abilities.grace(state, source, index, produced, events);
            case PlayFromZone(_, int target, int player, Zone zone) -> {
                if (state.zoneOf(target) == zone) {
                    lifecycle.playOutsideHand(state, target, player, turnPlayer, produced, events);
                }
            }
            case ChangeCooldown(_, int target, int delta) -> CounterOps.changeCooldown(state, target, delta, events);
            case CreateInto(_, int cardId, int player, Zone zone, DeckPosition at) ->
                    zones.createInto(state, cardId, player, zone, at, events);
            case Transform(_, int target, int cardId) -> zones.transform(state, target, cardId, events);
            case ChooseRow(int source, int step, int side, Zone zone) ->
                    choices.chooseRow(state, source, step, side, zone, turnPlayer, events);
            case Create(int source, int step, int side, Zone zone, int offers) ->
                    choices.create(state, source, step, side, zone, offers, turnPlayer, events);
            case PlayCreated(int source, int cardId, int player, int power, int statuses) ->
                    lifecycle.playCreated(state, source, cardId, player, power, statuses, turnPlayer, produced, events);
            case ChangeCounter(_, int target, int delta) -> CounterOps.changeCounter(state, target, delta, events);
            case ResetOrder(_, int target) -> counters.resetOrder(state, target, events);
            case CreateRandom(int source, int step, int side, Zone zone, int memo) ->
                    choices.createRandom(state, source, step, side, zone, memo, produced, events);
            case Infuse(_, int target, int infusion) -> StatusOps.infuse(state, target, infusion, events);
            case AddCategory(_, int target, String category) -> StatusOps.addCategory(state, target, category, events);
            case FireInfusion(int source, int infusion, Trigger trigger, int side, Zone zone) ->
                    abilities.fireInfusion(state, source, infusion, trigger, side, zone, produced, events);
            case ReactInfusion(int source, int infusion, Zone zone, Reaction reaction, int player, int subject,
                               int amount) ->
                    abilities.reactInfusion(state, source, infusion, zone, reaction, player, subject, amount, produced);
            case MoveAcross(_, int target) -> ZoneOps.moveAcross(state, target, events);
            case MoveToDeck(_, int target, int player, DeckPosition at) ->
                    zones.moveToDeck(state, target, player, at, produced, events);
            case LoseArmor(_, int target, int amount) -> combat.loseArmor(state, target, amount, produced, events);
            case MoveInDeck(_, int target, int delta) -> ZoneOps.moveWithin(state, target, Zone.DECK, delta, events);
            case MoveInHand(_, int target, int delta) -> ZoneOps.moveWithin(state, target, Zone.HAND, delta, events);
            case SortDeck(_, int player) -> ZoneOps.sortDeck(state, player, events);
            case SetCreateOffers(_, int player, int offers) -> state.setCreateOffers(player, offers);
            case AbilityEnd _ -> {
            }
            case SetPatienceGrowth(_, int player, int growth) ->
                    state.setPatienceGrowth(player, Math.max(growth, state.patienceGrowth(player)));
            case MoveToHand(_, int target, int player) -> ZoneOps.moveToHand(state, target, player, events);
            case Ask(int source, int step, int side, Zone zone) ->
                    choices.ask(state, source, step, side, zone, turnPlayer, events);
            case ShuffleDeck(_, int player) -> {
                state.shuffle(player, Zone.DECK);
                events.add(new DeckShuffled(player));
            }
            case Remember(_, int holder, int card) -> {
                if (!state.remembered(holder).contains(card)) {
                    state.remember(holder, card);
                    events.add(new MemoryChanged(holder, card, true));
                }
            }
            case Forget(_, int holder, int card) -> {
                if (state.remembered(holder).contains(card)) {
                    state.forget(holder, card);
                    events.add(new MemoryChanged(holder, card, false));
                }
            }
            case SendToGraveyard(_, int target, int player) -> zones.sendToGraveyard(state, target, player, events);
            case Flip(int source, int step, int side, Zone zone, int memo) ->
                    lifecycle.flip(state, source, step, side, zone, memo, produced, events);
            case MoveInRow(_, int target, int delta) -> {
                if (ResolverPart.onBoard(state, target)) {
                    ZoneOps.moveWithin(state, target, state.zoneOf(target), delta, events);
                }
            }
        }
    }

    /// Queues the "Whenever …" reactions `events` cause: for each event, every card on either side's
    /// rows (board order) whose script reacts to it and that is not Locked. A card does not react to
    /// its own play.
    public void reactions(GameState state, List<Event> events, List<Effect> out) {
        dispatcher.reactions(state, events, out);
    }

    /// Puts a unit onto a row as a play from the hand ([#placePlayed(GameState, int, int, int, Row, int, Zone,
    /// List, List)]).
    public void placePlayed(GameState state, int player, int id, int side, Row row, int index,
                            List<Effect> out, List<Event> events) {
        lifecycle.placePlayed(state, player, id, side, row, index, out, events);
    }

    /// Puts a unit onto a row as a play, from the hand, the deck or a graveyard (`from`, which the
    /// unit remembers as [GameState#playedFrom] for "if played from the graveyard"): it enters the
    /// board (Spying when it lands on the other side), `CardPlayed` is emitted, and its Deploy is
    /// queued in `out`. An `Ambush` card lies face down instead (`FacedDown` before the play, no
    /// Deploy); next to an artifact its Spring runs at once (ADR 0111).
    public void placePlayed(GameState state, int player, int id, int side, Row row, int index, Zone from,
                            List<Effect> out, List<Event> events) {
        lifecycle.placePlayed(state, player, id, side, row, index, from, out, events);
    }

    /// The side a unit is played onto: the opponent's for a Disloyal card, else the player's own.
    public int targetSide(GameState state, int player, int id) {
        return lifecycle.targetSide(state, player, id);
    }

    /// Queues the end of `player`'s turn: first every Timer of their board ([TurnEndTimers], patch
    /// 10.5), then, once the Timers have resolved, the `TURN_ENDED` reactions and the turn-end effects
    /// of the units on their board then, in board order, and of their leader ability ([TurnEndUnits]).
    public void queueTurnEnd(GameState state, int player, List<Effect> out) {
        turnCycle.queueTurnEnd(state, player, out);
    }

    /// Queues the Order abilities of `id`'s infusions: "after using your leader ability, …" runs
    /// once the Order itself resolved (ADR 0020).
    public void queueInfusedOrder(GameState state, int id, int side, Zone zone, List<Effect> out) {
        turnCycle.queueInfusedOrder(state, id, side, zone, out);
    }

    /// Hands the answer of a pending choice to the script that asked; for a multi-pick question
    /// the next pick is queued after the answer's effects. Declining an optional question ends it.
    /// A Create's callback sees the offers (`ctx.offers()`). The engine's placement question plays
    /// the unit onto the chosen row instead.
    public void answer(GameState state, PendingChoice choice, int selection, List<Effect> produced, List<Event> events) {
        choices.answer(state, choice, selection, produced, events);
    }

    /// Gives a card that just arrived on a row its board data: the script's statuses and the ones
    /// it was given off the board, its order charges (with the ones banked off the board), and the
    /// turn it entered (for Zeal). A card whose power is its armor takes its armor as power.
    public void enterBoard(GameState state, int id) {
        lifecycle.enterBoard(state, id);
    }

    /// Whether the card is banished instead of going to the graveyard: Doomed on the board, Doomed
    /// off the board (Echo), or a special whose script makes it Doomed.
    public boolean doomed(GameState state, int id) {
        return lifecycle.doomed(state, id);
    }

    /// Queues the start of `player`'s turn: the row effects on their melee and ranged rows, then the
    /// "at the start of your turn" abilities of their board cards (board order, not Locked).
    public void queueTurnStart(GameState state, int player, List<Effect> out) {
        turnCycle.queueTurnStart(state, player, out);
    }

    /// Queues the "at the start of the round" abilities of every card that has one, wherever it is:
    /// `starter`'s cards first, each side in instance order. Banished cards and leaders don't count.
    public void queueRoundStart(GameState state, int starter, List<Effect> out) {
        turnCycle.queueRoundStart(state, starter, out);
    }

    /// Queues the "at the end of the round" abilities of the board cards that are not Locked (Locked
    /// ones too with rule variant `LOCKED_ROUND_END`, ADR 0036), before the board is cleared:
    /// `starter`'s side first, each in board order.
    public void queueRoundEnd(GameState state, int starter, List<Effect> out) {
        turnCycle.queueRoundEnd(state, starter, out);
    }

    /// Queues the start placements of the starting decks' cards, player 0 first, in instance order.
    public void queueStartPlacement(GameState state, List<Effect> out) {
        turnCycle.queueStartPlacement(state, out);
    }

    /// Queues the "at the start of the game" abilities of the starting decks' cards, player 0 first,
    /// then those of the leader abilities ("All Dwarves in your starting deck get 1 Armor"), from the
    /// command zone.
    public void queueGameStart(GameState state, List<Effect> out) {
        turnCycle.queueGameStart(state, out);
    }

    /// Ends every row effect (round end).
    public static void clearRowEffects(GameState state, List<Event> events) {
        RowEffects.clearRowEffects(state, events);
    }

    /// Moves a board card to the end of its owner's `to` zone (graveyard or banished), resets
    /// power and armor to the base values and clears its board data.
    public void leaveBoard(GameState state, int id, Zone to, List<Event> events) {
        lifecycle.leaveBoard(state, id, to, events);
    }

    /// Draws the top card of the deck to the end of the hand. If the hand is full or the deck is
    /// empty nothing moves; a [DrawSkipped] event is emitted and its reason returned.
    public static Optional<DrawSkipped.Reason> draw(GameState state, int player, List<Event> events) {
        return ZoneOps.draw(state, player, events);
    }

    /// Power and armor back to the definition's values.
    public static void resetStats(GameState state, int id, List<Event> events) {
        ResolverPart.resetStats(state, id, events);
    }
}
