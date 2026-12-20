package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.control.Cup;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.DossierDecks;
import io.github.digitalsmile.tavern.tournament.lineup.LineupSource;
import io.github.digitalsmile.tavern.tournament.play.MatchSeeds;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import io.github.digitalsmile.tavern.tournament.series.Series;
import io.github.digitalsmile.tavern.tournament.series.SeriesRules;
import io.github.digitalsmile.tavern.tournament.series.Side;

import java.util.Objects;

/// The player's side of a Series (game-flow 7.3, ADR 0168): the Character across registers its Lineup as it
/// does against another Character, and bans the player's deck with the best record in its Dossier
/// ([CharacterChoices], ADR 0178); the player makes their Bans and picks a deck for each Match. Each Match's
/// seed comes from the Series' as in [MatchSeeds].
///
/// @param lineups the Characters' Lineups
/// @param choices the Characters' Bans and decks
/// @param dossiers the Dossiers' decks read as the pool's
public record PlayerSeries(LineupSource lineups, CharacterChoices choices, DossierDecks dossiers) {

    public PlayerSeries {
        Objects.requireNonNull(lineups, "lineups");
        Objects.requireNonNull(choices, "choices");
        Objects.requireNonNull(dossiers, "dossiers");
    }

    /// The side the player has in `fixture`.
    public static Side side(Fixture fixture) {
        if (fixture.a().equals(Entrant.PLAYER)) {
            return Side.A;
        }
        if (fixture.b().equals(Entrant.PLAYER)) {
            return Side.B;
        }
        throw new IllegalArgumentException("the player does not play " + fixture);
    }

    /// The Character the player meets in `fixture`.
    ///
    /// @throws IllegalArgumentException when the player does not meet a Character in it
    public static CharacterProfile opponent(Fixture fixture) {
        return switch (fixture.entrant(side(fixture).other())) {
            case Entrant.Seated(var character) -> character;
            case Entrant other -> throw new IllegalArgumentException("the player meets " + other.id() + ", no Character");
        };
    }

    /// The player's Series of `fixture` in `cup` begun with `lineup`: both Lineups registered (the Character's
    /// against the player its `dossier` describes, ADR 0187) and the Character's Bans made, by what its `dossier`
    /// says of the player's decks.
    public Series begin(Cup cup, Fixture fixture, Lineup lineup, Dossier dossier) {
        var side = side(fixture);
        var theirs = lineups.against(opponent(fixture), cup.rules().format().lineup(), dossier);
        var series = side == Side.A ? Series.of(cup.rules().format(), lineup, theirs)
                : Series.of(cup.rules().format(), theirs, lineup);
        return SeriesRules.bans(series, side.other(), mine -> choices.ban(mine, deck -> dossiers.record(dossier, deck)));
    }

    /// The deck the Character plays in the Series' next Match.
    public PredefinedDeck opponentDeck(Series series, Fixture fixture) {
        return choices.play(opponent(fixture), series.remaining(side(fixture).other()));
    }

    /// The seed of the Series' next Match.
    public static long matchSeed(Cup cup, Fixture fixture, Series series) {
        return MatchSeeds.of(cup.seriesSeed(fixture), series.matches().size());
    }
}
