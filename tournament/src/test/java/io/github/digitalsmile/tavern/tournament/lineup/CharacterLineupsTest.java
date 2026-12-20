package io.github.digitalsmile.tavern.tournament.lineup;

import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.deck.PredefinedDeck;
import io.github.digitalsmile.tavern.tournament.series.Lineup;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The Characters' Lineups, Bans and decks in a Series (game-flow 7.3, ADR 0166).
class CharacterLineupsTest {

    private static PredefinedDeck deck(String id) {
        return DeckPool.standard().find(id).orElseThrow();
    }

    /// Five decks of five factions, rated by hand.
    private static final DeckPool POOL = DeckPool.of(List.of(deck("nr-siege"), deck("ng-knights"), deck("mo-swarm"),
            deck("sk-pirates"), deck("st-elves"), deck("ng-control")));
    private static final DeckStrengths STRENGTHS = new DeckStrengths(new Calibration(Map.of(),
            Map.of("nr-siege", 1500, "ng-knights", 1700, "mo-swarm", 1450, "sk-pirates", 1520, "st-elves", 1300,
                    "ng-control", 1510), Map.of(), 40, 40));

    @Test
    void aCharactersLineupIsItsOwnDeckThenTheOtherFactionsNearestInStrength() {
        // given: Velerad, whose deck is Siege (1500)
        var velerad = Roster.standard().find("velerad").orElseThrow().withDeck(deck("nr-siege"));
        var lineups = new CharacterLineups(POOL, STRENGTHS);
        // then: Siege, then Nilfgaard's Tactical Decision at 10 away (not Knights at 200), Skellige at 20, …
        assertEquals(List.of(deck("nr-siege")), lineups.of(velerad, 1).decks());
        assertEquals(List.of(deck("nr-siege"), deck("ng-control"), deck("sk-pirates"), deck("mo-swarm")),
                lineups.of(velerad, 4).decks());
        assertThrows(IllegalArgumentException.class, () -> lineups.of(velerad, 6), "five factions in the pool");
    }

    @Test
    void everyCharacterHasALineupOfFourInTheGamesPool() {
        var lineups = CharacterLineups.standard();
        for (var character : Roster.standard().all()) {
            var lineup = lineups.of(character, 4);
            assertEquals(character.deck(), lineup.decks().getFirst(), character.id());
            assertEquals(lineup, lineups.of(character, 4), "the same every time");
        }
    }

    @Test
    void aCharacterBansTheStrongestDeckAndPlaysItsOwnFirstThenItsStrongest() {
        var choices = new CharacterChoices(STRENGTHS);
        var opposing = new Lineup(List.of(deck("mo-swarm"), deck("ng-knights"), deck("st-elves")));
        assertEquals(deck("ng-knights"), choices.ban(opposing));
        var velerad = Roster.standard().find("velerad").orElseThrow().withDeck(deck("nr-siege"));
        var left = new Lineup(List.of(deck("mo-swarm"), deck("nr-siege"), deck("sk-pirates")));
        assertEquals(deck("nr-siege"), choices.play(velerad, left), "its own while it is left");
        assertEquals(deck("sk-pirates"), choices.play(velerad, left.without("nr-siege")), "then the strongest");
    }

    @Test
    void aDeckTheCalibrationDidNotMeasureCountsAsTheAverage() {
        var none = new DeckStrengths(new Calibration(Map.of(), Map.of(), Map.of(), 40, 40));
        assertEquals(DeckStrengths.AVERAGE, none.of(deck("nr-siege")));
        assertEquals(1751, DeckStrengths.standard().of(deck("nr-commandos")), "the game's calibration");
    }
}
