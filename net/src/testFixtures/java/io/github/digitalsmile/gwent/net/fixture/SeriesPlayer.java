package io.github.digitalsmile.gwent.net.fixture;

import io.github.digitalsmile.gwent.host.seat.PlayerOccupant;
import io.github.digitalsmile.gwent.host.seat.Prompt;
import io.github.digitalsmile.gwent.host.seat.RandomPlayer;
import io.github.digitalsmile.gwent.host.view.View;
import io.github.digitalsmile.gwent.net.lobby.LobbyView;
import io.github.digitalsmile.gwent.net.lobby.client.LobbyClient;
import io.github.digitalsmile.gwent.net.lobby.series.DeckLabel;
import io.github.digitalsmile.gwent.net.lobby.series.MatchScore;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesStep;
import io.github.digitalsmile.gwent.net.lobby.series.SeriesView;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.replay.Replay;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;

/// A person in a lobby who plays a Series by themselves: bans the other's first deck still standing,
/// picks their own first deck left, and plays every Match at random. It keeps everything the lobby
/// tells them.
public final class SeriesPlayer implements LobbyClient.Listener, PlayerOccupant {

    public final LobbyViews lobby = new LobbyViews();
    public final List<SeriesView> series = new CopyOnWriteArrayList<>();
    public final List<MatchScore> scores = new CopyOnWriteArrayList<>();
    public final List<Replay> replays = new CopyOnWriteArrayList<>();
    public final List<View> views = new CopyOnWriteArrayList<>();
    private final RandomPlayer random;
    private final Predicate<View> leaveAt;
    private volatile LobbyClient client;
    private volatile boolean left;

    /// @param leaveAt the View after which the person drops their connection, once
    public SeriesPlayer(long seed, Predicate<View> leaveAt) {
        random = new RandomPlayer(seed);
        this.leaveAt = leaveAt;
    }

    public SeriesPlayer(long seed) {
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

    @Override
    public void series(SeriesView view) {
        series.add(view);
        var you = view.you();
        if (you < 0 || view.chosen().get(you) || client == null) {
            return;
        }
        if (view.step() == SeriesStep.BANS) {
            var other = 1 - you;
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
                gone.add(you == 0 ? match.deckA() : match.deckB());
            }
        }
        return view.lineups().get(you).stream().map(DeckLabel::id).filter(id -> !gone.contains(id)).toList();
    }

    @Override
    public void scored(MatchScore score) {
        scores.add(score);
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
        return left ? Optional.empty() : random.act(prompt);
    }
}
