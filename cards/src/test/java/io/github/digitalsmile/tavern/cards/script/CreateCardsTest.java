package io.github.digitalsmile.tavern.cards.script;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.resolution.ChoiceKind;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.AGUARA_TRUE_FORM;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.TRISS_TELEKINESIS;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralBaseSetCards.UMAS_CURSE;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.DANCING_STAR;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralCrimsonCurseCards.NORTHERN_WIND;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralIronJudgmentCards.GASCON_IRON_FALCON;
import static io.github.digitalsmile.tavern.cards.script.neutral.NeutralMerchantsOfOfirCards.KING_COBRA;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.BRIBERY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.DAZHBOG_RUNESTONE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardBaseSetCards.IMPERIAL_DIPLOMACY;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.ARTORIUS_VIGO;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.BRAATHENS;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardMasterMirrorCards.MAGE_INFILTRATOR;
import static io.github.digitalsmile.tavern.cards.script.northern.NorthernRealmsBaseSetCards.ZORIA_RUNESTONE;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Create cards of every faction (M2 batch 5). Offers come from the card pool (the
/// Harness engine's catalog) or from starting decks.
@Tag("data")
class CreateCardsTest {

    private static void assertOffers(GameState state, Predicate<CardDef> filter) {
        var choice = state.pendingChoice().orElseThrow();
        assertEquals(ChoiceKind.CARD, choice.kind());
        assertEquals(choice.options().size(), new HashSet<>(choice.options()).size(), "distinct offers");
        for (int cardId : choice.options()) {
            assertTrue(filter.test(card(cardId)), "offer " + cardId);
        }
    }

    /// Picks the first offer and, for a unit, the melee row; returns the created instance.
    private static int pickFirst(GameState state) {
        int cardId = options(state).getFirst();
        choose(state, cardId);
        int created = state.instanceCount() - 1;
        if (state.pendingChoice().map(c -> c.kind() == ChoiceKind.ROW).orElse(false)) {
            choose(state, Row.MELEE.ordinal());
        }
        assertEquals(cardId, state.def(created).id());
        assertFalse(state.fromStartingDeck(created));
        return created;
    }

    @Test
    void umasCurseCreatesAGoldUnit() {
        var state = Given.state().hand(0, card(UMAS_CURSE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        assertEquals(3, options(state).size());
        assertOffers(state, def -> def.color() == CardColor.GOLD && def.type() == CardType.UNIT);
        int created = pickFirst(state);
        assertTrue(state.zoneOf(created).isRow());
    }

    @Test
    void aguaraCreatesASpecialOnlyFromTheRangedRow() {
        var ranged = Given.state().hand(0, card(AGUARA_TRUE_FORM), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(ranged, 0, Row.RANGED);
        assertOffers(ranged, def -> def.type() == CardType.SPECIAL);
        var melee = Given.state().hand(0, card(AGUARA_TRUE_FORM), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(melee, 0, Row.MELEE);
        assertTrue(melee.pendingChoice().isEmpty());
    }

    @Test
    void trissCopiesABronzeSpecialFromEitherStartingDeck() {
        // p0: 0 triss, 1; deck 2 dancing star | p1: 3 (5) board, 4; deck 5 northern wind
        var state = Given.state().hand(0, card(TRISS_TELEKINESIS), unit(1, 1)).deck(0, card(DANCING_STAR))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).deck(1, card(NORTHERN_WIND)).build();
        play(state, 0, Row.RANGED);
        assertEquals(Set.of(DANCING_STAR, NORTHERN_WIND), new HashSet<>(options(state)));
        choose(state, DANCING_STAR);
        choose(state, 3);
        assertEquals(2, state.power(3));
        assertEquals(Zone.DECK, state.zoneOf(2), "the deck card itself stays");
    }

    @Test
    void gasconCreatesABronzeNeutralBandit() {
        var state = Given.state().hand(0, card(GASCON_IRON_FALCON), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        assertOffers(state, def -> def.color() == CardColor.BRONZE && def.type() == CardType.UNIT
                && def.faction() == Faction.NEUTRAL && def.categories().contains("Bandit"));
    }

    @Test
    void imperialDiplomacyCreatesFromTheOpponentsFaction() {
        // player 1's leader is Northern Realms
        var state = Given.state().hand(0, card(IMPERIAL_DIPLOMACY), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        assertOffers(state, def -> def.color() == CardColor.BRONZE && def.faction() == Faction.NORTHERN_REALMS);
    }

    @Test
    void briberyCreatesAUnitFromTheOpponentsStartingDeck() {
        // p0: 0 bribery, 1 | p1: 2 king cobra (deck), 3 (hand, card id 3)
        var state = Given.state().hand(0, card(BRIBERY), unit(1, 1)).deck(1, card(KING_COBRA)).hand(1, unit(3, 1))
                .build();
        special(state, 0);
        assertEquals(Set.of(KING_COBRA, 3), new HashSet<>(options(state)));
        choose(state, 3);
        choose(state, Row.MELEE.ordinal());
        int created = state.instanceCount() - 1;
        assertEquals(0, state.sideOf(created));
        assertEquals(0, state.owner(created));
    }

    @Test
    void runestonesCreateBronzeCardsOfTheirFaction() {
        var dazhbog = Given.state().hand(0, card(DAZHBOG_RUNESTONE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(dazhbog, 0);
        assertOffers(dazhbog, def -> def.color() == CardColor.BRONZE && def.faction() == Faction.NILFGAARD);
        var zoria = Given.state().hand(0, card(ZORIA_RUNESTONE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(zoria, 0);
        assertOffers(zoria, def -> def.color() == CardColor.BRONZE && def.faction() == Faction.NORTHERN_REALMS);
    }

    @Test
    void braathensCreatesADisloyalUnitThatGoesToTheOpponent() {
        // p0: 0 braathens, 1; deck 2 mage infiltrator | p1: 3
        var state = Given.state().hand(0, card(BRAATHENS), unit(1, 1)).deck(0, card(MAGE_INFILTRATOR))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        assertEquals(List.of(MAGE_INFILTRATOR), options(state));
        int created = pickFirst(state);
        assertEquals(1, state.sideOf(created));
        assertEquals(5, state.power(0), "Assimilate: a card not from the starting deck was played");
    }

    @Test
    void artoriusCreatesAOnePowerCopy() {
        // p0: 0 artorius, 1; deck 2 fangs | p1: 3
        var state = Given.state().hand(0, card(ARTORIUS_VIGO), unit(1, 1)).deck(0, card(FANGS_OF_THE_EMPIRE))
                .hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        int created = pickFirst(state);
        assertEquals(1, state.power(created));
        assertEquals(3, state.power(0), "Assimilate");
    }
}
