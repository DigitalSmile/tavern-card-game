package io.github.digitalsmile.tavern.app.match.present;

import io.github.digitalsmile.tavern.app.match.view.CardView;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.app.match.view.PileView;
import io.github.digitalsmile.tavern.app.match.view.RowWeather;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.host.view.Snapshot;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.scene.Placement;
import io.github.digitalsmile.tavern.render.scene.SceneCard;
import io.github.digitalsmile.tavern.render.vfx.EffectClass;
import io.github.digitalsmile.tavern.render.vfx.EffectLibrary;
import io.github.digitalsmile.tavern.render.vfx.Flavor;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CardBanished;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.CardSummoned;
import io.github.digitalsmile.tavern.rules.event.Event.CardTransformed;
import io.github.digitalsmile.tavern.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RoundStarted;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.event.PowerChangeCause;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.state.Outcome;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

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
import java.util.function.IntFunction;
import java.util.function.IntPredicate;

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
/// destroy `fast + move`; the end of a round the compare `slow`, the result 1.5 s and the crowns
/// 0.7 s (ADR 0059), then the sweep to the graveyards 30 ms apart; a turn change `base + fast`; a
/// pass `2 fast`; the coin toss `epic + base + fast`; an Order `base`, a leader's ability 1 s (ADR
/// 0067). Events the view does not show make no beat.
///
/// A beat may play effects on its cards (ADR 0063), [VfxCue]s carried by the keyframe at its start: a
/// hit's sparks and flash, a boost's motes and sweep, a destroy's dissolve, a spawn forming out of
/// light, a summon's landing, an Order's ring, a leader ability's flare and screen impulses, a
/// status coming, going or ticking (ADR 0068), in the flavor of the card that caused them. A card played onto a row plays its deploy impact in the
/// scene itself, where its slam lands. A damage whose source is on the board flies from it as a
/// projectile (ADR 0064), and the beat's numbers change at its impact ([EffectLibrary#impactAt])
/// rather than at its start.
///
/// The coin, turns, passes and rounds are [Cue]s (ADR 0046), and so are the rows' weather coming,
/// going and acting (ADR 0069, a `base` beat each, going `fast`): each keyframe carries the
/// [Scoreboard] as the cues so far left it, and the piles as the cards still on their way left them
/// (a deck counts down as its cards are drawn). The last keyframe's board is the state's.
///
/// A card's place changes at the first beat that moves it, or, when it leaves the table, at the
/// last; its numbers at the last beat that changes them. Changes no event explains happen at once.
/// What happened between (a card played and destroyed in one action) is not shown: the state in
/// between is not known to the view.
public final class Presenter {

    /// Between the cards swept off the board at the end of a round.
    static final double SWEEP_STAGGER = 0.03;
    /// The end of a round at speed ×1 (design system 7: "score compare, result banner, crown ignites,
    /// board sweep: 600 + 1500 + 700 + 400 ms"; ADR 0059): the compare is `slow`.
    static final double ROUND_RESULT = 1.5;
    static final double ROUND_CROWNS = 0.7;
    /// A leader's ability at speed ×1 (design system 7: "flare, vignette, stinger, then its effect",
    /// blocking 1000 ms; ADR 0067).
    static final double LEADER_HOLD = 1.0;

    private enum Kind { DRAW, SWEEP, OTHER }

    private Presenter() {
    }

    /// @param before the table before the action
    /// @param after  the table after it
    /// @param state  the viewer's snapshot after it: which cards they know, where the cards that left
    ///               the table went when no event says
    /// @param viewer the seat the table is seen from
    public static Timeline present(MatchProjection.Table before, MatchProjection.Table after, List<Event> events,
                                   Snapshot state, int viewer, MotionTokens tokens) {
        var poisonDeaths = poisonDeaths(events, before);
        var deathwishes = deathwishes(events);
        var beats = beats(events, viewer, tokens, before.board(), new CardFacts(
                id -> state.find(id).map(def -> Flavors.of(def.faction())).orElse(Flavor.PHYSICAL),
                key -> onRow(before, key) || onRow(after, key),
                id -> id == state.leaderInstance(0) || id == state.leaderInstance(1), poisonDeaths::contains,
                deathwishes::contains, id -> state.find(id).map(CardDef::id).orElse(VfxCue.NO_CARD)));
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
            var shown = beats.stream().filter(beat -> beat.shown().contains(key)).map(Beat::revealed).reduce((a, b) -> b);
            showAt.put(key, Math.max(placeAt.get(key), shown.orElse(0.0)));
        }
        var cued = beats.stream().filter(beat -> beat.cue().isPresent()).toList();
        var times = new TreeSet<Double>();
        times.add(0.0);
        times.addAll(placeAt.values());
        times.addAll(showAt.values());
        cued.forEach(beat -> times.add(beat.at()));
        beats.stream().filter(beat -> !beat.effects().isEmpty()).forEach(beat -> times.add(beat.at()));
        var origins = origins(events, viewer);
        var exits = new HashMap<Integer, Pile>();
        for (int key : keys) {
            if (after.view(key).isEmpty()) {
                exit(events, key, viewer).or(() -> state.has(key) ? pile(state.zoneOf(key), state.sideOf(key), viewer)
                        : Optional.empty()).ifPresent(pile -> exits.put(key, pile));
            }
        }
        var keyframes = new ArrayList<Keyframe>();
        for (double at : times) {
            var cues = cued.stream().filter(beat -> beat.at() == at).map(beat -> beat.cue().orElseThrow()).toList();
            var board = at == times.last() ? after.board() : board(at, before, after, cued, placeAt, origins, exits);
            var effects = beats.stream().filter(beat -> beat.at() == at).flatMap(beat -> beat.effects().stream()).toList();
            keyframes.add(keyframe(at, before, after, keys, placeAt, showAt, origins, exits, board, cues, effects));
        }
        double blocking = beats.stream().mapToDouble(Beat::end).max().orElse(0);
        return new Timeline(keyframes, Math.max(blocking, times.last()));
    }

    /// The beats of `events`, in order, from the table's scoreboard `before` them (the rounds won
    /// so far tell whose crowns a round's end lights).
    static List<Beat> beats(List<Event> events, int viewer, MotionTokens tokens, Scoreboard before) {
        return beats(events, viewer, tokens, before, CardFacts.NONE);
    }

    /// The beats of `events`, their effects in the flavor `flavors` gives a card instance, a source
    /// flying to its target when `onBoard` says it is on a row; no leaders.
    static List<Beat> beats(List<Event> events, int viewer, MotionTokens tokens, Scoreboard before,
                            IntFunction<Flavor> flavors, IntPredicate onBoard) {
        return beats(events, viewer, tokens, before, new CardFacts(flavors, onBoard));
    }

    /// The beats of `events`, their effects as `facts` say: the cards' flavors, which sources fly
    /// from the board, which Orders are a leader's ability.
    static List<Beat> beats(List<Event> events, int viewer, MotionTokens tokens, Scoreboard before, CardFacts facts) {
        var beats = new ArrayList<Beat>();
        double cursor = 0;
        double lastStart = 0;
        Kind lastKind = null;
        boolean roundOver = false;
        int[] wins = {before.player().roundWins(), before.opponent().roundWins()};
        for (var event : events) {
            switch (event) {
                case RoundEnded _ -> roundOver = true;
                case RoundStarted _ -> roundOver = false;
                default -> {
                }
            }
            for (var s : steps(event, viewer, tokens, roundOver, wins, facts)) {
                double chain = switch (s.kind()) {
                    case DRAW -> tokens.seconds(tokens.stagger());
                    case SWEEP -> SWEEP_STAGGER / tokens.speed();
                    case OTHER -> 0;
                };
                double start = s.kind() == lastKind && chain > 0 ? lastStart + chain : cursor;
                beats.add(new Beat(start, s.duration(), s.placed(), s.shown(), s.cue(), s.effects(), s.reveal()));
                cursor = Math.max(cursor, start + s.duration());
                lastStart = start;
                lastKind = s.kind();
            }
        }
        return beats;
    }

    /// The steps of one event: one for most, three for the end of a round (the compare, the
    /// result, the crowns), none for one the view does not show. `wins` (the viewer's side first)
    /// is updated by the end of a round.
    private static List<Step> steps(Event event, int viewer, MotionTokens tokens, boolean roundOver, int[] wins,
                                    CardFacts facts) {
        if (event instanceof RoundEnded(int round, int score0, int score1, var outcome, int wins0, int wins1)) {
            var over = roundOver(round, score0, score1, outcome, wins0, wins1, viewer);
            var lit = new ArrayList<TableSide>();
            if (over.playerWins() > wins[0]) {
                lit.add(TableSide.PLAYER);
            }
            if (over.opponentWins() > wins[1]) {
                lit.add(TableSide.OPPONENT);
            }
            wins[0] = over.playerWins();
            wins[1] = over.opponentWins();
            return List.of(
                    Step.announce(tokens.seconds(tokens.slow()), new Cue.ScoreCompare(over.winner())).orElseThrow(),
                    Step.announce(ROUND_RESULT / tokens.speed(), over).orElseThrow(),
                    Step.announce(ROUND_CROWNS / tokens.speed(), new Cue.Crowns(lit, over.playerWins(), over.opponentWins()))
                            .orElseThrow());
        }
        var effects = effects(event, roundOver, facts);
        double reveal = effects.stream().mapToDouble(cue -> EffectLibrary.impactAt(cue.effect(), cue.sourced()))
                .max().orElse(0) / tokens.speed();
        return step(event, viewer, tokens, roundOver, facts.leader()).map(s -> s.with(effects, reveal)).stream().toList();
    }

    /// The effects of `event` with no source on the board and no leaders.
    static List<VfxCue> effects(Event event, boolean roundOver, IntFunction<Flavor> flavors) {
        return effects(event, roundOver, new CardFacts(flavors, _ -> false));
    }

    /// The effects `event` plays on its card (design system 6.2): none for a card swept off the board
    /// at a round's end, nor for what the scene plays itself (a deploy). A damage names its source
    /// when `facts` say the source is on a row; a leader's Order is its ability (ADR 0067).
    static List<VfxCue> effects(Event event, boolean roundOver, CardFacts facts) {
        var flavors = facts.flavor();
        var onBoard = facts.onBoard();
        return switch (event) {
            case PowerChanged(int id, int before, int after, var cause, int source) when before != after -> switch (cause) {
                case DAMAGE -> List.of(new VfxCue(EffectClass.DAMAGE, source >= 0 ? flavors.apply(source) : Flavor.PHYSICAL,
                        id, source >= 0 && source != id && onBoard.test(source) ? source : VfxCue.NO_SOURCE));
                case BOOST -> cue(EffectClass.BOOST, Flavor.NATURE, id);
                case HEAL -> cue(EffectClass.HEAL, Flavor.NATURE, id);
                case RESET, SET -> List.of();
            };
            case ArmorChanged(int id, int before, int after, var _) when after > before ->
                    cue(EffectClass.ARMOR_GAIN, Flavor.PHYSICAL, id);
            case ArmorChanged(int id, int before, int after, var _) when after < before ->
                    cue(after == 0 ? EffectClass.ARMOR_BREAK : EffectClass.DAMAGE, Flavor.PHYSICAL, id);
            case CardDestroyed(int id, int _, var _) when !roundOver && facts.deathwish().test(id) -> List.of(
                    new VfxCue(EffectClass.DESTROY, facts.poisonDeath().test(id) ? Flavor.POISON : Flavor.FIRE, id),
                    moment(EffectClass.DEATHWISH, flavors.apply(id), id, facts).getFirst());
            case CardDestroyed(int id, int _, var _) when !roundOver ->
                    cue(EffectClass.DESTROY, facts.poisonDeath().test(id) ? Flavor.POISON : Flavor.FIRE, id);
            case StatusChanged(int id, var status, boolean gained) when !roundOver ->
                    status(status, gained).map(kind -> cue(kind, flavor(kind), id)).orElse(List.of());
            case VitalityChanged(int id, int before, int after) when !roundOver ->
                    vitality(before, after).map(kind -> cue(kind, flavor(kind), id)).orElse(List.of());
            case CardBanished(int id, int _, var _) -> cue(EffectClass.BANISH, Flavor.ARCANE, id);
            case CardSpawned(int id, int _, int _, var _, int _) -> cue(EffectClass.SPAWN, flavors.apply(id), id);
            case CardCreated(int id, int _, int _, _) -> cue(EffectClass.SPAWN, flavors.apply(id), id);
            case CardSummoned(int id, int _, int _, var _, int _) -> cue(EffectClass.SUMMON, flavors.apply(id), id);
            case CardMoved(int id, int _, var from, int _, var to, int _) when from == Zone.GRAVEYARD && to.isRow() ->
                    cue(EffectClass.RESURRECT, Flavor.NATURE, id);
            case CardMoved(int id, int fromSide, var from, int toSide, var to, int _)
                    when from.isRow() && to.isRow() && fromSide != toSide -> cue(EffectClass.SEIZE, Flavor.ARCANE, id);
            case CardMoved(int id, int _, var from, int _, var to, int _) when from.isRow() && to.isRow() ->
                    cue(EffectClass.MOVE, Flavor.PHYSICAL, id);
            case OrderUsed(int _, int id, int _) -> moment(facts.leader().test(id) ? EffectClass.LEADER : EffectClass.ORDER,
                    flavors.apply(id), id, facts);
            case SpecialPlayed(int _, int id, int _) -> moment(EffectClass.CAST, flavors.apply(id), id, facts);
            case AbilityTriggered(int id, var trigger) when !roundOver -> tick(trigger)
                    .map(kind -> moment(kind, flavors.apply(id), id, facts)).orElse(List.of());
            case CardTransformed(int id, int _, int _) -> cue(EffectClass.TRANSFORM, flavors.apply(id), id);
            default -> List.of();
        };
    }

    private static List<VfxCue> cue(EffectClass effect, Flavor flavor, int key) {
        return List.of(new VfxCue(effect, flavor, key));
    }

    /// A cue of a card's own moment (ADR 0070): it names the card, whose entry may change it.
    private static List<VfxCue> moment(EffectClass effect, Flavor flavor, int key, CardFacts facts) {
        return List.of(new VfxCue(effect, flavor, key).withCard(facts.card().applyAsInt(key)));
    }

    /// The moment a trigger's ability is, when it plays as its own beat: a passive ability's tick (a
    /// turn's end or start, a Timer). A Deathwish plays with its card's destroy ([#deathwishes]).
    static Optional<EffectClass> tick(Trigger trigger) {
        return switch (trigger) {
            case TURN_END, TURN_START, TIMER -> Optional.of(EffectClass.TICK);
            default -> Optional.empty();
        };
    }

    /// The cards whose Deathwish fires in `events`: their moment plays with their destroy, when the
    /// card is still on its way to the graveyard, not after it.
    static Set<Integer> deathwishes(List<Event> events) {
        var out = new HashSet<Integer>();
        for (var event : events) {
            if (event instanceof AbilityTriggered(int id, var trigger) && trigger == Trigger.DEATHWISH) {
                out.add(id);
            }
        }
        return out;
    }

    /// The effect of `status` coming (`gained`) or going (design system 6.3, ADR 0068): a Shield
    /// raised or shattered by a hit, Lock's chains, Poison taking hold, a Veil drawn. The rest show
    /// as their marks alone.
    static Optional<EffectClass> status(Status status, boolean gained) {
        return Optional.ofNullable(switch (status) {
            case SHIELD -> gained ? EffectClass.SHIELD : EffectClass.SHIELD_BREAK;
            case LOCK -> gained ? EffectClass.LOCK : null;
            case POISON -> gained ? EffectClass.POISON : null;
            case VEIL -> gained ? EffectClass.VEIL : null;
            case DOOMED, ZEAL, RESILIENCE, SPYING, IMMUNITY, DEFENDER, RUPTURE -> null;
        });
    }

    /// The effect of Vitality (positive turns) or Bleeding (negative) going from `before` to `after`
    /// turns: a tick (one turn less, power changing beside it) or more turns given; none when it is
    /// purged.
    static Optional<EffectClass> vitality(int before, int after) {
        boolean given = Math.abs(after) > Math.abs(before) && (before == 0 || Integer.signum(before) == Integer.signum(after));
        boolean ticked = before != 0 && Math.abs(after) == Math.abs(before) - 1
                && (after == 0 || Integer.signum(after) == Integer.signum(before));
        if (!given && !ticked) {
            return Optional.empty();
        }
        return Optional.of(Integer.signum(before != 0 ? before : after) > 0 ? EffectClass.VITALITY : EffectClass.BLEEDING);
    }

    /// The palette a status's effect is told it plays in.
    private static Flavor flavor(EffectClass kind) {
        return switch (kind) {
            case POISON -> Flavor.POISON;
            case BLEEDING -> Flavor.BLOOD;
            case VITALITY -> Flavor.NATURE;
            case VEIL -> Flavor.ARCANE;
            default -> Flavor.PHYSICAL;
        };
    }

    /// The cards a second Poison destroys in `events` (design system 6.3: "second poison triggers the
    /// destroy class in poison flavor"): poisoned before the action or in it, and destroyed with
    /// power left, which damage cannot do.
    static Set<Integer> poisonDeaths(List<Event> events, MatchProjection.Table before) {
        var poisoned = new HashSet<Integer>();
        var power = new HashMap<Integer, Integer>();
        before.views().forEach((key, view) -> view.card().ifPresent(card -> {
            if (card.statuses().contains(Status.POISON)) {
                poisoned.add(key);
            }
            power.put(key, card.power());
        }));
        var out = new HashSet<Integer>();
        for (var event : events) {
            switch (event) {
                case StatusChanged(int id, var status, boolean gained) when status == Status.POISON -> {
                    if (gained) {
                        poisoned.add(id);
                    } else {
                        poisoned.remove(id);
                    }
                }
                case PowerChanged(int id, int _, int after, var _, int _) -> power.put(id, after);
                case CardDestroyed(int id, int _, var _) -> {
                    if (poisoned.remove(id) && power.getOrDefault(id, 1) > 0) {
                        out.add(id);
                    }
                }
                default -> {
                }
            }
        }
        return out;
    }

    private record Step(Kind kind, double duration, Set<Integer> placed, Set<Integer> shown, Optional<Cue> cue,
                        List<VfxCue> effects, double reveal) {

        Step(Kind kind, double duration, Set<Integer> placed, Set<Integer> shown, Optional<Cue> cue) {
            this(kind, duration, placed, shown, cue, List.of(), 0);
        }

        Step with(List<VfxCue> value, double revealAt) {
            return new Step(kind, duration, placed, shown, cue, value, revealAt);
        }

        static Optional<Step> place(Kind kind, double duration, int... keys) {
            var set = new TreeSet<Integer>();
            for (int key : keys) {
                set.add(key);
            }
            return Optional.of(new Step(kind, duration, set, Set.of(), Optional.empty()));
        }

        static Optional<Step> show(double duration, int key) {
            return Optional.of(new Step(Kind.OTHER, duration, Set.of(), Set.of(key), Optional.empty()));
        }

        static Optional<Step> pause(double duration) {
            return Optional.of(new Step(Kind.OTHER, duration, Set.of(), Set.of(), Optional.empty()));
        }

        static Optional<Step> announce(double duration, Cue cue) {
            return Optional.of(new Step(Kind.OTHER, duration, Set.of(), Set.of(), Optional.of(cue)));
        }
    }

    private static Optional<Step> step(Event event, int viewer, MotionTokens t, boolean roundOver, IntPredicate leader) {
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
            case CardFlipped(int id, int _) -> Step.place(Kind.OTHER, base + move, id);
            case SpecialPlayed(int player, int id, int _) ->
                    Step.place(Kind.OTHER, player == viewer ? base + move : base + slow + move, id);
            case CardMoved(int id, int _, var _, int _, var to, int _) ->
                    Step.place(to == Zone.GRAVEYARD ? away : Kind.OTHER, move, id);
            // Swept at a round's end, a card goes in `move` (design system 7: "board sweep, 400 ms").
            case CardDestroyed(int id, int _, var _) -> Step.place(away, roundOver ? move : fast + move, id);
            case CardBanished(int id, int _, var _) -> Step.place(away, fast + base, id);
            case CardSpawned(int id, int _, int _, var _, int _) -> Step.place(Kind.OTHER, base + fast, id);
            case CardSummoned(int id, int _, int _, var _, int _) -> Step.place(Kind.OTHER, move, id);
            case CardCreated(int id, int _, int _, _) -> Step.place(Kind.OTHER, base + fast, id);
            case CardPutInDeck(int id, int _, var _, boolean _) -> Step.place(Kind.OTHER, move, id);
            case ShuffledIntoDeck(int id, int _) -> Step.place(Kind.OTHER, move, id);
            case PowerChanged(int id, int before, int after, var cause, int _)
                    when before != after && cause != PowerChangeCause.RESET ->
                    Step.show(cause == PowerChangeCause.DAMAGE ? slow - fast : slow / 2, id);
            case ArmorChanged(int id, int before, int after, var _) when before != after -> Step.show(base, id);
            case StatusChanged(int id, var _, boolean _) -> Step.show(base, id);
            case VitalityChanged(int id, int before, int after) when vitality(before, after).isPresent() ->
                    Step.show(fast, id);
            case CardTransformed(int id, int _, int _) -> Step.show(base, id);
            case OrderUsed(int _, int id, int _) -> Step.show(leader.test(id) ? LEADER_HOLD / t.speed() : base, id);
            case AbilityTriggered(int id, var trigger) when !roundOver && tick(trigger).isPresent() -> Step.show(fast, id);
            case CoinFlipped(int first) -> Step.announce(epic + base + fast, new Cue.Coin(TableSide.of(first, viewer)));
            case TurnStarted(int player) -> Step.announce(base + fast, new Cue.Turn(TableSide.of(player, viewer)));
            case Passed(int player, boolean _) -> Step.announce(2 * fast, new Cue.Pass(TableSide.of(player, viewer)));
            case RoundStarted(int round, int _) -> Step.announce(base, new Cue.RoundStart(round));
            case RowEffectSpawned(int side, var row, var effect, int _) -> Step.announce(base,
                    new Cue.Sky(RowWeather.lane(side, row, viewer), Optional.of(RowWeather.of(effect))));
            case RowEffectTriggered(int side, var row, var effect, int left)
                    when effect != RowEffect.DRAGONS_DREAM || left <= 0 ->
                    Step.announce(base, new Cue.Strike(RowWeather.lane(side, row, viewer), RowWeather.of(effect)));
            case RowEffectEnded(int side, var row, var _) ->
                    Step.announce(fast, new Cue.Sky(RowWeather.lane(side, row, viewer), Optional.empty()));
            default -> Optional.empty();
        };
    }

    private static Cue.RoundOver roundOver(int round, int score0, int score1, Outcome outcome, int wins0, int wins1,
                                           int viewer) {
        var winner = switch (outcome) {
            case PLAYER_0_WINS -> Optional.of(TableSide.of(0, viewer));
            case PLAYER_1_WINS -> Optional.of(TableSide.of(1, viewer));
            case DRAW -> Optional.<TableSide>empty();
        };
        return viewer == 0
                ? new Cue.RoundOver(round, score0, score1, winner, wins0, wins1)
                : new Cue.RoundOver(round, score1, score0, winner, wins1, wins0);
    }

    /// The scoreboard at `at`: the one before the action, changed by every cue so far, with the
    /// piles the cards still on their way leave (the state's piles, the cards yet to leave a pile
    /// still in it, the cards yet to arrive not yet).
    private static Scoreboard board(double at, MatchProjection.Table before, MatchProjection.Table after, List<Beat> cued,
                                    Map<Integer, Double> placeAt, Map<Integer, Pile> origins, Map<Integer, Pile> exits) {
        var board = before.board();
        for (var beat : cued) {
            if (beat.at() <= at) {
                board = cue(board, beat.cue().orElseThrow());
            }
        }
        for (var seat : TableSide.values()) {
            var side = board.side(seat);
            var deck = pending(seat == TableSide.PLAYER ? Pile.PLAYER_DECK : Pile.OPPONENT_DECK, at, placeAt, origins, exits);
            var graveyard = pending(seat == TableSide.PLAYER ? Pile.PLAYER_GRAVEYARD : Pile.OPPONENT_GRAVEYARD, at, placeAt,
                    origins, exits);
            var was = before.board().side(seat);
            var is = after.board().side(seat);
            board = board.with(seat, side.withPiles(
                    is.deck().withCount(Math.max(0, is.deck().count() + deck)),
                    new PileView(Math.max(0, is.graveyard().count() + graveyard),
                            graveyard != 0 ? was.graveyard().top() : is.graveyard().top())));
        }
        return board;
    }

    /// How many more cards `pile` holds at `at` than in the end: the ones still to leave it, less
    /// the ones still to arrive.
    private static int pending(Pile pile, double at, Map<Integer, Double> placeAt, Map<Integer, Pile> origins,
                               Map<Integer, Pile> exits) {
        int out = 0;
        for (var entry : origins.entrySet()) {
            if (entry.getValue() == pile && placeAt.getOrDefault(entry.getKey(), 0.0) > at) {
                out++;
            }
        }
        for (var entry : exits.entrySet()) {
            if (entry.getValue() == pile && placeAt.getOrDefault(entry.getKey(), 0.0) > at) {
                out--;
            }
        }
        return out;
    }

    /// What `cue` changes on the board.
    static Scoreboard cue(Scoreboard board, Cue cue) {
        return switch (cue) {
            case Cue.Coin(var first) -> board.withTurn(Optional.of(first));
            case Cue.Turn(var seat) -> board.withTurn(Optional.of(seat));
            case Cue.Pass(var seat) -> board.with(seat, board.side(seat).withPassed(true));
            case Cue.ScoreCompare _, Cue.RoundOver _ -> board;
            case Cue.Crowns(var _, int playerWins, int opponentWins) -> board
                    .with(TableSide.PLAYER, board.player().withRoundWins(playerWins))
                    .with(TableSide.OPPONENT, board.opponent().withRoundWins(opponentWins));
            case Cue.RoundStart(int round) -> board.withRound(round)
                    .with(TableSide.PLAYER, board.player().withPassed(false))
                    .with(TableSide.OPPONENT, board.opponent().withPassed(false));
            case Cue.Sky(var lane, var weather) -> board.withWeather(lane, weather);
            case Cue.Strike _ -> board;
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
                case CardCreated(int id, int _, int _, _) -> origin(origins, seen, id, Optional.empty());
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

    /// The pile the last of `events` that moves `key` puts it on: a card that went into a deck is
    /// not in the viewer's snapshot any more (its alias is renewed, ADR 0093).
    static Optional<Pile> exit(List<Event> events, int key, int viewer) {
        for (var event : events.reversed()) {
            var pile = switch (event) {
                case CardMoved(int id, int _, var _, int side, var zone, int _) when id == key -> pile(zone, side, viewer);
                case ShuffledIntoDeck(int id, int owner) when id == key -> Optional.of(deck(owner, viewer));
                case CardPutInDeck(int id, int owner, var _, boolean _) when id == key -> Optional.of(deck(owner, viewer));
                case MulliganSwapped(int player, int returned, int _, int _, int _) when returned == key ->
                        Optional.of(deck(player, viewer));
                default -> Optional.<Pile>empty();
            };
            if (pile.isPresent() || moves(event, key)) {
                return pile;
            }
        }
        return Optional.empty();
    }

    /// Whether `event` moves `key` somewhere that is not a pile.
    private static boolean moves(Event event, int key) {
        return switch (event) {
            case CardMoved(int id, int _, var _, int _, var _, int _) -> id == key;
            case CardDrawn(int _, int id, int _) -> id == key;
            case CardPlayed(int _, int id, int _, var _, int _) -> id == key;
            default -> false;
        };
    }

    private static Pile deck(int side, int viewer) {
        return side == viewer ? Pile.PLAYER_DECK : Pile.OPPONENT_DECK;
    }

    private static boolean onRow(MatchProjection.Table table, int key) {
        return placement(table, key).filter(p -> p instanceof Placement.InLane(var lane) && lane.isRow()).isPresent();
    }

    private static Optional<Placement> placement(MatchProjection.Table table, int key) {
        return table.cards().stream().filter(card -> card.key() == key).map(SceneCard::placement).findFirst();
    }

    private static Keyframe keyframe(double at, MatchProjection.Table before, MatchProjection.Table after, Set<Integer> keys,
                                     Map<Integer, Double> placeAt, Map<Integer, Double> showAt, Map<Integer, Pile> origins,
                                     Map<Integer, Pile> leaving, Scoreboard board, List<Cue> cues,
                                     List<VfxCue> effects) {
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
            } else if (leaving.containsKey(key)) {
                exits.put(key, leaving.get(key));
            }
        }
        var cards = ordered(shown, after);
        var views = new HashMap<Integer, CardView>();
        for (var card : cards) {
            int key = card.key();
            var view = showAt.get(key) <= at ? after.view(key).or(() -> before.view(key)) : before.view(key).or(() -> after.view(key));
            view.ifPresent(v -> views.put(key, v));
        }
        return new Keyframe(at, cards, views, entrances, exits, board, cues, effects);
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
