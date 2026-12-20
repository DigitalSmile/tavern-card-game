package io.github.digitalsmile.tavern.app.random;

import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.MatchConfig;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.Opponent;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.profile.Profile;
import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.random.Roll;
import io.github.digitalsmile.tavern.profile.random.Roller;
import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Classic Random game without widgets (ADR 0101): the page's setup, the run of rolls, and the
/// booking of a finished match.
@Tag("data")
class RandomGameTest {

    private static final CardData DATA = CardData.standard();
    private final Roller roller = new Roller(Roster.standard(), DeckPool.standard());

    /// A whole match of the Daerlan Legion against Zyvik, a stand-in playing the player's Seat.
    private static Replay finished(long seed) {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var mine = DeckPool.standard().find("ng-soldiers").orElseThrow();
        var session = MatchSession.of(DATA, mine.deck(DATA.pool()), zyvik.deck().deck(DATA.pool()),
                MatchConfig.tier1(seed).withOpponent(Opponent.of(zyvik).thinking(0.05)).withAutoplay(true));
        for (int i = 0; i < 2000 && !session.isOver(); i++) {
            var turn = session.aiTurn();
            session.answer(turn.revision(), turn.search().get());
        }
        assertTrue(session.isOver());
        return session.replay();
    }

    private static RandomGameBooking booking(ProfileStore profiles) {
        return new RandomGameBooking(profiles, new MatchReader(new Engine(ScriptRegistry.standard(), DATA.pool()),
                DATA.pool()));
    }

    @Test
    void aFinishedMatchIsBookedIntoTheRecord() {
        var profiles = ProfileStore.inMemory();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var outcome = booking(profiles).book(finished(3), zyvik, Faction.NILFGAARD);
        assertTrue(outcome.kept());
        var record = booking(profiles).record();
        assertEquals(1, record.ladders().of(Mode.CLASSIC).matches());
        assertEquals(outcome.booked().score().points(), record.ladders().classic(Faction.NILFGAARD).score());
        assertEquals(outcome.booked().after(), record.ladders().rating(Mode.CLASSIC));
        assertEquals(1, record.dossier("zyvik").matches(), "Zyvik remembers when you pass");
        assertEquals(List.of("zyvik"), record.recent());
        var lines = outcome.lines(Texts.of(Language.ENGLISH), zyvik);
        assertEquals("Score: " + outcome.booked().score().points() + " points against Zyvik (T2)", lines.getFirst());
        assertTrue(lines.get(1).startsWith("Classic rating: 900 → "), lines.get(1));
        assertEquals(2, lines.size());
    }

    @Test
    void aModernMatchSaysTheModernRatingMoved() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var outcome = booking(ProfileStore.inMemory()).book(finished(3), zyvik, Faction.NILFGAARD, Difficulty.NORMAL,
                Mode.MODERN);
        assertEquals(Mode.MODERN, outcome.mode());
        var lines = outcome.lines(Texts.of(Language.ENGLISH), zyvik);
        assertTrue(lines.get(1).startsWith("Modern rating: 900 → "), lines.get(1));
        assertEquals(lines.get(1), RandomGameBooking.rating(outcome.booked(), Mode.MODERN, Texts.of(Language.ENGLISH)));
        assertTrue(RandomGameBooking.rating(outcome.booked(), Mode.MODERN, Texts.of(Language.RUSSIAN))
                .startsWith("Рейтинг в Модерне: 900 → "));
    }

    @Test
    void theDifficultyIsBookedWithTheScore() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var normal = booking(ProfileStore.inMemory()).book(finished(3), zyvik, Faction.NILFGAARD);
        var hard = booking(ProfileStore.inMemory()).book(finished(3), zyvik, Faction.NILFGAARD, Difficulty.HARD);
        assertEquals(Difficulty.HARD, hard.booked().score().difficulty());
        assertTrue(hard.booked().score().points() >= normal.booked().score().points());
    }

    @Test
    void anUnreadableProfileKeepsNothingAndSaysSo(@TempDir Path dir) throws IOException {
        var file = dir.resolve("profile.json");
        Files.writeString(file, "{ not json");
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var outcome = booking(new FileProfileStore(file)).book(finished(4), zyvik, Faction.NILFGAARD);
        assertFalse(outcome.kept());
        assertEquals("The profile could not keep this match.",
                outcome.lines(Texts.of(Language.ENGLISH), zyvik).getLast());
        assertEquals("{ not json", Files.readString(file));
    }

    @Test
    void theSetupRollsAnewOnEveryFilterAndKeepsTheAdjustedDeck() {
        var profiles = ProfileStore.inMemory();
        profiles.save(Profile.empty());
        var setup = new RandomGameSetup(roller, () -> booking(profiles).record(), new SplittableRandom(1));
        assertTrue(setup.roll().isPresent());
        setup.tier(Optional.of(StrengthTier.T4));
        assertEquals(StrengthTier.T4, setup.roll().orElseThrow().opponent().tier());
        setup.faction(Optional.of(Faction.NORTHERN_REALMS));
        var roll = setup.roll().orElseThrow();
        assertEquals(Faction.NORTHERN_REALMS, roll.opponent().faction());
        var knights = DeckPool.standard().find("ng-knights").orElseThrow();
        setup.adjust(knights);
        assertEquals(new Roll(roll.opponent(), knights), setup.roll().orElseThrow());
        assertEquals(new RandomGameStart(setup.roll().orElseThrow(), setup.filters()), setup.start().orElseThrow());
        setup.tier(Optional.of(StrengthTier.T5));
        assertEquals(Optional.empty(), setup.roll(), "nobody is T5 yet");
        assertEquals(Optional.empty(), setup.start());
    }

    @Test
    void againRollsAnewUnderTheSameFilters() {
        var profiles = ProfileStore.inMemory();
        var filters = RandomFilters.ANY.withFaction(Optional.of(Faction.NILFGAARD));
        var first = roller.roll(Record.EMPTY, filters, new SplittableRandom(2)).orElseThrow();
        var run = new RandomGameRun(new RandomGameStart(first, filters), roller, booking(profiles),
                new SplittableRandom(5));
        assertEquals(first, run.get(), "the first match plays the page's roll");
        boolean changed = false;
        for (int i = 0; i < 10; i++) {
            var next = run.get();
            assertEquals(Faction.NILFGAARD, next.opponent().faction());
            changed |= !next.equals(first);
        }
        assertTrue(changed);
    }
}
