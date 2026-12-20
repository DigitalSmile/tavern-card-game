package io.github.digitalsmile.tavern.profile.deck;

import io.github.digitalsmile.tavern.cards.pool.CardPool;
import io.github.digitalsmile.tavern.profile.browse.CardQuery;
import io.github.digitalsmile.tavern.profile.collection.CardCollection;
import io.github.digitalsmile.tavern.profile.deck.Edit.Done;
import io.github.digitalsmile.tavern.profile.deck.Edit.Refused;
import io.github.digitalsmile.tavern.profile.fixture.TestPool;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ForeignFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewUnits;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.tavern.profile.fixture.TestPool.FREE;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.FREE_COUNT;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NEUTRAL_LEADER;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NEUTRAL_SPECIAL;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NG_LEADER;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NG_STRATAGEM;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NG_UNIT;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NR_LEADER;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NR_LEADER_SMALL;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.NR_STRATAGEM;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.TACTICAL_ADVANTAGE;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.TOKEN;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.UNIMPLEMENTED;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.UNIMPLEMENTED_LEADER;
import static io.github.digitalsmile.tavern.profile.fixture.TestPool.WITCHER;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeckBuilderTest {

    private final CardPool pool = TestPool.pool();
    private final DeckBuilder builder = new DeckBuilder(RuleSet.STANDARD, pool, collection());

    /// Every Northern Realms bronze twice but 118 (once) and 119 (none), every gold once, the Neutral
    /// special twice, the witcher once, and twice each of the Nilfgaard unit, the token, the
    /// unimplemented unit and the free fillers.
    private static CardCollection collection() {
        var copies = new HashMap<Integer, Integer>();
        for (int id = 100; id < 118; id++) {
            copies.put(id, 2);
        }
        copies.put(118, 1);
        for (int id = 130; id < 140; id++) {
            copies.put(id, 1);
        }
        copies.put(NEUTRAL_SPECIAL, 2);
        copies.put(WITCHER, 1);
        copies.put(NG_UNIT, 2);
        copies.put(TOKEN, 2);
        copies.put(UNIMPLEMENTED, 2);
        for (int i = 0; i < FREE_COUNT; i++) {
            copies.put(FREE + i, 2);
        }
        return CardCollection.of(copies);
    }

    private CardDef card(int id) {
        return pool.require(id);
    }

    private DeckDraft start() {
        return builder.start("Test", card(NR_LEADER));
    }

    private DeckDraft add(DeckDraft draft, int... ids) {
        for (int id : ids) {
            draft = assertInstanceOf(Done.class, builder.add(draft, card(id)), "adding " + id).draft();
        }
        return draft;
    }

    private Optional<Refusal> refusal(DeckDraft draft, int id) {
        return builder.refusal(draft, card(id));
    }

    /// 10 golds (110), bronze pairs of 100, 104, 108, 112 (32) and 7 free units: 25 units, 142.
    private DeckDraft legal() {
        var draft = add(start(), 130, 131, 132, 133, 134, 135, 136, 137, 138, 139, 100, 100, 104, 104, 108, 108,
                112, 112);
        for (int i = 0; i < 7; i++) {
            draft = add(draft, FREE + i);
        }
        return draft;
    }

    @Test
    void factionsAreThoseWithAnImplementedFactionLeader() {
        assertEquals(List.of(Faction.NORTHERN_REALMS, Faction.NILFGAARD), builder.factions());
        assertEquals(List.of(card(NR_LEADER), card(NR_LEADER_SMALL)), builder.leaders(Faction.NORTHERN_REALMS));
        assertEquals(List.of(card(NR_STRATAGEM), card(TACTICAL_ADVANTAGE)), builder.stratagems(Faction.NORTHERN_REALMS));
        assertEquals(card(TACTICAL_ADVANTAGE), builder.defaultStratagem(Faction.NORTHERN_REALMS));
    }

    @Test
    void aNewDraftIsEmptyWithTheDefaultStratagem() {
        var draft = start();
        assertEquals(Faction.NORTHERN_REALMS, draft.faction());
        assertEquals(card(TACTICAL_ADVANTAGE), draft.stratagem());
        var summary = builder.summary(draft);
        assertEquals(new DeckSummary(0, 0, 0, 165, List.of(new TooFewCards(0, 25), new TooFewUnits(0, 13))), summary);
        assertFalse(summary.legal());
    }

    @Test
    void onlyAnImplementedFactionLeaderStartsADeck() {
        for (int id : List.of(NEUTRAL_LEADER, UNIMPLEMENTED_LEADER, 100, TACTICAL_ADVANTAGE)) {
            assertThrows(IllegalArgumentException.class, () -> builder.start("Test", card(id)), "card " + id);
        }
    }

    @Test
    void refusalsComeInTheirOrder() {
        var draft = add(start(), 100, 100, 130, 118);
        assertEquals(Optional.of(Refusal.NOT_COLLECTIBLE), refusal(draft, TOKEN));
        assertEquals(Optional.of(Refusal.NOT_COLLECTIBLE), refusal(draft, UNIMPLEMENTED));
        assertEquals(Optional.of(Refusal.WRONG_SLOT), refusal(draft, NR_LEADER_SMALL));
        assertEquals(Optional.of(Refusal.WRONG_SLOT), refusal(draft, NR_STRATAGEM));
        assertEquals(Optional.of(Refusal.OTHER_FACTION), refusal(draft, NG_UNIT));
        assertEquals(Optional.of(Refusal.NOT_OWNED), refusal(draft, 119));
        assertEquals(Optional.of(Refusal.NO_COPIES_LEFT), refusal(draft, 100), "bronze ×2");
        assertEquals(Optional.of(Refusal.NO_COPIES_LEFT), refusal(draft, 130), "gold ×1");
        assertEquals(Optional.of(Refusal.NO_COPIES_LEFT), refusal(draft, 118), "one owned");
        assertEquals(Optional.empty(), refusal(draft, WITCHER), "Neutral");
        assertEquals(new Refused(Refusal.NO_COPIES_LEFT), builder.add(draft, card(100)));
    }

    @Test
    void aCardDearerThanTheProvisionsLeftIsRefused() {
        // golds 110, bronze pairs 100 (8), 101 (10), 102 (12), 103 (14), 104 (8): 162 of 165
        var draft = add(start(), 130, 131, 132, 133, 134, 135, 136, 137, 138, 139, 100, 100, 101, 101, 102, 102,
                103, 103, 104, 104);
        assertEquals(3, builder.summary(draft).provisionsLeft());
        assertEquals(Optional.of(Refusal.NO_PROVISIONS), refusal(draft, 105));
        assertEquals(Optional.of(Refusal.NO_PROVISIONS), refusal(draft, NEUTRAL_SPECIAL));
        assertEquals(Optional.empty(), refusal(draft, FREE));
    }

    @Test
    void theDeckStopsAtFortyCards() {
        var draft = start();
        for (int i = 0; i < FREE_COUNT; i++) {
            draft = add(draft, FREE + i, FREE + i);
        }
        assertEquals(DeckBuilder.MAX_CARDS, draft.cards().size());
        assertEquals(Optional.of(Refusal.DECK_FULL), refusal(draft, 100));
    }

    @Test
    void aLegalDeckHasNoViolations() {
        var summary = builder.summary(legal());
        assertEquals(new DeckSummary(25, 25, 142, 165, List.of()), summary);
        assertTrue(summary.legal());
        assertEquals(23, summary.provisionsLeft());
    }

    @Test
    void theLeaderChangesInsideTheFactionAndMovesTheLimit() {
        var draft = legal();
        var smaller = assertInstanceOf(Done.class, builder.leader(draft, card(NR_LEADER_SMALL))).draft();
        assertEquals(160, builder.summary(smaller).limit());
        assertEquals(draft.cards(), smaller.cards());
        assertEquals(new Refused(Refusal.OTHER_FACTION), builder.leader(draft, card(NG_LEADER)));
        assertEquals(new Refused(Refusal.WRONG_SLOT), builder.leader(draft, card(100)));
        assertEquals(new Refused(Refusal.NOT_COLLECTIBLE), builder.leader(draft, card(UNIMPLEMENTED_LEADER)));
    }

    @Test
    void theStratagemIsOfTheFactionOrNeutralAndCostsProvisions() {
        var draft = legal();
        var withOwn = assertInstanceOf(Done.class, builder.stratagem(draft, card(NR_STRATAGEM))).draft();
        assertEquals(144, builder.summary(withOwn).provisions());
        assertEquals(new Refused(Refusal.OTHER_FACTION), builder.stratagem(draft, card(NG_STRATAGEM)));
        assertEquals(new Refused(Refusal.WRONG_SLOT), builder.stratagem(draft, card(100)));
    }

    @Test
    void theSameCardsMakeTheSameListWhateverTheOrder() {
        var one = add(start(), 100, 130, WITCHER, 100, FREE);
        var other = add(start(), FREE, 100, 100, WITCHER, 130);
        assertEquals(one, other);
        assertEquals(List.of(WITCHER, 130, 100, 100, FREE), one.save().list().cardIds());
        assertEquals(List.of(new DeckEntry(card(WITCHER), 1), new DeckEntry(card(130), 1), new DeckEntry(card(100), 2),
                new DeckEntry(card(FREE), 1)), one.entries());
    }

    @Test
    void minusTakesOneCopy() {
        var draft = add(start(), 100, 100);
        assertEquals(1, draft.minus(100).copies(100));
        assertEquals(draft, draft.minus(101));
    }

    @Test
    void aSavedDeckOpensAsItWasSaved() {
        var draft = assertInstanceOf(Done.class, builder.stratagem(legal(), card(NR_STRATAGEM))).draft();
        var opened = builder.open(draft.save()).orElseThrow();
        assertEquals(List.of(), opened.dropped());
        assertEquals(draft, opened.draft());
    }

    @Test
    void openingLeavesOutWhatIsNoLongerAllowed() {
        var ids = new ArrayList<>(List.of(100, 100, 100, TOKEN, NG_UNIT, 9999, 119, 118, 118, NR_LEADER_SMALL, 130));
        var saved = new SavedDeck("Old", new DeckList(NR_LEADER, NG_STRATAGEM, ids));
        var opened = builder.open(saved).orElseThrow();
        assertEquals(List.of(NG_STRATAGEM, 100, TOKEN, NG_UNIT, 9999, 119, 118, NR_LEADER_SMALL), opened.dropped());
        assertEquals(List.of(130, 118, 100, 100), opened.draft().save().list().cardIds());
        assertEquals(card(TACTICAL_ADVANTAGE), opened.draft().stratagem());
        assertEquals("Old", opened.draft().name());
    }

    @Test
    void aDeckOverItsProvisionsOpensWholeAndSaysSo() {
        var dear = add(start(), 130, 131, 132, 133, 134, 135, 136, 137, 138, 139, 100, 100, 101, 101, 102, 102,
                103, 103, 104, 104);
        var list = dear.save().list();
        var saved = new SavedDeck("Dear", new DeckList(NR_LEADER_SMALL, list.stratagemId(), list.cardIds()));
        var opened = builder.open(saved).orElseThrow();
        assertEquals(List.of(), opened.dropped());
        assertTrue(builder.summary(opened.draft()).violations().contains(new ProvisionsExceeded(162, 160)));
    }

    @Test
    void aDeckWhoseLeaderIsGoneDoesNotOpen() {
        assertEquals(Optional.empty(), builder.open(new SavedDeck("X", new DeckList(9999, TACTICAL_ADVANTAGE, List.of()))));
        assertEquals(Optional.empty(), builder.open(new SavedDeck("X", new DeckList(UNIMPLEMENTED_LEADER,
                TACTICAL_ADVANTAGE, List.of()))));
    }

    @Test
    void theShelfHoldsTheOwnedMainCardsOfTheFactionAndNeutralDearestFirst() {
        var draft = add(start(), 134, 100);
        var shelf = builder.shelf(draft, CardQuery.ALL, TestPool.names());
        var ids = shelf.stream().map(entry -> entry.card().id()).toList();
        assertEquals(List.of(134, 139, 133, 138), ids.subList(0, 4), "13, 13, 12, 12");
        assertFalse(ids.contains(119), "not owned");
        assertFalse(ids.contains(NG_UNIT));
        assertFalse(ids.contains(TOKEN));
        assertFalse(ids.contains(UNIMPLEMENTED));
        assertFalse(ids.contains(NR_LEADER));
        assertFalse(ids.contains(TACTICAL_ADVANTAGE));
        assertTrue(ids.containsAll(List.of(WITCHER, NEUTRAL_SPECIAL, 118)));
        var gold = shelf.getFirst();
        assertEquals(new ShelfCard(card(134), 1, 1, Optional.of(Refusal.NO_COPIES_LEFT)), gold);
        var knight = shelf.stream().filter(entry -> entry.card().id() == 100).findFirst().orElseThrow();
        assertEquals(new ShelfCard(card(100), 2, 1, Optional.empty()), knight);
        assertTrue(knight.addable());
    }

    @Test
    void theShelfFollowsTheQuery() {
        var draft = start();
        assertEquals(List.of(card(WITCHER)), builder.shelf(draft, CardQuery.ALL.withText("witch"), TestPool.names())
                .stream().map(ShelfCard::card).toList());
        assertEquals(List.of(card(NEUTRAL_SPECIAL)), builder.shelf(draft,
                CardQuery.ALL.withTypes(Set.of(CardType.SPECIAL)), TestPool.names()).stream().map(ShelfCard::card).toList());
    }

    @Test
    void freePlayOwnsAsManyCopiesAsTheRulesAllow() {
        var free = new DeckBuilder(RuleSet.STANDARD, pool, CardCollection.EVERYTHING);
        assertEquals(2, free.allowed(card(119)));
        assertEquals(1, free.allowed(card(130)));
        var draft = free.start("Free", card(NR_LEADER));
        assertTrue(free.shelf(draft, CardQuery.ALL, TestPool.names()).stream().anyMatch(entry -> entry.card().id() == 119));
    }

    @Test
    void underModernRulesTheCardsComeFromAnyFactionAsOffFactionAllows() {
        var free = new DeckBuilder(RuleSet.STANDARD, pool, collection(), new DeckRules(OffFaction.FREE, 140));
        var draft = free.start("Mixed", card(NG_LEADER));
        draft = assertInstanceOf(Done.class, free.add(draft, card(100))).draft();
        assertEquals(140 + card(NG_LEADER).provision(), free.summary(draft).limit(), "the allowance and the bonus");
        assertEquals(card(100).provision() + draft.stratagem().provision(), free.summary(draft).provisions());
        assertTrue(free.stratagems(Faction.NILFGAARD).contains(card(NR_STRATAGEM)));
        assertTrue(free.shelf(draft, CardQuery.ALL, TestPool.names()).stream().anyMatch(entry -> entry.card().id() == 101));
        assertEquals(List.of(), free.summary(draft).violations().stream()
                .filter(violation -> violation instanceof ForeignFaction).toList());
        var none = new DeckBuilder(RuleSet.STANDARD, pool, collection(), new DeckRules(OffFaction.NONE, 150));
        assertEquals(Optional.of(Refusal.OTHER_FACTION), none.refusal(none.start("Pure", card(NG_LEADER)), card(100)));
    }

    @Test
    void underLimitedSixOffFactionCardsFitAtAProvisionMoreEach() {
        var limited = new DeckBuilder(RuleSet.STANDARD, pool, collection(), new DeckRules(OffFaction.LIMITED, 150));
        var draft = limited.start("Limited", card(NG_LEADER));
        for (int id : new int[]{100, 100, 101, 101, 102, 102}) {
            draft = assertInstanceOf(Done.class, limited.add(draft, card(id)), "adding " + id).draft();
        }
        assertEquals(Optional.of(Refusal.TOO_MANY_OFF_FACTION), limited.refusal(draft, card(103)));
        assertEquals(Optional.empty(), limited.refusal(draft, card(NG_UNIT)), "the Home faction's cards still fit");
        assertEquals(card(103).provision() + OffFaction.COST, limited.cost(card(103), Faction.NILFGAARD));
        assertEquals(card(NG_UNIT).provision(), limited.cost(card(NG_UNIT), Faction.NILFGAARD));
        int spent = draft.stratagem().provision();
        for (var card : draft.cards()) {
            spent += card.provision() + OffFaction.COST;
        }
        assertEquals(spent, limited.summary(draft).provisions());
    }
}
