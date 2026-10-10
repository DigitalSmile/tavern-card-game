package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.MatchReader;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.gwent.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.gwent.tournament.lineup.DossierDecks;
import io.github.digitalsmile.gwent.tournament.play.SeriesPlayer;
import io.github.digitalsmile.gwent.tournament.run.store.RunStore;
import io.github.digitalsmile.gwent.tournament.score.SeriesPoints;

import java.util.Objects;

/// What a [RunSession] works with (ADR 0168).
///
/// @param engine      the rules and the cards
/// @param roster      the Characters
/// @param decks       the deck pool
/// @param calibration the Characters' and decks' strengths
/// @param effort      the factor on the background Characters' iterations: 1 in the game
/// @param profiles    the player's profile, whose Record each Match moves
/// @param runs        where the Run is kept
public record RunServices(Engine engine, Roster roster, DeckPool decks, Calibration calibration, double effort,
                          ProfileStore profiles, RunStore runs) {

    public RunServices {
        Objects.requireNonNull(engine, "engine");
        Objects.requireNonNull(roster, "roster");
        Objects.requireNonNull(decks, "decks");
        Objects.requireNonNull(calibration, "calibration");
        Objects.requireNonNull(profiles, "profiles");
        Objects.requireNonNull(runs, "runs");
    }

    CharacterLineups lineups() {
        return new CharacterLineups(decks, new DeckStrengths(calibration));
    }

    CharacterChoices choices() {
        return new CharacterChoices(new DeckStrengths(calibration));
    }

    /// The Dossiers' decks read as the pool's (ADR 0178).
    public DossierDecks dossierDecks() {
        return new DossierDecks(engine.catalog(), decks);
    }

    /// The background Series play by their Budgets alone, without a clock, so a Cup replays exactly from its
    /// seed (ADR 0167).
    SeriesPlayer seriesPlayer() {
        return new SeriesPlayer(engine, lineups(), choices(), effort, null);
    }

    MatchReader reader() {
        return new MatchReader(engine, engine.catalog());
    }

    SeriesPoints points() {
        return new SeriesPoints(reader());
    }
}
