package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.Choose;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect.DamageRandom;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The engine pieces the Skellige starter deck needed: split damage that ignores armor (Reckless
/// Flurry) or stays on one row (Hemdall), and a played unit remembering where it was played from
/// (An Craite Warrior, "if played from the graveyard").
class PlayedFromAndSplitDamageTest {

    private static final CardDef FLURRY = unit(941, 1);
    private static final CardDef ROW_SPLITTER = unit(942, 1);
    private static final CardDef RAISER = unit(943, 1);
    private static final CardDef WARRIOR = unit(944, 4);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            // Deploy: split 4 damage randomly between all enemy units, ignoring their armor.
            FLURRY.id(), CardScript.builder().deploy(ctx -> ctx.splitDamageIgnoringArmor(ctx.enemy(), 4)).build(),
            // Deploy: split 3 damage randomly between all units on the enemy melee row.
            ROW_SPLITTER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.splitDamageOnRow(new RowRef(ctx.enemy(), Row.MELEE).code(), 3)).build(),
            // Deploy: play the oldest unit of your graveyard.
            RAISER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.playFromGraveyard(ctx.state().cardAt(ctx.side(), Zone.GRAVEYARD, 0))).build(),
            // Deploy: if played from the graveyard, boost self by 5.
            WARRIOR.id(), CardScript.builder().deploy(ctx -> {
                if (ctx.playedFrom().equals(Optional.of(Zone.GRAVEYARD))) {
                    ctx.boost(ctx.self(), 5);
                }
            }).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(FLURRY, ROW_SPLITTER, RAISER, WARRIOR));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void splitDamageCanIgnoreArmor() {
        // p0: 0 flurry, 1 | p1: 2 (10, armor 2) melee, 3
        var state = Given.state().hand(0, FLURRY, unit(1, 1)).melee(1, unit(2, 10)).hand(1, unit(3, 1)).build();
        state.setArmor(2, 2);
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(6, state.power(2), "all 4 points reach the power");
        assertEquals(2, state.armor(2), "the armor is untouched");
    }

    @Test
    void splitDamageCanStayOnOneRow() {
        // p0: 0 splitter, 1 | p1: 2 (10), 3 (10) melee, 4 (10) ranged, 5
        var state = Given.state().hand(0, ROW_SPLITTER, unit(1, 1)).melee(1, unit(2, 10), unit(3, 10))
                .ranged(1, unit(4, 10)).hand(1, unit(5, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(17, state.power(2) + state.power(3), "3 points on the melee row");
        assertEquals(10, state.power(4), "none on the ranged row");
    }

    @Test
    void theEffectsHashDifferentlyWithAndWithoutArmor() {
        assertNotEquals(new DamageRandom(0, 1, DamageRandom.BOTH_ROWS, 1).stableHash(),
                new DamageRandom(0, 1, DamageRandom.BOTH_ROWS, 1, true).stableHash());
    }

    @Test
    void aPlayedUnitRemembersWhereItWasPlayedFrom() {
        // p0: 0 raiser, 1, graveyard 2 warrior | p1: 3
        var graveyard = Given.state().hand(0, RAISER, unit(1, 1)).graveyard(0, WARRIOR).hand(1, unit(3, 1)).build();
        apply(graveyard, new PlayCard(0, Row.MELEE, 0));
        apply(graveyard, new Choose(List.of(Row.RANGED.ordinal())));
        assertEquals(Optional.of(Zone.GRAVEYARD), graveyard.playedFrom(2));
        assertEquals(9, graveyard.power(2), "played from the graveyard");
        assertEquals(Optional.of(Zone.HAND), graveyard.playedFrom(0));
        assertTrue(graveyard.playedFrom(1).isEmpty(), "never played");

        // p0: 0 warrior, 1 | p1: 2
        var hand = Given.state().hand(0, WARRIOR, unit(1, 1)).hand(1, unit(2, 1)).build();
        apply(hand, new PlayCard(0, Row.MELEE, 0));
        assertEquals(Optional.of(Zone.HAND), hand.playedFrom(0));
        assertEquals(4, hand.power(0), "played from the hand");
    }

    @Test
    void leavingTheBoardForgetsIt() {
        // p0: 0 warrior melee, 1 | p1: 2
        var state = Given.state().melee(0, WARRIOR).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        state.setPlayedFrom(0, Zone.DECK);
        assertEquals(Optional.of(Zone.DECK), state.playedFrom(0));
        state.clearBoardData(0);
        assertTrue(state.playedFrom(0).isEmpty());
    }
}
