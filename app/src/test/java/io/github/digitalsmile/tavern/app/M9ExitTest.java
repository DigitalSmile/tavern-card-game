package io.github.digitalsmile.tavern.app;

import io.github.digitalsmile.tavern.app.flow.FlowController;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.hud.MatchResult;
import io.github.digitalsmile.tavern.app.random.RandomGameStart;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.random.Roll;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// M9's exit criterion (ADR 0098, ADR 0102), as the game runs it on a new player's profile: a Classic
/// Random game against any of the Characters (ADR 0116) is played to its end and its Score booked, each
/// Character that remembers keeps its Dossier, and a match quit halfway is kept, resumed from Load and
/// booked when it ends. A stand-in plays the player's Seat.
@Tag("slow")
class M9ExitTest {

    private static final String PROFILE = "tavern.profile";

    @AfterEach
    void forget() {
        System.clearProperty(PROFILE);
    }

    @Test
    void aNewPlayerPlaysEveryCharacterAndAMatchQuitHalfwayResumes(@TempDir Path dir) {
        var file = dir.resolve("profile.json");
        System.setProperty(PROFILE, file.toString());
        var data = CardData.standard();
        var app = new TavernApp(data, GameOptions.parse("--autoplay", "--think=0.01"), new SplittableRandom(9));
        var store = new FileProfileStore(file);
        var decks = DeckPool.standard().all();
        var failures = new ArrayList<String>();
        int remembering = 0;
        for (int i = 0; i < Roster.standard().all().size(); i++) {
            var character = Roster.standard().all().get(i);
            remembering += character.memory().isEmpty() ? 0 : 1;
            var start = new RandomGameStart(new Roll(character, decks.get(i % decks.size())), RandomFilters.ANY);
            var controller = app.matches().randomGame(start).matches().apply(Settings.DEFAULT);
            MatchFixture.finish(controller);
            var notes = controller.status().result().map(MatchResult::notes).orElse(List.of());
            if (!controller.session().isOver() || notes.size() != 2) {
                failures.add(character.id() + ": " + notes);
            }
        }
        assertEquals(List.of(), failures);
        var record = assertInstanceOf(Found.class, store.load()).profile().record();
        assertEquals(Roster.standard().all().size(), record.ladders().of(Mode.CLASSIC).matches(), "every match booked");
        assertEquals(remembering, record.dossiers().size(), "every Character that remembers keeps its Dossier");

        // a match quit halfway: Save and exit, then Load's Resume
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var play = app.matches().randomGame(new RandomGameStart(new Roll(zyvik, decks.getFirst()), RandomFilters.ANY));
        var halfway = play.matches().apply(Settings.DEFAULT);
        MatchFixture.finish(halfway, 30);
        assertFalse(halfway.session().isOver());
        play.save().accept(halfway.session().replay());
        var flow = new FlowController(store, data.pool(), RuleSet.STANDARD);
        flow.open();
        var resumed = flow.resume().orElseThrow();
        assertEquals(halfway.session().replay(), resumed.resume().orElseThrow());
        var again = app.matches().randomGame(resumed).matches().apply(Settings.DEFAULT);
        assertEquals(halfway.session().hash(), again.session().hash(), "it goes on where it stopped");
        MatchFixture.finish(again);
        assertTrue(again.session().isOver());
        var after = assertInstanceOf(Found.class, store.load()).profile();
        assertEquals(Roster.standard().all().size() + 1, after.record().ladders().of(Mode.CLASSIC).matches());
        assertTrue(after.save().isEmpty(), "played on once");
    }
}
