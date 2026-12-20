package io.github.digitalsmile.tavern.tournament.stake;

import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.tournament.collection.ModernFixtures;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// How entrants rank a Pot's cards (ADR 0185, ADR 0231): a person by provisions, a Character by its values.
@Tag("data")
class PotPreferencesTest {

    private static final Roster ROSTER = Roster.standard();

    private final List<Integer> cards = ModernFixtures.STARTER.cards().stream().limit(12).map(card -> card.id())
            .toList();

    private List<Integer> sorted(String entrant) {
        var copy = new ArrayList<>(cards);
        copy.sort(PotPayout.preferences(ModernFixtures.DECKS, ROSTER::find).apply(entrant));
        return copy;
    }

    @Test
    void aPersonTakesTheDearestCardsFirstWhetherThePlayerOrAPersonOfAMultiplayerRun() {
        var catalog = ModernFixtures.DATA.pool();
        var dearest = new ArrayList<>(cards);
        dearest.sort(Comparator.comparingInt((Integer card) -> -catalog.require(card).provision())
                .thenComparingInt(card -> card));
        assertEquals(dearest, sorted(Entrant.PLAYER.id()));
        assertEquals(dearest, sorted(new Entrant.Person(3).id()));
    }

    @Test
    void aCharacterTakesWhatItValuesMostFirst() {
        var zyvik = ROSTER.find("zyvik").orElseThrow();
        var value = ModernFixtures.DECKS.value(zyvik);
        var catalog = ModernFixtures.DATA.pool();
        var valued = new ArrayList<>(cards);
        valued.sort(Comparator.comparingDouble((Integer card) -> -value.applyAsDouble(catalog.require(card)))
                .thenComparingInt(card -> card));
        assertEquals(valued, sorted(zyvik.id()));
    }
}
