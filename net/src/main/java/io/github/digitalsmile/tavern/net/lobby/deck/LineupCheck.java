package io.github.digitalsmile.tavern.net.lobby.deck;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.Invalid;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotAPayment;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotOwned;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotPredefined;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.SameFaction;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.UnknownCard;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.UnknownDeck;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.WrongCount;
import io.github.digitalsmile.tavern.net.lobby.run.RunSupport;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.DeckProblem;
import io.github.digitalsmile.tavern.tournament.collection.Holding;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// The host's Deck validator for a person's Lineup (game-flow section 8 and 7.5, ADR 0199): Predefined
/// deck ids in Classic; in Modern also decks built from the full card pool, each checked against the
/// game's deck rules (its `off-faction` value at the standard allowance). A Lineup holds the format's
/// count of decks, each of another Home faction. It runs on the host, so no client can play a deck the
/// rules refuse.
///
/// A `run` starts from the Starter pool at a person's starting allowance (ADR 0231). Later Cups use each person's
/// Collection and current allowance. A Pot payment comes from their Unbound cards, or they may decline to pay.
public final class LineupCheck {

    private final CardCatalog catalog;
    private final DeckPool pool;
    private final RuleSet rules;
    private final DeckValidator validator;
    private final Optional<RunSupport> run;

    public LineupCheck(CardCatalog catalog, DeckPool pool, RuleSet rules) {
        this(catalog, pool, rules, Optional.empty());
    }

    /// @param run what a `run`'s decks are checked with; empty when the host plays none
    public LineupCheck(CardCatalog catalog, DeckPool pool, RuleSet rules, Optional<RunSupport> run) {
        this.catalog = Objects.requireNonNull(catalog, "catalog");
        this.pool = Objects.requireNonNull(pool, "pool");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.run = Objects.requireNonNull(run, "run");
        validator = new DeckValidator(rules);
    }

    /// `choices` as a Lineup of `setup`'s game, without a Pot payment, or every problem found.
    public Checked check(GameSetup setup, List<DeckChoice> choices) {
        return check(setup, choices, Optional.empty());
    }

    /// `choices` as a Lineup of `setup`'s game with the Pot payment `pot`, or every problem found.
    ///
    /// @throws IllegalStateException for a `run` on a host that plays none
    public Checked check(GameSetup setup, List<DeckChoice> choices, Optional<Stake> pot) {
        return check(setup, choices, pot, Optional.empty());
    }

    /// Checks the Lineup and Pot payment against `holding` when continuing a `run`.
    public Checked check(GameSetup setup, List<DeckChoice> choices, Optional<Stake> pot, Optional<Holding> holding) {
        var problems = new ArrayList<LineupProblem>();
        if (choices.size() != setup.format().lineup()) {
            problems.add(new WrongCount(choices.size(), setup.format().lineup()));
        }
        var deckRules = setup.deckRules(rules);
        var factions = EnumSet.noneOf(Faction.class);
        var decks = new ArrayList<PredefinedDeck>();
        for (int i = 0; i < choices.size(); i++) {
            var deck = resolve(setup, i, choices.get(i), problems);
            if (deck.isEmpty()) {
                continue;
            }
            if (!factions.add(deck.get().faction())) {
                problems.add(new SameFaction(i, deck.get().faction()));
            }
            if (setup.holdsCollections()) {
                problems.addAll(problems(i, support().deckCheck().problems(deck.get().deck(catalog),
                        holding.orElseGet(() -> support().starting(setup.terms().allowances())), setup.offFaction())));
            } else {
                for (var violation : validator.validate(deck.get().deck(catalog), deckRules)) {
                    problems.add(new Invalid(i, violation));
                }
            }
            decks.add(deck.get());
        }
        pot.ifPresent(payment -> {
            if (!payable(setup, decks, payment, holding)) {
                problems.add(new NotAPayment(payment));
            }
        });
        return problems.isEmpty() ? new Checked.Legal(new Lineup(decks), pot) : new Checked.Illegal(problems);
    }

    /// A Collection's [DeckProblem]s of the Lineup's deck `index`.
    public static List<LineupProblem> problems(int index, List<DeckProblem> found) {
        return found.stream().<LineupProblem>map(problem -> switch (problem) {
            case DeckProblem.Illegal(var violation) -> new Invalid(index, violation);
            case DeckProblem.NotOwned(int card, int wanted, int held) -> new NotOwned(index, card, wanted, held);
        }).toList();
    }

    private boolean payable(GameSetup setup, List<PredefinedDeck> decks, Stake pot, Optional<Holding> holding) {
        var stakes = setup.terms().stakes();
        if (!setup.holdsCollections() || !stakes.on() || (holding.isEmpty() && decks.isEmpty())) {
            return false;
        }
        var collection = holding.map(Holding::collection).orElseGet(() ->
                CardCollection.person(decks.stream().map(deck -> deck.deck(catalog)).toList(), support().starter()));
        return support().stakeChoices().valid(pot, stakes.pot(), collection.unbound());
    }

    /// The Lineup of a person who built none in time: the pool's starter decks, one per faction in the
    /// pool's order, as many as the format asks; in a `run`, the decks the Deck builder suggests around them from
    /// the Starter pool at a person's starting allowance.
    public List<DeckChoice> fallback(GameSetup setup) {
        var factions = EnumSet.noneOf(Faction.class);
        var starters = pool.all().stream().filter(PredefinedDeck::starter).filter(deck -> factions.add(deck.faction()))
                .limit(setup.format().lineup()).toList();
        if (!setup.holdsCollections()) {
            return starters.stream().<DeckChoice>map(deck -> new Predefined(deck.id())).toList();
        }
        var stock = support().starting(setup.terms().allowances()).collection().all();
        var deckRules = setup.deckRules(rules);
        return starters.stream().<DeckChoice>map(deck -> new Built(deck.name(PredefinedDeck.ENGLISH),
                support().modernDecks().player(deck, stock, deckRules).map(DeckList::of).orElse(deck.list())))
                .toList();
    }

    /// Keeps the previous Lineup's legal decks and rebuilds any others from the person's Collection.
    public Optional<Lineup> fallback(GameSetup setup, Lineup previous, Holding holding) {
        var result = new ArrayList<PredefinedDeck>();
        var check = support().deckCheck();
        var deckRules = new DeckRules(setup.offFaction(), holding.allowance());
        var stock = holding.collection().all();
        for (var deck : previous.decks()) {
            if (check.problems(deck.deck(catalog), holding, setup.offFaction()).isEmpty()) {
                result.add(deck);
                continue;
            }
            var rebuilt = support().modernDecks().player(deck, stock, deckRules);
            if (rebuilt.isEmpty() || !check.problems(rebuilt.get(), holding, setup.offFaction()).isEmpty()) {
                return Optional.empty();
            }
            result.add(deck.withList(DeckList.of(rebuilt.get())));
        }
        return Optional.of(new Lineup(result));
    }

    private RunSupport support() {
        return run.orElseThrow(() -> new IllegalStateException("the host plays no run"));
    }

    private Optional<PredefinedDeck> resolve(GameSetup setup, int index, DeckChoice choice,
                                             List<LineupProblem> problems) {
        return switch (choice) {
            case Predefined(var id) -> {
                var found = pool.find(id);
                if (found.isEmpty()) {
                    problems.add(new UnknownDeck(index, id));
                }
                yield found;
            }
            case Built _ when setup.mode() == Mode.CLASSIC -> {
                problems.add(new NotPredefined(index));
                yield Optional.empty();
            }
            case Built(var name, var list) -> {
                var unknown = unknown(list);
                if (!unknown.isEmpty()) {
                    unknown.forEach(id -> problems.add(new UnknownCard(index, id)));
                    yield Optional.empty();
                }
                var faction = catalog.require(list.leaderId()).faction();
                yield Optional.of(new PredefinedDeck("built-" + faction.name().toLowerCase(Locale.ROOT), faction,
                        Map.of(PredefinedDeck.ENGLISH, name), Optional.empty(), List.of(), list));
            }
        };
    }

    private List<Integer> unknown(DeckList list) {
        var ids = new ArrayList<Integer>();
        ids.add(list.leaderId());
        ids.add(list.stratagemId());
        ids.addAll(list.cardIds());
        return ids.stream().filter(id -> catalog.find(id).isEmpty()).distinct().toList();
    }

    /// The validator's answer.
    public sealed interface Checked {

        /// The Lineup is legal, and so is the Pot payment `pot` made with it.
        record Legal(Lineup lineup, Optional<Stake> pot) implements Checked {

            public Legal {
                Objects.requireNonNull(lineup, "lineup");
                Objects.requireNonNull(pot, "pot");
            }
        }

        /// It is not, for every reason in `problems`.
        record Illegal(List<LineupProblem> problems) implements Checked {

            public Illegal {
                problems = List.copyOf(problems);
                if (problems.isEmpty()) {
                    throw new IllegalArgumentException("refused for no reason");
                }
            }
        }
    }
}
