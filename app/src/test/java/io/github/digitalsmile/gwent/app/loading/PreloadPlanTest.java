package io.github.digitalsmile.gwent.app.loading;

import io.github.digitalsmile.gwent.app.card.CardLooks;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.card.face.FaceKey;
import io.github.digitalsmile.gwent.app.card.face.PortraitMarks;
import io.github.digitalsmile.gwent.app.home.HomeController;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PreloadPlanTest {

    private final Map<Integer, CardDef> cards = new HashMap<>();

    PreloadPlanTest() {
        cards.put(100, TestCards.LEADER);
        cards.put(101, TestCards.STRATAGEM);
        cards.put(200, TestCards.LEADER_NG);
        IntStream.rangeClosed(1, 300).filter(id -> !cards.containsKey(id))
                .forEach(id -> cards.put(id, TestCards.unit(id, 3, Faction.NORTHERN_REALMS, CardColor.BRONZE, 4)));
    }

    private Optional<CardDef> def(int id) {
        return Optional.ofNullable(cards.get(id));
    }

    private static PortraitMarks marks(CardDef def) {
        return new PortraitMarks(def.power(), OptionalInt.empty(), 0);
    }

    @Test
    void theSheetsComeFirstThenTheBacksThenTheDecksCardsOnceEach() {
        var mine = new DeckList(100, 101, List.of(1, 2, 2, 3));
        var theirs = new DeckList(200, 101, List.of(3, 4));
        var plan = PreloadPlan.of(List.of(mine, theirs), List.of(), this::def,
                CardLooks.standard().faces(CardStyle.ARTWORK), PreloadPlanTest::marks);
        var faces = plan.faces();
        assertEquals(List.of(FaceKey.powerDigits().code(), FaceKey.armorDigits().code(), FaceKey.armorIcon().code(),
                FaceKey.scoreDigits().code()), faces.subList(0, 4));
        assertEquals(FaceKey.back(Faction.NORTHERN_REALMS, CardStyle.ARTWORK).code(), faces.get(4));
        assertEquals(FaceKey.back(Faction.NILFGAARD, CardStyle.ARTWORK).code(), faces.get(5));
        assertEquals(List.of(100, 101, 1, 2, 3, 200, 4), faces.subList(6, faces.size()).stream()
                .map(key -> FaceKey.of(key).id()).toList(), "every card's front once, the decks in order");
        assertEquals(List.of(100, 101, 1, 2, 3, 200, 4),
                plan.portraits().stream().map(PreloadPlan.Portrait::cardId).toList());
        assertEquals(marks(cards.get(2)), plan.portraits().get(3).marks(), "with the printed numbers");
        assertEquals(faces.size() + 7, plan.size());
    }

    @Test
    void theOwnedCardsPortraitsFollowTheDecksUpToTheCacheKeeping() {
        var deck = new DeckList(100, 101, List.of(1, 2));
        var owned = IntStream.rangeClosed(1, 250).boxed().toList();
        var plan = PreloadPlan.of(List.of(deck), owned, this::def, CardLooks.standard().faces(CardStyle.ARTWORK),
                PreloadPlanTest::marks);
        assertEquals(PreloadPlan.MAX_PORTRAITS, plan.portraits().size());
        assertEquals(List.of(100, 101, 1, 2, 3, 4), plan.portraits().subList(0, 6).stream()
                .map(PreloadPlan.Portrait::cardId).toList(), "the deck first, then the rest of the collection");
    }

    @Test
    void theSimpleStyleHasNoFrontsToMake() {
        var plan = PreloadPlan.of(List.of(new DeckList(100, 101, List.of(1))), List.of(), this::def,
                CardLooks.standard().faces(CardStyle.SIMPLE), PreloadPlanTest::marks);
        assertTrue(plan.faces().stream().noneMatch(key -> FaceKey.of(key).kind() == FaceKey.Kind.FRONT));
    }

    @Test
    void aFirstRunMakesBothStartersAndAPlayerTheirDeckAndItsOpponent() {
        var data = CardData.standard();
        var looks = CardLooks.standard().faces(CardStyle.ARTWORK);
        var store = ProfileStore.inMemory();
        var first = PreloadPlan.forMenu(new HomeController(store, data.pool(), RuleSet.STANDARD),
                id -> data.pool().find(id), looks, PreloadPlanTest::marks);
        for (var starter : List.of(StarterDecks.NORTHERN_REALMS, StarterDecks.NILFGAARD)) {
            long leader = FaceKey.front(starter.list().leaderId(), CardStyle.ARTWORK).code();
            assertTrue(first.faces().contains(leader), "no profile: both starters, " + starter.name());
        }
        store.save(Profile.starting(StarterDecks.NILFGAARD));
        var playing = PreloadPlan.forMenu(new HomeController(store, data.pool(), RuleSet.STANDARD),
                id -> data.pool().find(id), looks, PreloadPlanTest::marks);
        assertTrue(playing.faces().contains(FaceKey.front(StarterDecks.NILFGAARD.list().leaderId(), CardStyle.ARTWORK).code()));
        assertTrue(playing.faces().contains(FaceKey.back(Faction.NORTHERN_REALMS, CardStyle.ARTWORK).code()),
                "the opponent's side too");
        assertTrue(playing.portraits().stream().anyMatch(p -> p.cardId() == StarterDecks.NILFGAARD.list().cardIds().getFirst()),
                "the collection's portraits");
    }
}
