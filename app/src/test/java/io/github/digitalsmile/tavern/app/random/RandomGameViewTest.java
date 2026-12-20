package io.github.digitalsmile.tavern.app.random;

import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.roster.calibration.Calibration;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The Classic deck picker shows each Predefined deck's strength (game-flow 2.5, ADR 0165).
class RandomGameViewTest {

    @Test
    void aDeckIsNamedWithItsStrengthWhenTheCalibrationMeasuredIt() {
        // given: a calibration that measured Blue Stripes alone
        var calibration = new Calibration(Map.of(), Map.of("nr-commandos", 1744), Map.of(), 40, 40);
        var commandos = DeckPool.standard().find("nr-commandos").orElseThrow();
        var siege = DeckPool.standard().find("nr-siege").orElseThrow();
        var english = Texts.of(Language.ENGLISH);
        // then
        assertEquals("Blue Stripes · 1744", RandomGameView.deckLabel(commandos, calibration, english));
        assertEquals(siege.name("en"), RandomGameView.deckLabel(siege, calibration, english), "not measured: its name");
        assertEquals(commandos.name("ru") + " · 1744",
                RandomGameView.deckLabel(commandos, calibration, Texts.of(Language.RUSSIAN)));
    }

    @Test
    void everyDeckOfThePoolHasItsStrengthInTheGamesCalibration() {
        for (var deck : DeckPool.standard().all()) {
            var label = RandomGameView.deckLabel(deck, Calibration.standard(), Texts.of(Language.ENGLISH));
            assertEquals(deck.name("en") + " · " + Calibration.standard().deck(deck.id()).orElseThrow(), label);
        }
    }
}
