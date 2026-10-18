package io.github.digitalsmile.gwent.cards.script.monsters;

import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import static io.github.digitalsmile.gwent.cards.script.Harness.canUseOrder;
import static io.github.digitalsmile.gwent.cards.script.Harness.card;
import static io.github.digitalsmile.gwent.cards.script.Harness.choose;
import static io.github.digitalsmile.gwent.cards.script.Harness.options;
import static io.github.digitalsmile.gwent.cards.script.Harness.order;
import static io.github.digitalsmile.gwent.cards.script.Harness.play;
import static io.github.digitalsmile.gwent.cards.script.Harness.special;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersBaseSetCards.FORKTAIL;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersCrimsonCurseCards.*;
import static io.github.digitalsmile.gwent.cards.script.monsters.MonstersTokenCards.EKIMMARA;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The Monsters cards of the Crimson Curse set (slice 3b, ADR 0112). Ids: player 0's cards in the order
/// added, then player 1's; a spawned card is the newest instance. Playing a card ends the turn, so a
/// turn-end ability is reached by playing a filler.
@Tag("data")
class MonstersCrimsonCurseCardsTest {

    private static int power(int cardId) {
        return card(cardId).power();
    }

    private static List<Integer> instancesOf(GameState state, int cardId) {
        return IntStream.range(0, state.instanceCount()).filter(id -> state.def(id).id() == cardId).boxed().toList();
    }

    @Test
    void katakanSpawnsAnEkimmaraOnItsRowAndEnemyBleedingShortensItsCooldown() {
        // p0: 0 katakan ranged, 1 alp, 2 | p1: 3 (5) melee, 4
        var state = Given.state().ranged(0, card(KATAKAN)).hand(0, card(ALP), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        var ekimmaras = instancesOf(state, EKIMMARA);
        assertEquals(1, ekimmaras.size());
        assertEquals(Zone.RANGED, state.zoneOf(ekimmaras.getFirst()));
        int cooldown = state.cooldown(0);
        assertTrue(cooldown > 0);
        play(state, 1, Row.MELEE);
        choose(state, 3);
        assertEquals(-3, state.vitality(3));
        assertEquals(cooldown - 1, state.cooldown(0));
    }

    @Test
    void crimsonCurseRaisesABloodMoonForFiveTurnsAndSpawnsTwoEkimmarasFacingIt() {
        // p0: 0 curse, 1 | p1: 2
        var state = Given.state().hand(0, card(CRIMSON_CURSE), unit(1, 1)).hand(1, unit(2, 1)).build();
        special(state, 0);
        assertEquals(List.of(new RowRef(1, Row.MELEE).code(), new RowRef(1, Row.RANGED).code()), options(state));
        choose(state, new RowRef(1, Row.RANGED).code());
        assertEquals(Optional.of(RowEffect.BLOOD_MOON), state.rowEffect(1, Row.RANGED));
        assertEquals(5 - 1, state.rowEffectTurns(1, Row.RANGED), "p1's turn has started");
        var ekimmaras = instancesOf(state, EKIMMARA);
        assertEquals(2, ekimmaras.size());
        for (int ekimmara : ekimmaras) {
            assertEquals(Zone.RANGED, state.zoneOf(ekimmara));
            assertEquals(0, state.sideOf(ekimmara));
        }
    }

    @Test
    void queenOfTheNightBleedsAnEnemyOnTheMeleeRowAndPurifiesOnTheRanged() {
        // p0: 0 queen, 1 | p1: 2 (5) melee locked, 3
        var given = Given.state().hand(0, card(QUEEN_OF_THE_NIGHT), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var melee = given.build();
        play(melee, 0, Row.MELEE);
        choose(melee, 2);
        assertEquals(-3, melee.vitality(2));

        var ranged = given.build();
        ranged.addStatus(2, Status.LOCK);
        ranged.setVitality(2, 2);
        play(ranged, 0, Row.RANGED);
        assertEquals(List.of(2), options(ranged));
        choose(ranged, 2);
        assertFalse(ranged.hasStatus(2, Status.LOCK));
        assertEquals(0, ranged.vitality(2));
    }

    @Test
    void oriannaBleedsByTheAlliedVampiresAndGrowsOnTheRangedRowByTheBleedingEnemies() {
        // p0: 0 garkain melee, 1 orianna, 2 | p1: 3 (5) melee, 4 (5) melee bleeding, 5
        var state = Given.state().melee(0, card(GARKAIN)).hand(0, card(ORIANNA), unit(2, 1))
                .melee(1, unit(3, 5), unit(4, 5)).hand(1, unit(5, 1)).build();
        state.setVitality(4, -1);
        play(state, 1, Row.RANGED);
        choose(state, 3);
        assertEquals(-2, state.vitality(3), "Garkain and Orianna herself");
        assertEquals(power(ORIANNA) + 2, state.power(1), "two Bleeding enemies at the end of the turn");
    }

    @Test
    void oriannaOnTheMeleeRowDoesNotGrow() {
        // p0: 0 orianna, 1 | p1: 2 (5) melee, 3
        var state = Given.state().hand(0, card(ORIANNA), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 2);
        assertEquals(-1, state.vitality(2));
        assertEquals(power(ORIANNA), state.power(0));
    }

    @Test
    void protoflederGrowsByTheBleedingLeftOnItsTarget() {
        // p0: 0 protofleder, 1 | p1: 2 (5) melee, 3
        var given = Given.state().hand(0, card(PROTOFLEDER), unit(1, 1)).melee(1, unit(2, 5)).hand(1, unit(3, 1));
        var plain = given.build();
        play(plain, 0, Row.MELEE);
        choose(plain, 2);
        assertEquals(power(PROTOFLEDER) + 3, plain.power(0));

        var vital = given.build();
        vital.setVitality(2, 1);
        play(vital, 0, Row.MELEE);
        choose(vital, 2);
        assertEquals(-2, vital.vitality(2));
        assertEquals(power(PROTOFLEDER) + 2, vital.power(0), "the Vitality took one turn of it");
    }

    @Test
    void garkainGrowsWhileAnEnemyBleeds() {
        // p0: 0 garkain melee, 1, 2 | p1: 3 (5) melee, 4
        var given = Given.state().melee(0, card(GARKAIN)).hand(0, unit(1, 1), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1));
        var bleeding = given.build();
        bleeding.setVitality(3, -2);
        play(bleeding, 1, Row.MELEE);
        assertEquals(power(GARKAIN) + 1, bleeding.power(0));

        var none = given.build();
        play(none, 1, Row.MELEE);
        assertEquals(power(GARKAIN), none.power(0));
    }

    @Test
    void gaelHitsABleedingEnemyHarderAndGrowsByWhatItKills() {
        // p0: 0 gael, 1 | p1: 2 (3) melee, 3 (3) melee, 4
        var given = Given.state().hand(0, card(GAEL), unit(1, 1)).melee(1, unit(2, 3), unit(3, 3)).hand(1, unit(4, 1));
        var bleeding = given.build();
        bleeding.setVitality(2, -2);
        play(bleeding, 0, Row.MELEE);
        choose(bleeding, 2);
        assertEquals(Zone.GRAVEYARD, bleeding.zoneOf(2));
        assertEquals(power(GAEL) + 3, bleeding.power(0), "the destroyed unit's base power");

        var plain = given.build();
        play(plain, 0, Row.MELEE);
        choose(plain, 3);
        assertEquals(2, plain.power(3));
        assertEquals(power(GAEL), plain.power(0));

        var ranged = given.build();
        play(ranged, 0, Row.RANGED);
        assertTrue(ranged.pendingChoice().isEmpty());
    }

    @Test
    void feastOfBloodPurifiesAndDamagesAndBleedsWithAVampireInControl() {
        // p0: 0 feast, 1 garkain, 2 | p1: 3 (8) melee shielded, 4
        var given = Given.state().hand(0, card(FEAST_OF_BLOOD), card(GARKAIN), unit(2, 1))
                .melee(1, unit(3, 8)).hand(1, unit(4, 1));
        var alone = given.build();
        alone.addStatus(3, Status.SHIELD);
        alone.setVitality(3, 3);
        special(alone, 0);
        choose(alone, 3);
        assertFalse(alone.hasStatus(3, Status.SHIELD));
        assertEquals(5, alone.power(3));
        assertEquals(0, alone.vitality(3));

        var withVampire = given.build();
        withVampire.moveCard(1, 0, Zone.MELEE);
        special(withVampire, 0);
        choose(withVampire, 3);
        assertEquals(5, withVampire.power(3));
        assertEquals(-3, withVampire.vitality(3));
    }

    @Test
    void flederGrowsByTheBleedingAppliedOnceATurn() {
        // p0: 0 fleder melee, 1 alp, 2 alp, 3 | p1: 4 (9) melee, 5
        var state = Given.state().melee(0, card(FLEDER)).hand(0, card(ALP), card(ALP), unit(3, 1))
                .melee(1, unit(4, 9)).hand(1, unit(5, 1)).build();
        play(state, 1, Row.MELEE);
        choose(state, 4);
        assertEquals(power(FLEDER) + 3, state.power(0));
        assertEquals(1, state.counter(0));
        play(state, 5, Row.MELEE);
        assertEquals(0, state.counter(0), "refreshed at the start of p0's turn");
        state.setCounter(0, 1);
        play(state, 2, Row.MELEE);
        choose(state, 4);
        assertEquals(power(FLEDER) + 3, state.power(0), "the Counter was spent");
    }

    @Test
    void alpBleedsAnEnemyOnDeployAndWithItsOrder() {
        // p0: 0 alp, 1 alp melee, 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, card(ALP)).melee(0, card(ALP)).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(1, 1);
        order(state, 1);
        choose(state, 3);
        assertEquals(-3, state.vitality(3));
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(-6, state.vitality(3));
    }

    @Test
    void plumardBleedsByTwoOrBondedByTheTargetsBasePower() {
        // p0: 0 plumard, 1 plumard, 2 | p1: 3 (7) melee, 4
        var given = Given.state().hand(0, card(PLUMARD), card(PLUMARD), unit(2, 1))
                .melee(1, unit(3, 7)).hand(1, unit(4, 1));
        var alone = given.build();
        play(alone, 0, Row.MELEE);
        choose(alone, 3);
        assertEquals(-2, alone.vitality(3));

        var bonded = given.build();
        bonded.moveCard(1, 0, Zone.MELEE);
        bonded.setPower(3, 4);
        play(bonded, 0, Row.MELEE);
        choose(bonded, 3);
        assertEquals(-7, bonded.vitality(3));
    }

    @Test
    void nekuratBleedsFromTheMeleeRowAndPlayedVampiresShortenItsCooldown() {
        // p0: 0 nekurat melee, 1 bruxa, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, card(NEKURAT)).hand(0, card(BRUXA), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        state.setCharges(0, -1);
        order(state, 0);
        choose(state, 3);
        assertEquals(-2, state.vitality(3));
        int cooldown = state.cooldown(0);
        assertTrue(cooldown > 0);
        play(state, 1, Row.RANGED);
        choose(state, 3);
        assertEquals(-4, state.vitality(3), "Bruxa's Deploy");
        assertEquals(cooldown - 1, state.cooldown(0), "Bruxa is a Vampire");

        var ranged = Given.state().ranged(0, card(NEKURAT)).hand(0, unit(1, 1)).melee(1, unit(2, 5))
                .hand(1, unit(3, 1)).build();
        ranged.setCharges(0, -1);
        assertFalse(canUseOrder(ranged, 0));
    }

    @Test
    void bruxaThrivesAndBleedsAnEnemy() {
        // p0: 0 bruxa, 1 (9), 2 | p1: 3 (5) melee, 4, 5
        var state = Given.state().hand(0, card(BRUXA), unit(1, 9), unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1), unit(5, 1)).build();
        play(state, 0, Row.MELEE);
        choose(state, 3);
        assertEquals(-2, state.vitality(3));
        play(state, 4, Row.MELEE);
        play(state, 1, Row.MELEE);
        assertEquals(power(BRUXA) + 1, state.power(0));
    }

    @Test
    void dettlaffHigherVampireComesBackToHisRowTwice() {
        // p0: 0 dettlaff ranged, 1, 2 | p1: 3 forktail, 4 forktail, 5 forktail
        var state = Given.state().ranged(0, card(DETTLAFF_HIGHER_VAMPIRE)).hand(0, unit(1, 1), unit(2, 1))
                .hand(1, card(FORKTAIL), card(FORKTAIL), card(FORKTAIL)).turnOf(1).build();
        for (int forktail = 3; forktail <= 5; forktail++) {
            state.setPower(0, 1);
            play(state, forktail, Row.MELEE);
            if (forktail < 5) {
                assertEquals(Zone.RANGED, state.zoneOf(0), "use " + (forktail - 2));
                assertEquals(power(DETTLAFF_HIGHER_VAMPIRE), state.power(0));
                play(state, forktail - 2, Row.MELEE);
            }
        }
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "two uses only");
        assertEquals(2, state.counter(0));
    }
}
