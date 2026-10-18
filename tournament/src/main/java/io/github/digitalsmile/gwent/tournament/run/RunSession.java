package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.record.Booking;
import io.github.digitalsmile.gwent.profile.record.Booking.Booked;
import io.github.digitalsmile.gwent.profile.record.Difficulty;
import io.github.digitalsmile.gwent.profile.record.MatchReport;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.record.Record;
import io.github.digitalsmile.gwent.profile.record.Result;
import io.github.digitalsmile.gwent.profile.record.RunMatch;
import io.github.digitalsmile.gwent.profile.record.Score;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.roster.build.search.DeckSearch;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.collection.DeckProblem;
import io.github.digitalsmile.gwent.tournament.collection.Holdings;
import io.github.digitalsmile.gwent.tournament.control.Cup;
import io.github.digitalsmile.gwent.tournament.control.TournamentController;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.lineup.DossierDecks.Notes;
import io.github.digitalsmile.gwent.tournament.lineup.LineupSource;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;
import io.github.digitalsmile.gwent.tournament.series.Lineup;
import io.github.digitalsmile.gwent.tournament.series.Series;
import io.github.digitalsmile.gwent.tournament.series.SeriesMatch;
import io.github.digitalsmile.gwent.tournament.series.Side;
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.CupStakes;
import io.github.digitalsmile.gwent.tournament.stake.Escrow;
import io.github.digitalsmile.gwent.tournament.stake.ModernSeries;
import io.github.digitalsmile.gwent.tournament.stake.Pot;
import io.github.digitalsmile.gwent.tournament.stake.PotPayout;
import io.github.digitalsmile.gwent.tournament.stake.Stake;
import io.github.digitalsmile.gwent.tournament.stake.StakeRules;
import io.github.digitalsmile.gwent.tournament.stake.Transfer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicReference;

/// A Tournament Run being played (game-flow 7.3, ADR 0168): the Run, the Tournament Controller of its Cup,
/// and the player's Series. The screens ask it what comes next and tell it what the player did; it books
/// each of the player's Matches into the Record (the Rating and the Dossier at once, the Score with the
/// Run), and saves the Run after every Match and every Ban, and inside a Match when asked.
///
/// In a Modern Run (ADR 0183) the Characters entering a Cup take up their Collections and allowances, the
/// player's Lineup is checked against their Collection, and the Characters' Lineups are rebuilt from theirs.
/// With Stakes (ADR 0185) every entrant pays into the Pot as it enters; before the first Match of each of the
/// player's Series both sides stake, or the player declines; the Series' end moves the Stake, and a deck of the
/// player's that lost a card is repaired, or flagged until the player repairs it; the Cup's end pays the Pot
/// out. While a Cup is open its Tournament Controller holds what everyone holds.
///
/// The player sits in the first Seat of each of their Matches.
public final class RunSession {

    /// The player's engine player number.
    static final int PLAYER = 0;

    private final RunServices services;
    private final ExecutorService executor;
    private final Optional<DeckSearch> search;
    private Run run;
    private Optional<TournamentController> controller = Optional.empty();
    private Optional<FinishedSeries> last = Optional.empty();

    /// A session of `run`, its Characters' Series on `executor`; a Run in a Cup starts its other Series.
    public RunSession(Run run, RunServices services, ExecutorService executor) {
        this.run = Objects.requireNonNull(run, "run");
        this.services = Objects.requireNonNull(services, "services");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.search = run.mode() == Mode.MODERN ? services.deckSearch(run.seed()) : Optional.empty();
        run.current().ifPresent(current -> startController(current.cup()));
    }

    /// The Run as it stands, the Cup as far as its other Series have got, and what everyone holds now.
    public synchronized Run run() {
        return controller.map(found -> {
            var state = found.state();
            var next = run.withCurrent(current().withCup(state.cup()));
            return state.holdings().map(next::withHoldings).orElse(next);
        }).orElse(run);
    }

    /// Keeps the Run as it stands.
    public synchronized void save() {
        services.runs().save(run());
    }

    /// Enters the Classic Run's next Cup, of `rules`, with the player's `lineup`.
    public synchronized void enter(CupRules rules, Lineup lineup) {
        enter(rules, OffFaction.NONE, lineup);
    }

    /// Enters the Run's next Cup, of `rules` and played under `offFaction`, with the player's `lineup`, without
    /// Stakes.
    ///
    /// @throws IllegalArgumentException when a Classic Cup is not under `none`, or a deck of a Modern `lineup`
    ///                                  is not legal for the player or not within their Collection
    public synchronized void enter(CupRules rules, OffFaction offFaction, Lineup lineup) {
        enter(rules, offFaction, StakeRules.OFF, lineup, Optional.empty());
    }

    /// Enters the Modern Run's next Cup, of `rules`, played under `offFaction` with `stakes`, with the player's
    /// `lineup`. The Characters of its field that hold nothing yet take up their Collections and allowances. With
    /// Stakes on every Character that can pays into the Pot, and the player pays `pot` (none: they cannot win
    /// it); a deck of the Lineup that held a card paid in is repaired.
    ///
    /// @throws IllegalArgumentException when a Classic Cup is not under `none` or has Stakes, a deck of a Modern
    ///                                  `lineup` is not legal for the player or not within their Collection, or
    ///                                  `pot` is no payment of the Pot's band out of their Unbound cards
    public synchronized void enter(CupRules rules, OffFaction offFaction, StakeRules stakes, Lineup lineup,
                                   Optional<Stake> pot) {
        var cup = Cup.create(rules, services.roster(), services.calibration(), run.nextCupSeed());
        if (run.mode() != Mode.MODERN) {
            if (offFaction != OffFaction.NONE || stakes.on() || pot.isPresent()) {
                throw new IllegalArgumentException("a Classic Cup is played under none, without Stakes");
            }
            run = run.enter(CurrentCup.entered(cup, lineup, offFaction));
            startController(cup);
            save();
            return;
        }
        var holdings = run.holdings().orElseThrow().entered(cup.characters(), services::collection);
        var problems = new ArrayList<String>();
        for (var deck : lineup.decks()) {
            var found = problems(holdings, deck, offFaction);
            if (!found.isEmpty()) {
                problems.add(deck.id() + ": " + found);
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException("the Lineup cannot be registered: " + problems);
        }
        var paid = Pot.EMPTY;
        if (stakes.on()) {
            var choices = services.stakeChoices();
            if (pot.isPresent()) {
                if (!choices.valid(pot.get(), stakes.pot(), holdings.player().collection().unbound())) {
                    throw new IllegalArgumentException(pot.get() + " is no payment of band " + stakes.pot());
                }
                paid = paid.with(Entrant.PLAYER.id(), pot.get());
            }
            for (var character : cup.characters()) {
                var unbound = holdings.of(character.id()).collection().unbound();
                var payment = choices.pot(character, stakes.pot(), unbound);
                if (payment.isPresent()) {
                    paid = paid.with(character.id(), payment.get());
                }
            }
            var transfers = new ArrayList<Transfer>();
            paid.paid().forEach((entrant, stake) -> stake.cards()
                    .forEach(card -> transfers.add(new Transfer(card, entrant, Transfer.POT))));
            holdings = holdings.move(transfers);
        }
        var repaired = repaired(holdings, lineup, offFaction);
        run = run.withHoldings(repaired.holdings()).enter(CurrentCup.entered(cup, repaired.lineup(), offFaction,
                CupStakes.entered(stakes, paid)));
        startController(cup);
        save();
    }

    /// What keeps the player's `deck` out of a Cup of this Modern Run played under `offFaction`: the deck rules
    /// at the player's allowance, and their Collection as it stands, the open Cup's (ADR 0183, ADR 0188); empty when
    /// nothing does.
    ///
    /// @throws IllegalStateException in a Classic Run
    public synchronized List<DeckProblem> problems(PredefinedDeck deck, OffFaction offFaction) {
        return problems(holdings(), deck, offFaction);
    }

    private List<DeckProblem> problems(Holdings holdings, PredefinedDeck deck, OffFaction offFaction) {
        return services.deckCheck().problems(deck.deck(services.engine().catalog()), holdings.player(), offFaction);
    }

    /// Waits until the Cup's other Series have caught up: the player's Series is due, or the Cup is over.
    public void awaitOthers() throws InterruptedException {
        TournamentController found;
        synchronized (this) {
            found = controller.orElseThrow(() -> new IllegalStateException("the Run is in no Cup"));
        }
        found.awaitOthers();
    }

    /// The player's Series that is due, if one is.
    public synchronized Optional<Fixture> playerFixture() {
        return controller.flatMap(found -> found.cup().playerSeries());
    }

    /// What the Character the player meets next has in its Dossier (game-flow 7.3, the Run hub: "the next
    /// opponent with Tier, Dossier and last known deck", ADR 0178); empty when no Series of the player's is due.
    public synchronized Optional<Notes> notes() {
        return playerFixture().map(fixture -> services.dossierDecks().notes(
                record().dossier(PlayerSeries.opponent(fixture).id()), current().lineup()));
    }

    /// Whether the Lineup of the Character the player meets next is built, so beginning the Series would not wait
    /// for its Deck builder (ADR 0187); starts building it if not. True in Classic, while no Series of the
    /// player's is due, and once it has begun.
    public synchronized boolean opponentReady() {
        var fixture = playerFixture();
        if (search.isEmpty() || fixture.isEmpty() || current().series().isPresent()) {
            return true;
        }
        var opponent = PlayerSeries.opponent(fixture.get());
        return modern().lineups(holdings()).ready(opponent, cup().rules().format().lineup(),
                record().dossier(opponent.id()));
    }

    /// The player's Series as it stands, begun if it was not: the Lineups registered and the Character's
    /// Bans made.
    ///
    /// @throws IllegalStateException when no Series of the player's is due
    public synchronized Series series() {
        var current = current();
        if (current.series().isPresent()) {
            return current.series().get();
        }
        if (!flagged().isEmpty()) {
            throw new IllegalStateException("decks to repair first: " + flagged());
        }
        var fixture = fixture();
        var opponent = PlayerSeries.opponent(fixture);
        var dossier = record().dossier(opponent.id());
        var begun = playerSeries().begin(cup(), fixture, current.lineup(), dossier);
        var next = current.withSeries(begun, 0, 0);
        if (current.stakes().isPresent()) {
            var side = PlayerSeries.side(fixture);
            var offer = modern().offer(holdings(), begun.lineup(side), opponent, begun.lineup(side.other()));
            if (offer.isEmpty()) {
                next = next.withEscrow(new Escrow.Unstaked(current.stakes().get().rules().on()
                        ? Escrow.Why.NO_SHARED_BAND : Escrow.Why.STAKES_OFF));
            }
        }
        run = run.withCurrent(next);
        save();
        return begun;
    }

    /// What the player may stake on their Series under way (game-flow 4.3: "the highest band both entrants can
    /// cover. In single-player the person may pick any lower band both can cover"); empty when its Stakes are
    /// settled, or it has none.
    public synchronized Optional<ModernSeries.Offer> stakeOffer() {
        var current = current();
        if (current.stakes().isEmpty() || current.escrow().isPresent() || current.series().isEmpty()) {
            return Optional.empty();
        }
        var series = current.series().get();
        var fixture = fixture();
        var side = PlayerSeries.side(fixture);
        return modern().offer(holdings(), series.lineup(side), PlayerSeries.opponent(fixture),
                series.lineup(side.other()));
    }

    /// The player stakes `stake` on their Series under way at `band`; the Character across stakes by its order,
    /// and both are held until the Series ends.
    ///
    /// @throws IllegalStateException    when nothing is to be staked
    /// @throws IllegalArgumentException when `band` is not offered or `stake` is not a Stake of it
    public synchronized void stake(Band band, Stake stake) {
        var offer = stakeOffer().orElseThrow(() -> new IllegalStateException("nothing to stake"));
        if (!offer.bands().contains(band) || !services.stakeChoices().valid(stake, band, offer.offered())) {
            throw new IllegalArgumentException(stake + " is no Stake of band " + band + " out of " + offer.bands());
        }
        var fixture = fixture();
        var side = PlayerSeries.side(fixture);
        var theirs = modern().opponentStake(holdings(), PlayerSeries.opponent(fixture),
                series().lineup(side.other()), band);
        var held = side == Side.A ? new Escrow.Held(band, stake, theirs) : new Escrow.Held(band, theirs, stake);
        run = run.withCurrent(current().withEscrow(held));
        save();
    }

    /// The player declines the Stake: the Series is played without one, at half Score (`F`).
    ///
    /// @throws IllegalStateException when nothing is to be staked
    public synchronized void declineStake() {
        stakeOffer().orElseThrow(() -> new IllegalStateException("nothing to stake"));
        run = run.withCurrent(current().withEscrow(new Escrow.Unstaked(Escrow.Why.DECLINED)));
        save();
    }

    /// What the player's Series under way is played for, once set.
    public synchronized Optional<Escrow> escrow() {
        return run.current().flatMap(CurrentCup::escrow);
    }

    /// The decks of the player's Lineup that hold a card their Collection no longer does, or that their cards
    /// no longer make legal: they cannot be played until repaired ([#repair]). None in Classic.
    public synchronized List<String> flagged() {
        var current = current();
        if (current.stakes().isEmpty()) {
            return List.of();
        }
        var holdings = holdings();
        return current.lineup().decks().stream().filter(deck -> !problems(holdings, deck, current.offFaction()).isEmpty())
                .map(PredefinedDeck::id).toList();
    }

    /// The player repairs the deck `id` of their Lineup with `list`, around its leader ability, between Series.
    ///
    /// @throws IllegalArgumentException when the Lineup holds no such deck, or `list` is not legal for the player
    ///                                  or not within their Collection
    /// @throws IllegalStateException    during a Series, or in Classic
    public synchronized void repair(String id, DeckList list) {
        var current = current();
        if (current.stakes().isEmpty() || current.series().isPresent()) {
            throw new IllegalStateException("decks are repaired between the Series of a Modern Cup");
        }
        var deck = current.lineup().find(id).orElseThrow(() -> new IllegalArgumentException("no deck " + id))
                .withList(list);
        var problems = problems(holdings(), deck, current.offFaction());
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(id + " cannot be played: " + problems);
        }
        run = run.withCurrent(current.withLineup(replaced(current.lineup(), deck)));
        save();
    }

    /// The player bans the deck `deck` of the Character's Lineup.
    public synchronized void ban(String deck) {
        var next = series().ban(PlayerSeries.side(fixture()), deck);
        run = run.withCurrent(current().withSeries(next, 0, 0));
        save();
    }

    /// The player's next Match, the player on `deck`: a saved Match in progress when there is one, its decks
    /// kept.
    ///
    /// @throws IllegalArgumentException when the player has not still to win with `deck`
    public synchronized MatchPlan nextMatch(PredefinedDeck deck) {
        var fixture = fixture();
        var now = series();
        if (current().stakes().isPresent() && current().escrow().isEmpty()) {
            throw new IllegalStateException("the Stakes are not set");
        }
        var saved = current().match();
        if (saved.isPresent()) {
            var match = saved.get();
            var side = PlayerSeries.side(fixture);
            var mine = now.lineup(side).find(match.playerDeck()).orElseThrow();
            var theirs = now.lineup(side.other()).find(match.opponentDeck()).orElseThrow();
            return new MatchPlan(match.replay().seed(), mine, theirs, PlayerSeries.opponent(fixture).withDeck(theirs),
                    saved);
        }
        if (now.remaining(PlayerSeries.side(fixture)).find(deck.id()).isEmpty()) {
            throw new IllegalArgumentException("the player has no deck " + deck.id() + " left to win with");
        }
        var theirs = playerSeries().opponentDeck(now, fixture);
        return new MatchPlan(PlayerSeries.matchSeed(cup(), fixture, now), deck, theirs,
                PlayerSeries.opponent(fixture).withDeck(theirs), Optional.empty());
    }

    /// Keeps the Match being played as it stands, so the Run goes on inside it (Save and exit).
    public synchronized void progress(MatchPlan plan, Replay sofar) {
        run = run.withCurrent(current().withMatch(Optional.of(new MatchInProgress(plan.playerDeck().id(),
                plan.opponentDeck().id(), sofar))));
        save();
    }

    /// The player's Match of `plan` ended as `replay` shows, played at `difficulty`: the Rating and the
    /// Character's Dossier move in the Record, the Match joins the Run and the Series, the Series' end is
    /// recorded in the Cup, and the Run is saved.
    ///
    /// @return what the Record booked: the Match's Score and the Rating's move
    public synchronized Booked played(MatchPlan plan, Replay replay, Difficulty difficulty) {
        var fixture = fixture();
        var side = PlayerSeries.side(fixture);
        var reader = services.reader();
        var mine = reader.read(replay, PLAYER);
        var theirs = reader.read(replay, 1 - PLAYER);
        var escrow = current().escrow().orElse(new Escrow.Unstaked(Escrow.Why.STAKES_OFF));
        var report = new MatchReport(run.mode(), plan.opponent(), plan.playerDeck().faction(), mine, difficulty,
                escrow.declined(), services.calibration().eloOf(plan.opponent()));
        var booked = rate(report);
        var band = booked.before().band();
        int opponentPoints = new Score(band, Result.of(theirs), Difficulty.NORMAL, escrow.declined(), theirs.margin())
                .points();
        var result = Result.of(mine);
        Optional<Side> winner = result.won() ? Optional.of(side)
                : result.lost() ? Optional.of(side.other()) : Optional.empty();
        var match = side == Side.A ? new SeriesMatch(plan.playerDeck().id(), plan.opponentDeck().id(), winner)
                : new SeriesMatch(plan.opponentDeck().id(), plan.playerDeck().id(), winner);
        var next = series().play(match);
        run = run.played(new RunMatch(plan.playerDeck().faction(), booked.score().points(), result.won()));
        var current = current().withSeries(next, booked.score().points(), opponentPoints);
        if (next.over()) {
            int pointsA = side == Side.A ? current.playerPoints() : current.opponentPoints();
            int pointsB = side == Side.A ? current.opponentPoints() : current.playerPoints();
            var outcome = new SeriesOutcome(next.winner().orElseThrow(), next.wins(Side.A), next.wins(Side.B), pointsA,
                    pointsB);
            var found = controller.orElseThrow();
            found.record(fixture, outcome, escrow);
            last = Optional.of(new FinishedSeries(fixture, next));
            current = current.withoutSeries().withCup(found.cup());
            if (current.stakes().isPresent()) {
                var repaired = repaired(found.holdings().orElseThrow(), current.lineup(), current.offFaction());
                found.update(holdings -> holdings.with(Entrant.PLAYER, repaired.holdings().player().collection()));
                current = current.withLineup(repaired.lineup());
            }
        }
        run = run.withCurrent(current);
        save();
        return booked;
    }

    /// The Characters' Series of the Cup played so far, with their replays, in the order they ended (game-flow
    /// 7.3: "Every Match is watchable as a replay", ADR 0179). They live as long as the Cup is open: a Run taken
    /// up plays them again from the Cup's seed, and a finished Cup lets them go.
    public synchronized Map<Fixture, PlayedSeries> watched() {
        return controller.map(TournamentController::watched).orElse(Map.of());
    }

    /// The Characters' Series of the open Cup that broke and went to the higher seed ([TournamentController#failures()]);
    /// none should.
    public synchronized List<String> failures() {
        return controller.map(TournamentController::failures).orElse(List.of());
    }

    /// The player's Series that ended last in this session, if one did.
    public synchronized Optional<FinishedSeries> lastSeries() {
        return last;
    }

    /// Whether the Cup is over: every Series of it played.
    public synchronized boolean cupOver() {
        return controller.map(found -> found.cup().over()).orElse(false);
    }

    /// Closes the Cup, which is over: its standings, the player's placing and bonus join the Run; in Modern its
    /// Pot is paid out, the player picking the dearest cards first, and its winner's allowance grows.
    public synchronized FinishedCup finishCup() {
        var payout = List.<Transfer>of();
        var current = current();
        var stakes = current.stakes();
        if (stakes.isPresent() && stakes.get().rules().on()) {
            var found = controller.orElseThrow();
            var characters = services.characterDecks();
            var catalog = services.engine().catalog();
            payout = PotPayout.pay(stakes.get().pot(), stakes.get().rules().payout(),
                    PotPayout.order(found.cup().bracket()), entrant -> {
                        if (entrant.equals(Entrant.PLAYER.id())) {
                            return Comparator.comparingInt((Integer card) -> -catalog.require(card).provision())
                                    .thenComparingInt(card -> card);
                        }
                        var value = characters.value(services.roster().find(entrant).orElseThrow());
                        return Comparator.comparingDouble((Integer card) -> -value.applyAsDouble(catalog.require(card)))
                                .thenComparingInt(card -> card);
                    });
            var moved = payout;
            found.update(holdings -> holdings.move(moved));
        }
        run = run().finishCup(payout);
        controller.ifPresent(TournamentController::stop);
        controller = Optional.empty();
        save();
        return run.finished().getLast();
    }

    /// Ends the Run between Cups at `at`: its Score goes to the ladder of its Mode, the Run joins the Record's
    /// finished Runs (ADR 0173), and the Run file is deleted.
    ///
    /// @return the Record after it
    public synchronized Record end(Instant at) {
        var finished = run.ended(at);
        var ended = services.profiles().update(profile -> profile.withRecord(Booking.end(profile.record(), finished)));
        services.runs().delete();
        return ended.record();
    }

    /// Stops the Cup's other Series and the Deck builder's Matches, as when the game closes; the Run as saved goes
    /// on next time.
    public synchronized void stop() {
        controller.ifPresent(TournamentController::stop);
        search.ifPresent(DeckSearch::close);
    }

    private Booked rate(MatchReport report) {
        var booked = new AtomicReference<Booked>();
        services.profiles().update(profile -> {
            booked.set(Booking.rate(profile.record(), report));
            return profile.withRecord(booked.get().record());
        });
        return booked.get();
    }

    /// The player's Record now; an empty one when there is none to read.
    public Record record() {
        return services.profiles().load() instanceof Found(Profile profile) ? profile.record() : Record.EMPTY;
    }

    private void startController(Cup cup) {
        var found = run.holdings().map(holdings -> new TournamentController(cup, holdings, modern(),
                        services.seriesPlayer(), services.points(), executor))
                .orElseGet(() -> new TournamentController(cup, services.seriesPlayer(), services.points(), executor));
        controller = Optional.of(found);
        found.start();
    }

    /// The current Modern Cup's Series.
    private ModernSeries modern() {
        var current = current();
        return services.modernSeries(current.offFaction(), current.stakes().map(CupStakes::rules).orElse(StakeRules.OFF),
                search);
    }

    /// What everyone holds now: the controller's while a Cup is open.
    private Holdings holdings() {
        return controller.flatMap(TournamentController::holdings)
                .or(run::holdings).orElseThrow(() -> new IllegalStateException("a Classic Run holds no Collection"));
    }

    private PlayerSeries playerSeries() {
        LineupSource source = run.mode() == Mode.MODERN ? modern().lineups(holdings()) : services.lineups();
        return new PlayerSeries(source, services.choices(), services.dossierDecks());
    }

    /// A Lineup and what everyone holds, its decks repaired.
    private record Repaired(Lineup lineup, Holdings holdings) {
    }

    /// `lineup` with each deck repaired out of the player's Collection in `holdings` (ADR 0185): the Conscripts
    /// taken join the Collection, so a later deck may use them as spares.
    private Repaired repaired(Holdings holdings, Lineup lineup, OffFaction offFaction) {
        var repair = services.repair();
        var collection = holdings.player().collection();
        var rules = new DeckRules(offFaction, holdings.player().allowance());
        var decks = new ArrayList<PredefinedDeck>();
        for (var deck : lineup.decks()) {
            var done = repair.repair(deck, collection, rules);
            collection = done.collection();
            decks.add(done.deck());
        }
        return new Repaired(new Lineup(decks), holdings.with(Entrant.PLAYER, collection));
    }

    private static Lineup replaced(Lineup lineup, PredefinedDeck deck) {
        return new Lineup(lineup.decks().stream().map(found -> found.id().equals(deck.id()) ? deck : found).toList());
    }

    private CurrentCup current() {
        return run.current().orElseThrow(() -> new IllegalStateException("the Run is in no Cup"));
    }

    private Cup cup() {
        return controller.orElseThrow(() -> new IllegalStateException("the Run is in no Cup")).cup();
    }

    private Fixture fixture() {
        return cup().playerSeries().orElseThrow(() -> new IllegalStateException("no Series of the player's is due"));
    }
}
