package io.github.digitalsmile.tavern.sim.demo;

import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The leader decks (ADR 0020): legal with every leader ability and stratagem, which all show up
/// in a batch's worth of match seeds.
@Tag("data")
class LeaderDecksTest {

    private static final int SEEDS = 200;

    @Test
    void everyRotationIsLegal() {
        var validator = new DeckValidator(RuleSet.STANDARD);
        for (long seed = 0; seed < SEEDS; seed++) {
            long matchSeed = seed * 0x9E3779B97F4A7C15L;
            assertEquals(List.of(), validator.validate(DeckSet.LEADERS.deck0(matchSeed)), "seed " + matchSeed);
            assertEquals(List.of(), validator.validate(DeckSet.LEADERS.deck1(matchSeed)), "seed " + matchSeed);
        }
    }

    @Test
    void theSeedsReachEveryLeaderAbilityAndStratagem() {
        var leaders0 = new HashSet<Integer>();
        var leaders1 = new HashSet<Integer>();
        var stratagems = new HashSet<Integer>();
        for (long seed = 0; seed < SEEDS; seed++) {
            long matchSeed = seed * 0x9E3779B97F4A7C15L;
            Deck deck0 = DeckSet.LEADERS.deck0(matchSeed);
            Deck deck1 = DeckSet.LEADERS.deck1(matchSeed);
            leaders0.add(deck0.leader().id());
            leaders1.add(deck1.leader().id());
            stratagems.add(deck0.stratagem().id());
            stratagems.add(deck1.stratagem().id());
        }
        assertEquals(Set.copyOf(LeaderDecks.NORTHERN_REALMS_LEADERS), leaders0);
        assertEquals(Set.copyOf(LeaderDecks.NILFGAARD_LEADERS), leaders1);
        assertEquals(Set.copyOf(LeaderDecks.STRATAGEMS), stratagems);
    }

    @Test
    void theDecksMeetTheirCardsConditions() {
        var northern = LeaderDecks.northernRealms();
        assertTrue(northern.cards().stream().noneMatch(def -> def.faction() == Faction.NEUTRAL),
                "Devotion for Radovid: Judgment");
        var nilfgaard = LeaderDecks.nilfgaard();
        long units = nilfgaard.cards().stream().filter(def -> def.type() == CardType.UNIT).count();
        assertTrue(units >= 25, "Renfri and her gang need 25 units, got " + units);
        assertEquals(LeaderDecks.northernRealms(), DeckSet.LEADERS.deck0());
    }
}
