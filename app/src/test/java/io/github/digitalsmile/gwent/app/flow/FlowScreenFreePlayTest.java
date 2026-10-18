package io.github.digitalsmile.gwent.app.flow;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.deck.NewDeckView;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.random.RandomGameView;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.store.Loaded.Found;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The free play page: its two sides, the Character stepper and the match it starts.
@Tag("data")
class FlowScreenFreePlayTest extends FlowScreenTestBase {

    @Test
    void freePlaysStepperShowsTheCharactersAvatar() {
        var avatars = avatars();
        open(ProfileStore.inMemory(), avatars);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        var roster = Roster.standard();
        assertTrue(shows(FlowScreen.FREE_CHARACTER_AVATAR,
                avatars.of(roster.find("aldert-geert").orElseThrow()).orElseThrow()), "the shown one, not yet seated");
        click(FlowScreen.FREE_CHARACTER_NEXT);
        click(FlowScreen.FREE_CHARACTER_NEXT);
        assertTrue(shows(FlowScreen.FREE_CHARACTER_AVATAR, avatars.of(roster.find("zyvik").orElseThrow()).orElseThrow()));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                || overrun.toString().contains("free-ai")).toList());
    }

    @Test
    void freePlaysChoicesStandOnTheirSides() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        assertTrue(element(FlowScreen.FREE_YOURS).classes().contains("home-side-yours"));
        assertTrue(element(FlowScreen.FREE_THEIRS).classes().contains("home-side-theirs"));
        assertTrue(element(FlowScreen.PANEL).classes().contains(FlowScreen.VERSUS_PANEL), "the wider page");
        assertTrue(inside(FlowScreen.factionId("yours", Faction.NILFGAARD), FlowScreen.FREE_YOURS));
        assertTrue(inside(FlowScreen.choiceId("yours", 0), FlowScreen.FREE_YOURS));
        assertTrue(inside(FlowScreen.factionId("theirs", Faction.NILFGAARD), FlowScreen.FREE_THEIRS));
        click(FlowScreen.factionId("theirs", Faction.NORTHERN_REALMS));
        assertTrue(inside(FlowScreen.choiceId("theirs", 0), FlowScreen.FREE_THEIRS));
        assertFalse(inside(FlowScreen.choiceId("theirs", 0), FlowScreen.FREE_YOURS));
        for (var id : List.of(FlowScreen.tierId(Tier.RANDOM), FlowScreen.FREE_CHARACTER_SEAT, FlowScreen.FREE_CHARACTER_NEXT)) {
            assertTrue(inside(id, FlowScreen.FREE_THEIRS), id + ": who plays the opponent");
            assertFalse(inside(id, FlowScreen.FREE_YOURS), id);
        }
        assertFalse(inside(FlowScreen.FREE_START, FlowScreen.FREE_YOURS) || inside(FlowScreen.FREE_START, FlowScreen.FREE_THEIRS),
                "Play and the seed belong to both");
        assertTrue(session.overruns().isEmpty(), session.overruns().toString());
    }

    @Test
    void withoutTheArtSetThePagesHaveNoAvatars() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        assertTrue(session.byId(FlowScreen.FREE_CHARACTER_AVATAR).isEmpty());
        click(FlowScreen.CLOSE);
        click(FlowScreen.RANDOM_GAME);
        assertTrue(session.byId(RandomGameView.AVATAR).isEmpty());
        assertTrue(session.byId(RandomGameView.OPPONENT).isPresent());
    }

    @Test
    void freePlayBuildsFromEveryCardAndPlaysTheChosenDecksAiAndSeed() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.FREE_NEW_DECK);
        var flow = new FlowController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        var first = flow.builder().leaders(Faction.NILFGAARD).getFirst();
        assertTrue(session.byId(FlowScreen.leaderId(first.id())).isEmpty(), "Northern Realms' leaders first");
        click(NewDeckView.factionId(Faction.NILFGAARD));
        assertTrue(chosen(NewDeckView.factionId(Faction.NILFGAARD)));
        click(FlowScreen.leaderId(first.id()));
        var pages = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(pages.substring(pages.lastIndexOf(' ') + 1)) > 10, "every implemented card: " + pages);
        click(DeckBuilderView.SAVE);
        assertEquals("New Nilfgaard deck", text(FlowScreen.freeDeckId(0, "title")), "back on the deck library");
        assertEquals(1, assertInstanceOf(Found.class, profiles.load()).profile().freePlay().size());
        click(FlowScreen.CLOSE);
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);

        click(FlowScreen.factionId("theirs", Faction.NORTHERN_REALMS));
        click(FlowScreen.tierId(Tier.RANDOM));
        assertTrue(session.focus(FlowScreen.FREE_SEED));
        for (var key : List.of("4", "x", "2")) {
            session.type(key);
        }
        session.frame();
        click(FlowScreen.FREE_START);
        var start = started.getFirst();
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), start.decks().opponentName());
        assertEquals(Optional.of(Opponent.of(Tier.RANDOM)), start.opponent());
        assertEquals(OptionalLong.of(42), start.seed(), "a key that is not a digit is refused");
        click(MATCH);
        assertTrue(session.byId(FlowScreen.FREE_START).isPresent(), "the match's way back leads to free play");
    }

    @Test
    void freePlaySeatsACharacterWithItsDeck() {
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        assertTrue(chosen(FlowScreen.tierId(Tier.LOOKAHEAD)), "tier 1 until a Character is seated");
        assertEquals("Aldert Geert", label(FlowScreen.FREE_CHARACTER_SEAT), "the roster's first is shown");
        assertTrue(session.byId(FlowScreen.FREE_CHARACTER).isEmpty(), "but not seated");
        // when: two steps along the roster seat Zyvik
        click(FlowScreen.FREE_CHARACTER_NEXT);
        click(FlowScreen.FREE_CHARACTER_NEXT);
        // then: he plays his own deck, and the page says who he is
        assertEquals("Zyvik", label(FlowScreen.FREE_CHARACTER_SEAT));
        assertTrue(disabled(FlowScreen.FREE_CHARACTER_SEAT));
        assertFalse(chosen(FlowScreen.tierId(Tier.LOOKAHEAD)));
        int siege = DeckPool.standard().all().indexOf(DeckPool.standard().find("nr-siege").orElseThrow());
        assertTrue(present(FlowScreen.choiceId("theirs", siege)), "Kaedweni Siege is the opponent's deck");
        assertEquals("Zyvik, Kaedweni sergeant · T2 · plays Kaedweni Siege", text(FlowScreen.FREE_CHARACTER));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                || overrun.toString().contains("free-ai")).toList());
        click(FlowScreen.FREE_START);
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        assertEquals(Optional.of(Opponent.of(zyvik)), started.getFirst().opponent());
        assertEquals("Kaedweni Siege", started.getFirst().decks().opponentName());
        // and a tier takes the Seat back, the Character staying shown
        click(MATCH);
        click(FlowScreen.tierId(Tier.RANDOM));
        assertTrue(session.byId(FlowScreen.FREE_CHARACTER).isEmpty());
        assertFalse(disabled(FlowScreen.FREE_CHARACTER_SEAT));
        click(FlowScreen.FREE_CHARACTER_SEAT);
        assertTrue(disabled(FlowScreen.FREE_CHARACTER_SEAT), "pressing the name seats him again");
    }

    @Test
    void noCharactersNameOverrunsItsRowInEitherLanguage() {
        for (var language : Language.values()) {
            settings.save(Settings.DEFAULT.withLanguage(language));
            open(ProfileStore.inMemory());
            click(FlowScreen.NEW_GAME);
            click(FlowScreen.FREE_PLAY);
            // The names are long (Barnabas-Basil Foulty): the stepper has a row of its own, not the tiers'.
            assertNotSame(element(FlowScreen.tierId(Tier.SEARCH)).parent(), element(FlowScreen.FREE_CHARACTER_NEXT).parent());
            for (int i = 0; i < Roster.standard().all().size(); i++) {
                click(FlowScreen.FREE_CHARACTER_NEXT);
                var name = label(FlowScreen.FREE_CHARACTER_SEAT);
                assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                                || overrun.toString().contains("free-ai"))
                        .toList(), language + ", " + name);
            }
            session.close();
            session = null;
        }
    }

    @Test
    void theStepperGoesRoundTheRosterAndSpeaksRussian() {
        settings.save(Settings.DEFAULT.withLanguage(Language.RUSSIAN));
        open(ProfileStore.inMemory());
        click(FlowScreen.NEW_GAME);
        click(FlowScreen.FREE_PLAY);
        click(FlowScreen.FREE_CHARACTER_PREVIOUS);
        assertEquals("Сесиль Бурдон", label(FlowScreen.FREE_CHARACTER_SEAT), "back from the first is the last");
        for (int i = 0; i < 41; i++) {
            click(FlowScreen.FREE_CHARACTER_PREVIOUS);
        }
        assertEquals("Ирина Ренар", label(FlowScreen.FREE_CHARACTER_SEAT));
        assertEquals("Ирина Ренар, директор театра · T2 · колода «Работорговцы»", text(FlowScreen.FREE_CHARACTER));
    }
}
