package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.save.SavedGame;
import io.github.digitalsmile.tavern.net.lobby.series.DeckLabel;
import io.github.digitalsmile.tavern.net.lobby.series.MatchScore;
import io.github.digitalsmile.tavern.net.lobby.series.PlayedMatch;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesResult;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesStep;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesView;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Scored;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.SeriesState;
import io.github.digitalsmile.tavern.net.server.HostThread;
import io.github.digitalsmile.tavern.net.server.MatchTable;
import io.github.digitalsmile.tavern.net.server.NoShowException;
import io.github.digitalsmile.tavern.net.server.Peer;
import io.github.digitalsmile.tavern.net.server.clock.Delay;
import io.github.digitalsmile.tavern.profile.record.Rating;
import io.github.digitalsmile.tavern.profile.record.RemoteScore;
import io.github.digitalsmile.tavern.profile.record.Result;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.MatchRead;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.play.MatchSeeds;
import io.github.digitalsmile.tavern.tournament.score.MatchScoring;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.Series;
import io.github.digitalsmile.tavern.tournament.series.SeriesMatch;
import io.github.digitalsmile.tavern.tournament.series.SeriesRules;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;

/// A Series between a lobby's two people over the network (game-flow 7.5, ADR 0200), or in a Cup between a
/// person and a person or a Character (ADR 0202): Conquest as `tournament.series.Series` counts it, the first
/// contender as its entrant A at the first Seat.
///
/// 1. **Stakes.** In a `run` with Stakes (ADR 0231), each entrant stakes a card of the band both cover, or a person
///    declines ([SeriesStakes]); both Stakes are shown before the first Match.
/// 2. **Bans.** Both Lineups are shown, and each entrant bans the format's count of the other's decks.
/// 3. **Picks.** Each entrant picks the deck of the next Match from those it has still to win with,
///    hidden from the other until both have; a single deck left is picked for them.
/// 4. **The Match** is played on a [MatchTable] over the entrants' lobby connections, with the game's
///    timers, the grace to reconnect and the no-show time. Each person gets the replay, their Score
///    against a Remote player and their multiplayer rating's move; a declined Stake halves every Score.
/// 5. A Match **forfeited** (a no-show, or away past the grace) is lost; two forfeits lose the Series.
///    A Match nobody came to is called again, a forfeit for both.
///
/// With a turn timer, a Stake, Ban or pick not made in its time ([#CHOICE_TIME] unless the lobby sets
/// another) is made for the entrant: the cheapest Stake, the other's first deck still standing, their own first
/// deck left.
///
/// A Character bans and picks at once, as in a single-player Cup ([CharacterPlay], [SeriesRules]), and plays its
/// Seat on the host, seeded as in [MatchSeeds#agent]. Its Score against a person counts the person's rating band
/// as `T`; a person's against it counts its Tier ([MatchScoring]), and no multiplayer rating moves (ADR 0202).
/// Entrant A keeps the first Seat in every Match. Spectators who [#watch] it see every Match's public View.
///
/// A paused Cup (ADR 0232) stops it at its next point between Matches ([#pause]): a Stake not settled, a Ban or a
/// pick not made is asked again when it goes on, and a Match under way is played to its end first. [#saved] is
/// what it has done so far, and [#restore] takes it up from there. Used on the lobby's thread only.
final class SeriesHost implements Game {

    /// The time to ban or pick when the game has a turn timer.
    static final Duration CHOICE_TIME = Duration.ofSeconds(60);

    private final Engine engine;
    private final GameSetup setup;
    private final Tables tables;
    private final HostThread thread;
    private final InstantSource time;
    private final Map<Side, Contender> sides = new EnumMap<>(Side.class);
    private final CharacterPlay characters;
    private final Optional<SeriesStakes> stakes;
    private final MatchReader reader;
    private final long seed;
    private final Duration choiceTime;
    private final SplittableRandom viewSeeds;
    private final Runnable changed;
    private final CompletableFuture<SeriesResult> result = new CompletableFuture<>();
    private final Map<Side, String> picks = new EnumMap<>(Side.class);
    private final List<PlayedMatch> played = new ArrayList<>();
    private final List<Replay> replays = new ArrayList<>();
    private final Map<Side, Integer> forfeits = zeros();
    private final Map<Side, Integer> points = zeros();
    private final List<Peer> watchers = new ArrayList<>();
    private Series series;
    private SeriesStep step;
    private Optional<Instant> deadline = Optional.empty();
    /// The time to ban or pick running now.
    private Delay choice = Delay.NONE;
    private int called;
    private Optional<MatchTable> table = Optional.empty();
    private Optional<Side> forfeitedTo = Optional.empty();
    private boolean abandoned;
    private boolean pausing;
    private boolean parked;
    private Runnable onParked = () -> {
    };

    /// @param tables     how the Matches' tables are set: their rules and seeds
    /// @param sides      entrant A, then B
    /// @param characters how the Characters among them play
    /// @param seed       the Series' seed, from which every Match's comes
    /// @param choiceTime the time to ban or pick, when the game has a turn timer
    /// @param changed    called when an entrant's rating moved, so the lobby shows it
    SeriesHost(Engine engine, GameSetup setup, Tables tables, HostThread thread, InstantSource time,
               List<Contender> sides, CharacterPlay characters, long seed, Duration choiceTime, Runnable changed) {
        this(engine, setup, tables, thread, time, sides, characters, Optional.empty(), seed, choiceTime, changed);
    }

    /// @param stakes the Stake step of a `run`'s Series with Stakes; empty for one played for nothing
    SeriesHost(Engine engine, GameSetup setup, Tables tables, HostThread thread, InstantSource time,
               List<Contender> sides, CharacterPlay characters, Optional<SeriesStakes> stakes, long seed,
               Duration choiceTime, Runnable changed) {
        this.engine = Objects.requireNonNull(engine, "engine");
        this.setup = Objects.requireNonNull(setup, "setup");
        this.tables = Objects.requireNonNull(tables, "tables");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.time = Objects.requireNonNull(time, "time");
        if (sides.size() != 2) {
            throw new IllegalArgumentException("a Series of " + sides.size());
        }
        for (var side : Side.values()) {
            this.sides.put(side, Objects.requireNonNull(sides.get(side.ordinal()), "sides"));
        }
        if (this.sides.values().stream().noneMatch(side -> side instanceof Contender.Person)) {
            throw new IllegalArgumentException("two Characters play headless");
        }
        this.characters = Objects.requireNonNull(characters, "characters");
        this.stakes = Objects.requireNonNull(stakes, "stakes");
        this.seed = seed;
        this.choiceTime = Objects.requireNonNull(choiceTime, "choiceTime");
        viewSeeds = new SplittableRandom(seed);
        this.changed = Objects.requireNonNull(changed, "changed");
        reader = new MatchReader(engine, engine.catalog());
        series = Series.of(setup.format(), lineup(Side.A), lineup(Side.B));
    }

    /// Starts the Series: the Stakes, the Bans, or the first picks.
    void start() {
        if (stakes.isPresent() && !stakes.get().settled()) {
            choose(SeriesStep.STAKES);
        } else {
            bans();
        }
    }

    /// What the Series is played for: both Stakes held, or none and why.
    Escrow escrow() {
        return stakes.flatMap(SeriesStakes::escrow).orElse(new Escrow.Unstaked(Escrow.Why.STAKES_OFF));
    }

    /// The Bans, or the first picks when the format has none.
    private void bans() {
        if (setup.format().bans() > 0) {
            for (var side : Side.values()) {
                if (character(side).isPresent()) {
                    series = SeriesRules.bans(series, side, characters.choices()::ban);
                }
            }
            if (series.bansDone()) {
                picks();
            } else {
                choose(SeriesStep.BANS);
            }
        } else {
            picks();
        }
    }

    CompletableFuture<SeriesResult> result() {
        return result;
    }

    boolean over() {
        return step == SeriesStep.OVER;
    }

    // ---------------------------------------------------------------- the entrants

    /// `entrant` stakes `stake`, or declines when empty; a Stake that cannot be is answered with the Series.
    @Override
    public void stake(Member entrant, Optional<Stake> stake) {
        var side = side(entrant);
        if (!parked && step == SeriesStep.STAKES && stakes.orElseThrow().put(side, stake)) {
            if (stakes.get().settled()) {
                bans();
            } else {
                broadcast();
            }
        } else {
            entrant.send(new SeriesState(view(entrant)));
        }
    }

    /// `entrant` bans `deck` of the other's Lineup; a Ban that cannot be is answered with the Series.
    @Override
    public void ban(Member entrant, String deck) {
        var side = side(entrant);
        if (!parked && step == SeriesStep.BANS && series.bansLeft(side)) {
            try {
                series = series.ban(side, deck);
            } catch (IllegalArgumentException | IllegalStateException _) {
                entrant.send(new SeriesState(view(entrant)));
                return;
            }
            if (series.bansDone()) {
                picks();
            } else {
                broadcast();
            }
        } else {
            entrant.send(new SeriesState(view(entrant)));
        }
    }

    /// `entrant` plays `deck` in the next Match; a pick that cannot be is answered with the Series.
    @Override
    public void pick(Member entrant, String deck) {
        var side = side(entrant);
        if (!parked && step == SeriesStep.PICKS && !picks.containsKey(side)
                && series.remaining(side).find(deck).isPresent()) {
            picks.put(side, deck);
            if (picks.size() == 2) {
                call();
            } else {
                broadcast();
            }
        } else {
            entrant.send(new SeriesState(view(entrant)));
        }
    }

    /// `entrant` came back, or opened a newer connection: they get the Series and their Seat.
    @Override
    public void connected(Member entrant) {
        entrant.send(new SeriesState(view(entrant)));
        table.filter(open -> !open.done()).ifPresent(open -> join(open, entrant));
    }

    /// `peer` left: their Seat waits for them, for the grace; a spectator stops watching.
    @Override
    public void left(Peer peer) {
        watchers.remove(peer);
        table.ifPresent(open -> open.left(peer));
    }

    /// Whether `peer` plays the Match on.
    @Override
    public boolean seats(Peer peer) {
        return table.map(open -> open.seats(peer)).orElse(false);
    }

    @Override
    public void act(Peer peer, int sequence, Action action) {
        table.orElseThrow().act(peer, sequence, action);
    }

    @Override
    public void concede(Peer peer) {
        table.orElseThrow().concede(peer);
    }

    /// `peer` watches the Series: the Match under way from its latest public View, and every Match after it.
    void watch(Peer peer) {
        if (watchers.contains(peer)) {
            return;
        }
        watchers.add(peer);
        table.filter(open -> !open.done()).ifPresent(open -> open.watch(peer));
    }

    /// Whether `entrant` plays in this Series.
    boolean has(Member entrant) {
        return sides.values().stream()
                .anyMatch(side -> side instanceof Contender.Person(var person) && person == entrant);
    }

    /// The Cup is paused: the Series stops now, or once the Match under way ends, and `parked` hears it then. A
    /// Series that ends with that Match is over instead, and never parks.
    void pause(Runnable parked) {
        pausing = true;
        onParked = Objects.requireNonNull(parked, "parked");
        if (table.isEmpty() && step != SeriesStep.OVER) {
            park();
        }
    }

    /// Whether the Series stopped for a pause.
    boolean parked() {
        return parked;
    }

    private void park() {
        parked = true;
        choice.cancel();
        deadline = Optional.empty();
        picks.clear();
        onParked.run();
    }

    /// What the Series has done so far, stopped for a pause, as `fixture` of its Cup.
    SavedGame.Underway saved(int round, int slot) {
        return new SavedGame.Underway(round, slot, SavedGame.Deck.of(series.lineupA()),
                SavedGame.Deck.of(series.lineupB()), series.bannedA(), series.bannedB(), series.matches(), played,
                replays, Pair.of(forfeits::get), Pair.of(points::get), stakes.flatMap(SeriesStakes::escrow), called);
    }

    /// Takes the Series up from `saved`, before it starts again: its Lineups as it began, its Bans and Matches, and
    /// its seeds where they stood.
    void restore(SavedGame.Underway saved, Lineup a, Lineup b) {
        series = new Series(setup.format(), a, b, saved.bannedA(), saved.bannedB(), saved.matches());
        played.addAll(saved.played());
        replays.addAll(saved.replays());
        for (var side : Side.values()) {
            forfeits.put(side, saved.forfeits().get(side));
            points.put(side, saved.points().get(side));
        }
        for (; called < saved.called(); called++) {
            viewSeeds.nextLong();
        }
    }

    /// The lobby closed: the Match and the Series end where they are.
    @Override
    public void abandon(Throwable why) {
        abandoned = true;
        table.ifPresent(open -> open.abandon(why));
        result.completeExceptionally(why);
    }

    // ---------------------------------------------------------------- the steps

    /// Asks every entrant for the Ban or pick of `next`, with its time when the game has a turn timer.
    private void choose(SeriesStep next) {
        step = next;
        choice.cancel();
        deadline = Optional.empty();
        if (setup.timers().turn().isPresent()) {
            deadline = Optional.of(time.instant().plus(choiceTime));
            choice = thread.later(choiceTime, () -> {
                if (!abandoned) {
                    chooseForThem();
                }
            });
        }
        broadcast();
    }

    /// The time to ban or pick ran out: it is made for whoever has not.
    private void chooseForThem() {
        switch (step) {
            case STAKES -> {
                stakes.orElseThrow().timeout();
                bans();
            }
            case BANS -> {
                for (var side : Side.values()) {
                    while (series.bansLeft(side)) {
                        var target = side.other();
                        var standing = series.lineup(target).decks().stream().map(PredefinedDeck::id)
                                .filter(id -> !series.banned(target).contains(id)).findFirst().orElseThrow();
                        series = series.ban(side, standing);
                    }
                }
                picks();
            }
            case PICKS -> {
                for (var side : Side.values()) {
                    picks.putIfAbsent(side, series.remaining(side).decks().getFirst().id());
                }
                call();
            }
            case MATCH, OVER -> {
                // nothing to choose
            }
        }
    }

    /// The picks of the next Match; a single deck left is picked at once, and a Character picks at once.
    private void picks() {
        picks.clear();
        for (var side : Side.values()) {
            var left = series.remaining(side);
            var character = character(side);
            if (character.isPresent()) {
                picks.put(side, characters.choices().play(character.get(), left).id());
            } else if (left.size() == 1) {
                picks.put(side, left.decks().getFirst().id());
            }
        }
        if (picks.size() == 2) {
            call();
        } else {
            choose(SeriesStep.PICKS);
        }
    }

    /// Calls the Match of the picked decks: its table opens and the entrants here take their Seats.
    private void call() {
        step = SeriesStep.MATCH;
        choice.cancel();
        deadline = Optional.empty();
        long matchSeed = MatchSeeds.of(seed, called++);
        var matchSetup = new MatchSetup(RuleSet.STANDARD, matchSeed, deck(Side.A), deck(Side.B));
        var builder = tables.table(engine, matchSetup).timers(setup.timers()).viewSeed(viewSeeds.nextLong())
                .thinking(characters.thinking());
        var agents = characters.agents(engine);
        for (var side : Side.values()) {
            var seat = seat(side);
            switch (sides.get(side)) {
                case Contender.Person(var entrant) -> builder.remote(seat, entrant.id());
                case Contender.Character(var character, _) -> builder.character(seat, agents.agent(
                        character.withDeck(series.lineup(side).find(picks.get(side)).orElseThrow()),
                        MatchSeeds.agent(matchSeed, seat), seat));
            }
        }
        var open = builder.open(thread);
        table = Optional.of(open);
        broadcast();
        people().filter(Member::present).forEach(entrant -> join(open, entrant));
        watchers.forEach(open::watch);
        open.finished().whenComplete((replay, error) -> thread.post(() -> ended(open, replay, error)));
    }

    private void join(MatchTable open, Member entrant) {
        entrant.peer().ifPresent(peer -> open.join(entrant.id(), peer));
    }

    private void ended(MatchTable open, Replay replay, Throwable error) {
        if (abandoned || table.orElse(null) != open) {
            return;
        }
        table = Optional.empty();
        var cause = error instanceof CompletionException wrapped ? wrapped.getCause() : error;
        if (cause instanceof NoShowException) {
            // nobody came: a forfeit each, and the Match is called again
            forfeits.replaceAll((_, count) -> count + 1);
            if (!decided()) {
                if (pausing) {
                    park();
                } else {
                    call();
                }
            }
            return;
        }
        if (cause != null) {
            abandon(cause);
            return;
        }
        var reads = new EnumMap<Side, MatchRead>(Side.class);
        for (var side : Side.values()) {
            reads.put(side, reader.read(replay, seat(side).player()));
        }
        var winner = SeriesRules.winner(Result.of(reads.get(Side.A)), Side.A);
        var forfeiting = open.forfeited();
        forfeiting.forEach(seat -> forfeits.merge(side(seat), 1, Integer::sum));
        int index = played.size();
        series = series.play(new SeriesMatch(picks.get(Side.A), picks.get(Side.B), winner));
        played.add(new PlayedMatch(picks.get(Side.A), picks.get(Side.B), winner, !forfeiting.isEmpty()));
        replays.add(replay);
        score(index, reads);
        if (!decided()) {
            if (series.over()) {
                finish();
            } else if (pausing) {
                park();
            } else {
                picks();
            }
        }
    }

    /// Each side's Score against the other: a person's against a person with `E` and their ratings' move, from
    /// the ratings before it; against a Character with its Tier, the rating kept (ADR 0202). A Character's
    /// counts the person's rating band. A declined Stake halves each (`F`, ADR 0231).
    private void score(int index, Map<Side, MatchRead> reads) {
        boolean declined = escrow().declined();
        var before = new EnumMap<Side, Integer>(Side.class);
        for (var side : Side.values()) {
            before.put(side, switch (sides.get(side)) {
                case Contender.Person(var entrant) -> entrant.rating();
                case Contender.Character _ -> 0;
            });
        }
        for (var side : Side.values()) {
            var read = reads.get(side);
            var result = Result.of(read);
            int mine = before.get(side);
            int theirs = before.get(side.other());
            switch (sides.get(side)) {
                case Contender.Person(var entrant) -> {
                    int earned;
                    int factor;
                    int after = mine;
                    if (sides.get(side.other()) instanceof Contender.Character(var character, _)) {
                        earned = MatchScoring.score(read, character.tier(), declined).points();
                        factor = (int) Math.round(100 * character.tier().scoreFactor());
                    } else {
                        var score = new RemoteScore(mine, theirs, result, declined, read.margin());
                        earned = score.points();
                        factor = (int) Math.round(100 * score.factor());
                        after = new Rating(mine).after(theirs, result).elo();
                        entrant.rating(after);
                    }
                    points.merge(side, earned, Integer::sum);
                    entrant.send(new Scored(new MatchScore(index, result, earned, factor, mine, after)));
                }
                case Contender.Character _ -> points.merge(side,
                        MatchScoring.score(read, new Rating(theirs).band(), declined).points(), Integer::sum);
            }
        }
        changed.run();
    }

    /// Whether two forfeits decided the Series; it is over then.
    private boolean decided() {
        boolean a = forfeits.get(Side.A) >= 2;
        boolean b = forfeits.get(Side.B) >= 2;
        if (!a && !b) {
            return false;
        }
        forfeitedTo = a && b ? Optional.empty() : Optional.of(a ? Side.B : Side.A);
        finish();
        return true;
    }

    private void finish() {
        step = SeriesStep.OVER;
        deadline = Optional.empty();
        broadcast();
        result.complete(new SeriesResult(winner(), played, replays, Pair.of(forfeits::get), Pair.of(points::get),
                escrow()));
    }

    private Optional<Side> winner() {
        if (forfeits.values().stream().anyMatch(count -> count >= 2)) {
            return forfeitedTo;
        }
        return series.winner();
    }

    // ---------------------------------------------------------------- views

    void broadcast() {
        people().forEach(entrant -> entrant.send(new SeriesState(view(entrant))));
    }

    private Stream<Member> people() {
        return sides.values().stream().<Member>mapMulti((side, into) -> {
            if (side instanceof Contender.Person(var entrant)) {
                into.accept(entrant);
            }
        });
    }

    /// The Character at `side`, if one plays it.
    private Optional<CharacterProfile> character(Side side) {
        return sides.get(side) instanceof Contender.Character(var character, _) ? Optional.of(character)
                : Optional.empty();
    }

    SeriesView view(Member you) {
        var side = side(you);
        Pair<Boolean> chosen = switch (step) {
            case STAKES -> Pair.of(each -> stakes.orElseThrow().chosen(each));
            case BANS -> Pair.of(each -> !series.bansLeft(each));
            case PICKS -> Pair.of(picks::containsKey);
            case MATCH, OVER -> new Pair<>(true, true);
        };
        var left = deadline.map(end -> {
            var remaining = Duration.between(time.instant(), end);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        });
        return new SeriesView(setup.format(), Pair.of(this::labels), Pair.of(series::banned), played, step, side,
                chosen, step == SeriesStep.PICKS ? Optional.ofNullable(picks.get(side)) : Optional.empty(), left,
                step == SeriesStep.OVER ? winner() : Optional.empty(), Pair.of(forfeits::get),
                stakes.map(found -> found.view(side)));
    }

    private List<DeckLabel> labels(Side side) {
        return series.lineup(side).decks().stream().map(DeckLabel::of).toList();
    }

    private Side side(Member entrant) {
        for (var side : Side.values()) {
            if (sides.get(side) instanceof Contender.Person(var person) && person == entrant) {
                return side;
            }
        }
        throw new IllegalArgumentException(entrant.name() + " is not in the Series");
    }

    private Lineup lineup(Side side) {
        return sides.get(side).lineup();
    }

    private Deck deck(Side side) {
        return series.lineup(side).find(picks.get(side)).orElseThrow().deck(engine.catalog());
    }

    /// Entrant A plays the first Seat in every Match, B the second.
    private static Seat seat(Side side) {
        return side == Side.A ? Seat.FIRST : Seat.SECOND;
    }

    private static Side side(Seat seat) {
        return seat == Seat.FIRST ? Side.A : Side.B;
    }

    private static Map<Side, Integer> zeros() {
        var counts = new EnumMap<Side, Integer>(Side.class);
        for (var side : Side.values()) {
            counts.put(side, 0);
        }
        return counts;
    }

    /// How the Series' tables are made: the lobby's rules for the grace, the no-show time and the
    /// views' checks.
    @FunctionalInterface
    interface Tables {

        MatchTable.Builder table(Engine engine, MatchSetup setup);
    }
}
