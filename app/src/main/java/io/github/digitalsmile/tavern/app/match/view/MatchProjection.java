package io.github.digitalsmile.tavern.app.match.view;

import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.card.CardLook;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.IntFunction;

/// The table as the scene draws it (ADR 0043): every card in a hand or on a row of `state`, seen
/// from `viewer`'s seat, as scene cards keyed by instance id, with what the view may show of each.
///
/// The viewer's rows and hand are the near lanes, the other side's the far ones. The other side's
/// hand lies face down and is [CardView#hidden()]. Each side's leader lies in its leader slot, after
/// the lanes' cards (ADR 0046). Decks and graveyards are piles of the [Scoreboard]: counted, with
/// the look of their top card, never keyed.
public final class MatchProjection {

    /// The look of a card whose face the viewer cannot see, without composed faces: only the
    /// procedural back is drawn ([CardLooks#back] adds the faction's composed back).
    static final CardLook HIDDEN = new CardLook(0x000000, false, 0);

    private MatchProjection() {
    }

    /// The scene cards, their views and the board's numbers.
    public record Table(List<SceneCard> cards, Map<Integer, CardView> views, Scoreboard board) {

        /// Nothing on the table: before the deal.
        public static final Table EMPTY = new Table(List.of(), Map.of(), Scoreboard.EMPTY);

        public Table {
            cards = List.copyOf(cards);
            views = Map.copyOf(views);
            Objects.requireNonNull(board, "board");
        }

        /// Cards without a scoreboard.
        public Table(List<SceneCard> cards, Map<Integer, CardView> views) {
            this(cards, views, Scoreboard.EMPTY);
        }

        public Optional<CardView> view(int key) {
            return Optional.ofNullable(views.get(key));
        }
    }

    /// @param names   display name of a card id
    /// @param ability ability text of a card id
    public static Table of(Snapshot state, int viewer, CardLooks looks, IntFunction<String> names,
                           IntFunction<String> ability) {
        var cards = new ArrayList<SceneCard>();
        var views = new LinkedHashMap<Integer, CardView>();
        int other = 1 - viewer;
        lane(state, other, Zone.HAND, Lane.OPPONENT_HAND, false, looks, names, ability, cards, views);
        lane(state, other, Zone.RANGED, Lane.OPPONENT_RANGED, true, looks, names, ability, cards, views);
        lane(state, other, Zone.MELEE, Lane.OPPONENT_MELEE, true, looks, names, ability, cards, views);
        lane(state, viewer, Zone.MELEE, Lane.PLAYER_MELEE, true, looks, names, ability, cards, views);
        lane(state, viewer, Zone.RANGED, Lane.PLAYER_RANGED, true, looks, names, ability, cards, views);
        lane(state, viewer, Zone.HAND, Lane.PLAYER_HAND, true, looks, names, ability, cards, views);
        leader(state, viewer, viewer, looks, names, ability, cards, views);
        leader(state, other, viewer, looks, names, ability, cards, views);
        return new Table(cards, views, scoreboard(state, viewer, looks));
    }

    /// The board's numbers of `state`, seen from `viewer`, and its rows' weather (ADR 0069).
    public static Scoreboard scoreboard(Snapshot state, int viewer, CardLooks looks) {
        var turn = state.isOver() || state.firstPlayer() < 0
                ? Optional.<TableSide>empty() : Optional.of(TableSide.of(state.activePlayer(), viewer));
        return new Scoreboard(state.round(), turn, side(state, viewer, looks), side(state, 1 - viewer, looks),
                RowWeather.of(state, viewer));
    }

    private static SideBoard side(Snapshot state, int side, CardLooks looks) {
        var graveyard = state.cards(side, Zone.GRAVEYARD);
        var back = looks.back(faction(state, side));
        var top = graveyard.length == 0 ? back : look(state, graveyard[graveyard.length - 1], looks);
        return new SideBoard(state.roundWins(side), state.hasPassed(side),
                new PileView(state.zoneSize(side, Zone.DECK), back), new PileView(graveyard.length, top));
    }

    /// The faction of `side`'s deck: its leader's, Neutral without one.
    public static Faction faction(Snapshot state, int side) {
        int leader = state.leaderInstance(side);
        return leader < 0 ? Faction.NEUTRAL : state.def(leader).faction();
    }

    private static CardLook look(Snapshot state, int id, CardLooks looks) {
        var def = state.def(id);
        return looks.look(def, id * 7919 + def.id());
    }

    private static void leader(Snapshot state, int side, int viewer, CardLooks looks, IntFunction<String> names,
                               IntFunction<String> ability, List<SceneCard> cards, Map<Integer, CardView> views) {
        int id = state.leaderInstance(side);
        if (id < 0 || state.zoneOf(id) != Zone.COMMAND) {
            return;
        }
        cards.add(new SceneCard(id, Placement.at(BoardLayout.leader(side == viewer)), look(state, id, looks),
                state.def(id).id()));
        views.put(id, new CardView(id, side, Zone.COMMAND, Optional.of(known(state, id, names, ability))));
    }

    private static CardView.Known known(Snapshot state, int id, IntFunction<String> names, IntFunction<String> ability) {
        var def = state.def(id);
        return new CardView.Known(names.apply(def.id()), def, state.power(id), state.armor(id), statuses(state, id),
                ability.apply(def.id()), state.charges(id), state.cooldown(id));
    }

    /// The lane of `zone` on `side`, seen from `viewer`; empty for a zone that is not on the table.
    public static Optional<Lane> lane(Zone zone, int side, int viewer) {
        boolean near = side == viewer;
        return switch (zone) {
            case HAND -> Optional.of(near ? Lane.PLAYER_HAND : Lane.OPPONENT_HAND);
            case MELEE -> Optional.of(near ? Lane.PLAYER_MELEE : Lane.OPPONENT_MELEE);
            case RANGED -> Optional.of(near ? Lane.PLAYER_RANGED : Lane.OPPONENT_RANGED);
            case DECK, GRAVEYARD, BANISHED, COMMAND -> Optional.empty();
        };
    }

    /// The side and zone of a lane, seen from `viewer`.
    public static Place place(Lane lane, int viewer) {
        return switch (lane) {
            case PLAYER_HAND -> new Place(viewer, Zone.HAND);
            case PLAYER_MELEE -> new Place(viewer, Zone.MELEE);
            case PLAYER_RANGED -> new Place(viewer, Zone.RANGED);
            case OPPONENT_HAND -> new Place(1 - viewer, Zone.HAND);
            case OPPONENT_MELEE -> new Place(1 - viewer, Zone.MELEE);
            case OPPONENT_RANGED -> new Place(1 - viewer, Zone.RANGED);
        };
    }

    /// A side and a zone of the rules.
    public record Place(int side, Zone zone) {
    }

    private static void lane(Snapshot state, int side, Zone zone, Lane lane, boolean visible, CardLooks looks,
                             IntFunction<String> names, IntFunction<String> ability, List<SceneCard> cards,
                             Map<Integer, CardView> views) {
        for (int id : state.cards(side, zone)) {
            // a face-down card (Ambush, ADR 0111) shows its back; its holder still reads it
            boolean shown = visible && state.knows(id);
            cards.add(shown && !state.faceDown(id)
                    ? new SceneCard(id, Placement.in(lane), look(state, id, looks), state.def(id).id())
                    : new SceneCard(id, Placement.in(lane), looks.back(faction(state, side))));
            var known = shown ? Optional.of(known(state, id, names, ability)) : Optional.<CardView.Known>empty();
            views.put(id, new CardView(id, side, zone, known));
        }
    }

    private static List<Status> statuses(Snapshot state, int id) {
        var out = new ArrayList<Status>();
        for (var status : Status.values()) {
            if (state.hasStatus(id, status)) {
                out.add(status);
            }
        }
        return out;
    }
}
