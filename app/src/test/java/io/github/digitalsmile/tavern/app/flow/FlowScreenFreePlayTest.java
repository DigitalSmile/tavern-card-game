package io.github.digitalsmile.tavern.app.flow;

import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.app.deck.DeckBuilderView;
import io.github.digitalsmile.tavern.app.deck.NewDeckView;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.match.Opponent;
import io.github.digitalsmile.tavern.app.random.RandomGameView;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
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
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);
        var roster = Roster.standard();
        assertTrue(shows(FlowIds.FREE_CHARACTER_AVATAR,
                avatars.of(roster.find("aldert-geert").orElseThrow()).orElseThrow()), "the shown one, not yet seated");
        click(FlowIds.FREE_CHARACTER_NEXT);
        click(FlowIds.FREE_CHARACTER_NEXT);
        assertTrue(shows(FlowIds.FREE_CHARACTER_AVATAR, avatars.of(roster.find("zyvik").orElseThrow()).orElseThrow()));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                || overrun.toString().contains("free-ai")).toList());
    }

    @Test
    void freePlaysChoicesStandOnTheirSides() {
        open(ProfileStore.inMemory());
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);
        assertTrue(element(FlowIds.FREE_YOURS).classes().contains("home-side-yours"));
        assertTrue(element(FlowIds.FREE_THEIRS).classes().contains("home-side-theirs"));
        assertTrue(element(FlowIds.PANEL).classes().contains(FlowIds.VERSUS_PANEL), "the wider page");
        assertTrue(inside(FlowIds.factionId("yours", Faction.NILFGAARD), FlowIds.FREE_YOURS));
        assertTrue(inside(FlowIds.choiceId("yours", 0), FlowIds.FREE_YOURS));
        assertTrue(inside(FlowIds.factionId("theirs", Faction.NILFGAARD), FlowIds.FREE_THEIRS));
        click(FlowIds.factionId("theirs", Faction.NORTHERN_REALMS));
        assertTrue(inside(FlowIds.choiceId("theirs", 0), FlowIds.FREE_THEIRS));
        assertFalse(inside(FlowIds.choiceId("theirs", 0), FlowIds.FREE_YOURS));
        for (var id : List.of(FlowIds.tierId(Tier.RANDOM), FlowIds.FREE_CHARACTER_SEAT, FlowIds.FREE_CHARACTER_NEXT)) {
            assertTrue(inside(id, FlowIds.FREE_THEIRS), id + ": who plays the opponent");
            assertFalse(inside(id, FlowIds.FREE_YOURS), id);
        }
        assertFalse(inside(FlowIds.FREE_START, FlowIds.FREE_YOURS) || inside(FlowIds.FREE_START, FlowIds.FREE_THEIRS),
                "Play and the seed belong to both");
        assertTrue(session.overruns().isEmpty(), session.overruns().toString());
    }

    @Test
    void withoutTheArtSetThePagesHaveNoAvatars() {
        open(ProfileStore.inMemory());
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);
        assertTrue(session.byId(FlowIds.FREE_CHARACTER_AVATAR).isEmpty());
        click(FlowIds.CLOSE);
        click(FlowIds.RANDOM_GAME);
        assertTrue(session.byId(RandomGameView.AVATAR).isEmpty());
        assertTrue(session.byId(RandomGameView.OPPONENT).isPresent());
    }

    @Test
    void freePlayBuildsFromEveryCardAndPlaysTheChosenDecksAiAndSeed() {
        var profiles = ProfileStore.inMemory();
        open(profiles);
        click(FlowIds.DECKS);
        click(FREE_NEW_DECK);
        var flow = new FlowController(profiles, CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        var first = flow.builder().leaders(Faction.NILFGAARD).getFirst();
        assertTrue(session.byId(FlowIds.leaderId(first.id())).isEmpty(), "Northern Realms' leaders first");
        click(NewDeckView.factionId(Faction.NILFGAARD));
        assertTrue(chosen(NewDeckView.factionId(Faction.NILFGAARD)));
        click(FlowIds.leaderId(first.id()));
        var pages = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(pages.substring(pages.lastIndexOf(' ') + 1)) > 10, "every implemented card: " + pages);
        click(DeckBuilderView.SAVE);
        assertEquals("New Nilfgaard deck", text(freeDeckId(0, "title")), "back on the deck library");
        assertEquals(1, assertInstanceOf(Found.class, profiles.load()).profile().freePlay().size());
        click(FlowIds.CLOSE);
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);

        click(FlowIds.factionId("theirs", Faction.NORTHERN_REALMS));
        click(FlowIds.tierId(Tier.RANDOM));
        assertTrue(session.focus(FlowIds.FREE_SEED));
        for (var key : List.of("4", "x", "2")) {
            session.type(key);
        }
        session.frame();
        click(FlowIds.FREE_START);
        var start = started.getFirst();
        assertEquals(StarterDecks.NORTHERN_REALMS.name(), start.decks().opponentName());
        assertEquals(new MatchKind.Free(Opponent.of(Tier.RANDOM), OptionalLong.of(42)), start.kind(),
                "a key that is not a digit is refused");
        click(MATCH);
        assertTrue(session.byId(FlowIds.FREE_START).isPresent(), "the match's way back leads to free play");
    }

    @Test
    void freePlaySeatsACharacterWithItsDeck() {
        open(ProfileStore.inMemory());
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);
        assertTrue(chosen(FlowIds.tierId(Tier.LOOKAHEAD)), "tier 1 until a Character is seated");
        assertEquals("Aldert Geert", label(FlowIds.FREE_CHARACTER_SEAT), "the roster's first is shown");
        assertTrue(session.byId(FlowIds.FREE_CHARACTER).isEmpty(), "but not seated");
        // when: two steps along the roster seat Zyvik
        click(FlowIds.FREE_CHARACTER_NEXT);
        click(FlowIds.FREE_CHARACTER_NEXT);
        // then: he plays his own deck, and the page says who he is
        assertEquals("Zyvik", label(FlowIds.FREE_CHARACTER_SEAT));
        assertTrue(disabled(FlowIds.FREE_CHARACTER_SEAT));
        assertFalse(chosen(FlowIds.tierId(Tier.LOOKAHEAD)));
        int siege = DeckPool.standard().all().indexOf(DeckPool.standard().find("nr-siege").orElseThrow());
        assertTrue(present(FlowIds.choiceId("theirs", siege)), "Kaedweni Siege is the opponent's deck");
        assertEquals("Zyvik, Kaedweni sergeant · T2 · plays Kaedweni Siege", text(FlowIds.FREE_CHARACTER));
        assertEquals(List.of(), session.overruns().stream().filter(overrun -> overrun.toString().contains("free-character")
                || overrun.toString().contains("free-ai")).toList());
        click(FlowIds.FREE_START);
        var zyvik = Roster.standard().find("zyvik").orElseThrow();
        assertEquals(Opponent.of(zyvik), assertInstanceOf(MatchKind.Free.class, started.getFirst().kind()).opponent());
        assertEquals("Kaedweni Siege", started.getFirst().decks().opponentName());
        // and a tier takes the Seat back, the Character staying shown
        click(MATCH);
        click(FlowIds.tierId(Tier.RANDOM));
        assertTrue(session.byId(FlowIds.FREE_CHARACTER).isEmpty());
        assertFalse(disabled(FlowIds.FREE_CHARACTER_SEAT));
        click(FlowIds.FREE_CHARACTER_SEAT);
        assertTrue(disabled(FlowIds.FREE_CHARACTER_SEAT), "pressing the name seats him again");
    }

    @Test
    void noCharactersNameOverrunsItsRowInEitherLanguage() {
        for (var language : Language.values()) {
            settings.save(Settings.DEFAULT.withLanguage(language));
            open(ProfileStore.inMemory());
            click(FlowIds.NEW_GAME);
            click(FlowIds.FREE_PLAY);
            // The names are long (Barnabas-Basil Foulty): the stepper has a row of its own, not the tiers'.
            assertNotSame(element(FlowIds.tierId(Tier.SEARCH)).parent(), element(FlowIds.FREE_CHARACTER_NEXT).parent());
            for (int i = 0; i < Roster.standard().all().size(); i++) {
                click(FlowIds.FREE_CHARACTER_NEXT);
                var name = label(FlowIds.FREE_CHARACTER_SEAT);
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
        click(FlowIds.NEW_GAME);
        click(FlowIds.FREE_PLAY);
        click(FlowIds.FREE_CHARACTER_PREVIOUS);
        assertEquals("Сесиль Бурдон", label(FlowIds.FREE_CHARACTER_SEAT), "back from the first is the last");
        for (int i = 0; i < 41; i++) {
            click(FlowIds.FREE_CHARACTER_PREVIOUS);
        }
        assertEquals("Ирина Ренар", label(FlowIds.FREE_CHARACTER_SEAT));
        assertEquals("Ирина Ренар, директор театра · T2 · колода «Работорговцы»", text(FlowIds.FREE_CHARACTER));
    }
}
