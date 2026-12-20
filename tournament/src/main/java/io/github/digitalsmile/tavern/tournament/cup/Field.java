package io.github.digitalsmile.tavern.tournament.cup;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.function.ToIntFunction;
import java.util.random.RandomGenerator;

/// A Cup's entrants (game-flow 7.3, ADR 0167, ADR 0202): who is drawn, how they are seeded, and the Bracket's
/// size.
///
/// - **Drawn.** A single-player Cup draws its Characters by its [FieldRule] from its seed ([#draw]); a
///   multiplayer host adds Characters by name or by Tier ([#added]).
/// - **Seeded** by Elo, the strongest first (game-flow 7.3: "Knockout. Seeded by calibrated Elo, the player
///   lowest"): a Character's calibrated Elo, a person's multiplayer rating. A single-player Cup seeds its
///   Characters, ties by the roster's order, and the player last whatever their Rating ([#seeded]); a
///   multiplayer one its people and Characters together, ties by the lobby's order ([#gathered]).
/// - **The Bracket**: a knockout of 4, 8 or 16 ([#KNOCKOUTS]); a multiplayer one of fewer entrants fills its
///   empty slots with byes for the top seeds, and an odd league rests one entrant a round.
public final class Field {

    /// The knockouts' fields, the smallest first.
    public static final List<Integer> KNOCKOUTS = List.of(4, 8, 16);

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

    /// The Characters a multiplayer host adds (game-flow 7.5: "Added by name or by Tier"): those `named`, in
    /// their order, then one of each of `tiers`, in its order, drawn with `random` from the roster's Characters
    /// of that Tier not added yet.
    ///
    /// @throws IllegalArgumentException for an unknown or doubled Character, or a Tier with none left
    public static List<CharacterProfile> added(List<String> named, List<StrengthTier> tiers, Roster roster,
                                               RandomGenerator random) {
        var chosen = new ArrayList<CharacterProfile>();
        for (var id : named) {
            var character = roster.find(id).orElseThrow(() -> new IllegalArgumentException("no Character " + id));
            if (chosen.contains(character)) {
                throw new IllegalArgumentException(id + " is picked twice");
            }
            chosen.add(character);
        }
        for (var tier : tiers) {
            var left = roster.all().stream().filter(character -> character.tier() == tier)
                    .filter(character -> !chosen.contains(character)).toList();
            if (left.isEmpty()) {
                throw new IllegalArgumentException("no Character of " + tier + " is left");
            }
            chosen.add(left.get(random.nextInt(left.size())));
        }
        return List.copyOf(chosen);
    }

    /// `characters` and the player, seeded: the Characters by `calibration`'s Elo, strongest first, ties by
    /// `roster`'s order; the player last.
    public static List<Entrant> seeded(List<CharacterProfile> characters, Calibration calibration, Roster roster) {
        var order = roster.all().stream().map(CharacterProfile::id).toList();
        var inRosterOrder = new ArrayList<>(characters);
        inRosterOrder.sort(Comparator.comparingInt(character -> order.indexOf(character.id())));
        var entrants = new ArrayList<Entrant>();
        byElo(inRosterOrder, calibration::eloOf).forEach(character -> entrants.add(new Entrant.Seated(character)));
        entrants.add(Entrant.PLAYER);
        return List.copyOf(entrants);
    }

    /// A multiplayer Cup's field in seed order, byes last: `entrants` by `elo`, the strongest first, ties in the
    /// order given; a knockout filled to the smallest that holds them ([#knockout]), an odd league to even.
    ///
    /// @throws IllegalArgumentException for a knockout of more than 16
    public static List<Entrant> gathered(List<Entrant> entrants, ToIntFunction<Entrant> elo, BracketKind bracket) {
        var seeded = new ArrayList<>(byElo(entrants, elo));
        int count = seeded.size();
        int size = switch (bracket) {
            case KNOCKOUT -> knockout(count);
            case LEAGUE -> count + count % 2;
        };
        while (seeded.size() < size) {
            seeded.add(Entrant.BYE);
        }
        return List.copyOf(seeded);
    }

    /// The field of the smallest knockout that holds `entrants`.
    ///
    /// @throws IllegalArgumentException for more than 16
    public static int knockout(int entrants) {
        return KNOCKOUTS.stream().filter(slots -> slots >= entrants).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("a knockout of " + entrants));
    }

    /// The Characters among `entrants`, in their order.
    public static List<CharacterProfile> characters(List<Entrant> entrants) {
        return entrants.stream().<CharacterProfile>mapMulti((entrant, into) -> {
            if (entrant instanceof Entrant.Seated(var character)) {
                into.accept(character);
            }
        }).toList();
    }

    /// `entrants` by `elo`, the strongest first, ties in the order given.
    private static <T> List<T> byElo(List<T> entrants, ToIntFunction<? super T> elo) {
        var sorted = new ArrayList<T>(entrants);
        sorted.sort(Comparator.<T>comparingInt(elo).reversed());
        return sorted;
    }
}
