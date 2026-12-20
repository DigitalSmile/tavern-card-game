package io.github.digitalsmile.tavern.app.match.speech;

import io.github.digitalsmile.tavern.app.character.banter.Situation;
import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.match.view.MatchProjection;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.event.Event.MatchEnded;
import io.github.digitalsmile.tavern.rules.event.Event.OrderUsed;
import io.github.digitalsmile.tavern.rules.event.Event.Passed;
import io.github.digitalsmile.tavern.rules.event.Event.RoundEnded;
import io.github.digitalsmile.tavern.rules.event.Event.SpecialPlayed;

import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;

/// What a change of the match gives the Character across the table to speak about (ADR 0158), from
/// its own seat: a pure function of the change's events and its tables before and after.
///
/// In order: the match's end, the round's end, a pass (the player's not forced by an empty hand, or
/// its own), a move that swung the round's scores by [#SWING] or more (its own or the player's),
/// falling [#BEHIND] or more points behind in the round, and any other move, its own or the player's
/// (ADR 0162).
public final class SpeechCue {

    /// How far a move must swing the difference of the scores to be a strong play.
    public static final int SWING = 9;
    /// How far behind the Character must fall for it to remark on it.
    public static final int BEHIND = 15;

    private SpeechCue() {
    }

    /// What `change` gives the Character to speak about, seen from `viewer`'s seat across from it.
    public static Optional<Situation> of(MatchController.Change change, int viewer) {
        return of(change.before(), change.after(), change.events(), viewer);
    }

    /// What `events`, from table `before` to `after`, give the Character to speak about.
    public static Optional<Situation> of(MatchProjection.Table before, MatchProjection.Table after, List<Event> events,
                                         int viewer) {
        int character = 1 - viewer;
        for (var event : events) {
            if (event instanceof MatchEnded(var result, int _, int _) && !result.isDraw()) {
                return Optional.of(result.winner() == character ? Situation.MATCH_WON : Situation.MATCH_LOST);
            }
        }
        for (var event : events) {
            if (event instanceof RoundEnded(int _, int _, int _, var outcome, int _, int _) && !outcome.isDraw()) {
                return Optional.of(outcome.winner() == character ? Situation.ROUND_WON : Situation.ROUND_LOST);
            }
        }
        for (var event : events) {
            if (event instanceof Passed(int player, boolean automatic)) {
                if (player == viewer && !automatic) {
                    return Optional.of(Situation.PLAYER_PASSED);
                }
                if (player == character) {
                    return Optional.of(Situation.PASSED);
                }
            }
        }
        int lead = score(after, character) - score(after, viewer);
        int leadBefore = score(before, character) - score(before, viewer);
        var mover = mover(events);
        if (mover.isPresent()) {
            int swing = (lead - leadBefore) * (mover.getAsInt() == character ? 1 : -1);
            if (swing >= SWING) {
                return Optional.of(mover.getAsInt() == character ? Situation.STRONG_PLAY : Situation.PLAYER_STRONG_PLAY);
            }
        }
        if (lead <= -BEHIND && leadBefore > -BEHIND) {
            return Optional.of(Situation.FALLING_BEHIND);
        }
        // Any other move is remarked on too (ADR 0162).
        return mover.stream().mapToObj(player -> player == character ? Situation.PLAYED : Situation.PLAYER_PLAYED)
                .findFirst();
    }

    /// The round's score of `side` on `table`: the power of its units on the rows.
    static int score(MatchProjection.Table table, int side) {
        return table.views().values().stream()
                .filter(view -> view.side() == side && view.zone().isRow())
                .mapToInt(view -> view.card().map(card -> Math.max(0, card.power())).orElse(0))
                .sum();
    }

    /// Who made the move: the player of its first card, special or Order.
    private static OptionalInt mover(List<Event> events) {
        for (var event : events) {
            switch (event) {
                case CardPlayed(int player, int _, int _, var _, int _) -> {
                    return OptionalInt.of(player);
                }
                case SpecialPlayed(int player, int _, int _) -> {
                    return OptionalInt.of(player);
                }
                case OrderUsed(int player, int _, int _) -> {
                    return OptionalInt.of(player);
                }
                default -> {
                }
            }
        }
        return OptionalInt.empty();
    }
}
