package io.github.digitalsmile.gwent.rules.effect;

import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect.AddCategory;
import io.github.digitalsmile.gwent.rules.effect.Effect.Ask;
import io.github.digitalsmile.gwent.rules.effect.Effect.Banish;
import io.github.digitalsmile.gwent.rules.effect.Effect.Boost;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeBasePower;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeCooldown;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeCounter;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeRowEffectTurns;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeVitality;
import io.github.digitalsmile.gwent.rules.effect.Effect.Choose;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChooseRow;
import io.github.digitalsmile.gwent.rules.effect.Effect.Continue;
import io.github.digitalsmile.gwent.rules.effect.Effect.Create;
import io.github.digitalsmile.gwent.rules.effect.Effect.CreateInto;
import io.github.digitalsmile.gwent.rules.effect.Effect.CreateRandom;
import io.github.digitalsmile.gwent.rules.effect.Effect.Damage;
import io.github.digitalsmile.gwent.rules.effect.Effect.DamageRandom;
import io.github.digitalsmile.gwent.rules.effect.Effect.Deathblow;
import io.github.digitalsmile.gwent.rules.effect.Effect.Destroy;
import io.github.digitalsmile.gwent.rules.effect.Effect.Discard;
import io.github.digitalsmile.gwent.rules.effect.Effect.Draw;
import io.github.digitalsmile.gwent.rules.effect.Effect.DrawCard;
import io.github.digitalsmile.gwent.rules.effect.Effect.Duel;
import io.github.digitalsmile.gwent.rules.effect.Effect.Fire;
import io.github.digitalsmile.gwent.rules.effect.Effect.Forget;
import io.github.digitalsmile.gwent.rules.effect.Effect.FireInfusion;
import io.github.digitalsmile.gwent.rules.effect.Effect.Flip;
import io.github.digitalsmile.gwent.rules.effect.Effect.GainArmor;
import io.github.digitalsmile.gwent.rules.effect.Effect.GainCharges;
import io.github.digitalsmile.gwent.rules.effect.Effect.GiveStatus;
import io.github.digitalsmile.gwent.rules.effect.Effect.GraceReached;
import io.github.digitalsmile.gwent.rules.effect.Effect.Heal;
import io.github.digitalsmile.gwent.rules.effect.Effect.Infuse;
import io.github.digitalsmile.gwent.rules.effect.Effect.LoseArmor;
import io.github.digitalsmile.gwent.rules.effect.Effect.Move;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveAcross;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveInDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveInHand;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveInRow;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveToDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveToHand;
import io.github.digitalsmile.gwent.rules.effect.Effect.PlayCreated;
import io.github.digitalsmile.gwent.rules.effect.Effect.PlayFromDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.PlayFromZone;
import io.github.digitalsmile.gwent.rules.effect.Effect.Purify;
import io.github.digitalsmile.gwent.rules.effect.Effect.PutInDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.React;
import io.github.digitalsmile.gwent.rules.effect.Effect.ReactInZone;
import io.github.digitalsmile.gwent.rules.effect.Effect.ReactInfusion;
import io.github.digitalsmile.gwent.rules.effect.Effect.Remember;
import io.github.digitalsmile.gwent.rules.effect.Effect.RemoveStatus;
import io.github.digitalsmile.gwent.rules.effect.Effect.ResetOrder;
import io.github.digitalsmile.gwent.rules.effect.Effect.ReturnToHand;
import io.github.digitalsmile.gwent.rules.effect.Effect.Reveal;
import io.github.digitalsmile.gwent.rules.effect.Effect.RowEffectHit;
import io.github.digitalsmile.gwent.rules.effect.Effect.RowEffectTick;
import io.github.digitalsmile.gwent.rules.effect.Effect.Seize;
import io.github.digitalsmile.gwent.rules.effect.Effect.SendToGraveyard;
import io.github.digitalsmile.gwent.rules.effect.Effect.SortDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.SetPower;
import io.github.digitalsmile.gwent.rules.effect.Effect.SetCreateOffers;
import io.github.digitalsmile.gwent.rules.effect.Effect.SetPatienceGrowth;
import io.github.digitalsmile.gwent.rules.effect.Effect.AbilityEnd;
import io.github.digitalsmile.gwent.rules.effect.Effect.SetTimer;
import io.github.digitalsmile.gwent.rules.effect.Effect.ShuffleDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.ShuffleIntoDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.Spawn;
import io.github.digitalsmile.gwent.rules.effect.Effect.SpawnRowEffect;
import io.github.digitalsmile.gwent.rules.effect.Effect.Summon;
import io.github.digitalsmile.gwent.rules.effect.Effect.Swap;
import io.github.digitalsmile.gwent.rules.effect.Effect.Transform;
import io.github.digitalsmile.gwent.rules.effect.Effect.TriggerTurnEnd;
import io.github.digitalsmile.gwent.rules.effect.Effect.TurnEnd;
import io.github.digitalsmile.gwent.rules.effect.Effect.TurnEndTimers;
import io.github.digitalsmile.gwent.rules.effect.Effect.TurnEndUnits;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.gwent.rules.event.Event.CardBanished;
import io.github.digitalsmile.gwent.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CardCreated;
import io.github.digitalsmile.gwent.rules.event.Event.CardFlipped;
import io.github.digitalsmile.gwent.rules.event.Event.FacedDown;
import io.github.digitalsmile.gwent.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.gwent.rules.event.Event.CardDrawn;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.gwent.rules.event.Event.CardRevealed;
import io.github.digitalsmile.gwent.rules.event.Event.CardsSwapped;
import io.github.digitalsmile.gwent.rules.event.Event.Chosen;
import io.github.digitalsmile.gwent.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.gwent.rules.event.Event.MemoryChanged;
import io.github.digitalsmile.gwent.rules.event.Event.OptionRequested;
import io.github.digitalsmile.gwent.rules.event.Event.PendingStatusChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CardSpawned;
import io.github.digitalsmile.gwent.rules.event.Event.CardSummoned;
import io.github.digitalsmile.gwent.rules.event.Event.CardTransformed;
import io.github.digitalsmile.gwent.rules.event.Event.CategoryAdded;
import io.github.digitalsmile.gwent.rules.event.Event.ChargesChanged;
import io.github.digitalsmile.gwent.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownTicked;
import io.github.digitalsmile.gwent.rules.event.Event.CounterChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CreateRequested;
import io.github.digitalsmile.gwent.rules.event.Event.DeckSorted;
import io.github.digitalsmile.gwent.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.gwent.rules.event.Event.InfusionRemoved;
import io.github.digitalsmile.gwent.rules.event.Event.Infused;
import io.github.digitalsmile.gwent.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.gwent.rules.event.Event.OrderUsed;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.PatienceTriggered;
import io.github.digitalsmile.gwent.rules.event.Event.PlacementRequested;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectChanged;
import io.github.digitalsmile.gwent.rules.event.Event.RowChoiceRequested;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.gwent.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.gwent.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.gwent.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.StatusChanged;
import io.github.digitalsmile.gwent.rules.event.Event.TimerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.TurnEnding;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.gwent.rules.event.PowerChangeCause;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.resolution.ChoiceKind;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScript.Grace;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.ScriptTable;
import io.github.digitalsmile.gwent.rules.script.Choice;
import io.github.digitalsmile.gwent.rules.script.Creation;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Kill;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.ruleset.RuleVariant;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Applies [Effect]s to a state and reports what happened as events (plan section 4.1).
///
/// Also owns the primitives the engine shares with effects: entering and leaving the board,
/// destroying a unit and drawing a card, so that a unit destroyed by damage and one cleared at
/// round end follow the same rules.
public final class EffectResolver {

    /// Safety net for a Duel between units that can't hurt each other.
    static final int MAX_DUEL_HITS = 1_000;

    /// The reactions to a card's play, which that card does not hear of its own play.
    private static final Set<Reaction> OWN_PLAY = EnumSet.of(Reaction.UNIT_PLAYED, Reaction.SPECIAL_PLAYED,
            Reaction.ARTIFACT_PLAYED, Reaction.UNIT_PLAYED_EARLY);
    /// The reactions a card off the board ([CardScript#REACTION_ZONES]) hears about itself as the subject.
    private static final Set<Reaction> HEARD_ABOUT_ITSELF = EnumSet.of(Reaction.DECK_CHANGED,
            Reaction.BOOSTED_BY_OTHER, Reaction.CARD_DISCARDED);

    private final ScriptTable scripts;
    private final CardCatalog catalog;
    private final CardScript[] infusions;
    private final Set<Zone> infusionZones;
    private final long[] infusionsHear;

    /// @param scripts card scripts by card id, and the infusions
    /// @param catalog card definitions, for spawned cards
    public EffectResolver(CardScripts scripts, CardCatalog catalog) {
        this.scripts = ScriptTable.of(scripts);
        this.catalog = catalog;
        this.infusions = new CardScript[CardScripts.MAX_INFUSIONS];
        scripts.infusions().forEach((id, script) -> {
            CardScripts.checkInfusion(id);
            infusions[id] = script;
        });
        // the zones some infusion reacts from: none, and the scans of the hands and decks are left out
        this.infusionZones = EnumSet.noneOf(Zone.class);
        infusionZones.addAll(CardScripts.reactionZones(scripts.infusions().values()));
        // by zone ordinal, the reactions some infusion hears there: the scan of a hand or a deck for
        // infused cards is spared after the other events (ADR 0176)
        this.infusionsHear = new long[Zone.values().length];
        for (var script : scripts.infusions().values()) {
            script.zoneReactions().forEach((zone, byReaction) -> byReaction.keySet()
                    .forEach(reaction -> infusionsHear[zone.ordinal()] |= ScriptTable.bit(reaction)));
        }
    }

    /// The script of an instance's card, if it has one.
    public Optional<CardScript> script(GameState state, int id) {
        return scripts.find(state.def(id).id());
    }

    /// The script of an instance's card, or `null`; for loops over the board that run after every
    /// effect and must not allocate.
    private CardScript scriptOrNull(GameState state, int id) {
        return scripts.get(state.def(id).id());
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
                    fire(state, source, trigger, side, zone, memo, produced, events);
            case Choose(int source, int step, int side, Zone zone, int remaining, List<Integer> picked, int memo,
                        boolean optional) ->
                    choose(state, source, step, side, zone, remaining, picked, memo, optional, turnPlayer, events);
            case Damage(int source, int target, int amount, boolean ignoreArmor) ->
                    damage(state, source, target, amount, ignoreArmor, produced, events);
            case Boost(int source, int target, int amount) -> boost(state, source, target, amount, produced, events);
            case GainArmor(_, int target, int amount) -> gainArmor(state, target, amount, produced, events);
            case SetPower(int source, int target, int value) -> setPower(state, source, target, value, produced, events);
            case ChangeBasePower(int source, int target, int amount) ->
                    changeBasePower(state, source, target, amount, produced, events);
            case Destroy(int source, int target) -> {
                if (onBoard(state, target)) {
                    destroy(state, target, source, 0, produced, events);
                }
            }
            case Banish(_, int target) -> banish(state, target, events);
            case SpawnRowEffect(int source, int side, Row row, RowEffect rowEffect, int turns) -> {
                spawnRowEffect(state, side, row, rowEffect, turns, events);
                if (source >= 0 && source < state.instanceCount()) {
                    listen(state, Reaction.ROW_EFFECT_APPLIED, state.sideOf(source), source, turns, produced);
                }
            }
            case RowEffectTick(_, int side, Row row) -> rowEffectTick(state, side, row, produced, events);
            case RowEffectHit(_, int target, int amount, RowEffect rowEffect) ->
                    rowEffectHit(state, target, amount, rowEffect, produced, events);
            case DamageRandom(int source, int side, int rows, int amount, boolean ignoreArmor) ->
                    damageRandom(state, source, side, rows, amount, ignoreArmor, produced, events);
            case Continue(int source, int step, int side, Zone zone, int memo) ->
                    continueStep(state, source, step, side, zone, memo, produced, events);
            case Swap(_, int first, int second) -> swap(state, first, second, events);
            case TriggerTurnEnd(_, int target) -> triggerTurnEnd(state, target, produced, events);
            case PutInDeck(_, int target, boolean top) -> putInDeck(state, target, top, produced, events);
            case SetTimer(_, int target, int value) -> setTimer(state, target, value, produced, events);
            case Reveal(_, int target) -> events.add(new CardRevealed(target, state.def(target).id(), state.owner(target)));
            case ReactInZone(int source, Zone zone, Reaction reaction, int player, int subject, int amount) ->
                    reactInZone(state, source, zone, reaction, player, subject, amount, produced);
            case Move(_, int target, Row row) -> move(state, target, row, events);
            case GiveStatus(int source, int target, Status status) -> giveStatus(state, source, target, status, produced, events);
            case RemoveStatus(_, int target, Status status) -> removeStatus(state, target, status, events);
            case Spawn(int source, int cardId, int side, Row row, int index, int power, int statuses, String category) ->
                    spawn(state, source, cardId, side, row, index, power, statuses, category, events);
            case Draw(_, int player) -> draw(state, player, events);
            case DrawCard(_, int target) -> drawCard(state, target, events);
            case ReturnToHand(_, int target) -> returnToHand(state, target, events);
            case Discard(_, int target) -> discard(state, target, events);
            case ChangeRowEffectTurns(_, int side, Row row, int delta) -> changeRowEffectTurns(state, side, row, delta, events);
            case Purify(_, int target) -> purify(state, target, events);
            case Heal(int source, int target, int amount) -> heal(state, source, target, amount, produced, events);
            case ChangeVitality(_, int target, int turns) -> changeVitality(state, target, turns, events);
            case Summon(_, int target, int side, Row row, int index, Zone from) ->
                    summon(state, target, side, row, index, from, produced, events);
            case TurnEnd(int source) -> turnEnd(state, source, produced, events);
            case TurnEndTimers(_, int player) -> turnEndTimers(state, player, produced);
            case TurnEndUnits(_, int player) -> turnEndUnits(state, player, produced);
            case React(int source, Reaction reaction, int player, int subject, int amount) ->
                    react(state, source, reaction, player, subject, amount, produced, events);
            case PlayFromDeck(_, int target, int player) -> playFromDeck(state, target, player, turnPlayer, produced, events);
            case ShuffleIntoDeck(_, int target) -> shuffleIntoDeck(state, target, events);
            case Seize(int source, int target) -> seize(state, source, target, events);
            case Duel(int source, int attacker, int defender) -> duel(state, source, attacker, defender, produced, events);
            case GainCharges(_, int target, int amount) -> gainCharges(state, target, amount, events);
            case Deathblow(int source, int victim, int side, Zone zone, int left, int right, int excess) ->
                    deathblow(state, source, new Kill(victim, side, zone.row().orElseThrow(), left, right, excess),
                            produced, events);
            case GraceReached(int source, int index) -> grace(state, source, index, produced, events);
            case PlayFromZone(_, int target, int player, Zone zone) -> {
                if (state.zoneOf(target) == zone) {
                    playOutsideHand(state, target, player, turnPlayer, produced, events);
                }
            }
            case ChangeCooldown(_, int target, int delta) -> changeCooldown(state, target, delta, events);
            case CreateInto(_, int cardId, int player, Zone zone, DeckPosition at) ->
                    createInto(state, cardId, player, zone, at, events);
            case Transform(_, int target, int cardId) -> transform(state, target, cardId, events);
            case ChooseRow(int source, int step, int side, Zone zone) ->
                    chooseRow(state, source, step, side, zone, turnPlayer, events);
            case Create(int source, int step, int side, Zone zone, int offers) ->
                    create(state, source, step, side, zone, offers, turnPlayer, events);
            case PlayCreated(int source, int cardId, int player, int power, int statuses) ->
                    playCreated(state, source, cardId, player, power, statuses, turnPlayer, produced, events);
            case ChangeCounter(_, int target, int delta) -> changeCounter(state, target, delta, events);
            case ResetOrder(_, int target) -> resetOrder(state, target, events);
            case CreateRandom(int source, int step, int side, Zone zone, int memo) ->
                    createRandom(state, source, step, side, zone, memo, produced, events);
            case Infuse(_, int target, int infusion) -> infuse(state, target, infusion, events);
            case AddCategory(_, int target, String category) -> addCategory(state, target, category, events);
            case FireInfusion(int source, int infusion, Trigger trigger, int side, Zone zone) ->
                    fireInfusion(state, source, infusion, trigger, side, zone, produced, events);
            case ReactInfusion(int source, int infusion, Zone zone, Reaction reaction, int player, int subject,
                               int amount) ->
                    reactInfusion(state, source, infusion, zone, reaction, player, subject, amount, produced);
            case MoveAcross(_, int target) -> moveAcross(state, target, events);
            case MoveToDeck(_, int target, int player, DeckPosition at) ->
                    moveToDeck(state, target, player, at, produced, events);
            case LoseArmor(_, int target, int amount) -> loseArmor(state, target, amount, produced, events);
            case MoveInDeck(_, int target, int delta) -> moveWithin(state, target, Zone.DECK, delta, events);
            case MoveInHand(_, int target, int delta) -> moveWithin(state, target, Zone.HAND, delta, events);
            case SortDeck(_, int player) -> sortDeck(state, player, events);
            case SetCreateOffers(_, int player, int offers) -> state.setCreateOffers(player, offers);
            case AbilityEnd _ -> {
            }
            case SetPatienceGrowth(_, int player, int growth) ->
                    state.setPatienceGrowth(player, Math.max(growth, state.patienceGrowth(player)));
            case MoveToHand(_, int target, int player) -> moveToHand(state, target, player, events);
            case Ask(int source, int step, int side, Zone zone) -> ask(state, source, step, side, zone, turnPlayer, events);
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
            case SendToGraveyard(_, int target, int player) -> sendToGraveyard(state, target, player, events);
            case Flip(int source, int step, int side, Zone zone, int memo) ->
                    flip(state, source, step, side, zone, memo, produced, events);
            case MoveInRow(_, int target, int delta) -> {
                if (onBoard(state, target)) {
                    moveWithin(state, target, state.zoneOf(target), delta, events);
                }
            }
        }
    }

    /// Queues the "Whenever …" reactions `events` cause: for each event, every card on either side's
    /// rows (board order) whose script reacts to it and that is not Locked. A card does not react to
    /// its own play.
    public void reactions(GameState state, List<Event> events, List<Effect> out) {
        for (var event : events) {
            switch (event) {
                case CardPlayed(int player, int id, _, _, _) -> {
                    if (state.def(id).type() == CardType.ARTIFACT) {
                        listen(state, Reaction.ARTIFACT_PLAYED, player, id, 0, out);
                    } else {
                        // queued first, so what these reactions do resolves before any UNIT_PLAYED reaction runs
                        listen(state, Reaction.UNIT_PLAYED_EARLY, player, id, 0, out);
                        listen(state, Reaction.UNIT_PLAYED, player, id, 0, out);
                    }
                    if (state.playedFrom(id).equals(Optional.of(Zone.GRAVEYARD))) {
                        listen(state, Reaction.GRAVEYARD_CHANGED, state.owner(id), id, -1, out);
                    }
                }
                case SpecialPlayed(int player, int id, _) -> {
                    listen(state, Reaction.SPECIAL_PLAYED, player, id, 0, out);
                    if (state.zoneOf(id) == Zone.GRAVEYARD) {
                        listen(state, Reaction.GRAVEYARD_CHANGED, state.sideOf(id), id, 1, out);
                    }
                }
                case OrderUsed(int player, int id, _) -> listen(state, Reaction.ORDER_USED, player, id, 0, out);
                case CardDrawn(int player, int id, _) -> {
                    listen(state, Reaction.CARD_DRAWN, player, id, 0, out);
                    listen(state, Reaction.DECK_CHANGED, player, id, 0, out);
                }
                case PowerChanged(int id, int before, int after, PowerChangeCause cause, int source)
                        when cause == PowerChangeCause.BOOST -> {
                    listen(state, Reaction.BOOSTED, state.sideOf(id), id, after - before, out);
                    if (source != id) {
                        listen(state, Reaction.BOOSTED_BY_OTHER, state.sideOf(id), id, after - before, out);
                    }
                }
                case PowerChanged(int id, int before, int after, PowerChangeCause cause, _)
                        when cause == PowerChangeCause.DAMAGE ->
                        listen(state, Reaction.UNIT_DAMAGED, state.sideOf(id), id, before - after, out);
                case StatusChanged(int id, Status status, boolean gained) when gained ->
                        listen(state, Reaction.STATUS_GAINED, state.sideOf(id), id, status.ordinal(), out);
                case StatusChanged(int id, Status status, boolean gained) when !gained && status == Status.SHIELD ->
                        listen(state, Reaction.SHIELD_LOST, state.sideOf(id), id, 0, out);
                case VitalityChanged(int id, int before, int after) -> {
                    if (Math.abs(after) > Math.abs(before)) {
                        listen(state, Reaction.STATUS_GAINED, state.sideOf(id), id, after < 0 ? -1 : -2, out);
                    }
                    // a tick and a Purify move the turns towards 0: only an application makes a unit bleed more
                    if (after < 0 && after < before) {
                        listen(state, Reaction.BLEEDING_APPLIED, state.sideOf(id), id, before - after, out);
                    }
                }
                case ArmorChanged(int id, int before, int after, PowerChangeCause cause)
                        when after < before && cause != PowerChangeCause.RESET && onBoard(state, id) ->
                        listen(state, Reaction.ARMOR_LOST, state.sideOf(id), id, before - after, out);
                case CooldownChanged(int id, int before, int after) when after < before ->
                        listen(state, Reaction.COOLDOWN_REDUCED, state.sideOf(id), id, before - after, out);
                case CooldownTicked(int id, int before, int after) ->
                        listen(state, Reaction.COOLDOWN_REDUCED, state.sideOf(id), id, before - after, out);
                case PatienceTriggered(int id, _, int after) ->
                        listen(state, Reaction.PATIENCE_TRIGGERED, state.sideOf(id), id, after, out);
                case AbilityTriggered(int id, Trigger trigger) when trigger == Trigger.GRACE ->
                        listen(state, Reaction.GRACE_TRIGGERED, state.sideOf(id), id, 0, out);
                case Passed(int player, _) -> listen(state, Reaction.PLAYER_PASSED, player, -1, 0, out);
                case Chosen(int player, int source, int selection) when selection >= 0 ->
                        listen(state, Reaction.TARGETED, player, selection, source, out);
                case TurnEnding(int player) -> listen(state, Reaction.TURN_ENDED, player, -1, 0, out);
                case TurnStarted(int player) -> listen(state, Reaction.TURN_STARTED, player, -1, 0, out);
                case CardDestroyed(int id, int side, _) -> listen(state, Reaction.UNIT_DESTROYED, side, id, 0, out);
                case CardBanished(int id, int side, _) -> listen(state, Reaction.UNIT_BANISHED, side, id, 0, out);
                case CardSpawned(int id, _, int side, _, _) -> listen(state, Reaction.UNIT_SPAWNED, side, id, 0, out);
                case ShuffledIntoDeck(int id, int owner) -> listen(state, Reaction.DECK_CHANGED, owner, id, 0, out);
                case CardPutInDeck(int id, int owner, Zone from, _) when from != Zone.DECK -> {
                    listen(state, Reaction.DECK_CHANGED, owner, id, 0, out);
                    if (from == Zone.GRAVEYARD) {
                        listen(state, Reaction.GRAVEYARD_CHANGED, owner, id, -1, out);
                    }
                }
                case CardCreated(int id, _, int player, _) when state.zoneOf(id) == Zone.DECK ->
                        listen(state, Reaction.DECK_CHANGED, player, id, 0, out);
                case CardCreated(int id, _, int player, _) when state.zoneOf(id) == Zone.GRAVEYARD ->
                        listen(state, Reaction.GRAVEYARD_CHANGED, player, id, 1, out);
                case CardMoved moved -> cardMoved(state, moved, out);
                case CardTransformed(int id, _, _) when onBoard(state, id) ->
                        listen(state, Reaction.UNIT_TRANSFORMED, state.sideOf(id), id, 0, out);
                default -> {
                }
            }
        }
        graces(state, out);
    }

    /// The reactions to a card that changed zones: `DECK_CHANGED`, `UNIT_MOVED` or `CARD_DISCARDED` (one at most),
    /// then `GRAVEYARD_CHANGED` when it entered or left a graveyard.
    private void cardMoved(GameState state, CardMoved moved, List<Effect> out) {
        int id = moved.instanceId();
        var from = moved.from();
        var to = moved.to();
        if (from != to && (from == Zone.DECK || to == Zone.DECK)) {
            listen(state, Reaction.DECK_CHANGED, from == Zone.DECK ? moved.fromSide() : moved.toSide(), id, 0, out);
        } else if (from.isRow() && to.isRow() && (from != to || moved.fromSide() != moved.toSide())) {
            listen(state, Reaction.UNIT_MOVED, moved.toSide(), id, 0, out);
        } else if (from == Zone.HAND && (to == Zone.GRAVEYARD || to == Zone.BANISHED)) {
            listen(state, Reaction.CARD_DISCARDED, moved.toSide(), id, 0, out);
        }
        if (to == Zone.GRAVEYARD && from != Zone.GRAVEYARD) {
            listen(state, Reaction.GRAVEYARD_CHANGED, moved.toSide(), id, 1, out);
        } else if (from == Zone.GRAVEYARD && to != Zone.GRAVEYARD) {
            listen(state, Reaction.GRAVEYARD_CHANGED, moved.fromSide(), id, -1, out);
        }
    }

    /// Queues the Grace abilities whose threshold a board unit's power has reached for the first
    /// time during its stay on the board, and marks them as triggered. A Locked unit's Graces wait.
    private void graces(GameState state, List<Effect> out) {
        if (!matchScripts(state).graces()) {
            return;
        }
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                var zone = row.zone();
                for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
                    int id = state.cardAt(side, zone, index);
                    if (!has(state, id, Trigger.GRACE) || state.hasStatus(id, Status.LOCK)) {
                        continue;
                    }
                    var graces = scriptOrNull(state, id).graces();
                    for (int i = 0; i < graces.size(); i++) {
                        int bit = 1 << i;
                        if ((state.marks(id) & bit) == 0 && state.power(id) >= graces.get(i).threshold()) {
                            state.setMarks(id, state.marks(id) | bit);
                            out.add(new GraceReached(id, i));
                        }
                    }
                }
            }
        }
    }

    private void listen(GameState state, Reaction reaction, int player, int subject, int amount, List<Effect> out) {
        if (!scripts.heard(reaction)) {
            return;
        }
        boolean ownPlay = OWN_PLAY.contains(reaction);
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                var zone = row.zone();
                for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
                    int id = state.cardAt(side, zone, index);
                    if ((ownPlay && id == subject) || state.hasStatus(id, Status.LOCK)) {
                        continue;
                    }
                    if (scripts.reactsTo(state.def(id).id(), reaction)) {
                        out.add(new React(id, reaction, player, subject, amount));
                    }
                    if (state.infusions(id) != 0) {
                        listenInfused(state, id, zone, reaction, player, subject, amount, out);
                    }
                }
            }
        }
        Set<Zone> zones = scripts.reactionZones();
        if (zones.isEmpty() && infusionZones.isEmpty()) {
            return;
        }
        long[] heard = null;
        long bit = ScriptTable.bit(reaction);
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var zone : CardScript.REACTION_ZONES) {
                boolean scripted = scripts.heardIn(zone, reaction);
                if (scripted) {
                    heard = heard == null ? matchScripts(state).heard() : heard;
                    scripted = (heard[zone.ordinal()] & bit) != 0;
                }
                boolean infused = (infusionsHear[zone.ordinal()] & bit) != 0;
                if (!scripted && !infused) {
                    continue;
                }
                for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
                    int id = state.cardAt(side, zone, index);
                    boolean sees = id != subject || HEARD_ABOUT_ITSELF.contains(reaction);
                    if (scripted && sees && scripts.reactsIn(state.def(id).id(), zone, reaction)) {
                        out.add(new ReactInZone(id, zone, reaction, player, subject, amount));
                    }
                    if (infused && id != subject && state.infusions(id) != 0) {
                        listenInfused(state, id, zone, reaction, player, subject, amount, out);
                    }
                }
            }
        }
    }

    /// What the scripts of the match's cards do, worked out once and kept in the state until an instance
    /// is added or a definition replaced (ADR 0176).
    private MatchScripts matchScripts(GameState state) {
        if (state.definitionsMemo() instanceof MatchScripts memo && memo.table() == scripts) {
            return memo;
        }
        long[] heard = new long[Zone.values().length];
        boolean graces = false;
        for (int id = 0, count = state.instanceCount(); id < count; id++) {
            int cardId = state.def(id).id();
            for (var zone : CardScript.REACTION_ZONES) {
                heard[zone.ordinal()] |= scripts.zoneReactions(cardId, zone);
            }
            graces |= scripts.has(cardId, Trigger.GRACE);
        }
        var memo = new MatchScripts(scripts, heard, graces);
        state.setDefinitionsMemo(memo);
        return memo;
    }

    /// What the scripts of one match's cards do, for `table`'s scripts.
    ///
    /// @param heard  what some card of the match hears from each zone ([ScriptTable#zoneReactions]), by
    ///               zone ordinal: a reaction no card hears from a zone spares the scan of that zone
    /// @param graces whether a card of the match has a Grace: without one, the board is not scanned for
    ///               Graces after every event
    private record MatchScripts(ScriptTable table, long[] heard, boolean graces) {
    }

    /// Queues the infused abilities of `id` (in `zone`) that react to `reaction`.
    private void listenInfused(GameState state, int id, Zone zone, Reaction reaction, int player, int subject,
                               int amount, List<Effect> out) {
        int mask = state.infusions(id);
        for (int infusion = 0; mask != 0; infusion++, mask >>>= 1) {
            if ((mask & 1) != 0 && infusions[infusion] != null && infusions[infusion].reaction(zone, reaction).isPresent()) {
                out.add(new ReactInfusion(id, infusion, zone, reaction, player, subject, amount));
            }
        }
    }

    /// Queues the `trigger` abilities of `id`'s infusions in `mask`.
    private void fireInfusions(int id, int mask, Trigger trigger, int side, Zone zone, List<Effect> out) {
        for (int infusion = 0; mask != 0; infusion++, mask >>>= 1) {
            if ((mask & 1) != 0 && infusions[infusion] != null && infusions[infusion].has(trigger)) {
                out.add(new FireInfusion(id, infusion, trigger, side, zone));
            }
        }
    }

    /// Puts a unit onto a row as a play from the hand ([#placePlayed(GameState, int, int, int, Row, int, Zone,
    /// List, List)]).
    public void placePlayed(GameState state, int player, int id, int side, Row row, int index,
                            List<Effect> out, List<Event> events) {
        placePlayed(state, player, id, side, row, index, Zone.HAND, out, events);
    }

    /// Puts a unit onto a row as a play, from the hand, the deck or a graveyard (`from`, which the
    /// unit remembers as [GameState#playedFrom] for "if played from the graveyard"): it enters the
    /// board (Spying when it lands on the other side), `CardPlayed` is emitted, and its Deploy is
    /// queued in `out`. An `Ambush` card lies face down instead (`FacedDown` before the play, no
    /// Deploy); next to an artifact its Spring runs at once (ADR 0111).
    public void placePlayed(GameState state, int player, int id, int side, Row row, int index, Zone from,
                            List<Effect> out, List<Event> events) {
        boolean ambush = script(state, id).map(CardScript::ambush).orElse(false);
        if (ambush) {
            events.add(new FacedDown(id));
        }
        state.moveCard(id, side, row.zone(), index);
        enterBoard(state, id);
        state.setFaceDown(id, ambush);
        state.setPlayedFrom(id, from);
        state.recordPlay(player, state.def(id).id());
        events.add(new CardPlayed(player, id, state.def(id).id(), row, index));
        if (ambush) {
            if (!state.hasStatus(id, Status.LOCK) && nextToArtifact(state, id)) {
                out.add(new Fire(id, Trigger.ORDER, player, row.zone()));
            }
            return;
        }
        if (side != player) {
            state.addStatus(id, Status.SPYING);
            events.add(new StatusChanged(id, Status.SPYING, true));
        }
        if (state.hasStatus(id, Status.LOCK)) {
            return;
        }
        if (has(state, id, Trigger.DEPLOY)) {
            out.add(new Fire(id, Trigger.DEPLOY, player, row.zone()));
        }
        fireInfusions(id, state.infusions(id), Trigger.DEPLOY, player, row.zone(), out);
    }

    /// The side a unit is played onto: the opponent's for a Disloyal card, else the player's own.
    public int targetSide(GameState state, int player, int id) {
        return script(state, id).map(s -> s.disloyal()).orElse(false) ? GameState.opponent(player) : player;
    }

    /// Queues the end of `player`'s turn: first every Timer of their board ([TurnEndTimers], patch
    /// 10.5), then, once the Timers have resolved, the `TURN_ENDED` reactions and the turn-end effects
    /// of the units on their board then, in board order, and of their leader ability ([TurnEndUnits]).
    public void queueTurnEnd(GameState state, int player, List<Effect> out) {
        out.add(new TurnEndTimers(-1, player));
        out.add(new TurnEndUnits(-1, player));
    }

    /// Counts down the Timers of `player`'s board units that are not Locked, in board order; those
    /// reaching 0 trigger.
    private void turnEndTimers(GameState state, int player, List<Effect> produced) {
        for (var row : Row.values()) {
            for (int id : state.cards(player, row.zone())) {
                if (state.timer(id) > 0 && !state.hasStatus(id, Status.LOCK)) {
                    state.setTimer(id, state.timer(id) - 1);
                    if (state.timer(id) == 0) {
                        produced.add(new Fire(id, Trigger.TIMER, player, row.zone()));
                    }
                }
            }
        }
    }

    /// The `TURN_ENDED` reactions, the units' turn ends, then the leader ability's (a blessing, ADR 0020).
    private void turnEndUnits(GameState state, int player, List<Effect> produced) {
        reactions(state, List.of(new TurnEnding(player)), produced);
        for (var row : Row.values()) {
            for (int id : state.cards(player, row.zone())) {
                produced.add(new TurnEnd(id));
            }
        }
        int leader = state.leaderInstance(player);
        if (has(state, leader, Trigger.TURN_END)) {
            produced.add(new Fire(leader, Trigger.TURN_END, player, Zone.COMMAND));
        }
        fireInfusions(leader, state.infusions(leader), Trigger.TURN_END, player, Zone.COMMAND, produced);
    }

    /// Queues the Order abilities of `id`'s infusions: "after using your leader ability, …" runs
    /// once the Order itself resolved (ADR 0020).
    public void queueInfusedOrder(GameState state, int id, int side, Zone zone, List<Effect> out) {
        fireInfusions(id, state.infusions(id), Trigger.ORDER, side, zone, out);
    }

    /// Hands the answer of a pending choice to the script that asked; for a multi-pick question
    /// the next pick is queued after the answer's effects. Declining an optional question ends it.
    /// A Create's callback sees the offers (`ctx.offers()`). The engine's placement question plays
    /// the unit onto the chosen row instead.
    public void answer(GameState state, PendingChoice choice, int selection, List<Effect> produced, List<Event> events) {
        if (choice.placement()) {
            int id = choice.source();
            int side = targetSide(state, choice.player(), id);
            var row = Row.values()[selection];
            placePlayed(state, choice.player(), id, side, row, state.zoneSize(side, row.zone()), choice.zone(), produced,
                    events);
            return;
        }
        var offers = choice.kind() == ChoiceKind.CARD ? choice.options() : List.<Integer>of();
        var ctx = new EffectContext(scripts, state, choice.source(), choice.player(), choice.zone(), produced, choice.memo(),
                offers);
        if (choice.kind() == ChoiceKind.CARD) {
            requireCreation(state, choice.source(), choice.step()).chosen().accept(ctx, selection);
            return;
        }
        if (choice.kind() == ChoiceKind.TARGET && selection == PendingChoice.DECLINE) {
            return;
        }
        requireChoice(state, choice.source(), choice.step()).chosen().accept(ctx, selection);
        if (choice.remaining() > 1) {
            var picked = new ArrayList<>(choice.picked());
            picked.add(selection);
            produced.add(new Choose(choice.source(), choice.step(), choice.player(), choice.zone(),
                    choice.remaining() - 1, picked, choice.memo(), choice.options().contains(PendingChoice.DECLINE)));
        }
    }

    // ---------------------------------------------------------------- shared primitives

    /// Gives a card that just arrived on a row its board data: the script's statuses and the ones
    /// it was given off the board, its order charges (with the ones banked off the board), and the
    /// turn it entered (for Zeal). A card whose power is its armor takes its armor as power.
    public void enterBoard(GameState state, int id) {
        state.clearBoardData(id);
        state.setEnteredTurn(id, state.turn());
        script(state, id).ifPresent(script -> {
            state.setStatuses(id, script.statuses());
            script.order().ifPresent(order -> {
                int charges = order.spec().charges();
                state.setCharges(id, charges < 0 ? charges : charges + state.bankedCharges(id));
            });
            script.timer().ifPresent(timer -> state.setTimer(id, timer.turns()));
            if (script.powerIsArmor()) {
                state.setPower(id, state.armor(id));
            }
        });
        state.setBankedCharges(id, 0);
        state.setStatuses(id, state.statuses(id) | state.pendingStatuses(id));
        state.setPendingStatuses(id, 0);
        if (state.doomedOffBoard(id)) {
            state.addStatus(id, Status.DOOMED);
        }
    }

    /// Whether the card is banished instead of going to the graveyard: Doomed on the board, Doomed
    /// off the board (Echo), or a special whose script makes it Doomed.
    public boolean doomed(GameState state, int id) {
        return state.hasStatus(id, Status.DOOMED) || state.doomedOffBoard(id)
                || (!state.zoneOf(id).isRow() && script(state, id).map(s -> Status.DOOMED.in(s.statuses())).orElse(false));
    }

    /// Queues the start of `player`'s turn: the row effects on their melee and ranged rows, then the
    /// "at the start of your turn" abilities of their board cards (board order, not Locked).
    public void queueTurnStart(GameState state, int player, List<Effect> out) {
        for (var row : Row.values()) {
            if (state.rowEffect(player, row).isPresent()) {
                out.add(new RowEffectTick(-1, player, row));
            }
        }
        for (var row : Row.values()) {
            var zone = row.zone();
            for (int index = 0, size = state.zoneSize(player, zone); index < size; index++) {
                int id = state.cardAt(player, zone, index);
                if (has(state, id, Trigger.TURN_START) && !state.hasStatus(id, Status.LOCK)) {
                    out.add(new Fire(id, Trigger.TURN_START, player, zone));
                }
            }
        }
    }

    /// Queues the "at the start of the round" abilities of every card that has one, wherever it is:
    /// `starter`'s cards first, each side in instance order. Banished cards and leaders don't count.
    public void queueRoundStart(GameState state, int starter, List<Effect> out) {
        for (int side : new int[]{starter, GameState.opponent(starter)}) {
            for (int id = 0; id < state.instanceCount(); id++) {
                var zone = state.zoneOf(id);
                if (state.sideOf(id) == side && zone != Zone.BANISHED && zone != Zone.COMMAND
                        && has(state, id, Trigger.ROUND_START)) {
                    out.add(new Fire(id, Trigger.ROUND_START, side, zone));
                }
            }
        }
    }

    /// Queues the "at the end of the round" abilities of the board cards that are not Locked (Locked
    /// ones too with rule variant `LOCKED_ROUND_END`, ADR 0036), before the board is cleared:
    /// `starter`'s side first, each in board order.
    public void queueRoundEnd(GameState state, int starter, List<Effect> out) {
        boolean locked = state.rules().has(RuleVariant.LOCKED_ROUND_END);
        for (int side : new int[]{starter, GameState.opponent(starter)}) {
            for (int id : Board.cards(state, side)) {
                if ((locked || !state.hasStatus(id, Status.LOCK)) && has(state, id, Trigger.ROUND_END)) {
                    out.add(new Fire(id, Trigger.ROUND_END, side, state.zoneOf(id)));
                }
            }
        }
    }

    /// Queues the start placements of the starting decks' cards, player 0 first, in instance order.
    public void queueStartPlacement(GameState state, List<Effect> out) {
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.fromStartingDeck(id) && has(state, id, Trigger.START_PLACEMENT)) {
                out.add(new Fire(id, Trigger.START_PLACEMENT, state.owner(id), state.zoneOf(id)));
            }
        }
    }

    /// Queues the "at the start of the game" abilities of the starting decks' cards, player 0 first,
    /// then those of the leader abilities ("All Dwarves in your starting deck get 1 Armor"), from the
    /// command zone.
    public void queueGameStart(GameState state, List<Effect> out) {
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.fromStartingDeck(id) && has(state, id, Trigger.GAME_START)) {
                out.add(new Fire(id, Trigger.GAME_START, state.owner(id), state.zoneOf(id)));
            }
        }
        for (int player = 0; player < GameState.PLAYERS; player++) {
            int leader = state.leaderInstance(player);
            if (has(state, leader, Trigger.GAME_START)) {
                out.add(new Fire(leader, Trigger.GAME_START, player, Zone.COMMAND));
            }
        }
    }

    /// Ends every row effect (round end).
    public static void clearRowEffects(GameState state, List<Event> events) {
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                var effect = state.rowEffect(side, row);
                if (effect.isPresent()) {
                    state.setRowEffect(side, row, Optional.empty(), 0);
                    events.add(new RowEffectEnded(side, row, effect.get()));
                }
            }
        }
    }

    /// Moves a board card to the end of its owner's `to` zone (graveyard or banished), resets
    /// power and armor to the base values and clears its board data.
    public void leaveBoard(GameState state, int id, Zone to, List<Event> events) {
        int fromSide = state.sideOf(id);
        var from = state.zoneOf(id);
        int owner = state.owner(id);
        int index = state.zoneSize(owner, to);
        state.moveCard(id, owner, to, index);
        events.add(new CardMoved(id, fromSide, from, owner, to, index));
        resetStats(state, id, events);
        state.clearBoardData(id);
        state.clearInfusion(id);
    }

    /// "Doomed: when the card leaves the battlefield, it is Banished" (patch 10.8, Replay; ADR 0035): a
    /// Doomed board card an effect sends to a hand, a deck or a graveyard is banished instead. Returns
    /// whether it was.
    private boolean banishedIfDoomed(GameState state, int target, List<Event> events) {
        if (!state.zoneOf(target).isRow() || !doomed(state, target)) {
            return false;
        }
        leaveBoard(state, target, Zone.BANISHED, events);
        return true;
    }

    /// Destroys a board unit with nobody to credit (no Deathblow); see
    /// [#destroy(GameState, int, int, int, List, List)].
    private void destroy(GameState state, int id, List<Effect> produced, List<Event> events) {
        destroy(state, id, -1, 0, produced, events);
    }

    /// Destroys a board unit: it goes to the graveyard, or is banished when Doomed. Its Deathwish
    /// is queued unless it was Locked (a Doomed unit's Deathwish runs too: Harald's Pal, the
    /// Skellige base set); then `killer`'s Deathblow, if it has one (`killer` = `-1` for none).
    ///
    /// @param excess damage beyond what destroyed the unit, for the Deathblow
    private void destroy(GameState state, int id, int killer, int excess, List<Effect> produced, List<Event> events) {
        int fromSide = state.sideOf(id);
        var fromZone = state.zoneOf(id);
        var row = Board.row(state, fromSide, fromZone.row().orElseThrow());
        int index = row.indexOf(id);
        int left = Board.leftAt(row, index);
        int right = Board.rightAt(row, index);
        destroyed(state, id, produced, events);
        boolean credited = killer >= 0 && killer < state.instanceCount();
        if (credited && script(state, killer).map(s -> s.deathblow().isPresent()).orElse(false)) {
            produced.add(new Deathblow(killer, id, fromSide, fromZone, left, right, excess));
        }
    }

    private void destroyed(GameState state, int id, List<Effect> produced, List<Event> events) {
        int side = state.sideOf(id);
        var zone = state.zoneOf(id);
        boolean locked = state.hasStatus(id, Status.LOCK);
        boolean doomed = doomed(state, id);
        int infused = state.infusions(id);
        var row = Board.row(state, side, zone.row().orElseThrow());
        int index = row.indexOf(id);
        int left = Board.leftAt(row, index);
        // A card that is not a unit (index -1 among the row's units) gets the row's first unit as its right
        // neighbour here, unlike the Deathblow's neighbours in `destroy`.
        int right = index >= 0 ? Board.rightAt(row, index) : row.isEmpty() ? -1 : row.getFirst();
        events.add(new CardDestroyed(id, side, zone));
        leaveBoard(state, id, doomed ? Zone.BANISHED : Zone.GRAVEYARD, events);
        if (!locked && has(state, id, Trigger.DEATHWISH)) {
            produced.add(new Fire(id, Trigger.DEATHWISH, side, zone, Fire.neighbours(left, right)));
        }
        if (!locked) {
            fireInfusions(id, infused, Trigger.DEATHWISH, side, zone, produced);
        }
    }

    /// Draws the top card of the deck to the end of the hand. If the hand is full or the deck is
    /// empty nothing moves; a [DrawSkipped] event is emitted and its reason returned.
    public static Optional<DrawSkipped.Reason> draw(GameState state, int player, List<Event> events) {
        DrawSkipped.Reason skipped = null;
        int deckSize = state.zoneSize(player, Zone.DECK);
        if (state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            skipped = DrawSkipped.Reason.HAND_FULL;
        } else if (deckSize == 0) {
            skipped = DrawSkipped.Reason.DECK_EMPTY;
        }
        if (skipped != null) {
            events.add(new DrawSkipped(player, skipped));
            return Optional.of(skipped);
        }
        int id = state.cardAt(player, Zone.DECK, deckSize - 1);
        state.moveCard(id, player, Zone.HAND);
        events.add(new CardDrawn(player, id, state.def(id).id()));
        return Optional.empty();
    }

    /// Power and armor back to the definition's values.
    public static void resetStats(GameState state, int id, List<Event> events) {
        var def = state.def(id);
        int base = state.basePower(id);
        if (state.power(id) != base) {
            events.add(new PowerChanged(id, state.power(id), base, PowerChangeCause.RESET));
            state.setPower(id, base);
        }
        if (state.armor(id) != def.armor()) {
            events.add(new ArmorChanged(id, state.armor(id), def.armor(), PowerChangeCause.RESET));
            state.setArmor(id, def.armor());
        }
    }

    // ---------------------------------------------------------------- effects

    private void fire(GameState state, int source, Trigger trigger, int side, Zone zone, int memo,
                      List<Effect> produced, List<Event> events) {
        var ability = script(state, source).flatMap(s -> s.ability(trigger));
        if (ability.isEmpty()) {
            return;
        }
        events.add(new AbilityTriggered(source, trigger));
        ability.get().run(new EffectContext(scripts, state, source, side, zone, produced, memo));
    }

    private void choose(GameState state, int source, int step, int side, Zone zone, int remaining,
                        List<Integer> picked, int memo, boolean optional, int turnPlayer, List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var choice = script(state, source).map(s -> s.choices().get(step));
        if (choice.isEmpty() || choice.get() == null) {
            return;
        }
        var options = choice.get().targets()
                .list(new EffectContext(scripts, state, source, side, zone, scratch, memo))
                .stream().filter(option -> !picked.contains(option) && !immune(state, option) && !defended(state, option, side))
                .toList();
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing targets");
        }
        if (options.isEmpty()) {
            return;
        }
        if (optional) {
            options = new ArrayList<>(options);
            options.add(PendingChoice.DECLINE);
        }
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, remaining, picked,
                ChoiceKind.TARGET, memo));
        state.setActivePlayer(side);
        events.add(new ChoiceRequested(side, source, options));
    }

    /// A script's yes/no question: the options its choice lists (1 = yes, 0 = no).
    private void ask(GameState state, int source, int step, int side, Zone zone, int turnPlayer, List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var question = script(state, source).map(s -> s.choices().get(step));
        if (question.isEmpty() || question.get() == null) {
            return;
        }
        var options = question.get().targets()
                .list(new EffectContext(scripts, state, source, side, zone, scratch, PendingChoice.NO_MEMO));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing answers");
        }
        if (options.isEmpty()) {
            return;
        }
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, 1, List.of(),
                ChoiceKind.OPTION));
        state.setActivePlayer(side);
        events.add(new OptionRequested(side, source, options));
    }

    private void chooseRow(GameState state, int source, int step, int side, Zone zone, int turnPlayer,
                           List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var question = script(state, source).map(s -> s.choices().get(step));
        if (question.isEmpty() || question.get() == null) {
            return;
        }
        var options = question.get().targets().list(new EffectContext(scripts, state, source, side, zone, scratch, PendingChoice.NO_MEMO));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing rows");
        }
        if (options.isEmpty()) {
            return;
        }
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, 1, List.of(),
                ChoiceKind.ROW));
        state.setActivePlayer(side);
        events.add(new RowChoiceRequested(side, source, options));
    }

    /// Draws up to `offers` distinct candidates with the match PRNG and asks `side` to pick one.
    private void create(GameState state, int source, int step, int side, Zone zone, int offers, int turnPlayer,
                        List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var ctx = new EffectContext(scripts, state, source, side, zone, scratch, PendingChoice.NO_MEMO);
        var creation = script(state, source).map(s -> s.creations().get(step));
        if (creation.isEmpty() || creation.get() == null) {
            return;
        }
        var ids = new ArrayList<>(new LinkedHashSet<>(creation.get().candidates()
                .list(ctx, catalog).stream().map(def -> def.id()).toList()));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing candidates");
        }
        if (ids.isEmpty()) {
            return;
        }
        int count = Math.min(offers, ids.size());
        for (int i = 0; i < count && count < ids.size(); i++) {
            int j = i + state.rng().nextInt(ids.size() - i);
            ids.set(j, ids.set(i, ids.get(j)));
        }
        var options = List.copyOf(ids.subList(0, count));
        state.setPendingChoice(new PendingChoice(side, options, source, step, zone, turnPlayer, 1, List.of(),
                ChoiceKind.CARD));
        state.setActivePlayer(side);
        events.add(new CreateRequested(side, source, options));
    }

    /// A Locked board card's cooldown can't be reduced (patch 10.8, Stockpile; ADR 0035).
    private static void changeCooldown(GameState state, int target, int delta, List<Event> events) {
        if (!hasOrderData(state, target) || (delta < 0 && state.hasStatus(target, Status.LOCK))) {
            return;
        }
        int before = state.cooldown(target);
        int after = Math.max(0, before + delta);
        if (after != before) {
            state.setCooldown(target, after);
            events.add(new CooldownChanged(target, before, after));
        }
    }

    private void createInto(GameState state, int cardId, int player, Zone zone, DeckPosition at, List<Event> events) {
        if (zone == Zone.HAND && state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            return;
        }
        int deckSize = state.zoneSize(player, Zone.DECK);
        int position = zone != Zone.DECK ? -1 : switch (at) {
            case RANDOM -> state.rng().nextInt(deckSize + 1);
            case TOP -> deckSize;
            case BOTTOM -> 0;
        };
        int id = state.addInstance(definition(state, cardId), player, zone);
        if (position >= 0) {
            state.moveCard(id, player, Zone.DECK, position);
        }
        events.add(new CardCreated(id, cardId, player, zone));
    }

    /// The instance becomes a base copy of `cardId`; on the board it enters anew where it stands. A
    /// leader ability is replaced and comes with the new ability's charges (ADR 0020); a graveyard
    /// card transforms too (ADR 0021); a banished card and an unused stratagem stay as they are.
    private void transform(GameState state, int target, int cardId, List<Event> events) {
        var zone = state.zoneOf(target);
        boolean leader = isLeader(state, target);
        if (zone == Zone.BANISHED || (zone == Zone.COMMAND && !leader)) {
            return;
        }
        int before = state.def(target).id();
        if (state.faceDown(target)) {
            // a face-down card shows itself before it changes (ADR 0111); no Ambush triggers
            state.setFaceDown(target, false);
            events.add(new CardFlipped(target, before));
        }
        state.setDef(target, definition(state, cardId));
        state.setCounter(target, 0);
        state.clearInfusion(target);
        events.add(new CardTransformed(target, before, cardId));
        resetStats(state, target, events);
        if (zone.isRow() || leader) {
            enterBoard(state, target);
        }
    }

    private static void changeCounter(GameState state, int target, int delta, List<Event> events) {
        int before = state.counter(target);
        int after = Math.max(0, before + delta);
        if (after != before) {
            state.setCounter(target, after);
            events.add(new CounterChanged(target, before, after));
        }
    }

    /// The Order of a board card or a leader ability gets its charges back and its cooldown ends.
    private void resetOrder(GameState state, int target, List<Event> events) {
        var order = script(state, target).flatMap(CardScript::order);
        if (!hasOrderData(state, target) || order.isEmpty()) {
            return;
        }
        int charges = state.charges(target);
        int full = order.get().spec().charges();
        if (charges != full) {
            state.setCharges(target, full);
            events.add(new ChargesChanged(target, charges, full));
        }
        changeCooldown(state, target, -state.cooldown(target), events);
    }

    /// One candidate of the creation, drawn with the match PRNG, goes straight to its callback.
    private void createRandom(GameState state, int source, int step, int side, Zone zone, int memo,
                              List<Effect> produced, List<Event> events) {
        var scratch = new ArrayList<Effect>();
        var found = script(state, source).map(s -> s.creations().get(step));
        if (found.isEmpty() || found.get() == null) {
            return;
        }
        var creation = found.get();
        var ids = new ArrayList<>(new LinkedHashSet<>(creation.candidates()
                .list(new EffectContext(scripts, state, source, side, zone, scratch, memo), catalog).stream()
                .map(CardDef::id).toList()));
        if (!scratch.isEmpty()) {
            throw new IllegalStateException("card " + state.def(source).id() + " queued effects while listing candidates");
        }
        if (ids.isEmpty()) {
            return;
        }
        int cardId = ids.get(state.rng().nextInt(ids.size()));
        creation.chosen().accept(new EffectContext(scripts, state, source, side, zone, produced, memo), cardId);
    }

    /// A card on the board, in a hand or a deck gains an infused ability; not a Veiled board unit.
    private static void infuse(GameState state, int target, int infusion, List<Event> events) {
        if (!infusable(state, target) || (state.infusions(target) & (1 << infusion)) != 0) {
            return;
        }
        state.setInfusions(target, state.infusions(target) | 1 << infusion);
        events.add(new Infused(target, infusion));
    }

    private static void addCategory(GameState state, int target, String category, List<Event> events) {
        if (!infusable(state, target) || state.hasCategory(target, category)) {
            return;
        }
        state.addCategory(target, category);
        events.add(new CategoryAdded(target, category));
    }

    private static boolean infusable(GameState state, int target) {
        var zone = state.zoneOf(target);
        return (zone.isRow() && !veiled(state, target)) || zone == Zone.HAND || zone == Zone.DECK
                || isLeader(state, target);
    }

    /// Runs an infused ability, unless it fires for a Locked board card (a Deathwish runs off the board).
    private void fireInfusion(GameState state, int source, int infusion, Trigger trigger, int side, Zone zone,
                              List<Effect> produced, List<Event> events) {
        var script = infusions[infusion];
        if (script == null || (onBoard(state, source) && state.hasStatus(source, Status.LOCK))) {
            return;
        }
        var ability = script.ability(trigger);
        if (ability.isEmpty()) {
            return;
        }
        events.add(new AbilityTriggered(source, trigger));
        ability.get().run(new EffectContext(scripts, state, source, side, zone, produced, PendingChoice.NO_MEMO));
    }

    private void reactInfusion(GameState state, int source, int infusion, Zone zone, Reaction reaction, int player,
                               int subject, int amount, List<Effect> produced) {
        var script = infusions[infusion];
        if (script == null || state.zoneOf(source) != zone || (state.infusions(source) & (1 << infusion)) == 0
                || (zone.isRow() && state.hasStatus(source, Status.LOCK))) {
            return;
        }
        var ability = script.reaction(zone, reaction);
        if (ability.isEmpty()) {
            return;
        }
        ability.get().react(new EffectContext(scripts, state, source, state.sideOf(source), zone, produced, PendingChoice.NO_MEMO), player, subject, amount);
    }

    private void playCreated(GameState state, int source, int cardId, int player, int power, int statuses,
                             int turnPlayer, List<Effect> produced, List<Event> events) {
        int id = state.addInstance(definition(state, cardId), player, Zone.BANISHED);
        if (power >= 0) {
            state.setPower(id, power);
        }
        events.add(new CardCreated(id, cardId, player, Zone.BANISHED));
        // a special resolves in its play: it is Doomed before, so it is banished, not buried (ADR 0114)
        boolean doomedSpecial = state.def(id).type() == CardType.SPECIAL && Status.DOOMED.in(statuses);
        if (doomedSpecial) {
            state.setDoomedOffBoard(id, true);
            events.add(new MarkedDoomed(id));
        }
        playOutsideHand(state, id, player, turnPlayer, produced, events);
        for (var status : Status.values()) {
            if (status.in(statuses) && !(doomedSpecial && status == Status.DOOMED)) {
                produced.add(new GiveStatus(source, id, status));
            }
        }
    }

    /// The catalog's definition of `cardId`, else the one of a card already in the match (a copy of
    /// a deck card that the catalog doesn't know, e.g. in tests).
    private CardDef definition(GameState state, int cardId) {
        var known = catalog.find(cardId);
        if (known.isPresent()) {
            return known.get();
        }
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.def(id).id() == cardId) {
                return state.def(id);
            }
        }
        return catalog.require(cardId);
    }

    private Creation requireCreation(GameState state, int source, int step) {
        var creation = script(state, source).map(s -> s.creations().get(step));
        return creation.orElseThrow(() -> new IllegalStateException(
                "card " + state.def(source).id() + " has no creation step " + step));
    }

    private Choice requireChoice(GameState state, int source, int step) {
        var choice = script(state, source).map(s -> s.choices().get(step));
        return choice.orElseThrow(() -> new IllegalStateException(
                "card " + state.def(source).id() + " has no choice step " + step));
    }

    /// Damage from `source`: a Shield blocks it whole, armor absorbs first (unless `ignoreArmor`),
    /// then power. Taking the last armor of a unit that survives fires its Exposed; reaching 0
    /// power destroys it, credited to `source` (`-1` = nobody) for Deathblow.
    private void damage(GameState state, int source, int target, int amount, boolean ignoreArmor,
                        List<Effect> produced, List<Event> events) {
        if (amount <= 0 || !onBoard(state, target)) {
            return;
        }
        if (state.hasStatus(target, Status.SHIELD)) {
            state.removeStatus(target, Status.SHIELD);
            events.add(new StatusChanged(target, Status.SHIELD, false));
            return;
        }
        int remaining = amount;
        int armor = state.armor(target);
        int side = state.sideOf(target);
        int dealt = 0;
        boolean exposed = false;
        if (!ignoreArmor && armor > 0) {
            int absorbed = Math.min(armor, remaining);
            state.setArmor(target, armor - absorbed);
            state.addDamageThisTurn(side, absorbed);
            events.add(new ArmorChanged(target, armor, armor - absorbed, PowerChangeCause.DAMAGE));
            remaining -= absorbed;
            dealt += absorbed;
            exposed = armor == absorbed;
        }
        if (remaining > 0 && bleedsInstead(state, target, source)) {
            changeVitality(state, target, -remaining, events);
            remaining = 0;
        }
        if (remaining > 0 && !fixed(state, target, source)) {
            int power = state.power(target);
            int after = Math.max(0, power - remaining);
            state.setPower(target, after);
            state.addDamageThisTurn(side, power - after);
            dealt += power - after;
            events.add(new PowerChanged(target, power, after, PowerChangeCause.DAMAGE, source));
            if (after == 0) {
                int excess = remaining - power;
                destroy(state, target, source, excess, produced, events);
                if (excess > 0) {
                    listen(state, Reaction.EXCESS_DAMAGE, side, target, excess, produced);
                }
                damagedByCard(state, source, target, side, dealt, produced);
                return;
            }
        }
        damagedByCard(state, source, target, side, dealt, produced);
        if (followArmor(state, target, produced, events)) {
            return;
        }
        if (exposed && !state.hasStatus(target, Status.LOCK)
                && has(state, target, Trigger.EXPOSED)) {
            produced.add(new Fire(target, Trigger.EXPOSED, state.sideOf(target), state.zoneOf(target)));
        }
    }

    /// Queues the `DAMAGED_BY_CARD` reactions to `dealt` damage a card's ability did to `target` (on `side`); none
    /// for damage from nobody or none dealt.
    private void damagedByCard(GameState state, int source, int target, int side, int dealt, List<Effect> produced) {
        if (dealt > 0 && source >= 0 && source < state.instanceCount()) {
            listen(state, Reaction.DAMAGED_BY_CARD, side, target, Damage.packed(source, dealt), produced);
        }
    }

    /// Boosts a card on the board, in a hand or in a deck; `source` (`-1` = none) is the instance whose
    /// ability gave the boost ("a boost from other abilities"). Board boosts count for the turn.
    private void boost(GameState state, int source, int target, int amount, List<Effect> produced, List<Event> events) {
        if (amount <= 0 || !inPlayOrHand(state, target) || fixed(state, target, source)
                || boostBlocked(state, target)) {
            return;
        }
        int power = state.power(target);
        state.setPower(target, power + amount);
        if (onBoard(state, target)) {
            state.addBoostThisTurn(state.sideOf(target), amount);
        }
        events.add(new PowerChanged(target, power, power + amount, PowerChangeCause.BOOST, source));
        followArmor(state, target, produced, events);
    }

    /// Whether `target`'s power can't be changed by `source`'s ability: "cannot be changed by other
    /// abilities" (ADR 0034). Abilities of nobody (`-1`: Bleeding, row effects) are other abilities.
    private boolean fixed(GameState state, int target, int source) {
        if (source == target) {
            return false;
        }
        var script = scriptOrNull(state, target);
        return script != null && script.fixedPower();
    }

    /// Whether a board card that is not Locked keeps the board unit `target` from being boosted ("Units on
    /// this row and the opposite row can't be boosted", Dire Bear).
    private boolean boostBlocked(GameState state, int target) {
        if (!scripts.blocksBoosts() || !onBoard(state, target)) {
            return false;
        }
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                var zone = row.zone();
                for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
                    int id = state.cardAt(side, zone, index);
                    var script = scriptOrNull(state, id);
                    if (script != null && script.boostBlock().isPresent() && !state.hasStatus(id, Status.LOCK)
                            && script.boostBlock().get().blocks(state, id, target)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /// Whether damage from `source` to `target`'s power becomes Bleeding instead (Sigvald, ADR 0112): the
    /// target's card says so, it is not Locked, and the damage comes from another card's ability, not from
    /// nobody (`-1`: Bleeding, row effects).
    private boolean bleedsInstead(GameState state, int target, int source) {
        if (source < 0 || source == target || state.hasStatus(target, Status.LOCK)) {
            return false;
        }
        var script = scriptOrNull(state, target);
        return script != null && script.bleedsInstead();
    }

    /// "This unit's power is always equal to its Armor": a board unit with that script takes its armor
    /// as power (`SET`), and is destroyed at 0. Returns whether it was destroyed.
    private boolean followArmor(GameState state, int id, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, id)) {
            return false;
        }
        var script = scriptOrNull(state, id);
        if (script == null || !script.powerIsArmor() || state.power(id) == state.armor(id)) {
            return false;
        }
        int power = state.power(id);
        state.setPower(id, state.armor(id));
        events.add(new PowerChanged(id, power, state.armor(id), PowerChangeCause.SET));
        if (state.armor(id) == 0) {
            destroy(state, id, produced, events);
            return true;
        }
        return false;
    }

    /// Armor on a board unit, or on a card in a hand or deck ("Boost a unit in your hand by 3 and
    /// give it 2 Armor"), which keeps it when played.
    private void gainArmor(GameState state, int target, int amount, List<Effect> produced, List<Event> events) {
        if (amount <= 0 || !inPlayOrHand(state, target)) {
            return;
        }
        int armor = state.armor(target);
        state.setArmor(target, armor + amount);
        events.add(new ArmorChanged(target, armor, armor + amount, PowerChangeCause.BOOST));
        followArmor(state, target, produced, events);
    }

    private void setPower(GameState state, int source, int target, int value, List<Effect> produced,
                          List<Event> events) {
        if (!inPlayOrHand(state, target) || fixed(state, target, source)) {
            return;
        }
        int power = state.power(target);
        int after = Math.max(0, value);
        if (after != power) {
            state.setPower(target, after);
            events.add(new PowerChanged(target, power, after, PowerChangeCause.SET));
        }
        if (after == 0 && onBoard(state, target)) {
            destroy(state, target, produced, events);
            return;
        }
        followArmor(state, target, produced, events);
    }

    /// "Increase own base power by `amount`": the base and the current power move together, wherever
    /// the card is but banished (the base never below 0); a board unit at 0 power is destroyed.
    private void changeBasePower(GameState state, int source, int target, int amount, List<Effect> produced,
                                 List<Event> events) {
        var zone = state.zoneOf(target);
        if (zone == Zone.BANISHED || zone == Zone.COMMAND || amount == 0 || fixed(state, target, source)) {
            return;
        }
        int base = state.basePower(target);
        int newBase = Math.max(0, base + amount);
        if (newBase == base) {
            return;
        }
        state.setBasePower(target, newBase);
        int power = state.power(target);
        int after = Math.max(0, power + newBase - base);
        if (after != power) {
            state.setPower(target, after);
            events.add(new PowerChanged(target, power, after, PowerChangeCause.SET, source));
        }
        if (after == 0 && onBoard(state, target)) {
            destroy(state, target, produced, events);
            return;
        }
        followArmor(state, target, produced, events);
    }

    private static void move(GameState state, int target, Row row, List<Event> events) {
        if (!onBoard(state, target) || state.zoneOf(target) == row.zone()) {
            return;
        }
        int side = state.sideOf(target);
        int index = state.zoneSize(side, row.zone());
        if (index >= state.rules().rowLimit()) {
            return;
        }
        var from = state.zoneOf(target);
        state.moveCard(target, side, row.zone(), index);
        events.add(new CardMoved(target, side, from, side, row.zone(), index));
    }

    /// Gives a status unless the unit is Veiled. A second Poison destroys the unit (credited to
    /// nobody, docs/rules.md).
    private void giveStatus(GameState state, int source, int target, Status status, List<Effect> produced,
                            List<Event> events) {
        if (status == Status.DOOMED && !onBoard(state, target)) {
            var zone = state.zoneOf(target);
            if (zone != Zone.BANISHED && zone != Zone.COMMAND && !state.doomedOffBoard(target)) {
                state.setDoomedOffBoard(target, true);
                events.add(new MarkedDoomed(target));
            }
            return;
        }
        var zone = state.zoneOf(target);
        if (zone == Zone.HAND || zone == Zone.DECK) {
            if (!status.in(state.pendingStatuses(target))) {
                state.setPendingStatuses(target, state.pendingStatuses(target) | status.bit());
                events.add(new PendingStatusChanged(target, status, true));
                recordSpying(state, source, target, status);
            }
            return;
        }
        if (!onBoard(state, target) || (veiled(state, target) && status != Status.VEIL)) {
            return;
        }
        if (!state.hasStatus(target, status)) {
            state.addStatus(target, status);
            events.add(new StatusChanged(target, status, true));
            recordSpying(state, source, target, status);
        } else if (status == Status.POISON) {
            destroy(state, target, produced, events);
        }
    }

    /// "You gave Spying to": the source's controller records the unit (ADR 0034).
    private static void recordSpying(GameState state, int source, int target, Status status) {
        int controller = controller(state, source);
        if (status == Status.SPYING && controller >= 0) {
            state.recordSpying(controller, target);
        }
    }

    /// Who controls an ability of `source`: the side of a board card, else its owner; -1 for nobody.
    private static int controller(GameState state, int source) {
        if (source < 0 || source >= state.instanceCount()) {
            return -1;
        }
        return onBoard(state, source) ? state.sideOf(source) : state.owner(source);
    }

    private static void removeStatus(GameState state, int target, Status status, List<Event> events) {
        var zone = state.zoneOf(target);
        if ((zone == Zone.HAND || zone == Zone.DECK) && status.in(state.pendingStatuses(target))) {
            state.setPendingStatuses(target, state.pendingStatuses(target) & ~status.bit());
            events.add(new PendingStatusChanged(target, status, false));
            return;
        }
        if (onBoard(state, target) && state.hasStatus(target, status)) {
            state.removeStatus(target, status);
            events.add(new StatusChanged(target, status, false));
        }
    }

    private void spawn(GameState state, int source, int cardId, int side, Row row, int index, int power, int statuses,
                       String category, List<Event> events) {
        int size = state.zoneSize(side, row.zone());
        if (size >= state.rules().rowLimit()) {
            return;
        }
        int at = index < 0 || index > size ? size : index;
        int id = state.addInstance(definition(state, cardId), side, row.zone());
        if (at != size) {
            state.moveCard(id, side, row.zone(), at);
        }
        enterBoard(state, id);
        if (power >= 0) {
            state.setPower(id, power);
        }
        events.add(new CardSpawned(id, cardId, side, row, at));
        if (!category.isEmpty()) {
            state.addCategory(id, category);
            events.add(new CategoryAdded(id, category));
        }
        for (var status : Status.values()) {
            if (status.in(statuses) && !state.hasStatus(id, status)) {
                state.addStatus(id, status);
                events.add(new StatusChanged(id, status, true));
                recordSpying(state, source, id, status);
            }
        }
    }

    private static void purify(GameState state, int target, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        for (var status : Status.values()) {
            if (state.hasStatus(target, status)) {
                state.removeStatus(target, status);
                events.add(new StatusChanged(target, status, false));
            }
        }
        if (state.vitality(target) != 0) {
            events.add(new VitalityChanged(target, state.vitality(target), 0));
            state.setVitality(target, 0);
        }
        if (state.infused(target)) {
            state.clearInfusion(target);
            events.add(new InfusionRemoved(target));
        }
    }

    private void heal(GameState state, int source, int target, int amount, List<Effect> produced, List<Event> events) {
        int base = state.basePower(target);
        int power = state.power(target);
        if (onBoard(state, target) && power < base && amount != 0 && !fixed(state, target, source)) {
            int after = amount == Heal.FULL ? base : Math.min(base, power + amount);
            events.add(new PowerChanged(target, power, after, PowerChangeCause.HEAL));
            state.setPower(target, after);
            int healer = source >= 0 && source < state.instanceCount() ? state.sideOf(source) : state.sideOf(target);
            followArmor(state, target, produced, events);
            listen(state, Reaction.HEALED, healer, target, after - power, produced);
        }
    }

    /// "Move to the opposite row": the same row on the other side; statuses stay.
    private static void moveAcross(GameState state, int target, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int from = state.sideOf(target);
        int to = GameState.opponent(from);
        var zone = state.zoneOf(target);
        int index = state.zoneSize(to, zone);
        if (index >= state.rules().rowLimit()) {
            return;
        }
        state.moveCard(target, to, zone, index);
        events.add(new CardMoved(target, from, zone, to, zone, index));
    }

    /// Into `player`'s deck at `at`; the card now belongs to `player`. From the board it is reset like
    /// a shuffle; on top it fires its "when moved to the top of your deck" ability.
    private void moveToDeck(GameState state, int target, int player, DeckPosition at, List<Effect> produced,
                            List<Event> events) {
        var from = state.zoneOf(target);
        if (from == Zone.BANISHED || from == Zone.COMMAND || banishedIfDoomed(state, target, events)) {
            return;
        }
        boolean sameDeck = from == Zone.DECK && state.sideOf(target) == player;
        int size = state.zoneSize(player, Zone.DECK) - (sameDeck ? 1 : 0);
        int index = switch (at) {
            case RANDOM -> state.rng().nextInt(size + 1);
            case TOP -> size;
            case BOTTOM -> 0;
        };
        state.setOwner(target, player);
        state.moveCard(target, player, Zone.DECK, index);
        if (from.isRow()) {
            resetStats(state, target, events);
            state.clearBoardData(target);
            state.clearInfusion(target);
        }
        if (at == DeckPosition.RANDOM) {
            events.add(new ShuffledIntoDeck(target, player));
        } else {
            events.add(new CardPutInDeck(target, player, from, at == DeckPosition.TOP));
        }
        if (at == DeckPosition.TOP && has(state, target, Trigger.TOP_OF_DECK)) {
            produced.add(new Fire(target, Trigger.TOP_OF_DECK, player, Zone.DECK));
        }
    }

    /// Moves a card of a deck or hand `delta` positions (deck: towards the top; hand: to the right),
    /// stopping at the ends.
    private static void moveWithin(GameState state, int target, Zone zone, int delta, List<Event> events) {
        if (state.zoneOf(target) != zone || delta == 0) {
            return;
        }
        int side = state.sideOf(target);
        var cards = state.cards(side, zone);
        int from = 0;
        while (cards[from] != target) {
            from++;
        }
        int to = Math.clamp((long) from + delta, 0, cards.length - 1);
        if (to != from) {
            state.moveCard(target, side, zone, to);
            events.add(new CardMoved(target, side, zone, side, zone, to));
        }
    }

    /// Highest provision cost on top: the deck bottom to top in ascending cost, equal costs in their
    /// current order.
    private static void sortDeck(GameState state, int player, List<Event> events) {
        var sorted = Arrays.stream(state.cards(player, Zone.DECK)).boxed()
                .sorted(Comparator.comparingInt(id -> state.def(id).provision())).toList();
        for (int i = 0; i < sorted.size(); i++) {
            state.moveCard(sorted.get(i), player, Zone.DECK, i);
        }
        events.add(new DeckSorted(player));
    }

    private void loseArmor(GameState state, int target, int amount, List<Effect> produced, List<Event> events) {
        int armor = state.armor(target);
        if (amount <= 0 || armor == 0 || !inPlayOrHand(state, target)) {
            return;
        }
        int after = Math.max(0, armor - amount);
        state.setArmor(target, after);
        events.add(new ArmorChanged(target, armor, after, PowerChangeCause.SET));
        followArmor(state, target, produced, events);
    }

    private static void changeVitality(GameState state, int target, int turns, List<Event> events) {
        if (turns == 0 || !onBoard(state, target) || veiled(state, target)) {
            return;
        }
        int before = state.vitality(target);
        state.setVitality(target, before + turns);
        events.add(new VitalityChanged(target, before, before + turns));
    }

    private void summon(GameState state, int target, int side, Row row, int at, Zone from, List<Effect> produced,
                        List<Event> events) {
        int size = state.zoneSize(side, row.zone());
        if (state.zoneOf(target) != from || size >= state.rules().rowLimit()) {
            return;
        }
        int index = at < 0 || at > size ? size : at;
        int fromSide = state.sideOf(target);
        state.moveCard(target, side, row.zone(), index);
        enterBoard(state, target);
        events.add(new CardSummoned(target, state.def(target).id(), side, row, index));
        if (from == Zone.GRAVEYARD) {
            listen(state, Reaction.GRAVEYARD_CHANGED, fromSide, target, -1, produced);
        }
        if (state.hasStatus(target, Status.LOCK)) {
            return;
        }
        if (has(state, target, Trigger.SUMMONED)) {
            produced.add(new Fire(target, Trigger.SUMMONED, side, row.zone(), from.ordinal()));
        }
        fireInfusions(target, state.infusions(target), Trigger.SUMMONED, side, row.zone(), produced);
    }

    /// Vitality/Bleeding tick, Rupture, Patience, turn-end ability of one unit (see [TurnEnd]). Rupture, like
    /// Bleeding a status and no ability, acts on a Locked unit too: damage from nobody equal to its base power,
    /// then the status goes (if the unit survives). Patience grows
    /// if the unit's Order was not used this turn (the tooltip, ADR 0035), by 1 or by the growth an
    /// ability set for the side this turn (Leticia Charbonneau).
    private void turnEnd(GameState state, int id, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, id)) {
            return;
        }
        int vitality = state.vitality(id);
        if (vitality != 0) {
            int next = vitality > 0 ? vitality - 1 : vitality + 1;
            state.setVitality(id, next);
            events.add(new VitalityChanged(id, vitality, next));
            if (vitality > 0) {
                boost(state, -1, id, 1, produced, events);
            } else {
                damage(state, -1, id, 1, true, produced, events);
                if (!onBoard(state, id)) {
                    return;
                }
            }
        }
        if (state.hasStatus(id, Status.RUPTURE)) {
            damage(state, -1, id, state.basePower(id), false, produced, events);
            if (!onBoard(state, id)) {
                return;
            }
            state.removeStatus(id, Status.RUPTURE);
            events.add(new StatusChanged(id, Status.RUPTURE, false));
        }
        if (state.hasStatus(id, Status.LOCK)) {
            return;
        }
        int side = state.sideOf(id);
        var zone = state.zoneOf(id);
        var script = scriptOrNull(state, id);
        if (script != null && script.patience().isPresent() && !state.orderUsedThisTurn(id)
                && script.patience().get().test(state, id)) {
            int value = state.counter(id);
            int next = value + Math.max(1, state.patienceGrowth(side));
            state.setCounter(id, next);
            events.add(new PatienceTriggered(id, value, next));
        }
        int runs = 1;
        if (script != null && script.flanking() && neighbours(state, id) == 1) {
            if (zone == Zone.MELEE) {
                runs = 2;
            } else {
                gainArmor(state, id, 1, produced, events);
            }
        }
        if (has(state, id, Trigger.TURN_END)) {
            for (int i = 0; i < runs; i++) {
                produced.add(new Fire(id, Trigger.TURN_END, side, zone));
            }
        }
        fireInfusions(id, state.infusions(id), Trigger.TURN_END, side, zone, produced);
    }

    /// Whether a board card has an artifact directly next to it ("a Trap played next to an Artifact").
    private static boolean nextToArtifact(GameState state, int id) {
        int index = state.indexOf(id);
        int side = state.sideOf(id);
        var zone = state.zoneOf(id);
        int size = state.zoneSize(side, zone);
        return (index > 0 && state.def(state.cardAt(side, zone, index - 1)).type() == CardType.ARTIFACT)
                || (index + 1 < size && state.def(state.cardAt(side, zone, index + 1)).type() == CardType.ARTIFACT);
    }

    /// A face-down board card turns face up and runs continuation `step` (its Ambush or Spring); the
    /// `CARD_FLIPPED` reactions follow it (ADR 0111).
    private void flip(GameState state, int source, int step, int side, Zone zone, int memo, List<Effect> produced,
                      List<Event> events) {
        if (!onBoard(state, source) || !state.faceDown(source)) {
            return;
        }
        state.setFaceDown(source, false);
        events.add(new CardFlipped(source, state.def(source).id()));
        produced.add(new Continue(source, step, side, zone, memo));
        listen(state, Reaction.CARD_FLIPPED, state.sideOf(source), source, 0, produced);
    }

    /// Cards (units, artifacts, a stratagem) directly next to a board card: 0, 1 or 2.
    private static int neighbours(GameState state, int id) {
        int index = state.indexOf(id);
        int size = state.zoneSize(state.sideOf(id), state.zoneOf(id));
        return (index > 0 ? 1 : 0) + (index + 1 < size ? 1 : 0);
    }

    private void react(GameState state, int listener, Reaction reaction, int player, int subject, int amount,
                       List<Effect> produced, List<Event> events) {
        if (!onBoard(state, listener) || state.hasStatus(listener, Status.LOCK)) {
            return;
        }
        var ability = script(state, listener).map(s -> s.reactions().get(reaction));
        if (ability.isEmpty() || ability.get() == null) {
            return;
        }
        ability.get().react(new EffectContext(scripts, state, listener, state.sideOf(listener), state.zoneOf(listener), produced, PendingChoice.NO_MEMO),
                player, subject, amount);
    }

    private void playFromDeck(GameState state, int target, int player, int turnPlayer, List<Effect> produced,
                              List<Event> events) {
        if (state.zoneOf(target) == Zone.DECK) {
            playOutsideHand(state, target, player, turnPlayer, produced, events);
        }
    }

    /// Plays a card outside the turn's play (from a deck, a hand or a graveyard, or just created): a special goes to the
    /// graveyard and resolves; a unit asks `player` for a row. Not the turn's card.
    private void playOutsideHand(GameState state, int target, int player, int turnPlayer, List<Effect> produced,
                                 List<Event> events) {
        var from = state.zoneOf(target);
        if (from == Zone.HAND) {
            state.noteHandPlay(player, target);
        }
        switch (state.def(target).type()) {
            case SPECIAL -> {
                var to = doomed(state, target) ? Zone.BANISHED : Zone.GRAVEYARD;
                state.moveCard(target, state.owner(target), to);
                state.recordPlay(player, state.def(target).id());
                events.add(new SpecialPlayed(player, target, state.def(target).id()));
                if (has(state, target, Trigger.DEPLOY)) {
                    produced.add(new Fire(target, Trigger.DEPLOY, player, to));
                }
            }
            case UNIT, ARTIFACT -> {
                if (state.def(target).type() == CardType.ARTIFACT && script(state, target).isEmpty()) {
                    return;
                }
                int side = targetSide(state, player, target);
                var rows = new ArrayList<Row>();
                for (var row : Row.values()) {
                    if (state.zoneSize(side, row.zone()) < state.rules().rowLimit()) {
                        rows.add(row);
                    }
                }
                if (rows.isEmpty()) {
                    return;
                }
                var options = rows.stream().map(Row::ordinal).toList();
                state.setPendingChoice(new PendingChoice(player, options, target, PendingChoice.PLACE_ROW,
                        from, turnPlayer, 1, List.of(), ChoiceKind.ROW));
                state.setActivePlayer(player);
                events.add(new PlacementRequested(player, target, rows));
            }
            case STRATAGEM, LEADER_ABILITY -> {
            }
        }
    }

    /// Banishes a board unit (no Deathwish) or a card in a graveyard, hand or deck.
    private void banish(GameState state, int target, List<Event> events) {
        var zone = state.zoneOf(target);
        if (zone.isRow()) {
            events.add(new CardBanished(target, state.sideOf(target), zone));
            leaveBoard(state, target, Zone.BANISHED, events);
        } else if (zone == Zone.GRAVEYARD || zone == Zone.HAND || zone == Zone.DECK) {
            int side = state.sideOf(target);
            int index = state.zoneSize(side, Zone.BANISHED);
            state.moveCard(target, side, Zone.BANISHED, index);
            events.add(new CardMoved(target, side, zone, side, Zone.BANISHED, index));
        }
    }

    private static void spawnRowEffect(GameState state, int side, Row row, RowEffect effect, int turns,
                                       List<Event> events) {
        state.rowEffect(side, row).ifPresent(old -> events.add(new RowEffectEnded(side, row, old)));
        state.setRowEffect(side, row, Optional.of(effect), turns);
        events.add(new RowEffectSpawned(side, row, effect, turns));
    }

    /// The row effect acts (damage credited to nobody), then loses a turn; at 0 it ends. Dragon's
    /// Dream only acts when it runs out.
    private void rowEffectTick(GameState state, int side, Row row, List<Effect> produced, List<Event> events) {
        var current = state.rowEffect(side, row);
        if (current.isEmpty()) {
            return;
        }
        var effect = current.get();
        int left = state.rowEffectTurns(side, row) - 1;
        events.add(new RowEffectTriggered(side, row, effect, left));
        var units = Board.row(state, side, row);
        int extra = rowEffectBonus(state, effect);
        switch (effect) {
            case FROST -> Board.highestOne(state, units)
                    .ifPresent(id -> produced.add(new RowEffectHit(-1, id, 2 + extra, effect)));
            case FOG -> Board.lowestOne(state, units)
                    .ifPresent(id -> produced.add(new RowEffectHit(-1, id, 2 + extra, effect)));
            case RAIN -> {
                var pool = new ArrayList<>(units);
                for (int i = 0; i < 2 && !pool.isEmpty(); i++) {
                    produced.add(new RowEffectHit(-1, pool.remove(state.rng().nextInt(pool.size())), 1 + extra, effect));
                }
            }
            case STORM -> units.forEach(id -> produced.add(new RowEffectHit(-1, id, 1 + extra, effect)));
            case CATACLYSM -> {
                for (int i = 0; i < 3; i++) {
                    produced.add(new DamageRandom(-1, side, DamageRandom.rowMask(row), 1 + extra));
                }
            }
            case DRAGONS_DREAM -> {
                if (left == 0) {
                    units.forEach(id -> produced.add(new RowEffectHit(-1, id, 3 + extra, effect)));
                }
            }
            case BLOOD_MOON -> {
                if (!units.isEmpty()) {
                    int id = units.get(state.rng().nextInt(units.size()));
                    produced.add(state.vitality(id) < 0 ? new RowEffectHit(-1, id, 2 + extra, effect)
                            : new ChangeVitality(-1, id, -2));
                }
            }
        }
        if (left <= 0) {
            state.setRowEffect(side, row, Optional.empty(), 0);
            events.add(new RowEffectEnded(side, row, effect));
        } else {
            state.setRowEffect(side, row, current, left);
        }
    }

    /// The extra damage per hit of `effect`'s tick: the bonuses of the board cards that are not Locked ("Increase
    /// the damage dealt by Frost by 1", Eredin Bréacc Glas), added up.
    private int rowEffectBonus(GameState state, RowEffect effect) {
        int extra = 0;
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                for (int id : state.cards(side, row.zone())) {
                    var script = scriptOrNull(state, id);
                    if (script != null && script.rowEffectBonus().isPresent() && !state.hasStatus(id, Status.LOCK)) {
                        extra += script.rowEffectBonus().get().extra(state, id, effect);
                    }
                }
            }
        }
        return extra;
    }

    /// A row effect's damage to one unit, from nobody; then `ROW_EFFECT_DAMAGED` with the armor and power it
    /// took (at most the damage).
    private void rowEffectHit(GameState state, int target, int amount, RowEffect effect, List<Effect> produced,
                              List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int side = state.sideOf(target);
        int before = state.power(target) + state.armor(target);
        damage(state, -1, target, amount, false, produced, events);
        int after = onBoard(state, target) ? state.power(target) + state.armor(target) : 0;
        int dealt = Math.min(amount, before - after);
        if (dealt > 0) {
            listen(state, Reaction.ROW_EFFECT_DAMAGED, side, target, RowEffectHit.packed(effect, dealt), produced);
        }
    }

    private void damageRandom(GameState state, int source, int side, int rows, int amount, boolean ignoreArmor,
                              List<Effect> produced, List<Event> events) {
        var units = new ArrayList<Integer>();
        for (var row : Row.values()) {
            if ((rows & DamageRandom.rowMask(row)) != 0) {
                units.addAll(Board.row(state, side, row));
            }
        }
        if (!units.isEmpty()) {
            damage(state, source, units.get(state.rng().nextInt(units.size())), amount, ignoreArmor, produced, events);
        }
    }

    private void continueStep(GameState state, int source, int step, int side, Zone zone, int memo,
                              List<Effect> produced, List<Event> events) {
        // a card transformed since the step was queued has another script: the step fizzles (ADR 0034)
        var ability = script(state, source).map(s -> s.steps().get(step));
        if (ability.isEmpty() || ability.get() == null) {
            return;
        }
        ability.get().run(new EffectContext(scripts, state, source, side, zone, produced, memo));
    }

    private static void swap(GameState state, int first, int second, List<Event> events) {
        if (first == second || !onBoard(state, first) || !onBoard(state, second)) {
            return;
        }
        state.swapCards(first, second);
        events.add(new CardsSwapped(first, second));
    }

    private void triggerTurnEnd(GameState state, int target, List<Effect> produced, List<Event> events) {
        if (onBoard(state, target) && !state.hasStatus(target, Status.LOCK)
                && has(state, target, Trigger.TURN_END)) {
            produced.add(new Fire(target, Trigger.TURN_END, state.sideOf(target), state.zoneOf(target)));
        }
    }

    /// To the top or bottom of the owner's deck; from the board it is reset like a shuffle.
    private void putInDeck(GameState state, int target, boolean top, List<Effect> produced, List<Event> events) {
        var from = state.zoneOf(target);
        if (from == Zone.BANISHED || from == Zone.COMMAND || banishedIfDoomed(state, target, events)) {
            return;
        }
        int owner = state.owner(target);
        boolean sameDeck = from == Zone.DECK && state.sideOf(target) == owner;
        int size = state.zoneSize(owner, Zone.DECK) - (sameDeck ? 1 : 0);
        state.moveCard(target, owner, Zone.DECK, top ? size : 0);
        if (from.isRow()) {
            resetStats(state, target, events);
            state.clearBoardData(target);
            state.clearInfusion(target);
        }
        events.add(new CardPutInDeck(target, owner, from, top));
        if (top && has(state, target, Trigger.TOP_OF_DECK)) {
            produced.add(new Fire(target, Trigger.TOP_OF_DECK, owner, Zone.DECK));
        }
    }

    private static void setTimer(GameState state, int target, int value, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int before = state.timer(target);
        int after = Math.max(0, value);
        if (after == before) {
            return;
        }
        state.setTimer(target, after);
        events.add(new TimerChanged(target, before, after));
        if (after == 0 && !state.hasStatus(target, Status.LOCK)) {
            produced.add(new Fire(target, Trigger.TIMER, state.sideOf(target), state.zoneOf(target)));
        }
    }

    private void reactInZone(GameState state, int listener, Zone zone, Reaction reaction, int player, int subject,
                             int amount, List<Effect> produced) {
        if (state.zoneOf(listener) != zone) {
            return;
        }
        script(state, listener).flatMap(s -> s.reaction(zone, reaction)).ifPresent(ability -> ability.react(
                new EffectContext(scripts, state, listener, state.sideOf(listener), zone, produced, PendingChoice.NO_MEMO), player, subject, amount));
    }

    private static void seize(GameState state, int source, int target, List<Event> events) {
        if (!onBoard(state, target)) {
            return;
        }
        int from = state.sideOf(target);
        int to = GameState.opponent(from);
        var zone = state.zoneOf(target);
        int index = state.zoneSize(to, zone);
        if (index >= state.rules().rowLimit()) {
            return;
        }
        state.moveCard(target, to, zone, index);
        events.add(new CardMoved(target, from, zone, to, zone, index));
        if (state.hasStatus(target, Status.SPYING)) {
            state.removeStatus(target, Status.SPYING);
            events.add(new StatusChanged(target, Status.SPYING, false));
        } else if (!veiled(state, target)) {
            state.addStatus(target, Status.SPYING);
            events.add(new StatusChanged(target, Status.SPYING, true));
            recordSpying(state, source, target, Status.SPYING);
        }
    }

    /// Hits alternate until a duellist leaves the board; the attacker's kills count as `source`'s.
    private void duel(GameState state, int source, int attacker, int defender, List<Effect> produced,
                      List<Event> events) {
        if (attacker == defender) {
            return;
        }
        int hitter = attacker;
        int target = defender;
        for (int hits = 0; hits < MAX_DUEL_HITS && onBoard(state, hitter) && onBoard(state, target); hits++) {
            damage(state, hitter == attacker ? source : defender, target, state.power(hitter), false, produced, events);
            int next = target;
            target = hitter;
            hitter = next;
        }
    }

    /// Charges on a board card or leader ability; a hand or deck card with a charged Order banks them
    /// until it enters the board (ADR 0034).
    private void gainCharges(GameState state, int target, int amount, List<Event> events) {
        var zone = state.zoneOf(target);
        if (amount > 0 && (zone == Zone.HAND || zone == Zone.DECK)) {
            var order = script(state, target).flatMap(CardScript::order);
            if (order.isPresent() && order.get().spec().charges() >= 0) {
                int banked = state.bankedCharges(target);
                state.setBankedCharges(target, banked + amount);
                events.add(new ChargesChanged(target, banked, banked + amount));
            }
            return;
        }
        int charges = state.charges(target);
        if (amount <= 0 || !hasOrderData(state, target) || charges < 0) {
            return;
        }
        state.setCharges(target, charges + amount);
        events.add(new ChargesChanged(target, charges, charges + amount));
    }

    /// Runs the killer's Deathblow, unless it is a Locked board card.
    private void deathblow(GameState state, int killer, Kill kill, List<Effect> produced, List<Event> events) {
        var ability = script(state, killer).flatMap(CardScript::deathblow);
        if (ability.isEmpty() || (onBoard(state, killer) && state.hasStatus(killer, Status.LOCK))) {
            return;
        }
        int side = onBoard(state, killer) ? state.sideOf(killer) : state.owner(killer);
        events.add(new AbilityTriggered(killer, Trigger.DEATHBLOW));
        ability.get().run(new EffectContext(scripts, state, killer, side, state.zoneOf(killer), produced, PendingChoice.NO_MEMO), kill);
    }

    private void grace(GameState state, int id, int index, List<Effect> produced, List<Event> events) {
        if (!onBoard(state, id) || state.hasStatus(id, Status.LOCK)) {
            return;
        }
        List<Grace> graces = script(state, id).map(CardScript::graces).orElse(List.of());
        if (index >= graces.size()) {
            return;
        }
        events.add(new AbilityTriggered(id, Trigger.GRACE));
        graces.get(index).ability().run(new EffectContext(scripts, state, id, state.sideOf(id), state.zoneOf(id), produced, PendingChoice.NO_MEMO));
    }

    private void shuffleIntoDeck(GameState state, int target, List<Event> events) {
        var zone = state.zoneOf(target);
        if (zone == Zone.DECK || zone == Zone.BANISHED || zone == Zone.COMMAND
                || banishedIfDoomed(state, target, events)) {
            return;
        }
        int owner = state.owner(target);
        int position = state.rng().nextInt(state.zoneSize(owner, Zone.DECK) + 1);
        state.moveCard(target, owner, Zone.DECK, position);
        resetStats(state, target, events);
        state.clearBoardData(target);
        state.clearInfusion(target);
        events.add(new ShuffledIntoDeck(target, owner));
    }

    /// A board unit with Immunity can't be an option of a choice.
    private static boolean immune(GameState state, int option) {
        return option >= 0 && option < state.instanceCount() && onBoard(state, option)
                && state.hasStatus(option, Status.IMMUNITY);
    }

    /// A board unit on the chooser's opponent's side is shielded by another card on its row with
    /// Defender.
    private static boolean defended(GameState state, int option, int chooser) {
        if (option < 0 || option >= state.instanceCount() || !onBoard(state, option)) {
            return false;
        }
        int side = state.sideOf(option);
        if (side == chooser) {
            return false;
        }
        var zone = state.zoneOf(option);
        for (int index = 0, size = state.zoneSize(side, zone); index < size; index++) {
            int card = state.cardAt(side, zone, index);
            if (card != option && state.hasStatus(card, Status.DEFENDER)) {
                return true;
            }
        }
        return false;
    }

    private static boolean veiled(GameState state, int id) {
        return state.hasStatus(id, Status.VEIL);
    }

    private static boolean onBoard(GameState state, int id) {
        return state.zoneOf(id).isRow();
    }

    /// A player's leader ability (in the command zone).
    private static boolean isLeader(GameState state, int id) {
        int owner = state.owner(id);
        return state.zoneOf(id) == Zone.COMMAND && state.leaderInstance(owner) == id;
    }

    /// Board cards and leader abilities keep Order charges and cooldowns.
    private static boolean hasOrderData(GameState state, int id) {
        return onBoard(state, id) || isLeader(state, id);
    }

    /// To the owner's hand from the board (reset like leaving the board; a Doomed card is banished), a
    /// graveyard or a deck.
    private void returnToHand(GameState state, int target, List<Event> events) {
        var from = state.zoneOf(target);
        int owner = state.owner(target);
        if ((!from.isRow() && from != Zone.GRAVEYARD && from != Zone.DECK)
                || state.zoneSize(owner, Zone.HAND) >= state.rules().handLimit()
                || banishedIfDoomed(state, target, events)) {
            return;
        }
        int fromSide = state.sideOf(target);
        int index = state.zoneSize(owner, Zone.HAND);
        state.moveCard(target, owner, Zone.HAND, index);
        events.add(new CardMoved(target, fromSide, from, owner, Zone.HAND, index));
        if (from.isRow()) {
            resetStats(state, target, events);
            state.clearBoardData(target);
            state.clearInfusion(target);
        }
    }

    /// A deck or graveyard card to the end of `player`'s hand, now theirs; not into a full hand.
    private static void moveToHand(GameState state, int target, int player, List<Event> events) {
        var from = state.zoneOf(target);
        if ((from != Zone.DECK && from != Zone.GRAVEYARD)
                || state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            return;
        }
        int fromSide = state.sideOf(target);
        int index = state.zoneSize(player, Zone.HAND);
        state.setOwner(target, player);
        state.moveCard(target, player, Zone.HAND, index);
        events.add(new CardMoved(target, fromSide, from, player, Zone.HAND, index));
    }

    /// A board, hand or deck card to the end of `player`'s graveyard, now theirs; from the board it
    /// leaves without being destroyed (no Deathwish).
    private void sendToGraveyard(GameState state, int target, int player, List<Event> events) {
        var from = state.zoneOf(target);
        if (banishedIfDoomed(state, target, events)) {
            return;
        }
        if (from.isRow()) {
            state.setOwner(target, player);
            leaveBoard(state, target, Zone.GRAVEYARD, events);
        } else if (from == Zone.HAND || from == Zone.DECK) {
            int fromSide = state.sideOf(target);
            int index = state.zoneSize(player, Zone.GRAVEYARD);
            state.setOwner(target, player);
            state.moveCard(target, player, Zone.GRAVEYARD, index);
            state.setPendingStatuses(target, 0);
            state.setBankedCharges(target, 0);
            events.add(new CardMoved(target, fromSide, from, player, Zone.GRAVEYARD, index));
        }
    }

    /// A hand card (`Discard`) or a deck card ("move it to your graveyard", ADR 0029) to its owner's
    /// graveyard, banished when Doomed.
    private void discard(GameState state, int target, List<Event> events) {
        var from = state.zoneOf(target);
        if (from != Zone.HAND && from != Zone.DECK) {
            return;
        }
        int owner = state.owner(target);
        int fromSide = state.sideOf(target);
        var to = doomed(state, target) ? Zone.BANISHED : Zone.GRAVEYARD;
        int index = state.zoneSize(owner, to);
        state.moveCard(target, owner, to, index);
        events.add(new CardMoved(target, fromSide, from, owner, to, index));
    }

    private static void changeRowEffectTurns(GameState state, int side, Row row, int delta, List<Event> events) {
        var effect = state.rowEffect(side, row);
        if (effect.isEmpty() || delta == 0) {
            return;
        }
        int before = state.rowEffectTurns(side, row);
        int after = Math.max(0, before + delta);
        events.add(new RowEffectChanged(side, row, effect.get(), before, after));
        if (after == 0) {
            state.setRowEffect(side, row, Optional.empty(), 0);
            events.add(new RowEffectEnded(side, row, effect.get()));
        } else {
            state.setRowEffect(side, row, effect, after);
        }
    }

    /// A chosen deck card goes to the end of the hand of the deck's player, unless it is full.
    private static void drawCard(GameState state, int target, List<Event> events) {
        if (state.zoneOf(target) != Zone.DECK) {
            return;
        }
        int player = state.sideOf(target);
        if (state.zoneSize(player, Zone.HAND) >= state.rules().handLimit()) {
            events.add(new DrawSkipped(player, DrawSkipped.Reason.HAND_FULL));
            return;
        }
        state.moveCard(target, player, Zone.HAND);
        events.add(new CardDrawn(player, target, state.def(target).id()));
    }

    /// Board, hand or deck: where power is still meaningful.
    private static boolean inPlayOrHand(GameState state, int id) {
        var zone = state.zoneOf(id);
        return zone != Zone.GRAVEYARD && zone != Zone.BANISHED;
    }
}
