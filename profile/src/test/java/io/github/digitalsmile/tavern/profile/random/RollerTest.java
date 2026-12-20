package io.github.digitalsmile.tavern.profile.random;

import io.github.digitalsmile.tavern.profile.record.Ladders;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Rating;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.Faction;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Game-flow 7.4's roll (ADR 0101).
class RollerTest {

    private final Roller roller = new Roller(Roster.standard(), DeckPool.standard());

    private static Record rated(int elo) {
        return Record.EMPTY.withLadders(Ladders.EMPTY.book(Mode.CLASSIC, Faction.NILFGAARD, 0, false, new Rating(elo)));
    }

    private static Set<StrengthTier> tiers(List<CharacterProfile> characters) {
        var tiers = new HashSet<StrengthTier>();
        characters.forEach(character -> tiers.add(character.tier()));
        return tiers;
    }

    @Test
    void aNewPlayerMeetsTheTavernAndTheLocalChampions() {
        var candidates = roller.candidates(Record.EMPTY, RandomFilters.ANY);
        assertEquals(Set.of(StrengthTier.T1, StrengthTier.T2), tiers(candidates));
        assertEquals(10 + 18, candidates.size(), "the five factions' T1 and T2 (ADR 0116)");
    }

    @Test
    void theBandMovesWithTheRating() {
        assertEquals(Set.of(StrengthTier.T2, StrengthTier.T3, StrengthTier.T4),
                tiers(roller.candidates(rated(1500), RandomFilters.ANY)));
        assertEquals(Set.of(StrengthTier.T3, StrengthTier.T4), tiers(roller.candidates(rated(1800), RandomFilters.ANY)));
    }

    @Test
    void aModernRollFollowsTheModernRating() {
        // given: a player rated 1800 in Modern and new to Classic (ADR 0182)
        var record = Record.EMPTY.withLadders(Ladders.EMPTY.withRating(Mode.MODERN, new Rating(1800)));
        // then
        assertEquals(Set.of(StrengthTier.T3, StrengthTier.T4), tiers(roller.candidates(record, RandomFilters.ANY,
                Mode.MODERN)));
        assertEquals(Set.of(StrengthTier.T1, StrengthTier.T2), tiers(roller.candidates(record, RandomFilters.ANY)));
        var roll = roller.roll(record, RandomFilters.ANY, new SplittableRandom(1), Mode.MODERN).orElseThrow();
        assertTrue(roll.opponent().tier().compareTo(StrengthTier.T3) >= 0);
    }

    @Test
    void theFiltersNarrowTheDraw() {
        var filters = RandomFilters.ANY.withTier(Optional.of(StrengthTier.T4)).withFaction(Optional.of(Faction.NILFGAARD));
        assertEquals(List.of("patricia-vegelbud", "count-tybalt"),
                roller.candidates(Record.EMPTY, filters).stream().map(CharacterProfile::id).toList(),
                "a Tier filter overrides the band");
    }

    @Test
    void theLastTwoOpponentsSitOutUnlessNobodyElseIsLeft() {
        var filters = RandomFilters.ANY.withTier(Optional.of(StrengthTier.T4)).withFaction(Optional.of(Faction.NILFGAARD));
        var record = Record.EMPTY.withRecent("count-tybalt");
        assertEquals(List.of("patricia-vegelbud"),
                roller.candidates(record, filters).stream().map(CharacterProfile::id).toList());
        var both = record.withRecent("patricia-vegelbud");
        assertEquals(2, roller.candidates(both, filters).size(), "then they may come again");
    }

    @Test
    void aRollDrawsAnOpponentAndADeckOfThePool() {
        var random = new SplittableRandom(7);
        var opponents = new HashSet<String>();
        var factions = new HashSet<Faction>();
        for (int i = 0; i < 400; i++) {
            var roll = roller.roll(Record.EMPTY, RandomFilters.ANY, random).orElseThrow();
            assertTrue(roller.candidates(Record.EMPTY, RandomFilters.ANY).contains(roll.opponent()));
            assertTrue(DeckPool.standard().all().contains(roll.deck()));
            opponents.add(roll.opponent().id());
            factions.add(roll.deck().faction());
        }
        assertEquals(28, opponents.size(), "every candidate comes up");
        assertEquals(Set.copyOf(DeckPool.standard().factions()), factions, "the player's deck may be of any released faction (ADR 0109)");
    }

    @Test
    void theRecordKeepsTheLastTwoOpponents() {
        var record = Record.EMPTY.withRecent("zyvik").withRecent("velerad").withRecent("happen");
        assertEquals(List.of("happen", "velerad"), record.recent());
        assertEquals(List.of("zyvik", "happen"), record.withRecent("zyvik").recent());
        assertFalse(Record.EMPTY.withRecent("zyvik").withRecent("zyvik").recent().size() > 1);
    }
}
