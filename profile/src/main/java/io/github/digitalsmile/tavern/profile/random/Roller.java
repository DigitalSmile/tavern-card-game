package io.github.digitalsmile.tavern.profile.random;

import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

/// The Classic Random game's roll (game-flow 7.4, ADR 0101).
///
/// The opponent is drawn uniformly from the Characters that pass the filters: of the Tier filter's
/// Tier, or, without one, within one Tier of the player's Classic rating band; of the faction filter's
/// faction; and not among the last two opponents. When that leaves nobody, the last opponents may come
/// again; when it still leaves nobody, the rating band no longer holds. The player's deck is a random
/// Predefined deck of a random faction.
public final class Roller {

    private final Roster roster;
    private final DeckPool decks;

    public Roller(Roster roster, DeckPool decks) {
        this.roster = Objects.requireNonNull(roster, "roster");
        this.decks = Objects.requireNonNull(decks, "decks");
    }

    /// The Characters a Classic roll may draw for the player of `record` under `filters`, in the roster's order.
    public List<CharacterProfile> candidates(Record record, RandomFilters filters) {
        return candidates(record, filters, Mode.CLASSIC);
    }

    /// The Characters a roll of `mode` may draw for the player of `record` under `filters`, near the band of
    /// `mode`'s Rating (ADR 0182), in the roster's order.
    public List<CharacterProfile> candidates(Record record, RandomFilters filters, Mode mode) {
        var band = record.ladders().rating(mode).band();
        var fitting = roster.all().stream()
                .filter(character -> filters.faction().map(faction -> character.faction() == faction).orElse(true))
                .toList();
        var tiered = fitting.stream().filter(character -> filters.tier()
                .map(tier -> character.tier() == tier)
                .orElse(Math.abs(character.tier().number() - band.number()) <= 1)).toList();
        var fresh = tiered.stream().filter(character -> !record.recent().contains(character.id())).toList();
        if (!fresh.isEmpty()) {
            return fresh;
        }
        return !tiered.isEmpty() || filters.tier().isPresent() ? tiered : fitting;
    }

    /// A new Classic roll, or none when no Character passes the filters.
    public Optional<Roll> roll(Record record, RandomFilters filters, RandomGenerator random) {
        return roll(record, filters, random, Mode.CLASSIC);
    }

    /// A new roll of `mode`, or none when no Character passes the filters. In Modern the deck is the archetype
    /// the player's deck is built around.
    public Optional<Roll> roll(Record record, RandomFilters filters, RandomGenerator random, Mode mode) {
        var candidates = candidates(record, filters, mode);
        if (candidates.isEmpty()) {
            return Optional.empty();
        }
        var opponent = candidates.get(random.nextInt(candidates.size()));
        var factions = decks.factions();
        var mine = decks.of(factions.get(random.nextInt(factions.size())));
        return Optional.of(new Roll(opponent, mine.get(random.nextInt(mine.size()))));
    }
}
