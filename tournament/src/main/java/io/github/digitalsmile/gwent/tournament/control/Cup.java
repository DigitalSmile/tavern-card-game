package io.github.digitalsmile.gwent.tournament.control;

import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.tournament.bracket.Bracket;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.gwent.tournament.cup.CupRules;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.cup.Field;
import io.github.digitalsmile.gwent.tournament.play.MatchSeeds;
import io.github.digitalsmile.gwent.tournament.score.CupBonus;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// One tournament inside a Run (game-flow glossary, 7.3; ADR 0167): its rules, its seed, the Characters of
/// its field and its Bracket. A value: [#record] returns the next one. Everything in it follows from its
/// seed: the field drawn, and each Series' seed.
///
/// A multiplayer Cup's field is the people and Characters its lobby gathered ([#gathered], ADR 0202), byes
/// filling its Bracket.
///
/// @param rules      how it is played; its field is the Bracket's size, byes included
/// @param seed       the Cup's seed
/// @param characters the field's Characters in seed order, the people besides them
/// @param bracket    the Series scheduled and played
public record Cup(CupRules rules, long seed, List<CharacterProfile> characters, Bracket bracket) {

    public Cup {
        Objects.requireNonNull(rules, "rules");
        characters = List.copyOf(characters);
        Objects.requireNonNull(bracket, "bracket");
        if (bracket.seeded().size() != rules.field()) {
            throw new IllegalArgumentException("a field of " + rules.field() + " has a Bracket of "
                    + bracket.seeded().size());
        }
        var seated = bracket.seeded().stream().filter(entrant -> entrant instanceof Entrant.Seated)
                .map(Entrant::id).toList();
        if (!seated.equals(characters.stream().map(CharacterProfile::id).toList())) {
            throw new IllegalArgumentException("the Characters " + seated + " in seed order, not " + characters);
        }
    }

    /// A new Cup of `rules`: its field drawn from `roster` with `seed` and seeded by `calibration`. Its
    /// Characters are kept in seed order.
    public static Cup create(CupRules rules, Roster roster, Calibration calibration, long seed) {
        var seeded = Field.seeded(Field.draw(rules, roster, seed), calibration, roster);
        var characters = seeded.stream().filter(entrant -> entrant instanceof Entrant.Seated)
                .map(entrant -> ((Entrant.Seated) entrant).character()).toList();
        return new Cup(rules, seed, characters, Bracket.of(rules.bracket(), seeded));
    }

    /// A multiplayer Cup of `rules` between `seeded`, people, Characters and byes in seed order (ADR 0202).
    public static Cup gathered(CupRules rules, long seed, List<Entrant> seeded) {
        var characters = seeded.stream().filter(entrant -> entrant instanceof Entrant.Seated)
                .map(entrant -> ((Entrant.Seated) entrant).character()).toList();
        return new Cup(rules, seed, characters, Bracket.of(rules.bracket(), seeded));
    }

    /// The player's pending Series, if they have one now.
    public Optional<Fixture> playerSeries() {
        return bracket.pendingFor(Entrant.PLAYER);
    }

    /// The pending Series between two Characters.
    public List<Fixture> othersPending() {
        return bracket.pending().stream().filter(Fixture::betweenCharacters).toList();
    }

    /// The pending Series a person plays: the player's, or in a multiplayer Cup any person's.
    public List<Fixture> peoplesPending() {
        return bracket.pending().stream().filter(fixture -> !fixture.betweenCharacters()).toList();
    }

    /// The Cup with `fixture` played.
    public Cup record(Fixture fixture, SeriesOutcome outcome) {
        return new Cup(rules, seed, characters, bracket.record(fixture, outcome));
    }

    /// The seed of `fixture`'s Series.
    public long seriesSeed(Fixture fixture) {
        return MatchSeeds.of(seed, fixture.index());
    }

    public boolean over() {
        return bracket.over();
    }

    /// The Tier `entrant` counts as: a Character's, or a person's rating band `person`.
    ///
    /// @throws IllegalArgumentException for the bye
    public static StrengthTier tier(Entrant entrant, StrengthTier person) {
        return switch (entrant) {
            case Entrant.Seated(var character) -> character.tier();
            case Entrant.Player(), Entrant.Person _ -> person;
            case Entrant.Bye() -> throw new IllegalArgumentException("the bye has no Tier");
        };
    }

    /// The Cup bonus `entrant` earned (game-flow 4.1), once the Cup is over; a field without Characters counts
    /// as T1's (ADR 0202).
    public int bonus(Entrant entrant) {
        double mean = characters.isEmpty() ? StrengthTier.T1.scoreFactor() : CupBonus.meanTier(characters);
        return CupBonus.points(bracket.placing(entrant), mean);
    }
}
