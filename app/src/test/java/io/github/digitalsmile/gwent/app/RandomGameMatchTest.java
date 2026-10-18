package io.github.digitalsmile.gwent.app;

import io.github.digitalsmile.gwent.app.random.RandomGameStart;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.profile.random.RandomFilters;
import io.github.digitalsmile.gwent.profile.random.Roll;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.store.FileProfileStore;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Classic Random game as the game runs it (ADR 0101): the rolled match plays to its end (a stand-in
/// in the player's Seat), is booked into the profile, and says so under the result; "again" starts the
/// next roll's match. Its matches seat the Character on the HUD (ADR 0136).
@Tag("data")
class RandomGameMatchTest {

    private static final String PROFILE = "gwent.profile";

    @AfterEach
    void forget() {
        System.clearProperty(PROFILE);
    }

    @Test
    void aRandomGameIsBookedWhenItEnds(@TempDir Path dir) {
        var file = dir.resolve("profile.json");
        System.setProperty(PROFILE, file.toString());
        var app = new GwentApp(CardData.standard(), GameOptions.parse("--autoplay", "--think=0.01"), new SplittableRandom(3));
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var start = new RandomGameStart(new Roll(zyvik, DeckPool.standard().find("ng-soldiers").orElseThrow()),
                RandomFilters.ANY);
        var matches = app.randomGame(start).matches();
        var controller = matches.apply(Settings.DEFAULT);
        for (int i = 0; i < 2000 && !controller.session().isOver(); i++) {
            var turn = controller.aiTurnIfDue().orElseThrow();
            controller.aiAnswered(turn.revision(), turn.search().get());
        }
        assertTrue(controller.session().isOver());
        var notes = controller.status().result().orElseThrow().notes();
        assertEquals(2, notes.size(), notes.toString());
        assertTrue(notes.getFirst().endsWith("against Zyvik (T2)"), notes.getFirst());
        var record = assertInstanceOf(Found.class, new FileProfileStore(file).load()).profile().record();
        assertEquals(1, record.ladders().of(Mode.CLASSIC).matches());
        assertEquals(List.of("zyvik"), record.recent());
        assertEquals(1, record.dossier("zyvik").matches());
        // and "again" starts the next roll's match
        assertFalse(matches.apply(Settings.DEFAULT).session().isOver());
    }

    @Test
    void aModernRandomGameBuildsBothDecksAndBooksOnTheModernLadder(@TempDir Path dir) {
        // given: a Modern game against Irina Renarde around the Siege Engineers' leader ability (ADR 0182)
        var file = dir.resolve("profile.json");
        System.setProperty(PROFILE, file.toString());
        var app = new GwentApp(CardData.standard(), GameOptions.parse("--autoplay", "--think=0.01"), new SplittableRandom(3));
        var irina = Roster.standard().find("irina-renarde").orElseThrow();
        var siege = DeckPool.standard().find("nr-siege").orElseThrow();
        var start = new RandomGameStart(new Roll(irina, siege), RandomFilters.ANY, Mode.MODERN, Optional.empty());
        var play = app.randomGame(start);
        // when
        var controller = play.matches().apply(Settings.DEFAULT);
        // then: the player's deck from the whole pool, the Character's from its Collection
        var replay = controller.session().replay();
        assertEquals(DeckList.of(app.modernDecks().player(siege)), replay.deck0());
        assertEquals(DeckList.of(app.modernDecks().character(irina)), replay.deck1());
        for (int i = 0; i < 2000 && !controller.session().isOver(); i++) {
            var turn = controller.aiTurnIfDue().orElseThrow();
            controller.aiAnswered(turn.revision(), turn.search().get());
        }
        assertTrue(controller.session().isOver());
        var record = assertInstanceOf(Found.class, new FileProfileStore(file).load()).profile().record();
        assertEquals(1, record.ladders().of(Mode.MODERN).matches(), "on the Modern ladder");
        assertEquals(0, record.ladders().of(Mode.CLASSIC).matches());
        assertEquals(Map.of(), record.ladders().classic(), "no Classic faction ladder");
        // and Save and exit keeps the Mode
        play.save().accept(replayHalf(app, start));
        var kept = assertInstanceOf(Found.class, new FileProfileStore(file).load()).profile().save().orElseThrow();
        assertEquals(Mode.MODERN, kept.mode());
    }

    /// A Modern game's match a few actions in, to keep.
    private static Replay replayHalf(GwentApp app, RandomGameStart start) {
        var controller = app.randomGame(start).matches().apply(Settings.DEFAULT);
        for (int i = 0; i < 6; i++) {
            var turn = controller.aiTurnIfDue().orElseThrow();
            controller.aiAnswered(turn.revision(), turn.search().get());
        }
        return controller.session().replay();
    }

    @Test
    void aCharactersMatchSeatsItWithItsAvatarAndAPlainAiAStandIn(@TempDir Path dir) {
        System.setProperty(PROFILE, dir.resolve("profile.json").toString());
        var app = new GwentApp(CardData.standard(), GameOptions.parse("--autoplay", "--think=0.01"), new SplittableRandom(3));
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var start = new RandomGameStart(new Roll(zyvik, DeckPool.standard().find("ng-soldiers").orElseThrow()),
                RandomFilters.ANY);
        var seated = app.randomGame(start).matches().apply(Settings.DEFAULT).opponent().orElseThrow();
        assertEquals(zyvik, seated.character());
        assertEquals(app.avatars().of(zyvik), seated.avatar(), "its avatar when the art set has one");
        // The tier's AI has a stand-in's face (ADR 0162): a Character of its deck's faction, the starter
        // Nilfgaard deck's here.
        var standIn = app.newMatch(Settings.DEFAULT).opponent().orElseThrow().character();
        assertEquals(Faction.NILFGAARD, standIn.faction(), "a face for the tier's AI, of its deck's faction");
        // and an autoplay against a --character seats it with its own deck
        var autoplay = new GwentApp(CardData.standard(), GameOptions.parse("--autoplay", "--character=zyvik",
                "--think=0.01"), new SplittableRandom(3)).newMatch(Settings.DEFAULT);
        assertEquals(zyvik, autoplay.opponent().orElseThrow().character());
        assertEquals(DeckList.of(zyvik.deck().deck(CardData.standard().pool())), autoplay.session().replay().deck1());
    }
}
