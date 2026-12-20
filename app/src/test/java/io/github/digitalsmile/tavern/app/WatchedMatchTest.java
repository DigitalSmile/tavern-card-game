package io.github.digitalsmile.tavern.app;

import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.tournament.WatchedMatch;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.tournament.bracket.Fixture;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.tavern.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.tavern.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.tavern.tournament.play.PlayedSeries;
import io.github.digitalsmile.tavern.tournament.play.SeriesPlayer;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Characters' Series watched Match by Match on the game's own controllers (game-flow 7.3, ADR 0179).
@Tag("data")
class WatchedMatchTest {

    private static final CardData DATA = CardData.standard();

    @Test
    void eachMatchOfASeriesPlaysBackAsItWasPlayed() {
        // given: Velerad and Zyvik's best of three, played headless
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var engine = new Engine(ScriptRegistry.standard(), DATA.pool());
        var player = new SeriesPlayer(engine, CharacterLineups.standard(), new CharacterChoices(DeckStrengths.standard()),
                0.02, null);
        var played = player.play(velerad, zyvik, SeriesFormat.BO3, 23);
        var fixture = new Fixture(0, 1, new Entrant.Seated(velerad), new Entrant.Seated(zyvik));
        // when
        var matches = WatchedMatch.of(fixture, played, DeckPool.standard());
        // then: a Match per replay, the Seats changing every Match, each played back to the same winner
        assertEquals(played.replays().size(), matches.size());
        assertEquals(velerad, matches.getFirst().first());
        if (matches.size() > 1) {
            assertEquals(zyvik, matches.get(1).first(), "the Seats change");
        }
        var app = new TavernApp(DATA, GameOptions.parse("--autoplay"), new SplittableRandom(3));
        var reader = new MatchReader(engine, DATA.pool());
        for (int i = 0; i < matches.size(); i++) {
            var controller = app.matches().watchedMatch(matches.get(i)).apply(Settings.DEFAULT);
            MatchFixture.finish(controller);
            assertTrue(controller.session().isOver());
            assertEquals(played.replays().get(i).actions(), controller.session().replay().actions());
            int index = i;
            var winner = played.series().matches().get(i).winner().map(side -> PlayedSeries.player(side, index));
            assertEquals(winner.orElse(-1), reader.read(controller.session().replay(), 0).result().winner(),
                    "the Series' winner of Match " + (i + 1));
        }
    }

    @Test
    void thePlayersOwnSeriesIsNotWatched() {
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var engine = new Engine(ScriptRegistry.standard(), DATA.pool());
        var player = new SeriesPlayer(engine, CharacterLineups.standard(), new CharacterChoices(DeckStrengths.standard()),
                0.02, null);
        var played = player.play(velerad, Roster.standard().find("zyvik").orElseThrow(), SeriesFormat.BO1, 5);
        var fixture = new Fixture(0, 0, new Entrant.Seated(velerad), Entrant.PLAYER);
        assertThrows(IllegalArgumentException.class, () -> WatchedMatch.of(fixture, played, DeckPool.standard()));
    }
}
