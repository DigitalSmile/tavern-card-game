package io.github.digitalsmile.tavern.cards.script.skellige;

import io.github.digitalsmile.tavern.rules.action.Action.PlayCard;
import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.fixture.TestCards;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static io.github.digitalsmile.tavern.cards.script.Harness.ENGINE;
import static io.github.digitalsmile.tavern.cards.script.Harness.apply;
import static io.github.digitalsmile.tavern.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.tavern.cards.script.Harness.card;
import static io.github.digitalsmile.tavern.cards.script.Harness.choose;
import static io.github.digitalsmile.tavern.cards.script.Harness.options;
import static io.github.digitalsmile.tavern.cards.script.Harness.order;
import static io.github.digitalsmile.tavern.cards.script.Harness.play;
import static io.github.digitalsmile.tavern.cards.script.Harness.special;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeBaseSetCards.SIGRDRIFAS_RITE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMasterMirrorCards.HARALD_AN_CRAITE;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeMasterMirrorCards.TUIRSEACH_INVADER;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligePriceOfPowerCards.*;
import static io.github.digitalsmile.tavern.cards.script.skellige.SkelligeTokenCards.DEAFENING_SIREN;
import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Price of Power set's Skellige cards (slice 3d). Ids: player 0's cards in the order added, then player 1's,
/// then the four command-zone cards; created cards follow.
@Tag("data")
class SkelligePriceOfPowerCardsTest {

    private static final int MELEE_1 = new RowRef(1, Row.MELEE).code();
    private static final int RANGED_1 = new RowRef(1, Row.RANGED).code();

    @Test
    void tearsOfSirenRainsOnAnEnemyRowAndSpawnsASirenOppositeIt() {
        // p0: 0 tears, 1 | p1: 2
        var state = Given.state().hand(0, card(TEARS_OF_SIREN), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        choose(state, RANGED_1);
        assertEquals(Optional.of(RowEffect.RAIN), state.rowEffect(1, Row.RANGED));
        int siren = state.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, state.def(siren).id());
        assertEquals(Zone.RANGED, state.zoneOf(siren));
        assertEquals(0, state.sideOf(siren));
    }

    @Test
    void offeringToTheSeaHitsEveryUnitThenSpawnsASirenBoostedByTheAlliesHit() {
        // p0: 0 (5) melee, 1 (5) ranged, 2 offering, 3 | p1: 4 (5) melee, 5
        var state = Given.state().melee(0, unit(0, 5)).ranged(0, unit(1, 5)).hand(0, card(OFFERING_TO_THE_SEA), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        special(state, 2);
        assertEquals(List.of(4, 4, 4), List.of(state.power(0), state.power(1), state.power(4)));
        int siren = state.instanceCount() - 1;
        assertEquals(DEAFENING_SIREN, state.def(siren).id());
        assertEquals(0, state.sideOf(siren));
        assertEquals(card(DEAFENING_SIREN).power() + 2, state.power(siren), "two allied targets");
    }

    @Test
    void melusineCultistRainsByOrderAndBoostsByTheWeatherOpposite() {
        // p0: 0 cultist melee, 1 | p1: 2
        var rain = Given.state().melee(0, card(MELUSINE_CULTIST)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        rain.setCharges(0, 1);
        order(rain, 0);
        choose(rain, MELEE_1);
        assertEquals(Optional.of(RowEffect.RAIN), rain.rowEffect(1, Row.MELEE));
        assertEquals(2, rain.rowEffectTurns(1, Row.MELEE));

        // p0: 0 (5) melee, 1 cultist melee, 2 (5) melee, 3 | p1: 4
        var given = Given.state().melee(0, unit(0, 5), card(MELUSINE_CULTIST), unit(2, 5)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1));
        var drizzle = given.build();
        drizzle.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.RAIN), 3);
        play(drizzle, 3, Row.RANGED);
        assertEquals(List.of(5, 6), List.of(drizzle.power(0), drizzle.power(2)), "Rain: the unit to the right");

        var storm = given.build();
        storm.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.STORM), 3);
        play(storm, 3, Row.RANGED);
        assertEquals(List.of(6, 6), List.of(storm.power(0), storm.power(2)), "Storm: both neighbours instead");

        var clear = given.build();
        play(clear, 3, Row.RANGED);
        assertEquals(List.of(5, 5), List.of(clear.power(0), clear.power(2)));
    }

    @Test
    void havfrueSingerSpawnsASirenTheFirstTimeYouHealAnAllyInYourTurn() {
        // p0: 0 hermit melee (3), 1 (5) melee, 2 singer, 3 | p1: 4, 5
        var state = Given.state().melee(0, card(HERMIT), unit(1, 5)).hand(0, card(HAVFRUE_SINGER), unit(3, 1))
                .hand(1, unit(4, 1), unit(5, 1)).build();
        state.setPower(0, 3);
        state.setPower(1, 1);
        int sirens = state.instanceCount();
        play(state, 2, Row.MELEE);
        assertEquals(List.of(0, 1), options(state));
        choose(state, 1);
        assertEquals(2, state.power(1), "healed by 2 to 3, then the Hermit's 1 at the turn end");
        assertEquals(3 + 2, state.power(0), "the Hermit healed himself");
        assertEquals(sirens + 1, state.instanceCount(), "the Hermit's Heal at the turn end is the second");
        assertEquals(DEAFENING_SIREN, state.def(sirens).id());
        assertEquals(Zone.MELEE, state.zoneOf(sirens));
        play(state, 4, Row.MELEE);
        play(state, 3, Row.RANGED);
        assertEquals(sirens + 2, state.instanceCount(), "a new turn");
    }

    @Test
    void hermitWoundsHimselfThenStrikesRightAndHealsWhileBerserk() {
        // p0: 0 (5) melee, 1 hermit, 2 | p1: 3
        var state = Given.state().melee(0, unit(0, 5)).hand(0, card(HERMIT), unit(2, 1)).hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 0));
        assertEquals(card(HERMIT).power() - 4 + 2, state.power(1), "4 damage, then healed 2 at the turn end");
        assertEquals(4, state.power(0), "the unit to the right");
    }

    @Test
    void messengerOfTheSeaGrowsWhenRainOrStormHitsEnemies() {
        // p0: 0 messenger ranged, 1 | p1: 2 (5) melee, 3 (5) melee, 4 (5) ranged, 5
        var state = Given.state().ranged(0, card(MESSENGER_OF_THE_SEA)).hand(0, unit(1, 1))
                .melee(1, unit(2, 5), unit(3, 5)).ranged(1, unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.STORM), 2);
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.FROST), 2);
        play(state, 1, Row.RANGED);
        assertEquals(List.of(4, 4, 3), List.of(state.power(2), state.power(3), state.power(4)));
        assertEquals(card(MESSENGER_OF_THE_SEA).power() + 2, state.power(0), "Storm's two hits, not Frost's");
    }

    @Test
    void littleHavfrueGrowsWhenBondedAndRainsByOrder() {
        // p0: 0 havfrue melee, 1 havfrue, 2 | p1: 3, 4
        var state = Given.state().melee(0, card(LITTLE_HAVFRUE)).hand(0, card(LITTLE_HAVFRUE), unit(2, 1))
                .hand(1, unit(3, 1), unit(4, 1)).build();
        state.setCharges(0, 1);
        int power = card(LITTLE_HAVFRUE).power();
        order(state, 0);
        choose(state, RANGED_1);
        assertEquals(power - 4, state.power(0));
        assertEquals(Optional.of(RowEffect.RAIN), state.rowEffect(1, Row.RANGED));
        play(state, 1, Row.MELEE);
        assertEquals(power + 2, state.basePower(1), "Bonded");
    }

    @Test
    void fulmarPlaysTearsOfSirenAndTurnsRainIntoStorm() {
        // p0: 0 fulmar, 1 | p1: 2
        var state = Given.state().hand(0, card(FULMAR), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, MELEE_1);
        assertEquals(Optional.of(RowEffect.RAIN), state.rowEffect(1, Row.MELEE));
        assertEquals(DEAFENING_SIREN, state.def(state.instanceCount() - 1).id());

        // p0: 0 fulmar melee, 1 | p1: 2
        var storm = Given.state().melee(0, card(FULMAR)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        storm.setCharges(0, 1);
        assertFalse(canUseOrder(storm, 0), "no Rain");
        storm.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.RAIN), 3);
        order(storm, 0);
        assertEquals(List.of(RANGED_1), options(storm));
        choose(storm, RANGED_1);
        assertEquals(Optional.of(RowEffect.STORM), storm.rowEffect(1, Row.RANGED));
        assertEquals(3, storm.rowEffectTurns(1, Row.RANGED));
    }

    @Test
    void brideOfTheSeaRaisesAnAlchemyCardCheaperThanFourPlusTheEnemyWeather() {
        // p0: 0 bride, 1, graveyard 2 tears (4), 3 offering (6) | p1: 4
        var given = Given.state().hand(0, card(BRIDE_OF_THE_SEA), unit(1, 1))
                .graveyard(0, card(TEARS_OF_SIREN), card(OFFERING_TO_THE_SEA)).hand(1, unit(4, 1));
        var dry = given.build();
        play(dry, 0, Row.MELEE);
        assertEquals(List.of(2), options(dry));
        choose(dry, 2);
        choose(dry, RANGED_1);
        assertEquals(Optional.of(RowEffect.RAIN), dry.rowEffect(1, Row.RANGED));

        var wet = given.build();
        wet.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.RAIN), 1);
        wet.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.STORM), 1);
        play(wet, 0, Row.MELEE);
        assertEquals(List.of(2, 3), options(wet), "4 + 2");
    }

    @Test
    void melusineFeedsOnHerNeighboursAndRefreshesNextToACultist() {
        // p0: 0 (5) melee, 1 melusine melee, 2 cultist melee, 3 | p1: 4
        var state = Given.state().melee(0, unit(0, 5), card(MELUSINE), card(MELUSINE_CULTIST)).hand(0, unit(3, 1))
                .hand(1, unit(4, 1)).build();
        int power = card(MELUSINE).power();
        play(state, 3, Row.RANGED);
        assertEquals(List.of(4, 0), List.of(state.power(0), state.armor(2)), "the Cultist's armor took it");
        assertEquals(List.of(power + 2, power + 2), List.of(state.basePower(1), state.power(1)));
        assertEquals(1, state.charges(1), "a Cultist was hit: the Order is refreshed");

        // p0: 0 melusine, 1 | p1: 2
        var played = Given.state().hand(0, card(MELUSINE), unit(1, 1)).hand(1, unit(2, 1)).build();
        play(played, 0, Row.MELEE);
        assertTrue(played.hasStatus(0, Status.VEIL));

        // p0: 0 melusine melee, 1 | p1: 2
        var rain = Given.state().melee(0, card(MELUSINE)).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        rain.setCharges(0, 1);
        order(rain, 0);
        choose(rain, MELEE_1);
        assertEquals(Optional.of(RowEffect.RAIN), rain.rowEffect(1, Row.MELEE));
        assertEquals(power - 2, rain.power(0));
    }

    @Test
    void fucusyaRaisesADoomedUnitAndRainsOppositeForTheUnusedProvisions() {
        // p0: 0 fucusya, 1, graveyard 2 invader (4), 3 harald (12), 4 (Neutral) | p1 passed: 5
        var state = Given.state().hand(0, card(FUCUSYA), unit(1, 1))
                .graveyard(0, card(TUIRSEACH_INVADER), card(HARALD_AN_CRAITE),
                        unit(4, 1, Faction.NEUTRAL, CardColor.BRONZE, 4))
                .hand(1, unit(5, 1)).passed(1).build();
        play(state, 0, Row.RANGED);
        assertEquals(List.of(2), options(state));
        choose(state, 2);
        choose(state, Row.MELEE.ordinal());
        assertTrue(state.hasStatus(2, Status.DOOMED));
        assertEquals(Optional.of(RowEffect.RAIN), state.rowEffect(1, Row.RANGED));
        assertEquals(10 - card(TUIRSEACH_INVADER).provision(), state.rowEffectTurns(1, Row.RANGED));
    }

    @Test
    void rioghanStartsInTheGraveyard() {
        var cards = new ArrayList<CardDef>();
        for (int i = 0; i < 24; i++) {
            cards.add(unit(800 + i, 2));
        }
        cards.add(card(RIOGHAN_THE_UNDYING));
        var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
        var state = ENGINE.newMatch(new MatchSetup(RuleSet.STANDARD, 5, deck, deck)).state();
        assertEquals(Zone.GRAVEYARD, state.zoneOf(24));
    }

    @Test
    void rioghanPlayedFromTheGraveyardTriggersEveryTurnOfTheEnemyRainAndStorm() {
        // p0: 0 fucusya, 1, graveyard 2 rioghan | p1 passed: 3 (10) melee, 4 (10) melee, 5 (10) ranged, 6
        var state = Given.state().hand(0, card(FUCUSYA), unit(1, 1)).graveyard(0, card(RIOGHAN_THE_UNDYING))
                .melee(1, unit(3, 10), unit(4, 10)).ranged(1, unit(5, 10)).hand(1, unit(6, 1)).passed(1).build();
        state.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.STORM), 2);
        state.setRowEffect(1, Row.RANGED, Optional.of(RowEffect.RAIN), 1);
        play(state, 0, Row.MELEE);
        choose(state, 2);
        choose(state, Row.RANGED.ordinal());
        assertEquals(List.of(8, 8, 9), List.of(state.power(3), state.power(4), state.power(5)));
        assertEquals(Optional.empty(), state.rowEffect(1, Row.RANGED));
        assertEquals(Optional.of(RowEffect.RAIN), state.rowEffect(1, Row.MELEE), "Fucusya's Rain afterwards");
        assertEquals(10 - card(RIOGHAN_THE_UNDYING).provision(), state.rowEffectTurns(1, Row.MELEE));
    }

    @Test
    void rioghanSummonedFromTheGraveyardTriggersButNotFromTheHand() {
        // p0: 0 rite, 1, graveyard 2 rioghan | p1 passed: 3 (10) melee, 4
        var summoned = Given.state().hand(0, card(SIGRDRIFAS_RITE), unit(1, 1)).graveyard(0, card(RIOGHAN_THE_UNDYING))
                .melee(1, unit(3, 10)).hand(1, unit(4, 1)).passed(1).build();
        summoned.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.STORM), 3);
        special(summoned, 0);
        choose(summoned, new RowRef(0, Row.MELEE).code());
        choose(summoned, 2);
        assertEquals(Zone.MELEE, summoned.zoneOf(2));
        assertEquals(7, summoned.power(3), "three Storm turns");

        // p0: 0 rioghan, 1 | p1 passed: 2 (10) melee, 3
        var hand = Given.state().hand(0, card(RIOGHAN_THE_UNDYING), unit(1, 1)).melee(1, unit(2, 10))
                .hand(1, unit(3, 1)).passed(1).build();
        hand.setRowEffect(1, Row.MELEE, Optional.of(RowEffect.STORM), 3);
        play(hand, 0, Row.MELEE);
        assertEquals(10, hand.power(2));
        assertEquals(3, hand.rowEffectTurns(1, Row.MELEE));
    }
}
