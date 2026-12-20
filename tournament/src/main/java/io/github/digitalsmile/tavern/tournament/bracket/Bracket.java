package io.github.digitalsmile.tavern.tournament.bracket;

import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;

import java.util.List;
import java.util.Optional;

/// The structure of a Cup's Series (game-flow glossary, 7.3; ADR 0167): which Series are scheduled, which
/// are played, and who finished where. A value: [#record] returns the next one.
public sealed interface Bracket permits Knockout, League {

    /// The entrants in seed order, the strongest first.
    List<Entrant> seeded();

    /// The Series played so far, in the order recorded.
    List<Played> played();

    /// Every Series scheduled so far: a knockout schedules a round once the one before it is played.
    List<Fixture> fixtures();

    /// The Series of the current round not played yet.
    List<Fixture> pending();

    /// The Bracket with `fixture` played.
    ///
    /// @throws IllegalArgumentException when it is not pending
    Bracket record(Fixture fixture, SeriesOutcome outcome);

    /// Whether every Series is played.
    boolean over();

    /// The entrants in the order they finished, the winner first; once over.
    List<Entrant> standings();

    /// Where `entrant` finished, once over.
    Placing placing(Entrant entrant);

    /// The empty Bracket of `kind` for `seeded`.
    static Bracket of(BracketKind kind, List<Entrant> seeded) {
        return switch (kind) {
            case KNOCKOUT -> Knockout.of(seeded);
            case LEAGUE -> League.of(seeded);
        };
    }

    /// The pending Series `entrant` plays, if any.
    default Optional<Fixture> pendingFor(Entrant entrant) {
        return pending().stream().filter(fixture -> fixture.has(entrant)).findFirst();
    }

    /// The seed position of `entrant`, from 0.
    default int seed(Entrant entrant) {
        int at = seeded().indexOf(entrant);
        if (at < 0) {
            throw new IllegalArgumentException(entrant.id() + " is not in the Cup");
        }
        return at;
    }
}
