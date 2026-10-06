package io.github.digitalsmile.gwent.app.match.present;

import io.github.digitalsmile.gwent.app.match.view.CardView;
import io.github.digitalsmile.gwent.app.match.view.MatchProjection;
import io.github.digitalsmile.gwent.render.board.Lane;
import io.github.digitalsmile.gwent.render.board.Pile;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.scene.Placement;
import io.github.digitalsmile.gwent.render.scene.SceneCard;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.gwent.rules.event.Event.CardBanished;
import io.github.digitalsmile.gwent.rules.event.Event.CardCreated;
import io.github.digitalsmile.gwent.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.gwent.rules.event.Event.CardDrawn;
import io.github.digitalsmile.gwent.rules.event.Event.CardMoved;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.gwent.rules.event.Event.CardSpawned;
import io.github.digitalsmile.gwent.rules.event.Event.CardSummoned;
import io.github.digitalsmile.gwent.rules.event.Event.CardTransformed;
import io.github.digitalsmile.gwent.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.gwent.rules.event.Event.Passed;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.event.Event.RoundStarted;
import io.github.digitalsmile.gwent.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.gwent.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.StatusChanged;
import io.github.digitalsmile.gwent.rules.event.Event.TurnStarted;
import io.github.digitalsmile.gwent.rules.event.PowerChangeCause;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/// Turns one action's events into a [Timeline] (plan section 4, the presenter; ADR 0044).
///
/// The engine resolves an action at once and hands back the state after it and the events on
/// the way. The presenter does not replay the rules: it decides, per card on the table, at which
/// beat its place changes and at which beat its numbers change, and shows the table before the
/// action until then and the table after it from then on.
///
/// Beats follow the events in order, with the design system's timings (section 7, in motion
/// tokens): a draw `move`, the next draw a `stagger` later; a play by the human `move`, by the
/// opponent `base + slow + move` (flip, hold, travel); damage `slow - fast`, a boost `slow / 2`; a
/// destroy `fast + move`; the end of a round `slow + epic`, then the sweep to the graveyards 30 ms
/// apart; a turn change `base + fast`; a pass `2 fast`. Events the view does not show make no beat.
///
/// A card's place changes at the first beat that moves it, or, when it leaves the table, at the
/// last; its numbers at the last beat that changes them. Changes no event explains happen at once.
/// What happened between (a card played and destroyed in one action) is not shown: the state in
/// between is not known to the view.
public final class Presenter {

    /// Between the cards swept off the board at the end of a round.
    static final double SWEEP_STAGGER = 0.03;

    private enum Kind { DRAW, SWEEP, OTHER }

    private Presenter() {
    }

    /// @param before the table before the action
    /// @param after  the table after it
    /// @param state  the state after it: where the cards that left the table went
    /// @param viewer the seat the table is seen from
    public static Timeline present(MatchProjection.Table before, MatchProjection.Table after, List<Event> events,
                                   GameState state, int viewer, MotionTokens tokens) {
        var beats = beats(events, viewer, tokens);
        var keys = new TreeSet<Integer>();
        keys.addAll(before.views().keySet());
        keys.addAll(after.views().keySet());
        var placeAt = new HashMap<Integer, Double>();
        var showAt = new HashMap<Integer, Double>();
        for (int key : keys) {
            var was = placement(before, key);
            var is = placement(after, key);
            if (was.equals(is)) {
                placeAt.put(key, 0.0);
            } else {
                var touching = beats.stream().filter(beat -> beat.placed().contains(key)).toList();
                placeAt.put(key, touching.isEmpty() ? 0.0 : (is.isEmpty() ? touching.getLast() : touching.getFirst()).at());
            }
            var shown = beats.stream().filter(beat -> beat.shown().contains(key)).map(Beat::at).reduce((a, b) -> b);
            showAt.put(key, Math.max(placeAt.get(key), shown.orElse(0.0)));
        }
        var times = new TreeSet<Double>();
        times.add(0.0);
        times.addAll(placeAt.values());
        times.addAll(showAt.values());
        var origins = origins(events, viewer);
        var keyframes = new ArrayList<Keyframe>();
        for (double at : times) {
            keyframes.add(keyframe(at, before, after, keys, placeAt, showAt, origins, state, viewer));
        }
        double blocking = beats.stream().mapToDouble(Beat::end).max().orElse(0);
        return new Timeline(keyframes, Math.max(blocking, times.last()));
    }

    /// The beats of `events`, in order.
    static List<Beat> beats(List<Event> events, int viewer, MotionTokens tokens) {
        var beats = new ArrayList<Beat>();
        double cursor = 0;
        double lastStart = 0;
        Kind lastKind = null;
        boolean roundOver = false;
        for (var event : events) {
            if (event instanceof RoundEnded) {
                roundOver = true;
            } else if (event instanceof RoundStarted) {
                roundOver = false;
            }
            var step = step(event, viewer, tokens, roundOver);
            if (step.isEmpty()) {
                continue;
            }
            var s = step.get();
            double chain = switch (s.kind()) {
                case DRAW -> tokens.seconds(tokens.stagger());
                case SWEEP -> SWEEP_STAGGER / tokens.speed();
                case OTHER -> 0;
            };
            double start = s.kind() == lastKind && chain > 0 ? lastStart + chain : cursor;
            beats.add(new Beat(start, s.duration(), s.placed(), s.shown()));
            cursor = Math.max(cursor, start + s.duration());
            lastStart = start;
            lastKind = s.kind();
        }
        return beats;
    }

    private record Step(Kind kind, double duration, Set<Integer> placed, Set<Integer> shown) {

        static Optional<Step> place(Kind kind, double duration, int... keys) {
            var set = new TreeSet<Integer>();
            for (int key : keys) {
                set.add(key);
            }
            return Optional.of(new Step(kind, duration, set, Set.of()));
        }

        static Optional<Step> show(double duration, int key) {
            return Optional.of(new Step(Kind.OTHER, duration, Set.of(), Set.of(key)));
        }

        static Optional<Step> pause(double duration) {
            return Optional.of(new Step(Kind.OTHER, duration, Set.of(), Set.of()));
        }
    }

    private static Optional<Step> step(Event event, int viewer, MotionTokens t, boolean roundOver) {
        double fast = t.seconds(t.fast());
        double base = t.seconds(t.base());
        double move = t.seconds(t.move());
        double slow = t.seconds(t.slow());
        double epic = t.seconds(t.epic());
        Kind away = roundOver ? Kind.SWEEP : Kind.OTHER;
        return switch (event) {
            case CardDrawn(int _, int id, int _) -> Step.place(Kind.DRAW, move, id);
            case MulliganSwapped(int _, int returned, int drawn, int _, int _) -> Step.place(Kind.OTHER, base + move, returned, drawn);
            case CardPlayed(int player, int id, int _, var _, int _) ->
                    Step.place(Kind.OTHER, player == viewer ? move : base + slow + move, id);
            case SpecialPlayed(int player, int id, int _) ->
                    Step.place(Kind.OTHER, player == viewer ? base + move : base + slow + move, id);
            case CardMoved(int id, int _, var _, int _, var to, int _) ->
                    Step.place(to == Zone.GRAVEYARD ? away : Kind.OTHER, move, id);
            case CardDestroyed(int id, int _, var _) -> Step.place(away, fast + move, id);
            case CardBanished(int id, int _, var _) -> Step.place(away, fast + base, id);
            case CardSpawned(int id, int _, int _, var _, int _) -> Step.place(Kind.OTHER, base + fast, id);
            case CardSummoned(int id, int _, int _, var _, int _) -> Step.place(Kind.OTHER, move, id);
            case CardCreated(int id, int _, int _) -> Step.place(Kind.OTHER, base + fast, id);
            case CardPutInDeck(int id, int _, var _, boolean _) -> Step.place(Kind.OTHER, move, id);
            case ShuffledIntoDeck(int id, int _) -> Step.place(Kind.OTHER, move, id);
            case PowerChanged(int id, int before, int after, var cause, int _)
                    when before != after && cause != PowerChangeCause.RESET ->
                    Step.show(cause == PowerChangeCause.DAMAGE ? slow - fast : slow / 2, id);
            case ArmorChanged(int id, int before, int after, var _) when before != after -> Step.show(base, id);
            case StatusChanged(int id, var _, boolean _) -> Step.show(base, id);
            case CardTransformed(int id, int _, int _) -> Step.show(base, id);
            case TurnStarted _ -> Step.pause(base + fast);
            case Passed _ -> Step.pause(2 * fast);
            case RoundEnded _ -> Step.pause(slow + epic);
            case RoundStarted _ -> Step.pause(base);
            default -> Optional.empty();
        };
    }

    /// Where the cards that appear in `events` come from: the deck of a draw or a summon, the pile a
    /// card is moved out of. The first event naming a card decides.
    static Map<Integer, Pile> origins(List<Event> events, int viewer) {
        var origins = new HashMap<Integer, Pile>();
        var seen = new HashSet<Integer>();
        for (var event : events) {
            switch (event) {
                case CardDrawn(int player, int id, int _) -> origin(origins, seen, id, Optional.of(deck(player, viewer)));
                case MulliganSwapped(int player, int _, int drawn, int _, int _) ->
                        origin(origins, seen, drawn, Optional.of(deck(player, viewer)));
                case CardSummoned(int id, int _, int side, var _, int _) -> origin(origins, seen, id, Optional.of(deck(side, viewer)));
                case CardMoved(int id, int fromSide, var from, int _, var _, int _) ->
                        origin(origins, seen, id, pile(from, fromSide, viewer));
                case CardSpawned(int id, int _, int _, var _, int _) -> origin(origins, seen, id, Optional.empty());
                case CardCreated(int id, int _, int _) -> origin(origins, seen, id, Optional.empty());
                default -> {
                }
            }
        }
        return origins;
    }

    private static void origin(Map<Integer, Pile> origins, Set<Integer> seen, int id, Optional<Pile> pile) {
        if (seen.add(id)) {
            pile.ifPresent(p -> origins.put(id, p));
        }
    }

    /// The pile of `zone` on `side`, seen from `viewer`: decks and graveyards only.
    static Optional<Pile> pile(Zone zone, int side, int viewer) {
        boolean near = side == viewer;
        return switch (zone) {
            case DECK -> Optional.of(near ? Pile.PLAYER_DECK : Pile.OPPONENT_DECK);
            case GRAVEYARD -> Optional.of(near ? Pile.PLAYER_GRAVEYARD : Pile.OPPONENT_GRAVEYARD);
            case HAND, MELEE, RANGED, BANISHED, COMMAND -> Optional.empty();
        };
    }

    private static Pile deck(int side, int viewer) {
        return side == viewer ? Pile.PLAYER_DECK : Pile.OPPONENT_DECK;
    }

    private static Optional<Placement> placement(MatchProjection.Table table, int key) {
        return table.cards().stream().filter(card -> card.key() == key).map(SceneCard::placement).findFirst();
    }

    private static Keyframe keyframe(double at, MatchProjection.Table before, MatchProjection.Table after, Set<Integer> keys,
                                     Map<Integer, Double> placeAt, Map<Integer, Double> showAt, Map<Integer, Pile> origins,
                                     GameState state, int viewer) {
        var shown = new ArrayList<Slot>();
        var entrances = new HashMap<Integer, Pile>();
        var exits = new HashMap<Integer, Pile>();
        index(after).forEach((key, slot) -> {
            if (placeAt.get(key) <= at) {
                shown.add(slot);
            }
        });
        index(before).forEach((key, slot) -> {
            if (placeAt.get(key) > at) {
                shown.add(slot.waiting());
            }
        });
        for (int key : keys) {
            if (placeAt.get(key) != at) {
                continue;
            }
            if (before.view(key).isEmpty()) {
                Optional.ofNullable(origins.get(key)).ifPresent(pile -> entrances.put(key, pile));
            } else if (after.view(key).isEmpty()) {
                pile(state.zoneOf(key), state.sideOf(key), viewer).ifPresent(pile -> exits.put(key, pile));
            }
        }
        var cards = ordered(shown, after);
        var views = new HashMap<Integer, CardView>();
        for (var card : cards) {
            int key = card.key();
            var view = showAt.get(key) <= at ? after.view(key).or(() -> before.view(key)) : before.view(key).or(() -> after.view(key));
            view.ifPresent(v -> views.put(key, v));
        }
        return new Keyframe(at, cards, views, entrances, exits);
    }

    /// A card shown at a keyframe: its scene card and its index in its lane, before or after.
    private record Slot(SceneCard card, int index, boolean old) {

        Slot waiting() {
            return new Slot(card, index, true);
        }
    }

    private static Map<Integer, Slot> index(MatchProjection.Table table) {
        var counts = new EnumMap<Lane, Integer>(Lane.class);
        var out = new LinkedHashMap<Integer, Slot>();
        for (var card : table.cards()) {
            int index = card.placement() instanceof Placement.InLane(var lane) ? counts.merge(lane, 1, Integer::sum) - 1 : 0;
            out.put(card.key(), new Slot(card, index, false));
        }
        return out;
    }

    /// The shown cards lane by lane, in the projection's lane order, each lane by index (cards in
    /// their new place before ones still waiting). A lane the mix would overfill shows its new cards
    /// only.
    private static List<SceneCard> ordered(List<Slot> shown, MatchProjection.Table after) {
        var byLane = new EnumMap<Lane, List<Slot>>(Lane.class);
        var free = new ArrayList<SceneCard>();
        for (var slot : shown) {
            if (slot.card().placement() instanceof Placement.InLane(var lane)) {
                byLane.computeIfAbsent(lane, _ -> new ArrayList<>()).add(slot);
            } else {
                free.add(slot.card());
            }
        }
        var out = new ArrayList<SceneCard>();
        for (var lane : LANE_ORDER) {
            var slots = byLane.getOrDefault(lane, List.of());
            if (slots.size() > lane.capacity()) {
                slots = slots.stream().filter(slot -> !slot.old()).toList();
            }
            slots.stream()
                    .sorted(Comparator.comparingInt(Slot::index).thenComparing(Slot::old))
                    .forEach(slot -> out.add(slot.card()));
        }
        out.addAll(free);
        return out;
    }

    /// The lanes in the order [MatchProjection] lists them.
    private static final List<Lane> LANE_ORDER = List.of(Lane.OPPONENT_HAND, Lane.OPPONENT_RANGED, Lane.OPPONENT_MELEE,
            Lane.PLAYER_MELEE, Lane.PLAYER_RANGED, Lane.PLAYER_HAND);
}
