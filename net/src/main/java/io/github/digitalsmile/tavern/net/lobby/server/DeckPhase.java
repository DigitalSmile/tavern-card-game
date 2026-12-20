package io.github.digitalsmile.tavern.net.lobby.server;

import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Illegal;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck.Checked.Legal;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupCheck;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.tavern.net.server.HostThread;
import io.github.digitalsmile.tavern.net.server.clock.Delay;
import io.github.digitalsmile.tavern.tournament.collection.Holding;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.stake.Stake;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/// A lobby's Deck phase (game-flow 7.5, ADR 0199): everyone builds their Lineup at the same time, hidden from
/// the others, and the host's Deck validator checks each one ([LineupCheck]); each person hears their Lineup's
/// problems, or none. When the deck timer runs out, a person without a Lineup gets the starter decks (in a `run`
/// those the Deck builder suggests from the Starter pool). A later Cup keeps or rebuilds the previous Lineups
/// using the carried Holdings. A fallback pays nothing into the Pot. When every Lineup is in, the lobby plays.
/// Used on the lobby's thread only.
final class DeckPhase {

    private final GameSetup setup;
    private final LineupCheck check;
    private final HostThread thread;
    private final InstantSource time;
    private final LobbyGathering gathering;
    private final Runnable changed;
    private final Consumer<Optional<Holdings>> done;
    private final Map<Member, Legal> next = new HashMap<>();
    private Optional<Holdings> holdings = Optional.empty();
    private Optional<Instant> deadline = Optional.empty();
    private Delay timer = Delay.NONE;

    /// @param changed called when the lobby's view changed, so everyone sees it
    /// @param done    called when every Lineup is in, with any Holdings carried to this Cup
    DeckPhase(GameSetup setup, LineupCheck check, HostThread thread, InstantSource time, LobbyGathering gathering,
              Runnable changed, Consumer<Optional<Holdings>> done) {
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
        open(Optional.empty());
    }

    /// The next Cup begins from the previous one's Holdings. Keep the old Lineups available until everyone has one.
    void open(Holdings carried) {
        open(Optional.of(carried));
    }

    private void open(Optional<Holdings> carried) {
        gathering.phase(LobbyPhase.DECKS);
        holdings = carried;
        next.clear();
        if (holdings.isEmpty()) {
            gathering.entrants().forEach(Member::clearLineup);
        }
        timer.cancel();
        deadline = Optional.empty();
        setup.deckTimer().ifPresent(length -> {
            deadline = Optional.of(time.instant().plus(length));
            timer = thread.later(length, this::due);
        });
        changed.run();
    }

    /// `entrant` submits `decks` and, in a `run`, their Pot payment `pot`: a legal Lineup is theirs, and the last
    /// one in ends the phase.
    void submit(Member entrant, List<DeckChoice> decks, Optional<Stake> pot) {
        switch (check.check(setup, decks, pot, holding(entrant))) {
            case Legal accepted -> {
                if (holdings.isPresent()) {
                    next.put(entrant, accepted);
                } else {
                    entrant.lineup(accepted.lineup(), accepted.pot());
                }
                entrant.send(new LineupChecked(List.of()));
                if (gathering.entrants().stream().allMatch(this::submitted)) {
                    close();
                } else {
                    changed.run();
                }
            }
            case Illegal(var problems) -> entrant.send(new LineupChecked(problems));
        }
    }

    boolean submitted(Member member) {
        return holdings.isPresent() ? next.containsKey(member) : member.hasLineup();
    }

    private Optional<Holding> holding(Member member) {
        return holdings.map(carried -> carried.of(new Entrant.Person(gathering.entrants().indexOf(member))));
    }

    /// The time the deck timer has left, while it runs; never negative.
    Optional<Duration> left() {
        return deadline.map(end -> {
            var remaining = Duration.between(time.instant(), end);
            return remaining.isNegative() ? Duration.ZERO : remaining;
        });
    }

    /// The deck timer ran out: fill Lineups from the Starter pool or the carried Holdings.
    private void due() {
        if (gathering.phase() != LobbyPhase.DECKS) {
            return;
        }
        if (holdings.isPresent()) {
            for (var entrant : gathering.entrants()) {
                if (!submitted(entrant)) {
                    check.fallback(setup, entrant.lineup().orElseThrow(), holding(entrant).orElseThrow())
                            .ifPresent(lineup -> next.put(entrant, new Legal(lineup, Optional.empty())));
                }
            }
            if (gathering.entrants().stream().allMatch(this::submitted)) {
                close();
            } else {
                deadline = Optional.empty();
                changed.run();
            }
            return;
        }
        for (var entrant : gathering.entrants()) {
            if (!entrant.hasLineup()) {
                switch (check.check(setup, check.fallback(setup))) {
                    case Legal(var lineup, var payment) -> entrant.lineup(lineup, payment);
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
        timer.cancel();
        next.forEach((entrant, accepted) -> entrant.lineup(accepted.lineup(), accepted.pot()));
        next.clear();
        var carried = holdings;
        holdings = Optional.empty();
        done.accept(carried);
    }
}
