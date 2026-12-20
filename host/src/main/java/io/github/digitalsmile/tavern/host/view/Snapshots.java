package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.host.view.Snapshot.Card;
import io.github.digitalsmile.tavern.host.view.Snapshot.Player;
import io.github.digitalsmile.tavern.host.view.Snapshot.RowState;
import io.github.digitalsmile.tavern.host.view.Snapshot.Seen;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntPredicate;
import java.util.function.IntUnaryOperator;

/// Builds [Snapshot]s from the real state.
final class Snapshots {

    /// The zones a snapshot lists card by card: all but the deck.
    private static final List<Zone> LISTED = List.of(Zone.HAND, Zone.MELEE, Zone.RANGED, Zone.GRAVEYARD,
            Zone.BANISHED, Zone.COMMAND);

    private Snapshots() {
    }

    /// `state` for `viewer`, its instances named by `alias`, a card's face shown when `visible`.
    static Snapshot of(GameState state, Viewer viewer, IntUnaryOperator alias, IntPredicate visible) {
        var cards = new HashMap<Integer, Seen>();
        var players = new ArrayList<Player>();
        for (int side = 0; side < GameState.PLAYERS; side++) {
            var zones = new EnumMap<Zone, List<Integer>>(Zone.class);
            for (var zone : LISTED) {
                var aliases = new ArrayList<Integer>();
                for (int id : state.cards(side, zone)) {
                    int name = alias.applyAsInt(id);
                    aliases.add(name);
                    cards.put(name, seen(state, id, visible.test(id)));
                }
                zones.put(zone, aliases);
            }
            var scores = new ArrayList<Integer>();
            for (int round = 1; round <= state.rules().maxRounds(); round++) {
                scores.add(state.roundScore(round, side));
            }
            players.add(new Player(state.roundWins(side), state.hasPassed(side), state.mulligansLeft(side),
                    state.zoneSize(side, Zone.DECK), alias.applyAsInt(state.leaderInstance(side)),
                    alias.applyAsInt(state.stratagemInstance(side)), scores, zones));
        }
        var rows = new ArrayList<RowState>();
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                int s = side;
                state.rowEffect(side, row).ifPresent(effect ->
                        rows.add(new RowState(s, row, effect, state.rowEffectTurns(s, row))));
            }
        }
        var question = state.pendingChoice().map(choice -> question(state, viewer, choice, alias, visible, cards));
        return new Snapshot(state.phase(), state.round(), state.activePlayer(), state.firstPlayer(), state.result(),
                players, cards, rows, question);
    }

    private static Question question(GameState state, Viewer viewer, PendingChoice choice, IntUnaryOperator alias,
                                     IntPredicate visible, Map<Integer, Seen> cards) {
        boolean chooser = viewer.is(choice.player());
        var options = new ArrayList<Integer>();
        for (int option : choice.options()) {
            switch (choice.kind()) {
                case TARGET -> {
                    if (option < 0) {
                        options.add(option);
                    } else if (chooser) {
                        int name = alias.applyAsInt(option);
                        options.add(name);
                        cards.put(name, seen(state, option, true));
                    } else if (visible.test(option)) {
                        int name = alias.applyAsInt(option);
                        options.add(name);
                        cards.computeIfAbsent(name, _ -> seen(state, option, true));
                    }
                }
                case CARD -> {
                    if (chooser) {
                        options.add(option);
                    }
                }
                case ROW, OPTION -> options.add(option);
            }
        }
        if (chooser && choice.placement()) {
            cards.put(alias.applyAsInt(choice.source()), seen(state, choice.source(), true));
        }
        return new Question(choice.player(), choice.kind(), options, alias.applyAsInt(choice.source()),
                choice.remaining(), choice.placement());
    }

    private static Seen seen(GameState state, int id, boolean visible) {
        var card = visible ? Optional.of(new Card(state.def(id), state.power(id), state.armor(id), state.statuses(id),
                state.charges(id), state.cooldown(id), state.timer(id), state.counter(id), state.vitality(id)))
                : Optional.<Card>empty();
        return new Seen(state.sideOf(id), state.zoneOf(id), card, state.faceDown(id));
    }
}
