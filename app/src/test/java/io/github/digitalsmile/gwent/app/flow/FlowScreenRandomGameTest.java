package io.github.digitalsmile.gwent.app.flow;

import io.github.digitalsmile.gwent.app.fixture.UiSession;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.random.RandomGameView;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.rules.card.Faction;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Random game page: its filters, the rolled Character and the match it starts.
@Tag("data")
class FlowScreenRandomGameTest extends FlowScreenTestBase {

    @Test
    void aRandomGameRollsWithinTheFiltersAndStartsAgainstItsCharacter() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        click(FlowScreen.NEW_GAME);
        assertFalse(disabled(FlowScreen.RANDOM_GAME), "the Random game is here");
        click(FlowScreen.RANDOM_GAME);
        assertEquals("Your Classic rating: 900 (T1)", text(RandomGameView.RATING));
        assertTrue(chosen(RandomGameView.MODE_CLASSIC), "Classic chosen");
        assertTrue(session.byId(RandomGameView.MODERN_DECK).isEmpty());
        // Modern (ADR 0182): its own Rating, and the deck built around the chosen deck's leader ability
        click(RandomGameView.MODE_MODERN);
        assertTrue(chosen(RandomGameView.MODE_MODERN));
        assertEquals("Your Modern rating: 900 (T1)", text(RandomGameView.RATING));
        assertTrue(text(RandomGameView.MODERN_DECK).startsWith("Modern: your deck is built from the whole card pool"),
                text(RandomGameView.MODERN_DECK));
        click(RandomGameView.MODE_CLASSIC);
        assertTrue(chosen(RandomGameView.tierId(Optional.empty())));
        // when: the filters ask for a Nilfgaard T4
        click(RandomGameView.tierId(Optional.of(StrengthTier.T4)));
        click(RandomGameView.factionId(Optional.of(Faction.NILFGAARD)));
        var opponent = text(RandomGameView.OPPONENT);
        assertTrue(opponent.startsWith("Patricia Vegelbud") || opponent.startsWith("Count Tybalt"), opponent);
        assertTrue(text(RandomGameView.traitId("signature", 0)).startsWith("Rule: "));
        assertTrue(text(RandomGameView.traitId("flaw", 0)).startsWith("Weakness: "));
        // and the player's deck is adjusted to Blue Stripes
        click(RandomGameView.deckFactionId(Faction.NORTHERN_REALMS));
        UiSession.bring(session, RandomGameView.DECKS, RandomGameView.deckId("nr-commandos"));
        assertTrue(present(RandomGameView.deckId("nr-commandos")));
        // each deck with its strength as the calibration measured it (ADR 0165)
        assertEquals("Blue Stripes", text(RandomGameView.deckId("nr-commandos") + "-name"));
        assertEquals("1751", text(RandomGameView.deckId("nr-commandos") + "-badge"));
        assertEquals("Each deck's strength as the calibration measured it; the average deck is 1500.",
                text(RandomGameView.STRENGTH));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("random"))
                .toList());
        click(RandomGameView.PLAY);
        var start = started.getFirst();
        assertEquals("Blue Stripes", start.decks().humanName());
        var random = start.random().orElseThrow();
        assertEquals("nr-commandos", random.roll().deck().id());
        assertEquals(StrengthTier.T4, random.roll().opponent().tier());
        assertEquals(Optional.of(Opponent.of(random.roll().opponent())), start.opponent(), "it knows nothing yet");
        // and leaving the match goes back to the Random game, rolled anew
        click(MATCH);
        assertTrue(session.byId(RandomGameView.PLAY).isPresent());
    }

    @Test
    void theRolledCharacterStandsBesideItsAvatar() {
        var avatars = avatars();
        open(ProfileStore.inMemory(), avatars);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.RANDOM_GAME);
        click(RandomGameView.tierId(Optional.of(StrengthTier.T4)));
        click(RandomGameView.factionId(Optional.of(Faction.NILFGAARD)));
        var rolled = Roster.standard().all().stream()
                .filter(character -> text(RandomGameView.OPPONENT).startsWith(character.name().in("en"))).findFirst()
                .orElseThrow();
        assertTrue(shows(RandomGameView.AVATAR, avatars.of(rolled).orElseThrow()));
        assertTrue(session.byId(RandomGameView.traitId("signature", 0)).isPresent(), "its lines beside it");
        click(RandomGameView.REROLL);
        assertTrue(session.byId(RandomGameView.AVATAR).isPresent(), "a new roll, a new face");
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("random"))
                .toList());
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("home"))
                .toList());
    }

    @Test
    void theRandomGamesPlayerAndOpponentStandOnTheirSides() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.RANDOM_GAME);
        for (var id : List.of(RandomGameView.RATING, RandomGameView.deckFactionId(Faction.MONSTERS))) {
            assertTrue(inside(id, RandomGameView.YOURS), id);
        }
        for (var id : List.of(RandomGameView.tierId(Optional.empty()), RandomGameView.factionId(Optional.empty()),
                RandomGameView.OPPONENT, RandomGameView.REROLL)) {
            assertTrue(inside(id, RandomGameView.THEIRS), id);
        }
        assertFalse(inside(RandomGameView.PLAY, RandomGameView.THEIRS));
        assertTrue(session.overruns().isEmpty(), session.overruns().toString());
    }

    @Test
    void theTierFilterOffersTheTiersThereAre() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.RANDOM_GAME);
        click(RandomGameView.tierId(Optional.of(StrengthTier.T1)));
        assertTrue(text(RandomGameView.OPPONENT).contains("T1"));
        assertTrue(session.byId(RandomGameView.tierId(Optional.of(StrengthTier.T5))).isEmpty(), "no T5 yet");
        click(FlowScreen.BACK);
        assertTrue(session.byId(FlowScreen.FREE_PLAY).isPresent(), "back to New game");
    }
}
