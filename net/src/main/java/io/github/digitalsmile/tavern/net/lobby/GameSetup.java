package io.github.digitalsmile.tavern.net.lobby;

import io.github.digitalsmile.tavern.host.clock.TimerRules;
import io.github.digitalsmile.tavern.net.lobby.run.RunTerms;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.cup.Field;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// What the host of a multiplayer game sets up (game-flow 7.5, ADR 0199, ADR 0202, ADR 0231).
///
/// @param mode       Classic or Modern
/// @param rules      the rule set: `open`, or `run` (Modern Cups only)
/// @param field      the most entrants: two play one Series; a Cup is a knockout of 4, 8 or 16 or a league of 3
///                   to 8
/// @param format     the Series' format: best of 1, 3 or 5 in Conquest, with its Lineups and Bans
/// @param timers     the turn and mulligan timers
/// @param deckTimer  how long the people have to build their Lineups; empty for no limit
/// @param offFaction how a Modern deck may mix factions; `none` in Classic
/// @param bracket    a Cup's knockout or league
/// @param characters the Characters a Cup's field holds besides its people, at least one place left for a person
/// @param terms      what a `run` plays for: its Stakes, Pot and allowances; unused under `open`
public record GameSetup(Mode mode, MultiplayerRules rules, int field, SeriesFormat format, TimerRules timers,
                        Optional<Duration> deckTimer, OffFaction offFaction, BracketKind bracket,
                        List<CharacterPick> characters, RunTerms terms) {

    /// The fewest and most entrants.
    public static final int MIN_FIELD = 2;
    public static final int MAX_FIELD = 16;
    /// The deck-building timer unless the host picks another.
    public static final Duration DECK_TIMER = Duration.ofMinutes(5);
    /// The turn timer unless the host picks another.
    public static final Duration TURN_TIMER = Duration.ofSeconds(90);
    /// The smallest and largest multiplayer league.
    public static final int MIN_LEAGUE = 3;
    public static final int MAX_LEAGUE = 8;

    public GameSetup {
        Objects.requireNonNull(mode, "mode");
        Objects.requireNonNull(rules, "rules");
        Objects.requireNonNull(format, "format");
        Objects.requireNonNull(timers, "timers");
        Objects.requireNonNull(deckTimer, "deckTimer");
        Objects.requireNonNull(offFaction, "offFaction");
        Objects.requireNonNull(bracket, "bracket");
        characters = List.copyOf(characters);
        Objects.requireNonNull(terms, "terms");
        if (field < MIN_FIELD || field > MAX_FIELD) {
            throw new IllegalArgumentException("a field of " + field + "; " + MIN_FIELD + " to " + MAX_FIELD);
        }
        if (field > MIN_FIELD) {
            if (bracket == BracketKind.KNOCKOUT && !Field.KNOCKOUTS.contains(field)) {
                throw new IllegalArgumentException("a knockout of 4, 8 or 16, not " + field);
            }
            if (bracket == BracketKind.LEAGUE && field > MAX_LEAGUE) {
                throw new IllegalArgumentException("a league of " + MIN_LEAGUE + " to " + MAX_LEAGUE + ", not " + field);
            }
        } else if (!characters.isEmpty()) {
            throw new IllegalArgumentException("Characters enter Cups; a Series is between two people");
        }
        if (characters.size() >= field) {
            throw new IllegalArgumentException(characters.size() + " Characters leave no place in a field of " + field);
        }
        if (rules == MultiplayerRules.RUN && mode != Mode.MODERN) {
            throw new IllegalArgumentException("the run rule set is Modern's");
        }
        if (rules == MultiplayerRules.RUN && field == MIN_FIELD) {
            throw new IllegalArgumentException("a run is a Cup of " + MIN_LEAGUE + " or more");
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
        return cup(mode, BracketKind.KNOCKOUT, MIN_FIELD, format);
    }

    /// A Cup of `field` in `mode` under `open` with the defaults of [#series], and no Characters yet.
    public static GameSetup cup(Mode mode, BracketKind bracket, int field, SeriesFormat format) {
        return new GameSetup(mode, MultiplayerRules.OPEN, field, format,
                TimerRules.multiplayer(Optional.of(TURN_TIMER)), Optional.of(DECK_TIMER),
                mode == Mode.CLASSIC ? OffFaction.NONE : OffFaction.FREE, bracket, List.of(), RunTerms.STANDARD);
    }

    /// A Modern Cup of `field` under `run` with the defaults of [#series] and [RunTerms#STANDARD], and no
    /// Characters yet (ADR 0231).
    public static GameSetup run(BracketKind bracket, int field, SeriesFormat format) {
        return cup(Mode.MODERN, bracket, field, format).withRules(MultiplayerRules.RUN);
    }

    /// Whether the entrants play one Series rather than a Cup.
    public boolean oneSeries() {
        return field == MIN_FIELD;
    }

    /// The most people who may enter: the places the Characters leave.
    public int places() {
        return field - characters.size();
    }

    /// Whether the game is a `run`: Collections, allowances, Stakes and the Pot held on the host.
    public boolean holdsCollections() {
        return rules == MultiplayerRules.RUN;
    }

    /// The rules the people's starting decks are checked against: Classic's; Modern's under `offFaction` at the
    /// standard allowance (game-flow 4.4: outside a Run everyone plays at `S`), or in a `run` at a person's
    /// starting allowance.
    public DeckRules deckRules(RuleSet ruleSet) {
        if (mode == Mode.CLASSIC) {
            return DeckRules.classic(ruleSet);
        }
        return new DeckRules(offFaction, holdsCollections() ? terms.allowances().person() : ruleSet.baseProvisions());
    }

    public GameSetup withRules(MultiplayerRules value) {
        return new GameSetup(mode, value, field, format, timers, deckTimer, offFaction, bracket, characters, terms);
    }

    public GameSetup withDeckTimer(Optional<Duration> value) {
        return new GameSetup(mode, rules, field, format, timers, value, offFaction, bracket, characters, terms);
    }

    public GameSetup withOffFaction(OffFaction value) {
        return new GameSetup(mode, rules, field, format, timers, deckTimer, value, bracket, characters, terms);
    }

    public GameSetup withCharacters(List<CharacterPick> value) {
        return new GameSetup(mode, rules, field, format, timers, deckTimer, offFaction, bracket, value, terms);
    }

    public GameSetup withTerms(RunTerms value) {
        return new GameSetup(mode, rules, field, format, timers, deckTimer, offFaction, bracket, characters, value);
    }
}
