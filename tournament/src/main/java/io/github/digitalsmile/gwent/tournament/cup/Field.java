package io.github.digitalsmile.gwent.tournament.cup;

import io.github.digitalsmile.gwent.roster.calibration.Calibration;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;

/// A Cup's entrants, seeded (game-flow 7.3: "Knockout. Seeded by calibrated Elo, the player lowest";
/// ADR 0167): the Characters by their calibrated Elo, strongest first, ties by the roster's order, and the
/// player last whatever their Rating.
public final class Field {

    private Field() {
    }

    /// The Characters `rules` asks for besides the player, drawn from `roster` with the Cup's `seed`.
    ///
    /// @throws IllegalArgumentException when too few Characters fit the rule
    public static List<CharacterProfile> draw(CupRules rules, Roster roster, long seed) {
        int wanted = rules.field() - 1;
        var candidates = candidates(rules.rule(), roster);
        if (candidates.stream().map(CharacterProfile::id).distinct().count() < wanted) {
            throw new IllegalArgumentException(candidates.size() + " Characters fit the field's rule, not " + wanted);
        }
        if (rules.rule() instanceof FieldRule.HandPicked) {
            return List.copyOf(candidates);
        }
        var pool = new ArrayList<>(candidates);
        var random = new SplittableRandom(seed);
        var drawn = new ArrayList<CharacterProfile>();
        while (drawn.size() < wanted) {
            drawn.add(pool.remove(random.nextInt(pool.size())));
        }
        return List.copyOf(drawn);
    }

    /// The Characters of `roster` that `rule` draws from; a hand-picked field's own.
    public static List<CharacterProfile> candidates(FieldRule rule, Roster roster) {
        return switch (rule) {
            case FieldRule.HandPicked(var characters) -> characters;
            case FieldRule.ByTier(var tiers, var faction) -> roster.all().stream()
                    .filter(character -> tiers.contains(character.tier()))
                    .filter(character -> faction.map(found -> character.faction() == found).orElse(true)).toList();
            case FieldRule.Anyone() -> roster.all();
            case FieldRule.Gathered() -> List.of();
        };
    }

    /// `characters` and the player, seeded: the Characters by `calibration`'s Elo, strongest first, ties by
    /// `roster`'s order; the player last.
    public static List<Entrant> seeded(List<CharacterProfile> characters, Calibration calibration, Roster roster) {
        var order = roster.all().stream().map(CharacterProfile::id).toList();
        var sorted = new ArrayList<>(characters);
        sorted.sort(Comparator.comparingInt(calibration::eloOf).reversed()
                .thenComparingInt(character -> order.indexOf(character.id())));
        var entrants = new ArrayList<Entrant>();
        sorted.forEach(character -> entrants.add(new Entrant.Seated(character)));
        entrants.add(Entrant.PLAYER);
        return List.copyOf(entrants);
    }
}
