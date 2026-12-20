package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.host.view.Fact.Happened;
import io.github.digitalsmile.tavern.host.view.Fact.Identified;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Mulligan;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.action.Action.UseOrder;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.AbilityTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ArmorChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CardBanished;
import io.github.digitalsmile.tavern.rules.event.Event.CardCreated;
import io.github.digitalsmile.tavern.rules.event.Event.CardDestroyed;
import io.github.digitalsmile.tavern.rules.event.Event.CardDrawn;
import io.github.digitalsmile.tavern.rules.event.Event.CardFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.CardKept;
import io.github.digitalsmile.tavern.rules.event.Event.CardMoved;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.CardPutInDeck;
import io.github.digitalsmile.tavern.rules.event.Event.CardRevealed;
import io.github.digitalsmile.tavern.rules.event.Event.CardSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.CardSummoned;
import io.github.digitalsmile.tavern.rules.event.Event.CardTransformed;
import io.github.digitalsmile.tavern.rules.event.Event.CardsSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.CategoryAdded;
import io.github.digitalsmile.tavern.rules.event.Event.ChargesChanged;
import io.github.digitalsmile.tavern.rules.event.Event.ChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.Chosen;
import io.github.digitalsmile.tavern.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.tavern.rules.event.Event.Conceded;
import io.github.digitalsmile.tavern.rules.event.Event.CooldownChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CooldownTicked;
import io.github.digitalsmile.tavern.rules.event.Event.CounterChanged;
import io.github.digitalsmile.tavern.rules.event.Event.CreateRequested;
import io.github.digitalsmile.tavern.rules.event.Event.DeckShuffled;
import io.github.digitalsmile.tavern.rules.event.Event.DeckSorted;
import io.github.digitalsmile.tavern.rules.event.Event.DrawSkipped;
import io.github.digitalsmile.tavern.rules.event.Event.FacedDown;
import io.github.digitalsmile.tavern.rules.event.Event.Infused;
import io.github.digitalsmile.tavern.rules.event.Event.InfusionRemoved;
import io.github.digitalsmile.tavern.rules.event.Event.MarkedDoomed;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.event.Event.MemoryChanged;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganEnded;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganStarted;
import io.github.digitalsmile.tavern.rules.event.Event.MulliganSwapped;
import io.github.digitalsmile.tavern.rules.event.Event.OptionRequested;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.PatienceTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.PendingStatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.PlacementRequested;
import io.github.digitalsmile.tavern.rules.event.Event.PowerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RoundStarted;
import io.github.digitalsmile.tavern.rules.event.Event.RowChoiceRequested;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectChanged;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectEnded;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectSpawned;
import io.github.digitalsmile.tavern.rules.event.Event.RowEffectTriggered;
import io.github.digitalsmile.tavern.rules.event.Event.ShuffledIntoDeck;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.StatusChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TimerChanged;
import io.github.digitalsmile.tavern.rules.event.Event.TurnEnded;
import io.github.digitalsmile.tavern.rules.event.Event.TurnEnding;
import io.github.digitalsmile.tavern.rules.event.Event.TurnStarted;
import io.github.digitalsmile.tavern.rules.event.Event.VitalityChanged;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Set;

import static io.github.digitalsmile.tavern.host.view.View.HIDDEN;

/// The one place where a match's events are turned into Views (ADR 0093, game-flow section 8).
///
/// For every viewer it
/// - replaces instance ids by [Aliases], renewed whenever a card goes into a deck or its deck is
///   shuffled;
/// - hides the card id of a card the viewer may not see: the other hand, every deck, a card created
///   into one of them, a transform there, the other player's face-down cards (ADR 0111);
/// - leaves out the numbers, statuses and triggers of such a card, and a deck position;
/// - shows a choice's hidden options and a Create's offers to the chooser only;
/// - tells the viewer which card an alias is ([Identified]) the moment they may know it.
///
/// It follows the cards with a [Tracker] built from the match's setup, so it needs every event of
/// the match from the start, in order. Each View ends with the [Snapshot] of the state after its
/// events (ADR 0094). It also translates actions between real ids and aliases. It makes Views only
/// for the viewers it serves. Not thread-safe: the host calls it from one thread.
public final class Redactor {

    private final Aliases aliases;
    private final Tracker tracker;
    private final Set<Viewer> served;
    private final List<Map<Integer, Integer>> known = new ArrayList<>();
    private int sequence;

    /// A redactor serving every viewer.
    public Redactor(MatchSetup setup, long seed) {
        this(setup, seed, EnumSet.allOf(Viewer.class));
    }

    /// @param setup  the match: the tracker starts from the state `GameState.create` makes of it
    /// @param seed   seed of the aliases; secret, not derived from the match seed in a real game
    /// @param served the viewers to make Views for
    public Redactor(MatchSetup setup, long seed, Set<Viewer> served) {
        this.served = Set.copyOf(served);
        var initial = GameState.create(setup.rules(), setup.seed(), setup.deck0(), setup.deck1());
        tracker = new Tracker(initial);
        aliases = new Aliases(Pcg32.seeded(seed), initial.instanceCount());
        for (int i = 0; i < Viewer.values().length; i++) {
            known.add(new HashMap<>());
        }
    }

    /// The opening Views: the identities of the cards public from the start (leaders, stratagems)
    /// and the events of the match's start; `state` is the state after them.
    public Map<Viewer, View> open(List<Event> events, GameState state) {
        if (sequence != 0) {
            throw new IllegalStateException("the match is open already");
        }
        var facts = facts();
        for (var viewer : served) {
            for (int id = 0; id < tracker.count(); id++) {
                if (tracker.visible(viewer, id)) {
                    identify(viewer, id, facts.get(viewer));
                }
            }
        }
        return views(facts, events, state);
    }

    /// The Views of the events of one applied action; `state` is the state after them.
    public Map<Viewer, View> redact(List<Event> events, GameState state) {
        if (sequence == 0) {
            throw new IllegalStateException("the match is not open yet");
        }
        return views(facts(), events, state);
    }

    /// Whether the followed cards agree with `state`; the first difference otherwise.
    public Optional<String> verify(GameState state) {
        return tracker.verify(state);
    }

    /// `action` as the active player sees it; `pending` is the kind of the open choice, if any.
    public Action toView(Action action, Optional<ChoiceKind> pending) {
        return switch (action) {
            case Mulligan(int id) -> new Mulligan(aliases.of(id));
            case PlayCard(int id, var row, int index) -> new PlayCard(aliases.of(id), row, index);
            case PlaySpecial(int id) -> new PlaySpecial(aliases.of(id));
            case UseOrder(int id) -> new UseOrder(aliases.of(id));
            case Choose(List<Integer> selection) when pending.orElse(null) == ChoiceKind.TARGET ->
                    new Choose(selection.stream().map(aliases::of).toList());
            case Choose _, EndMulligan _, EndTurn _, Pass _, UseLeader _ -> action;
        };
    }

    /// The real action behind a viewer's `action`; empty if it names an alias no card has now.
    public Optional<Action> toReal(Action action, Optional<ChoiceKind> pending) {
        return switch (action) {
            case Mulligan(int alias) -> real(alias).map(Mulligan::new);
            case PlayCard(int alias, var row, int index) -> real(alias).map(id -> new PlayCard(id, row, index));
            case PlaySpecial(int alias) -> real(alias).map(PlaySpecial::new);
            case UseOrder(int alias) -> real(alias).map(UseOrder::new);
            case Choose(List<Integer> selection) when pending.orElse(null) == ChoiceKind.TARGET -> {
                var ids = new ArrayList<Integer>();
                for (int alias : selection) {
                    var id = real(alias);
                    if (id.isEmpty()) {
                        yield Optional.empty();
                    }
                    ids.add(id.get());
                }
                yield Optional.of(new Choose(ids));
            }
            case Choose _, EndMulligan _, EndTurn _, Pass _, UseLeader _ -> Optional.of(action);
        };
    }

    private Optional<Integer> real(int alias) {
        if (alias < 0) {
            return Optional.of(alias);
        }
        OptionalInt id = aliases.instance(alias);
        return id.isPresent() ? Optional.of(id.getAsInt()) : Optional.empty();
    }

    private Map<Viewer, List<Fact>> facts() {
        var facts = new EnumMap<Viewer, List<Fact>>(Viewer.class);
        for (var viewer : served) {
            facts.put(viewer, new ArrayList<>());
        }
        return facts;
    }

    private Map<Viewer, View> views(Map<Viewer, List<Fact>> facts, List<Event> events, GameState state) {
        for (var event : events) {
            var renewed = tracker.apply(event);
            for (var viewer : served) {
                var out = facts.get(viewer);
                for (int id : touched(event)) {
                    if (id >= 0 && tracker.visible(viewer, id)) {
                        identify(viewer, id, out);
                    }
                }
                for (int id : shownToChooser(event)) {
                    if (requestedOf(event, viewer)) {
                        identify(viewer, id, out);
                    }
                }
                var redacted = redact(viewer, event);
                if (redacted != null) {
                    out.add(new Happened(redacted));
                }
            }
            for (int id : renewed) {
                int old = aliases.renew(id);
                known.forEach(map -> map.remove(old));
            }
        }
        var views = new EnumMap<Viewer, View>(Viewer.class);
        for (var viewer : served) {
            var snapshot = Snapshots.of(state, viewer, aliases::of, id -> tracker.visible(viewer, id));
            views.put(viewer, new View(viewer, sequence, facts.get(viewer), snapshot));
        }
        sequence++;
        return views;
    }

    private void identify(Viewer viewer, int id, List<Fact> out) {
        if (id < 0) {
            return;
        }
        int alias = aliases.of(id);
        int card = tracker.card(id);
        var before = known.get(viewer.ordinal()).put(alias, card);
        if (before == null || before != card) {
            out.add(new Identified(alias, card));
        }
    }

    /// The instances an event names.
    private static List<Integer> touched(Event event) {
        return switch (event) {
            case CardDrawn(_, int id, _) -> List.of(id);
            case MulliganSwapped(_, int returned, int drawn, _, _) -> List.of(returned, drawn);
            case PendingStatusChanged(int id, _, _) -> List.of(id);
            case MemoryChanged(int holder, int card, _) -> List.of(holder, card);
            case CardPlayed(_, int id, _, _, _) -> List.of(id);
            case CardMoved(int id, _, _, _, _, _) -> List.of(id);
            case PowerChanged(int id, _, _, _, int source) -> List.of(id, source);
            case ArmorChanged(int id, _, _, _) -> List.of(id);
            case SpecialPlayed(_, int id, _) -> List.of(id);
            case OrderUsed(_, int id, _) -> List.of(id);
            case AbilityTriggered(int id, _) -> List.of(id);
            case ChoiceRequested(_, int source, _) -> List.of(source);
            case PlacementRequested(_, int id, _) -> List.of(id);
            case ShuffledIntoDeck(int id, _) -> List.of(id);
            case Chosen(_, int source, int selection) -> List.of(source, selection);
            case StatusChanged(int id, _, _) -> List.of(id);
            case CardDestroyed(int id, _, _) -> List.of(id);
            case CardSpawned(int id, _, _, _, _) -> List.of(id);
            case RowChoiceRequested(_, int source, _) -> List.of(source);
            case CreateRequested(_, int source, _) -> List.of(source);
            case CardCreated(int id, _, _, _) -> List.of(id);
            case CooldownChanged(int id, _, _) -> List.of(id);
            case CardTransformed(int id, _, _) -> List.of(id);
            case CounterChanged(int id, _, _) -> List.of(id);
            case PatienceTriggered(int id, _, _) -> List.of(id);
            case Infused(int id, _) -> List.of(id);
            case CategoryAdded(int id, _) -> List.of(id);
            case InfusionRemoved(int id) -> List.of(id);
            case ChargesChanged(int id, _, _) -> List.of(id);
            case VitalityChanged(int id, _, _) -> List.of(id);
            case CardSummoned(int id, _, _, _, _) -> List.of(id);
            case CardKept(int id, _, _) -> List.of(id);
            case CardsSwapped(int first, int second) -> List.of(first, second);
            case CardPutInDeck(int id, _, _, _) -> List.of(id);
            case TimerChanged(int id, _, _) -> List.of(id);
            case CardRevealed(int id, _, _) -> List.of(id);
            case CooldownTicked(int id, _, _) -> List.of(id);
            case MarkedDoomed(int id) -> List.of(id);
            case CardBanished(int id, _, _) -> List.of(id);
            case OptionRequested(_, int source, _) -> List.of(source);
            case FacedDown(int id) -> List.of(id);
            case CardFlipped(int id, _) -> List.of(id);
            case CoinFlipped _, RoundStarted _, DrawSkipped _, MulliganStarted _, MulliganEnded _, TurnStarted _,
                 DeckSorted _, DeckShuffled _, Passed _, TurnEnding _, TurnEnded _, RowEffectSpawned _,
                 RowEffectTriggered _, RowEffectEnded _, RowEffectChanged _, RoundEnded _, Conceded _,
                 MatchEnded _ -> List.of();
        };
    }

    /// The instances a request lets its chooser see, wherever they are: a choice's options, the
    /// card waiting for its row.
    private static List<Integer> shownToChooser(Event event) {
        return switch (event) {
            case ChoiceRequested(_, _, List<Integer> options) -> options;
            case PlacementRequested(_, int id, _) -> List.of(id);
            default -> List.of();
        };
    }

    private static boolean requestedOf(Event event, Viewer viewer) {
        return switch (event) {
            case ChoiceRequested(int player, _, _) -> viewer.is(player);
            case PlacementRequested(int player, _, _) -> viewer.is(player);
            default -> false;
        };
    }

    /// `event` as `viewer` may see it, `null` if they may not see it at all.
    private Event redact(Viewer viewer, Event event) {
        return switch (event) {
            case CardDrawn(int player, int id, int card) -> new CardDrawn(player, a(id), shown(viewer, id, card));
            case MulliganSwapped(int player, int returned, int drawn, int index, int left) ->
                    new MulliganSwapped(player, a(returned), a(drawn), index, left);
            case PendingStatusChanged(int id, var status, boolean gained) ->
                    seen(viewer, id) ? new PendingStatusChanged(a(id), status, gained) : null;
            case MemoryChanged(int holder, int card, boolean remembered) ->
                    seen(viewer, holder) && seen(viewer, card) ? new MemoryChanged(a(holder), a(card), remembered) : null;
            case CardPlayed(int player, int id, int card, var row, int index) ->
                    new CardPlayed(player, a(id), shown(viewer, id, card), row, index);
            case CardMoved(int id, int fromSide, Zone from, int toSide, Zone to, int index) ->
                    new CardMoved(a(id), fromSide, from, toSide, to, to == Zone.DECK ? HIDDEN : index);
            case PowerChanged(int id, int before, int after, var cause, int source) ->
                    seen(viewer, id) ? new PowerChanged(a(id), before, after, cause, a(source)) : null;
            case ArmorChanged(int id, int before, int after, var cause) ->
                    seen(viewer, id) ? new ArmorChanged(a(id), before, after, cause) : null;
            case SpecialPlayed(int player, int id, int card) -> new SpecialPlayed(player, a(id), card);
            case OrderUsed(int player, int id, int charges) -> new OrderUsed(player, a(id), charges);
            case AbilityTriggered(int id, var trigger) -> seen(viewer, id) ? new AbilityTriggered(a(id), trigger) : null;
            case ChoiceRequested(int player, int source, List<Integer> options) ->
                    new ChoiceRequested(player, a(source), options.stream()
                            .filter(option -> viewer.is(player) || seen(viewer, option)).map(this::a).toList());
            case PlacementRequested(int player, int id, var rows) -> new PlacementRequested(player, a(id), rows);
            case ShuffledIntoDeck(int id, int owner) -> new ShuffledIntoDeck(a(id), owner);
            case Chosen(int player, int source, int selection) -> new Chosen(player, a(source), a(selection));
            case StatusChanged(int id, var status, boolean gained) ->
                    seen(viewer, id) ? new StatusChanged(a(id), status, gained) : null;
            case CardDestroyed(int id, int side, Zone from) -> new CardDestroyed(a(id), side, from);
            case CardSpawned(int id, int card, int side, var row, int index) ->
                    new CardSpawned(a(id), card, side, row, index);
            case RowChoiceRequested(int player, int source, List<Integer> rows) ->
                    new RowChoiceRequested(player, a(source), rows);
            case CreateRequested(int player, int source, List<Integer> cards) ->
                    new CreateRequested(player, a(source), viewer.is(player) ? cards : List.of());
            case CardCreated(int id, int card, int player, Zone zone) ->
                    new CardCreated(a(id), shown(viewer, id, card), player, zone);
            case CooldownChanged(int id, int before, int after) ->
                    seen(viewer, id) ? new CooldownChanged(a(id), before, after) : null;
            case CardTransformed(int id, int before, int after) -> seen(viewer, id)
                    ? new CardTransformed(a(id), before, after) : new CardTransformed(a(id), HIDDEN, HIDDEN);
            case CounterChanged(int id, int before, int after) ->
                    seen(viewer, id) ? new CounterChanged(a(id), before, after) : null;
            case PatienceTriggered(int id, int before, int after) ->
                    seen(viewer, id) ? new PatienceTriggered(a(id), before, after) : null;
            case Infused(int id, int infusion) -> seen(viewer, id) ? new Infused(a(id), infusion) : null;
            case CategoryAdded(int id, String category) -> seen(viewer, id) ? new CategoryAdded(a(id), category) : null;
            case InfusionRemoved(int id) -> seen(viewer, id) ? new InfusionRemoved(a(id)) : null;
            case ChargesChanged(int id, int before, int after) ->
                    seen(viewer, id) ? new ChargesChanged(a(id), before, after) : null;
            case VitalityChanged(int id, int before, int after) ->
                    seen(viewer, id) ? new VitalityChanged(a(id), before, after) : null;
            case CardSummoned(int id, int card, int side, var row, int index) ->
                    new CardSummoned(a(id), card, side, row, index);
            case CardKept(int id, int side, Zone zone) -> new CardKept(a(id), side, zone);
            case CardsSwapped(int first, int second) -> new CardsSwapped(a(first), a(second));
            case CardPutInDeck(int id, int owner, Zone from, boolean top) -> new CardPutInDeck(a(id), owner, from, top);
            case TimerChanged(int id, int before, int after) ->
                    seen(viewer, id) ? new TimerChanged(a(id), before, after) : null;
            case CardRevealed(int id, int card, int owner) -> new CardRevealed(a(id), card, owner);
            case CooldownTicked(int id, int before, int after) ->
                    seen(viewer, id) ? new CooldownTicked(a(id), before, after) : null;
            case MarkedDoomed(int id) -> seen(viewer, id) ? new MarkedDoomed(a(id)) : null;
            case CardBanished(int id, int side, Zone from) -> new CardBanished(a(id), side, from);
            case OptionRequested(int player, int source, List<Integer> options) ->
                    new OptionRequested(player, a(source), options);
            case FacedDown(int id) -> new FacedDown(a(id));
            case CardFlipped(int id, int card) -> new CardFlipped(a(id), card);
            case CoinFlipped _, RoundStarted _, DrawSkipped _, MulliganStarted _, MulliganEnded _, TurnStarted _,
                 DeckSorted _, DeckShuffled _, Passed _, TurnEnding _, TurnEnded _, RowEffectSpawned _,
                 RowEffectTriggered _, RowEffectEnded _, RowEffectChanged _, RoundEnded _, Conceded _,
                 MatchEnded _ -> event;
        };
    }

    private int a(int id) {
        return aliases.of(id);
    }

    private boolean seen(Viewer viewer, int id) {
        return id < 0 || tracker.visible(viewer, id);
    }

    private int shown(Viewer viewer, int id, int card) {
        return seen(viewer, id) ? card : HIDDEN;
    }
}
