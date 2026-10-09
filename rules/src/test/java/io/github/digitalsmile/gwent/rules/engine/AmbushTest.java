package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.action.Action.PlaySpecial;
import io.github.digitalsmile.gwent.rules.action.Action.UseOrder;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CardFlipped;
import io.github.digitalsmile.gwent.rules.event.Event.CardPlayed;
import io.github.digitalsmile.gwent.rules.event.Event.CardTransformed;
import io.github.digitalsmile.gwent.rules.event.Event.FacedDown;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScript.Availability;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.artifact;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.special;
import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// `Ambush` and `Spring` (ADR 0111): a card played face down, flipped by a condition (a reaction) or
/// by its Spring (an Order usable while face down), and the `CARD_FLIPPED` reaction. Ids: player 0's
/// cards in the order added, then player 1's.
class AmbushTest {

    /// "Ambush: When your opponent plays a special card, damage all enemy units by 3. Spring: damage all
    /// enemy units by 1." (Deploy: boost all allied units by 9, which must never run.)
    private static final CardDef TRAP = artifact(941);
    /// "Whenever an allied card flips, boost self by 1."
    private static final CardDef WATCHER = unit(942, 2);
    /// A plain scripted artifact.
    private static final CardDef TOTEM = artifact(943);
    /// A special without effect.
    private static final CardDef NOTHING = special(944);
    /// "Deploy: Transform every enemy artifact into a Husk." (A unit: a special would spring the trap.)
    private static final CardDef MORPH = unit(945, 1);
    private static final CardDef HUSK = unit(946, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            TRAP.id(), CardScript.builder()
                    .ambush()
                    .deploy(ctx -> ctx.allyUnits().forEach(id -> ctx.boost(id, 9)))
                    .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                        if (player == ctx.enemy() && ctx.faceDown()) {
                            ctx.flip(1);
                        }
                    })
                    .step(1, ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 3)))
                    .step(2, ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1)))
                    .order(OrderSpec.once(), Availability.SPRING, ctx -> ctx.flip(2)).build(),
            WATCHER.id(), CardScript.builder()
                    .whenever(Reaction.CARD_FLIPPED, (ctx, player, _, _) -> {
                        if (player == ctx.side()) {
                            ctx.boost(ctx.self(), 1);
                        }
                    }).build(),
            TOTEM.id(), CardScript.builder().build(),
            NOTHING.id(), CardScript.builder().deploy(_ -> {
            }).build(),
            MORPH.id(), CardScript.builder().deploy(ctx -> Board.cards(ctx.state(), ctx.enemy()).stream()
                    .filter(id -> ctx.state().def(id).type() == TRAP.type())
                    .forEach(id -> ctx.transform(id, HUSK.id()))).build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(TRAP, WATCHER, TOTEM, NOTHING, MORPH, HUSK)));

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void anAmbushCardIsPlayedFaceDownWithoutItsDeploy() {
        // p0: 0 trap, 1 watcher melee, 2 | p1: 3 (5) melee, 4
        var state = Given.state().hand(0, TRAP).melee(0, WATCHER).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        var events = apply(state, new PlayCard(0, Row.MELEE, 0));
        assertTrue(state.faceDown(0));
        assertEquals(2, state.power(1), "no Deploy");
        int facedDown = events.indexOf(new FacedDown(0));
        int played = indexOf(events, CardPlayed.class);
        assertTrue(facedDown >= 0 && facedDown < played, "FacedDown comes before the play: " + events);
        assertEquals(1, state.activePlayer(), "no Spring on the turn it was played");
    }

    @Test
    void itsConditionFlipsItAndTheFlipIsReactedTo() {
        // p0: 0 trap, 1 watcher melee, 2 | p1: 3 (5) melee, 4 nothing, 5
        var state = Given.state().hand(0, TRAP).melee(0, WATCHER).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, NOTHING, unit(5, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        var events = apply(state, new PlaySpecial(4));
        assertFalse(state.faceDown(0));
        assertTrue(events.contains(new CardFlipped(0, TRAP.id())));
        assertEquals(2, state.power(3), "the Ambush: 5 - 3");
        assertEquals(3, state.power(1), "the watcher saw the flip");
        assertFalse(engine.isLegal(state, new UseOrder(0)), "no Spring face up");
    }

    @Test
    void theSpringIsAnOrderWhileItLiesFaceDown() {
        // p0: 0 trap, 1 watcher melee, 2, 3 | p1: 4 (5) melee, 5, 6
        var state = Given.state().hand(0, TRAP).melee(0, WATCHER).hand(0, unit(2, 1), unit(3, 1))
                .melee(1, unit(4, 5)).hand(1, unit(5, 1), unit(6, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        apply(state, new PlayCard(5, Row.MELEE, 0));
        assertTrue(engine.isLegal(state, new UseOrder(0)), "the next own turn");
        apply(state, new UseOrder(0));
        assertFalse(state.faceDown(0));
        assertEquals(4, state.power(4), "the Spring: 5 - 1");
        assertEquals(3, state.power(1), "a Spring is a flip too");
        assertTrue(state.orderUsed());
    }

    @Test
    void playedNextToAnArtifactItsSpringRunsAtOnce() {
        // p0: 0 totem melee, 1 trap, 2 | p1: 3 (5) melee, 4
        var state = Given.state().melee(0, TOTEM).hand(0, TRAP, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, unit(4, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertFalse(state.faceDown(1));
        assertEquals(4, state.power(3), "the Spring ran");
    }

    @Test
    void aTransformShowsTheFaceDownCardFirstWithoutTriggeringIt() {
        // p0: 0 trap, 1 watcher melee, 2 | p1: 3 (5) melee, 4 morph, 5
        var state = Given.state().hand(0, TRAP).melee(0, WATCHER).hand(0, unit(2, 1))
                .melee(1, unit(3, 5)).hand(1, MORPH, unit(5, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        var events = apply(state, new PlayCard(4, Row.RANGED, 0));
        int flipped = events.indexOf(new CardFlipped(0, TRAP.id()));
        int transformed = events.indexOf(new CardTransformed(0, TRAP.id(), HUSK.id()));
        assertTrue(flipped >= 0 && flipped < transformed, events.toString());
        assertEquals(HUSK.id(), state.def(0).id());
        assertFalse(state.faceDown(0));
        assertEquals(5, state.power(3), "the Ambush did not run");
        assertEquals(2, state.power(1), "nothing was triggered");
    }

    @Test
    void leavingTheBoardForgetsTheFaceDownSide() {
        var state = Given.state().hand(0, TRAP).hand(0, unit(1, 1)).hand(1, unit(2, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        var resolver = new EffectResolver(SCRIPTS, CardCatalog.of(List.of()));
        resolver.leaveBoard(state, 0, Zone.GRAVEYARD, new ArrayList<>());
        assertFalse(state.faceDown(0));
        assertFalse(state.hasBoardData(0));
    }

    @Test
    void theFaceDownSideIsPartOfTheHash() {
        var state = Given.state().melee(0, TRAP).hand(1, unit(1, 1)).build();
        long up = state.hash();
        state.setFaceDown(0, true);
        assertTrue(up != state.hash());
        assertTrue(state.copy().faceDown(0));
    }

    private static int indexOf(List<Event> events, Class<? extends Event> type) {
        for (int i = 0; i < events.size(); i++) {
            if (type.isInstance(events.get(i))) {
                return i;
            }
        }
        return -1;
    }
}
