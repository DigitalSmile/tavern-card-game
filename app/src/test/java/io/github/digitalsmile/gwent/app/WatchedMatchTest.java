package io.github.digitalsmile.gwent.app;

import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.tournament.WatchedMatch;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.MatchReader;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.tournament.bracket.Fixture;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterLineups;
import io.github.digitalsmile.gwent.tournament.lineup.DeckStrengths;
import io.github.digitalsmile.gwent.tournament.play.PlayedSeries;
import io.github.digitalsmile.gwent.tournament.play.SeriesPlayer;
import io.github.digitalsmile.gwent.tournament.series.SeriesFormat;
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

    /// Plays `controller`'s Match to its end.
    private static void finish(MatchController controller) {
        for (int i = 0; i < 2_000 && !controller.session().isOver(); i++) {
            var turn = controller.aiTurnIfDue().orElseThrow();
            controller.aiAnswered(turn.revision(), turn.search().get());
        }
    }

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
        var app = new GwentApp(DATA, GameOptions.parse("--autoplay"), new SplittableRandom(3));
        var reader = new MatchReader(engine, DATA.pool());
        for (int i = 0; i < matches.size(); i++) {
            var controller = app.watchedMatch(matches.get(i)).apply(Settings.DEFAULT);
            finish(controller);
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
