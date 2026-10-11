package io.github.digitalsmile.gwent.net.lobby;

import io.github.digitalsmile.gwent.host.clock.TimerRules;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.rules.deck.DeckRules;
import io.github.digitalsmile.gwent.rules.deck.OffFaction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// What the host of a multiplayer game sets up (game-flow 7.5, ADR 0199).
///
/// @param mode       Classic or Modern
/// @param rules      the rule set: `open`, or `run` (Modern only)
/// @param field      the entrants: two play one Series, three to sixteen a Cup
/// @param format     the Series' format: best of 1, 3 or 5 in Conquest, with its Lineups and Bans
/// @param timers     the turn and mulligan timers
/// @param deckTimer  how long the people have to build their Lineups; empty for no limit
/// @param offFaction how a Modern deck may mix factions; `none` in Classic
public record GameSetup(Mode mode, MultiplayerRules rules, int field, SeriesFormat format, TimerRules timers,
                        Optional<Duration> deckTimer, OffFaction offFaction) {

    /// The fewest and most entrants.
    public static final int MIN_FIELD = 2;
    public static final int MAX_FIELD = 16;
    /// The deck-building timers a host may pick besides none.
    public static final List<Duration> DECK_TIMERS = List.of(Duration.ofMinutes(3), Duration.ofMinutes(5),
            Duration.ofMinutes(10));
    /// The deck-building timer unless the host picks another.
    public static final Duration DECK_TIMER = Duration.ofMinutes(5);
    /// The turn timer unless the host picks another.
    public static final Duration TURN_TIMER = Duration.ofSeconds(90);

    public GameSetup {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(timers, "timers");
        Objects.requireNonNull(deckTimer, "deckTimer");
        Objects.requireNonNull(offFaction, "offFaction");
        if (field < MIN_FIELD || field > MAX_FIELD) {
            throw new IllegalArgumentException("a field of " + field + "; " + MIN_FIELD + " to " + MAX_FIELD);
        }
        if (rules == MultiplayerRules.RUN && mode != Mode.MODERN) {
            throw new IllegalArgumentException("the run rule set is Modern's");
        }
        if (mode == Mode.CLASSIC && offFaction != OffFaction.NONE) {
            throw new IllegalArgumentException("Classic decks are of one faction");
        }
        deckTimer.ifPresent(duration -> {
            if (duration.isNegative() || duration.isZero()) {
                throw new IllegalArgumentException("a deck-building timer of " + duration);
            }
        });
    }

    /// A Series of two people in `mode` under `open`, with the default timers: 90 s turns, the 45 s
    /// mulligan and 5 minutes to build; Modern decks mix factions freely.
    public static GameSetup series(Mode mode, SeriesFormat format) {
        return new GameSetup(mode, MultiplayerRules.OPEN, MIN_FIELD, format,
                TimerRules.multiplayer(Optional.of(TURN_TIMER)), Optional.of(DECK_TIMER),
                mode == Mode.CLASSIC ? OffFaction.NONE : OffFaction.FREE);
    }

    /// Whether the entrants play one Series rather than a Cup.
    public boolean oneSeries() {
        return field == MIN_FIELD;
    }

    /// The rules every entrant's decks are checked against: Classic's, or Modern's at the standard
    /// allowance under `offFaction` (game-flow 4.4: outside a Run everyone plays at `S`).
    public DeckRules deckRules(RuleSet ruleSet) {
        return mode == Mode.CLASSIC ? DeckRules.classic(ruleSet)
                : new DeckRules(offFaction, ruleSet.baseProvisions());
    }

    public GameSetup withTimers(TimerRules value) {
        return new GameSetup(mode, rules, field, format, value, deckTimer, offFaction);
    }

    public GameSetup withDeckTimer(Optional<Duration> value) {
        return new GameSetup(mode, rules, field, format, timers, value, offFaction);
    }

    public GameSetup withOffFaction(OffFaction value) {
        return new GameSetup(mode, rules, field, format, timers, deckTimer, value);
    }
}
