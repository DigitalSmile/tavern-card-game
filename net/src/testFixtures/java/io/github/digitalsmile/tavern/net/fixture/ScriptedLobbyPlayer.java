package io.github.digitalsmile.tavern.net.fixture;

import io.github.digitalsmile.tavern.host.fixture.Eventually;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.net.lobby.LobbyView;
import io.github.digitalsmile.tavern.net.lobby.client.LobbyClient;
import io.github.digitalsmile.tavern.net.lobby.cup.CupView;
import io.github.digitalsmile.tavern.net.lobby.run.HoldingView;
import io.github.digitalsmile.tavern.net.lobby.run.StakeView;
import io.github.digitalsmile.tavern.net.lobby.series.DeckLabel;
import io.github.digitalsmile.tavern.net.lobby.series.MatchScore;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesStep;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesView;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.Predicate;

/// A person in a lobby who plays a Series by themselves: in a `run` stakes the cheapest Stake (or as told,
/// ADR 0231), bans the other's first deck still standing, picks their own first deck left, and plays every Match
/// at random. It keeps everything the lobby tells them, a Cup's views and what they hold in a `run` too
/// (ADR 0202).
public final class ScriptedLobbyPlayer implements LobbyClient.Listener, PlayerOccupant {

    public final SeenLobbies lobby = new SeenLobbies();
    public final List<SeriesView> series = new CopyOnWriteArrayList<>();
    public final List<MatchScore> scores = new CopyOnWriteArrayList<>();
    public final List<Replay> replays = new CopyOnWriteArrayList<>();
    public final List<View> views = new CopyOnWriteArrayList<>();
    public final List<CupView> cups = new CopyOnWriteArrayList<>();
    public final List<HoldingView> holdings = new CopyOnWriteArrayList<>();
    /// The games a pause saved, as the host named them (ADR 0232).
    public final List<Optional<String>> pauses = new CopyOnWriteArrayList<>();
    private final RandomPlayer random;
    private final Predicate<View> leaveAt;
    private volatile LobbyClient client;
    private volatile boolean left;
    /// The Series (from 0) whose prompts are held until [#release]; −1 for none.
    private volatile int holdIn = -1;
    private volatile int seriesStarted = -1;
    /// What they stake when a `run`'s Series asks; empty to decline.
    private volatile Function<StakeView, Optional<Stake>> staking =
            view -> view.options().stream().findFirst();
    private volatile boolean ignoreStakes;

    /// @param leaveAt the View after which the person drops their connection, once
    public ScriptedLobbyPlayer(long seed, Predicate<View> leaveAt) {
        random = new RandomPlayer(seed);
        this.leaveAt = leaveAt;
    }

    public ScriptedLobbyPlayer(long seed) {
        this(seed, _ -> false);
    }

    /// The client that sends this person's Bans and picks.
    public void attach(LobbyClient value) {
        client = value;
    }

    /// Whether they dropped their connection.
    public boolean left() {
        return left;
    }

    @Override
    public void lobby(LobbyView view) {
        lobby.accept(view);
    }

    /// Stakes as `value` says when a `run`'s Series asks, declining when it answers empty.
    public void staking(Function<StakeView, Optional<Stake>> value) {
        staking = value;
    }

    /// Never answers a `run`'s Stake step: the host's choice time decides for them.
    public void ignoreStakes() {
        ignoreStakes = true;
    }

    /// Holds every prompt of their Series `number` (from 0) until [#release]: a test does something meanwhile.
    public void holdIn(int number) {
        holdIn = number;
    }

    /// Answers the held prompt and the ones after it.
    public void release() {
        holdIn = -1;
        client.prompt().flatMap(random::act).ifPresent(client::submit);
    }

    /// Whether a prompt is held.
    public boolean holding() {
        return holdIn >= 0 && holdIn == seriesStarted && client.prompt().isPresent();
    }

    @Override
    public void series(SeriesView view) {
        if (view.step() != SeriesStep.OVER && (series.isEmpty() || series.getLast().step() == SeriesStep.OVER)) {
            seriesStarted++;
        }
        series.add(view);
        var you = view.you();
        if (view.chosen().get(you) || client == null) {
            return;
        }
        if (view.step() == SeriesStep.STAKES) {
            if (!ignoreStakes) {
                view.stakes().ifPresent(stakes -> client.stake(staking.apply(stakes)));
            }
        } else if (view.step() == SeriesStep.BANS) {
            var other = you.other();
            view.lineups().get(other).stream().map(DeckLabel::id).filter(id -> !view.banned().get(other).contains(id))
                    .findFirst().ifPresent(client::ban);
        } else if (view.step() == SeriesStep.PICKS && view.picked().isEmpty()) {
            remaining(view).stream().findFirst().ifPresent(client::pick);
        }
    }

    /// The decks `view`'s client has still to win with.
    private static List<String> remaining(SeriesView view) {
        var you = view.you();
        var gone = new HashSet<>(view.banned().get(you));
        for (var match : view.matches()) {
            if (match.winner().equals(Optional.of(you))) {
                gone.add(you == Side.A ? match.deckA() : match.deckB());
            }
        }
        return view.lineups().get(you).stream().map(DeckLabel::id).filter(id -> !gone.contains(id)).toList();
    }

    @Override
    public void scored(MatchScore score) {
        scores.add(score);
    }

    @Override
    public void cup(CupView view) {
        cups.add(view);
    }

    @Override
    public void holding(HoldingView view) {
        holdings.add(view);
    }

    @Override
    public void paused(Optional<String> game) {
        pauses.add(game);
    }

    /// Waits until they saw the Series over: its last Score and replay came before.
    public void awaitOver() throws InterruptedException {
        await(() -> !series.isEmpty() && series.getLast().step() == SeriesStep.OVER, "the Series over");
    }

    /// Waits until `done` holds: what the host sent before a result completed may still be on its way.
    public static void await(BooleanSupplier done, String what) {
        Eventually.until(done, what);
    }

    @Override
    public void released(Replay replay) {
        replays.add(replay);
    }

    @Override
    public void see(View view) {
        views.add(view);
        if (!left && leaveAt.test(view)) {
            left = true;
            client.close();
        }
    }

    @Override
    public Optional<Action> act(Prompt prompt) {
        return left || holdIn == seriesStarted ? Optional.empty() : random.act(prompt);
    }
}
