package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.cup.CupPot;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NoSuchDeck;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.OtherLeader;
import io.github.digitalsmile.tavern.net.lobby.run.HoldingView;
import io.github.digitalsmile.tavern.net.lobby.run.RunDeck;
import io.github.digitalsmile.tavern.net.lobby.run.RunSupport;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.HoldingState;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.tournament.bracket.Bracket;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.control.TournamentController;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.ModernSeries;
import io.github.digitalsmile.tavern.tournament.stake.Pot;
import io.github.digitalsmile.tavern.tournament.stake.PotPayout;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.ToIntFunction;

/// A multiplayer `run` on its host (game-flow 7.5: "A `run` lives on the host. Collections, Stakes in escrow, the
/// Pot and allowances are host state, so no client can claim a card it does not own"; ADR 0231). What everyone holds
/// is kept by the Cup's Tournament Controller, which settles the Characters' Series as it plays them; this keeps the
/// Pot and the people's Lineups as their cards change, and tells each person what they hold.
///
/// - **The start.** A person's Collection is the cards of their starting Lineup, at a person's starting allowance
///   (game-flow 4.3, Collections point 1); a Character enters with its Predefined deck and Unbound pool at its
///   Tier's allowance, a T5 at a person's (there is no player whose allowance it would match). With Stakes on, the
///   people pay what they chose at registration and each Character pays the card of the Pot's band it values
///   least. A person's deck that held a card paid in is repaired.
/// - **After each Series** a person played, their decks that lost a card are repaired as in single player: a spare
///   card of the same provisions, else a Conscript, which joins their Collection Bound. A hole left flags the deck,
///   and their next Series waits until they repair it ([#repair]).
/// - **The end.** The Pot goes to the first three of the Cup's order that paid in, the winner picking first: a
///   person takes the dearest cards, a Character what it values most. The winner's allowance grows by a Cup.
///
/// Used on the lobby's thread only.
final class HostedRun {

    private final GameSetup setup;
    private final RunSupport support;
    private final List<Member> people;
    private final List<CharacterProfile> characters;
    private final ModernSeries modern;
    private final Holdings opening;
    private final Pot pot;
    private List<Transfer> payout = List.of();

    /// The `run`'s start: `people`, by their places, each with their Lineup and Pot payment checked, and
    /// `characters` entering with their starting Collections.
    ///
    /// @param classic the Characters' Classic Lineups, whose decks they rebuild from their cards
    HostedRun(GameSetup setup, RunSupport support, CharacterLineups classic, List<Member> people,
              List<CharacterProfile> characters) {
        this(setup, support, classic, people, characters, Optional.empty());
    }

    /// A new Cup with a fresh Pot. In a continuing `run`, everyone brings their Holdings from the last Cup.
    HostedRun(GameSetup setup, RunSupport support, CharacterLineups classic, List<Member> people,
              List<CharacterProfile> characters, Optional<Holdings> carried) {
        this.setup = Objects.requireNonNull(setup, "setup");
        this.support = Objects.requireNonNull(support, "support");
        this.people = List.copyOf(people);
        this.characters = List.copyOf(characters);
        var stakes = setup.terms().stakes();
        modern = new ModernSeries(classic, support.decks(), setup.offFaction(), stakes, Optional.empty());
        var holdings = carried.orElseGet(this::startingHoldings);
        var paid = Pot.EMPTY;
        if (stakes.on()) {
            for (int place = 0; place < this.people.size(); place++) {
                var payment = this.people.get(place).pot();
                if (payment.isPresent()) {
                    paid = paid.with(new Entrant.Person(place).id(), payment.get());
                }
            }
            var choices = support.stakeChoices();
            for (var character : this.characters) {
                var payment = choices.pot(character, stakes.pot(), holdings.of(character.id()).collection().unbound());
                if (payment.isPresent()) {
                    paid = paid.with(character.id(), payment.get());
                }
            }
            var transfers = new ArrayList<Transfer>();
            paid.paid().forEach((entrant, stake) -> stake.cards()
                    .forEach(card -> transfers.add(new Transfer(card, entrant, Transfer.POT))));
            holdings = holdings.move(transfers);
        }
        for (int place = 0; place < this.people.size(); place++) {
            var member = this.people.get(place);
            var done = repaired(holdings, new Entrant.Person(place), member.lineup().orElseThrow());
            member.lineup(done.lineup());
            holdings = done.holdings();
        }
        opening = holdings;
        pot = paid;
    }

    private Holdings startingHoldings() {
        var allowances = setup.terms().allowances();
        var collections = new LinkedHashMap<String, CardCollection>();
        for (int place = 0; place < people.size(); place++) {
            collections.put(new Entrant.Person(place).id(), support.person(people.get(place).lineup().orElseThrow()));
        }
        return Holdings.people(allowances, collections).entered(characters, support::collection, allowances.person());
    }

    /// A `run` taken up after a pause (ADR 0232): everyone holding `holdings`, the people their Lineups as they
    /// stood, and the Pot what `paid` says.
    HostedRun(GameSetup setup, RunSupport support, CharacterLineups classic, List<Member> people,
              List<CharacterProfile> characters, Holdings holdings, List<SavedGame.Paid> paid) {
        this.setup = Objects.requireNonNull(setup, "setup");
        this.support = Objects.requireNonNull(support, "support");
        this.people = List.copyOf(people);
        this.characters = List.copyOf(characters);
        modern = new ModernSeries(classic, support.decks(), setup.offFaction(), setup.terms().stakes(),
                Optional.empty());
        opening = Objects.requireNonNull(holdings, "holdings");
        var into = Pot.EMPTY;
        for (var payment : paid) {
            into = into.with(payment.entrant(), payment.stake());
        }
        pot = into;
    }

    /// What everyone paid into the Pot, in the order paid, as a save keeps it.
    List<SavedGame.Paid> paid() {
        return pot.paid().entrySet().stream().map(entry -> new SavedGame.Paid(entry.getKey(), entry.getValue()))
                .toList();
    }

    /// What everyone holds once the Pot is paid in, or when the `run` was taken up: the Cup's controller holds it
    /// from there.
    Holdings opening() {
        return opening;
    }

    /// How the `run`'s Series are played: the Characters' Lineups rebuilt from their cards, the Stakes and what a
    /// Series' end moves.
    ModernSeries modern() {
        return modern;
    }

    /// The Characters' Lineups of `size` as `holdings` stand.
    Lineup lineup(Holdings holdings, CharacterProfile character, int size) {
        return modern.lineups(holdings).of(character, size);
    }

    /// Whether the people of `fixture` may play it: none of their decks is flagged.
    boolean ready(Holdings holdings, Fixture fixture) {
        for (var side : Side.values()) {
            if (fixture.entrant(side) instanceof Entrant.Person(int place)
                    && !flagged(holdings, place, people.get(place).lineup().orElseThrow()).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    /// `fixture`'s Series is over and `controller` has settled it: its people's decks that lost a card are
    /// repaired, and each hears what they hold now.
    void afterSeries(TournamentController controller, Fixture fixture) {
        for (var side : Side.values()) {
            if (fixture.entrant(side) instanceof Entrant.Person person) {
                var member = people.get(person.place());
                var lineup = new AtomicReference<Lineup>();
                controller.update(holdings -> {
                    var done = repaired(holdings, person, member.lineup().orElseThrow());
                    lineup.set(done.lineup());
                    return done.holdings();
                });
                member.lineup(lineup.get());
                show(controller, member);
            }
        }
    }

    /// `member` repairs the deck `id` of their Lineup with `list`, around its leader ability, out of their
    /// Collection in `holdings` at their allowance; the problems that keep it out, none when it is theirs now.
    List<LineupProblem> repair(Holdings holdings, Member member, String id, DeckList list) {
        int place = people.indexOf(member);
        var lineup = member.lineup().orElseThrow();
        int index = -1;
        for (int i = 0; i < lineup.decks().size(); i++) {
            if (lineup.decks().get(i).id().equals(id)) {
                index = i;
            }
        }
        if (index < 0) {
            return List.of(new NoSuchDeck(id));
        }
        var deck = lineup.decks().get(index);
        if (list.leaderId() != deck.list().leaderId()) {
            return List.of(new OtherLeader(index));
        }
        var repaired = deck.withList(list);
        var holding = holdings.of(new Entrant.Person(place));
        var problems = LineupCheck.problems(index, support.deckCheck().problems(repaired.deck(support.catalog()),
                holding, setup.offFaction()));
        if (!problems.isEmpty()) {
            return problems;
        }
        var decks = new ArrayList<>(lineup.decks());
        decks.set(index, repaired);
        member.lineup(new Lineup(decks));
        return List.of();
    }

    /// The Cup of `bracket` is over: its Pot is paid out and its winner's allowance grows; returns the payout.
    List<Transfer> finish(TournamentController controller, Bracket bracket) {
        var stakes = setup.terms().stakes();
        payout = stakes.on() ? PotPayout.pay(pot, stakes.payout(), PotPayout.order(bracket),
                PotPayout.preferences(support.decks(), this::character)) : List.of();
        var moved = payout;
        controller.update(holdings -> holdings.move(moved).afterCup(bracket));
        people.forEach(member -> show(controller, member));
        return payout;
    }

    /// The Pot as everyone sees it, entrants numbered by `index`: who paid, and once paid out who took what.
    CupPot pot(ToIntFunction<Entrant> index) {
        var payers = pot.paid().keySet().stream().map(this::entrant).mapToInt(index).boxed().toList();
        var taken = new LinkedHashMap<Integer, List<Integer>>();
        PotPayout.taken(payout).forEach((id, cards) -> taken.put(index.applyAsInt(entrant(id)), cards));
        return new CupPot(pot.cards(), payers, taken);
    }

    /// Tells `member` what they hold now.
    void show(TournamentController controller, Member member) {
        member.send(new HoldingState(view(controller.holdings().orElseThrow(), member)));
    }

    /// What `member` holds in `holdings`, and their Lineup's decks.
    HoldingView view(Holdings holdings, Member member) {
        int place = people.indexOf(member);
        var holding = holdings.of(new Entrant.Person(place));
        var lineup = member.lineup().orElseThrow();
        var flagged = flagged(holdings, place, lineup);
        return new HoldingView(holding.collection(), holding.allowance(), lineup.decks().stream()
                .map(deck -> new RunDeck(deck.id(), deck.name(PredefinedDeck.ENGLISH), deck.list(),
                        flagged.contains(deck.id())))
                .toList());
    }

    /// The ids of `lineup`'s decks the person at `place` cannot play as `holdings` stand.
    private List<String> flagged(Holdings holdings, int place, Lineup lineup) {
        var holding = holdings.of(new Entrant.Person(place));
        var check = support.deckCheck();
        return lineup.decks().stream().filter(deck -> !check.problems(deck.deck(support.catalog()), holding,
                setup.offFaction()).isEmpty()).map(PredefinedDeck::id).toList();
    }

    /// A Lineup and what everyone holds, its decks repaired.
    private record Repaired(Lineup lineup, Holdings holdings) {
    }

    /// `lineup` of `person` with each deck repaired out of their Collection in `holdings`: the Conscripts taken
    /// join the Collection, so a later deck may use them as spares.
    private Repaired repaired(Holdings holdings, Entrant.Person person, Lineup lineup) {
        var repair = support.repair();
        var holding = holdings.of(person);
        var collection = holding.collection();
        var rules = new DeckRules(setup.offFaction(), holding.allowance());
        var decks = new ArrayList<PredefinedDeck>();
        for (var deck : lineup.decks()) {
            var done = repair.repair(deck, collection, rules);
            collection = done.collection();
            decks.add(done.deck());
        }
        return new Repaired(new Lineup(decks), holdings.with(person, collection));
    }

    private Optional<CharacterProfile> character(String id) {
        return characters.stream().filter(character -> character.id().equals(id)).findFirst();
    }

    private Entrant entrant(String id) {
        return character(id).<Entrant>map(Entrant.Seated::new).orElseGet(() -> {
            for (int place = 0; place < people.size(); place++) {
                if (new Entrant.Person(place).id().equals(id)) {
                    return new Entrant.Person(place);
                }
            }
            throw new IllegalArgumentException("no entrant " + id);
        });
    }
}
