package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.net.lobby.GameSetup;
import io.github.digitalsmile.gwent.net.lobby.LobbyPhase;
import io.github.digitalsmile.gwent.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Illegal;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.gwent.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.gwent.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.gwent.net.server.HostThread;
import io.github.digitalsmile.gwent.net.server.clock.Delay;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A lobby's Deck phase (game-flow 7.5, ADR 0199): everyone builds their Lineup at the same time, hidden from
/// the others, and the host's Deck validator checks each one ([LineupCheck]); each person hears their Lineup's
/// problems, or none. When the deck timer runs out, a person without a Lineup gets the starter decks. When every
/// Lineup is in, the lobby plays. Used on the lobby's thread only.
final class DeckPhase {

    private final GameSetup setup;
    private final LineupCheck check;
    private final HostThread thread;
    private final InstantSource time;
    private final LobbyGathering gathering;
    private final Runnable changed;
    private final Runnable done;
    private Optional<Instant> deadline = Optional.empty();
    private Delay timer = Delay.NONE;

    /// @param changed called when the lobby's view changed, so everyone sees it
    /// @param done    called when every Lineup is in
    DeckPhase(GameSetup setup, LineupCheck check, HostThread thread, InstantSource time, LobbyGathering gathering,
              Runnable changed, Runnable done) {
        this.setup = Objects.requireNonNull(setup, "setup");
        this.check = Objects.requireNonNull(check, "check");
        this.thread = Objects.requireNonNull(thread, "thread");
        this.time = Objects.requireNonNull(time, "time");
        this.gathering = Objects.requireNonNull(gathering, "gathering");
        this.changed = Objects.requireNonNull(changed, "changed");
        this.done = Objects.requireNonNull(done, "done");
    }

    /// The Deck phase begins: everyone builds, under the deck timer.
    void open() {
        gathering.phase(LobbyPhase.DECKS);
        gathering.entrants().forEach(Member::clearLineup);
        timer.cancel();
        deadline = Optional.empty();
        setup.deckTimer().ifPresent(length -> {
            deadline = Optional.of(time.instant().plus(length));
            timer = thread.later(length, this::due);
        });
        changed.run();
    }

    /// `entrant` submits `decks`: a legal Lineup is theirs, and the last one in ends the phase.
    void submit(Member entrant, List<DeckChoice> decks) {
        switch (check.check(setup, decks)) {
            case Legal(var lineup) -> {
                entrant.lineup(lineup);
                entrant.send(new LineupChecked(List.of()));
                if (gathering.entrants().stream().allMatch(Member::hasLineup)) {
                    close();
                } else {
                    changed.run();
                }
            }
            case Illegal(var problems) -> entrant.send(new LineupChecked(problems));
        }
    }

    /// The time the deck timer has left, while it runs; never negative.
    Optional<Duration> left() {
        return deadline.map(end -> {
            var remaining = Duration.between(time.instant(), end);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        });
    }

    /// The deck timer ran out: a person without a Lineup plays the starter decks.
    private void due() {
        if (gathering.phase() != LobbyPhase.DECKS) {
            return;
        }
        for (var entrant : gathering.entrants()) {
            if (!entrant.hasLineup()) {
                switch (check.check(setup, check.fallback(setup))) {
                    case Legal(var lineup) -> entrant.lineup(lineup);
                    case Illegal(var problems) ->
                            throw new IllegalStateException("the starter decks are refused: " + problems);
                }
            }
        }
        close();
    }

    /// Every Lineup is in: the deadline goes, and the lobby plays.
    private void close() {
        deadline = Optional.empty();
        done.run();
    }
}
