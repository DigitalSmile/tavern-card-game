package io.github.digitalsmile.gwent.rules.effect;

import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect.GraceReached;
import io.github.digitalsmile.gwent.rules.effect.Effect.React;
import io.github.digitalsmile.gwent.rules.effect.Effect.ReactInZone;
import io.github.digitalsmile.gwent.rules.effect.Effect.ReactInfusion;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.gwent.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CardBanished;
import io.github.digitalsmile.gwent.rules.event.Event.CardCreated;
import io.github.digitalsmile.gwent.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.gwent.rules.event.Event.CardDrawn;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.gwent.rules.event.Event.CardSpawned;
import io.github.digitalsmile.gwent.rules.event.Event.CardTransformed;
import io.github.digitalsmile.gwent.rules.event.Event.Chosen;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CooldownTicked;
import io.github.digitalsmile.gwent.rules.event.Event.OrderUsed;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.PatienceTriggered;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.gwent.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.StatusChanged;
import io.github.digitalsmile.gwent.rules.event.Event.TurnEnding;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.gwent.rules.event.PowerChangeCause;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ScriptTable;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Who hears what: queues the "Whenever …" reactions of the cards on the rows, in the zones scripts react
/// from ([CardScript#REACTION_ZONES]) and of their infusions, and the Graces a unit's power has reached.
/// [AbilityRunner] runs what is queued.
final class ReactionDispatcher extends ResolverPart {

    /// The reactions to a card's play, which that card does not hear of its own play.
    private static final Set<Reaction> OWN_PLAY = EnumSet.of(Reaction.UNIT_PLAYED, Reaction.SPECIAL_PLAYED,
            Reaction.ARTIFACT_PLAYED, Reaction.UNIT_PLAYED_EARLY);
    /// The reactions a card off the board ([CardScript#REACTION_ZONES]) hears about itself as the subject.
    private static final Set<Reaction> HEARD_ABOUT_ITSELF = EnumSet.of(Reaction.DECK_CHANGED,
            Reaction.BOOSTED_BY_OTHER, Reaction.CARD_DISCARDED);

    private final Set<Zone> infusionZones;
    private final long[] infusionsHear;

    /// @param infusionScripts the infusions' scripts, for the zones and reactions some infusion hears
    ReactionDispatcher(ScriptTable scripts, CardCatalog catalog, CardScript[] infusions,
                       Collection<CardScript> infusionScripts) {
        super(scripts, catalog, infusions);
        // the zones some infusion reacts from: none, and the scans of the hands and decks are left out
        this.infusionZones = EnumSet.noneOf(Zone.class);
        infusionZones.addAll(CardScripts.reactionZones(infusionScripts));
        // by zone ordinal, the reactions some infusion hears there: the scan of a hand or a deck for
        // infused cards is spared after the other events (ADR 0176)
        this.infusionsHear = new long[Zone.values().length];
        for (var script : infusionScripts) {
            script.zoneReactions().forEach((zone, byReaction) -> byReaction.keySet()
                    .forEach(reaction -> infusionsHear[zone.ordinal()] |= ScriptTable.bit(reaction)));
        }
    }

    /// Queues the "Whenever …" reactions `events` cause: for each event, every card on either side's
    /// rows (board order) whose script reacts to it and that is not Locked. A card does not react to
    /// its own play.
    void reactions(GameState state, List<Event> events, List<Effect> out) {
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

    /// Queues the reactions to `reaction`: those of the cards on the rows that are not Locked (board order, a
    /// card not hearing of its own play), then those of the cards in the zones scripts react from, each side in
    /// turn; with each card the abilities of its infusions.
    void listen(GameState state, Reaction reaction, int player, int subject, int amount, List<Effect> out) {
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
}
