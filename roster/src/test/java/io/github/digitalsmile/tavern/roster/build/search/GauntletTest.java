package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The gauntlet a deck is tested against (game-flow 3.3, ADR 0187).
@Tag("data")
class GauntletTest {

    private static final CardData DATA = CardData.standard();
    private static final Roster ROSTER = Roster.standard();

    @Test
    void theGauntletIsDrawnFromTheSameAndAdjacentTiersByTheSeed() {
        for (var character : ROSTER.all()) {
            if (character.tier() == StrengthTier.T5) {
                continue;
            }
            var gauntlet = Gauntlet.of(ROSTER, character, DATA.pool(), SearchSettings.STANDARD, 7);
            assertEquals(SearchSettings.STANDARD.gauntlet(), gauntlet.size(), character.id());
            for (var opponent : gauntlet) {
                var other = ROSTER.find(opponent.id()).orElseThrow();
                assertNotEquals(character.id(), other.id());
                assertNotEquals(StrengthTier.T5, other.tier());
                assertTrue(Math.abs(other.tier().ordinal() - character.tier().ordinal()) <= 1,
                        character.id() + " against " + other.id());
                assertEquals(other.deck().deck(DATA.pool()), opponent.deck(), "on its Predefined deck");
            }
            assertEquals(gauntlet.stream().map(Opponent::id).toList(),
                    Gauntlet.of(ROSTER, character, DATA.pool(), SearchSettings.STANDARD, 7).stream().map(Opponent::id)
                            .toList(), "the same from the same seed");
        }
    }

    @Test
    void everyoneThinksWithTheReducedBudget() {
        var character = ROSTER.all().stream().filter(found -> found.tier() == StrengthTier.T4).findFirst().orElseThrow();
        assertEquals(20, Math.round(Gauntlet.effort(character, SearchSettings.STANDARD) * character.thinking().iterations()));
    }
}
