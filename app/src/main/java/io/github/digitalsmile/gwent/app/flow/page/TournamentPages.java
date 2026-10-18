package io.github.digitalsmile.gwent.app.flow.page;

import dev.goldberry.render.event.EventLoop;
import dev.goldberry.widget.Widget;
import io.github.digitalsmile.gwent.app.flow.Flow;
import io.github.digitalsmile.gwent.app.flow.FlowIds;
import io.github.digitalsmile.gwent.app.flow.FlowScreen.MatchStart;
import io.github.digitalsmile.gwent.app.flow.MatchDecks;
import io.github.digitalsmile.gwent.app.i18n.HubMsg;
import io.github.digitalsmile.gwent.app.tournament.CupResultView;
import io.github.digitalsmile.gwent.app.tournament.ModernSource;
import io.github.digitalsmile.gwent.app.tournament.RunHubView;
import io.github.digitalsmile.gwent.app.tournament.RunPlay;
import io.github.digitalsmile.gwent.app.tournament.SeriesStakes;
import io.github.digitalsmile.gwent.app.tournament.SeriesView;
import io.github.digitalsmile.gwent.app.tournament.TournamentMatch;
import io.github.digitalsmile.gwent.app.tournament.TournamentSetup;
import io.github.digitalsmile.gwent.app.tournament.TournamentSetupView;
import io.github.digitalsmile.gwent.app.tournament.WatchSeriesView;
import io.github.digitalsmile.gwent.app.tournament.WatchedMatch;
import io.github.digitalsmile.gwent.app.widget.Ui;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.run.FinishedCup;
import io.github.digitalsmile.gwent.tournament.run.MatchPlan;
import io.github.digitalsmile.gwent.tournament.run.Run;
import io.github.digitalsmile.gwent.tournament.run.RunSession;
import io.github.digitalsmile.gwent.tournament.stake.Band;
import io.github.digitalsmile.gwent.tournament.stake.StakeChoices;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.random.RandomGenerator;

/// New game → Tournament (ADR 0169): the setup of a Cup, the Run hub, the player's Series with its Stakes
/// (ADR 0186), a Characters' Series to watch (ADR 0179) and a Cup's result. The Run open plays its other
/// Series on background threads until it is saved, ended or the screen goes.
public final class TournamentPages extends Page {

    private final BuilderPage builder;
    /// The next Cup's setup, the Run open with its background threads, the hub's look again while the other
    /// Series play, the Series a page shows, and the Cup just finished.
    private Optional<TournamentSetup> setup = Optional.empty();
    private Optional<RunPlay> runPlay = Optional.empty();
    private Optional<EventLoop.Timer> poll = Optional.empty();
    private Optional<Fixture> shownSeries = Optional.empty();
    private Optional<FinishedCup> shownCup = Optional.empty();
    private Optional<Fixture> watchedSeries = Optional.empty();
    /// Why the Run refused the deck the hub's builder kept last, until the next one it keeps.
    private Optional<String> runDeckProblem = Optional.empty();
    /// The Series page's Stake as the player chooses it (ADR 0186): the band and the option.
    private Optional<Band> stakeBand = Optional.empty();
    private int stakeOption;
    /// How Stakes are chosen, made on first use.
    private Optional<StakeChoices> stakeChoices = Optional.empty();

    /// The pages on `host`; a Modern deck is edited in `builder`.
    public TournamentPages(PageHost host, BuilderPage builder) {
        super(host);
        this.builder = Objects.requireNonNull(builder, "builder");
    }

    /// Whether a Run is open: taken up, or entered, and not yet saved or ended.
    boolean open() {
        return runPlay.isPresent();
    }

    /// Stops the hub's look again and the open Run's background threads: the screen goes.
    public void dispose() {
        poll.ifPresent(EventLoop.Timer::cancel);
        runPlay.ifPresent(RunPlay::close);
    }

    /// A Run under way to continue or give up, else the setup of a new Run's first Cup or of the open Run's
    /// next one.
    public List<Widget> tournament() {
        if (runPlay.isEmpty()) {
            var under = flow().run();
            if (under.isPresent()) {
                var run = under.get();
                var lines = new ArrayList<>(TournamentSetupView.underWay(run, texts(),
                        () -> setState(() -> resume(run)), () -> setState(flow()::giveUpRun)));
                lines.add(backButton());
                return lines;
            }
        }
        var chosen = setup.orElseGet(() -> {
            var open = runPlay.map(found -> found.session().run());
            long seed = open.map(Run::seed).orElseGet(() -> RandomGenerator.getDefault().nextLong() & Long.MAX_VALUE);
            // a new Run chooses its Mode; an open one keeps it, a Modern one building from its Collection
            var source = open.isPresent() && open.get().mode() == Mode.CLASSIC ? Optional.<ModernSource>empty()
                    : Optional.of(flow().modernSource(open));
            var made = new TournamentSetup(DeckPool.standard(), seed, open.map(Run::mode), source);
            setup = Optional.of(made);
            return made;
        });
        int cup = runPlay.map(open -> open.session().run().finished().size() + 1).orElse(1);
        var actions = new TournamentSetupView.Actions(
                preset -> setState(() -> chosen.choose(preset)),
                () -> setState(chosen::customise),
                change -> setState(() -> chosen.edit(change)),
                (place, faction) -> setState(() -> chosen.faction(place, faction)),
                (place, deck) -> setState(() -> chosen.deck(place, deck)),
                () -> setState(() -> enterCup(chosen)),
                mode -> setState(() -> chosen.mode(mode)),
                value -> setState(() -> chosen.offFaction(value)),
                place -> setState(() -> openRunDeck(chosen, place)),
                stakes -> setState(() -> chosen.stakes(stakes)),
                step -> setState(() -> chosen.potStep(step)));
        var lines = new ArrayList<>(TournamentSetupView.of(chosen, cup, DeckPool.standard(), Roster.standard(),
                Calibration.standard(), texts(), this::faction, this::name, screen().art(), actions));
        flow().runProblem().ifPresent(problem -> lines.add(Ui.warning(problem)));
        lines.add(backButton());
        return lines;
    }

    /// Opens a Run (a new one first) and enters its next Cup of `chosen`.
    private void enterCup(TournamentSetup chosen) {
        if (!chosen.ready(Roster.standard())) {
            return;
        }
        if (runPlay.isEmpty()) {
            var executor = RunPlay.background();
            var run = chosen.mode() == Mode.MODERN ? flow().services().modernRun(chosen.seed(), chosen.places())
                    : Run.classic(chosen.seed());
            runPlay = Optional.of(new RunPlay(flow().session(run, executor), executor));
        }
        runPlay.get().session().enter(chosen.rules(), chosen.offFaction(), chosen.stakes(), chosen.lineup(),
                chosen.pot());
        setup = Optional.empty();
        host.show(new Flow.RunHub());
    }

    /// Opens place `place`'s Modern deck of `chosen` in the deck builder (ADR 0184); Save puts it back.
    private void openRunDeck(TournamentSetup chosen, int place) {
        var deck = chosen.places().get(place);
        builder.open(flow().runDeck(deck, chosen.source(), chosen.offFaction(), deck.name(settings().language().code())),
                new BuilderPage.RunDeck(list -> setup.orElseThrow().edited(place, list), new Flow.Tournament()));
    }

    /// Takes the saved `run` up: inside its Match when it was left in one, else at the hub, or at the next
    /// Cup's setup between Cups (game-flow 7.3).
    void resume(Run run) {
        var executor = RunPlay.background();
        var open = new RunPlay(flow().session(run, executor), executor);
        runPlay = Optional.of(open);
        var current = run.current();
        if (current.isEmpty()) {
            host.show(new Flow.Tournament());
        } else if (current.get().match().isPresent()) {
            var saved = current.get().match().get();
            startTournamentMatch(open.session().nextMatch(DeckPool.standard().find(saved.playerDeck()).orElseThrow()));
        } else {
            host.show(new Flow.RunHub());
        }
    }

    /// The Run hub; while the other Series play, or the Character met next builds its deck, it looks again every
    /// half second.
    public List<Widget> hub() {
        var session = runPlay.orElseThrow().session();
        var run = session.run();
        var cup = run.current().orElseThrow().cup();
        var mine = session.playerFixture();
        boolean building = !session.opponentReady();
        if (mine.isEmpty() && !cup.over() || building) {
            lookAgain();
        }
        var actions = new RunHubView.Actions(
                () -> setState(() -> {
                    shownSeries = mine;
                    host.show(new Flow.RunSeries());
                }),
                () -> setState(this::finishCup),
                () -> setState(this::saveAndExit),
                fixture -> setState(() -> {
                    watchedSeries = Optional.of(fixture);
                    host.show(new Flow.RunWatch());
                }),
                id -> setState(() -> openHubDeck(run, id)));
        var lines = new ArrayList<>(RunHubView.of(run, cup, mine, session.notes(), session.watched(), texts(),
                screen().avatars(), session.flagged(), building, this::name, actions));
        runDeckProblem.ifPresent(problem -> lines.add(1, Ui.warning(problem, FlowIds.RUN_DECK_PROBLEM)));
        return lines;
    }

    /// Opens the deck `id` of the player's Lineup in the deck builder on their Collection (ADR 0186); Save
    /// repairs it.
    private void openHubDeck(Run run, String id) {
        var current = run.current().orElseThrow();
        var deck = current.lineup().find(id).orElseThrow();
        builder.open(flow().runDeck(deck, flow().modernSource(Optional.of(run)), current.offFaction(),
                deck.name(settings().language().code())), new BuilderPage.RunDeck(list -> repair(id, list),
                new Flow.RunHub()));
    }

    /// Repairs the Lineup's deck `id` with the deck `list` the builder kept; a deck the Run refuses says why on
    /// the hub.
    private void repair(String id, DeckList list) {
        try {
            runPlay.orElseThrow().session().repair(id, list);
            runDeckProblem = Optional.empty();
        } catch (IllegalArgumentException | IllegalStateException e) {
            runDeckProblem = Optional.of(e.getMessage());
        }
    }

    private void lookAgain() {
        if (poll.isPresent()) {
            return;
        }
        host.buildContext().host().ifPresent(found -> poll = Optional.of(found.after(Duration.ofMillis(500), () -> {
            poll = Optional.empty();
            if (host.isMounted() && host.page() instanceof Flow.RunHub) {
                setState(() -> {
                });
            }
        })));
    }

    /// The player's Series the hub opened: as it stands, or as it ended.
    public List<Widget> series() {
        var session = runPlay.orElseThrow().session();
        var fixture = shownSeries.orElseThrow();
        var live = session.playerFixture().filter(fixture::equals).isPresent();
        var series = live ? session.series() : session.lastSeries().filter(last -> last.fixture().equals(fixture))
                .orElseThrow().series();
        var stakes = live ? seriesStakes(session) : SeriesStakes.NONE;
        return SeriesView.of(series, fixture, DeckPool.standard(), Calibration.standard(), texts(), stakes, this::name,
                new SeriesView.Actions(
                        deck -> setState(() -> session.ban(deck)),
                        deck -> setState(() -> startTournamentMatch(session.nextMatch(deck))),
                        () -> go(new Flow.RunHub()),
                        band -> setState(() -> {
                            stakeBand = Optional.of(band);
                            stakeOption = 0;
                        }),
                        option -> setState(() -> stakeOption = option),
                        () -> setState(() -> stakes.chosen().ifPresent(stake -> {
                            session.stake(stakes.band(), stake);
                            stakeBand = Optional.empty();
                            stakeOption = 0;
                        })),
                        () -> setState(() -> {
                            session.declineStake();
                            stakeBand = Optional.empty();
                            stakeOption = 0;
                        })));
    }

    /// The Stakes of the player's Series under way as the page shows them (ADR 0186).
    private SeriesStakes seriesStakes(RunSession session) {
        var offer = session.stakeOffer();
        if (offer.isEmpty()) {
            return new SeriesStakes(List.of(), Band.I, List.of(), 0, session.escrow());
        }
        var bands = offer.get().bands();
        var band = stakeBand.filter(bands::contains).orElse(bands.getFirst());
        var choices = stakeChoices.orElseGet(() -> {
            var made = flow().services().stakeChoices();
            stakeChoices = Optional.of(made);
            return made;
        });
        return new SeriesStakes(bands, band, choices.options(band, offer.get().offered()), stakeOption,
                Optional.empty());
    }

    /// Starts the player's Match of `plan`; leaving it goes back to its Series.
    private void startTournamentMatch(MatchPlan plan) {
        var code = settings().language().code();
        var decks = new MatchDecks(flow().deck(plan.playerDeck()), plan.playerDeck().name(code),
                flow().deck(plan.opponentDeck()), plan.opponentDeck().name(code));
        var session = runPlay.orElseThrow().session();
        shownSeries = session.playerFixture();
        host.play(new Flow.RunSeries(), new MatchStart(decks, host::leave, Optional.empty(),
                OptionalLong.of(plan.seed()), Optional.empty(), Optional.of(new TournamentMatch(plan, session))));
    }

    /// A Characters' Series to watch (ADR 0179); the hub when it is no longer there.
    public List<Widget> watch() {
        var session = runPlay.orElseThrow().session();
        var played = watchedSeries.map(fixture -> session.watched().get(fixture));
        if (played.isEmpty() || played.get() == null) {
            host.show(new Flow.RunHub());
            return hub();
        }
        var fixture = watchedSeries.get();
        var matches = WatchedMatch.of(fixture, played.get(), DeckPool.standard());
        return WatchSeriesView.of(fixture, played.get(), matches, texts(), new WatchSeriesView.Actions(
                watched -> setState(() -> startWatching(watched)), () -> go(new Flow.RunHub())));
    }

    /// Plays a Characters' Match back on the table; leaving it comes back to its Series.
    private void startWatching(WatchedMatch watched) {
        host.play(new Flow.RunWatch(), MatchStart.watching(watched, settings().language().code(), flow()::deck,
                host::leave));
    }

    private void finishCup() {
        shownCup = Optional.of(runPlay.orElseThrow().session().finishCup());
        host.show(new Flow.CupResult());
    }

    /// The Cup just finished, then the next Cup or the Run's end.
    public List<Widget> cupResult() {
        var session = runPlay.orElseThrow().session();
        return CupResultView.of(shownCup.orElseThrow(), session.run(), texts(), this::name, new CupResultView.Actions(
                () -> go(new Flow.Tournament()),
                () -> setState(this::endRun)));
    }

    /// Ends the Run: its Score to the ladder, the Run closed, the main menu saying so.
    private void endRun() {
        var open = runPlay.orElseThrow();
        int score = open.session().run().score();
        open.session().end(Instant.now());
        open.close();
        runPlay = Optional.empty();
        flow().reload();
        host.note(Optional.of(texts().get(HubMsg.RUN_ENDED, score)));
        host.show(new Flow.Main());
    }

    /// Leaves the hub for the main menu: the Run is kept, its other Series stop until it is taken up.
    private void saveAndExit() {
        runPlay.ifPresent(open -> {
            open.session().save();
            open.close();
        });
        runPlay = Optional.empty();
        setup = Optional.empty();
        host.show(new Flow.Main());
    }
}
