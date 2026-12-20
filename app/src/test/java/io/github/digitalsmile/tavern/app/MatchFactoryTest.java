package io.github.digitalsmile.tavern.app;

import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.app.character.AvatarSet;
import io.github.digitalsmile.tavern.app.flow.MatchDecks;
import io.github.digitalsmile.tavern.app.flow.MatchKind;
import io.github.digitalsmile.tavern.app.flow.MatchStart;
import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.Opponent;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.random.RandomGameStart;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.tournament.WatchedMatch;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.random.RandomFilters;
import io.github.digitalsmile.tavern.profile.random.Roll;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// What each kind of start plays ([MatchFactory#play]): free play's chosen seed for its first match only,
/// a Random game's kept matches against the rolled Character, a Characters' Match played back without
/// "again"; every kind but the watched one offers another match. The Tournament's Match is played in
/// M11ExitTest.
@Tag("data")
class MatchFactoryTest {

    private static final CardData DATA = CardData.standard();
    private static final Runnable LEAVE = () -> {
    };

    @TempDir
    Path dir;

    private MatchFactory factory() {
        return new MatchFactory(DATA, GameOptions.parse("--autoplay", "--think=0.01"), new SplittableRandom(3),
                language -> CardNames.of(DATA, language), () -> AvatarSet.EMPTY,
                () -> new FileProfileStore(dir.resolve("profile.json")), () -> PremiumCards.NONE);
    }

    private static MatchDecks starters() {
        var pool = DATA.pool();
        return new MatchDecks(StarterDecks.NORTHERN_REALMS.deck(pool), StarterDecks.NORTHERN_REALMS.name(),
                StarterDecks.NILFGAARD.deck(pool), StarterDecks.NILFGAARD.name());
    }

    @Test
    void freePlayTakesItsSeedForTheFirstMatchOnly() {
        var play = factory().play(new MatchStart(starters(), LEAVE,
                new MatchKind.Free(Opponent.of(Tier.RANDOM), OptionalLong.of(42))));
        assertTrue(play.again());
        assertEquals(Optional.empty(), play.save(), "free play keeps nothing");
        var first = play.matches().apply(Settings.DEFAULT);
        assertEquals(42, first.session().replay().seed());
        assertTrue(first.opponent().isPresent(), "a stand-in faces the tier's AI");
        assertNotEquals(42, play.matches().apply(Settings.DEFAULT).session().replay().seed(), "again: a new seed");
    }

    @Test
    void aRandomGameIsPlayedAgainstItsCharacterAndKept() {
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var start = new RandomGameStart(new Roll(zyvik, DeckPool.standard().find("ng-soldiers").orElseThrow()),
                RandomFilters.ANY);
        var play = factory().play(new MatchStart(starters(), LEAVE, new MatchKind.Random(start)));
        assertTrue(play.again());
        assertTrue(play.save().isPresent(), "Save and exit keeps it");
        assertEquals(zyvik, play.matches().apply(Settings.DEFAULT).opponent().orElseThrow().character());
    }

    @Test
    void aWatchedMatchPlaysItsReplayBackOnce() {
        var factory = factory();
        var played = factory.play(new MatchStart(starters(), LEAVE,
                new MatchKind.Free(Opponent.of(Tier.RANDOM), OptionalLong.of(7)))).matches().apply(Settings.DEFAULT);
        MatchFixture.finish(played, 6);
        var replay = played.session().replay();
        var velerad = Roster.standard().find("velerad").orElseThrow();
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        var watched = new WatchedMatch(replay, velerad, zyvik, velerad.deck(), zyvik.deck());
        var play = factory.play(new MatchStart(starters(), LEAVE, new MatchKind.Watch(watched)));
        assertFalse(play.again());
        assertEquals(Optional.empty(), play.save(), "nothing is booked");
        var controller = play.matches().apply(Settings.DEFAULT);
        assertEquals(zyvik, controller.opponent().orElseThrow().character(), "the Character across on the HUD");
        assertEquals(replay.seed(), controller.session().replay().seed());
        MatchFixture.finish(controller, 3);
        var actions = controller.session().replay().actions();
        assertFalse(actions.isEmpty());
        assertEquals(replay.actions().subList(0, actions.size()), actions, "as it was played");
    }
}
