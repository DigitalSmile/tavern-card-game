package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.EndTurn;
import io.github.digitalsmile.gwent.rules.action.Action.Pass;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.AddCategory;
import io.github.digitalsmile.gwent.rules.effect.Effect.Boost;
import io.github.digitalsmile.gwent.rules.effect.Effect.Destroy;
import io.github.digitalsmile.gwent.rules.effect.Effect.Draw;
import io.github.digitalsmile.gwent.rules.effect.Effect.Infuse;
import io.github.digitalsmile.gwent.rules.effect.Effect.Purify;
import io.github.digitalsmile.gwent.rules.effect.Effect.ShuffleIntoDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.Spawn;
import io.github.digitalsmile.gwent.rules.effect.Effect.Summon;
import io.github.digitalsmile.gwent.rules.effect.Effect.Transform;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CategoryAdded;
import io.github.digitalsmile.gwent.rules.event.Event.InfusionRemoved;
import io.github.digitalsmile.gwent.rules.event.Event.Infused;
import io.github.digitalsmile.gwent.rules.event.Event.RoundEnded;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.resolution.PendingChoice;
import io.github.digitalsmile.gwent.rules.resolution.QueuedEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ScriptTable;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Infused abilities and categories, and the pass and deck-change reactions (M2 slice 9,
/// ADR 0019). Ids: player 0's cards in the order added, then player 1's.
class InfusionTest {

    /// "Whenever this unit is boosted, damage self by 1."
    private static final int SOUR = 0;
    /// "At the end of your turn, boost self by 1."
    private static final int GROWING = 1;
    /// "Deathwish: boost every allied unit by 1." / "After this card is played or Summoned, boost
    /// self by 2."
    private static final int LEGACY = 2;
    /// "Once both players have passed, damage self by 4."
    private static final int DOOM = 3;
    /// In hand or deck: "Whenever a card enters or leaves your deck, boost self by 1."
    private static final int WATCHER = 4;

    private static final CardDef TOKEN = unit(801, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(), Map.of(
            SOUR, CardScript.builder()
                    .whenever(Reaction.BOOSTED, (ctx, _, unit, _) -> {
                        if (unit == ctx.self()) {
                            ctx.damage(ctx.self(), 1);
                        }
                    })
                    .build(),
            GROWING, CardScript.builder().turnEnd(ctx -> ctx.boost(ctx.self(), 1)).build(),
            LEGACY, CardScript.builder()
                    .deathwish(ctx -> ctx.allyUnits().forEach(id -> ctx.boost(id, 1)))
                    .deploy(ctx -> ctx.boost(ctx.self(), 2))
                    .summoned(ctx -> ctx.boost(ctx.self(), 2))
                    .build(),
            DOOM, CardScript.builder()
                    .whenever(Reaction.PLAYER_PASSED, (ctx, _, _, _) -> {
                        if (ctx.state().hasPassed(0) && ctx.state().hasPassed(1)) {
                            ctx.damage(ctx.self(), 4);
                        }
                    })
                    .build(),
            WATCHER, CardScript.builder()
                    .wheneverIn(Zone.HAND, Reaction.DECK_CHANGED, (ctx, _, _, _) -> ctx.boost(ctx.self(), 1))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(TOKEN)));
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CardCatalog.of(List.of(TOKEN)));

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    /// Resolves `effect` and everything it causes, reactions included.
    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        var queue = new ArrayList<Effect>(List.of(effect));
        while (!queue.isEmpty()) {
            var produced = new ArrayList<Effect>();
            var happened = new ArrayList<Event>();
            resolver.resolve(state, queue.removeFirst(), 0, produced, happened);
            resolver.reactions(state, happened, produced);
            events.addAll(happened);
            queue.addAll(0, produced);
        }
        return events;
    }

    @Test
    void infusionsGoOnBoardHandAndDeckCardsButNotVeiledOrGoneOnes() {
        // p0: 0 (melee), 1 hand, 2 deck, 3 graveyard, 4 (melee, Veil)
        var state = Given.state().melee(0, unit(1, 5)).hand(0, unit(2, 5)).deck(0, unit(3, 5))
                .graveyard(0, unit(4, 5)).melee(0, unit(5, 5)).build();
        state.addStatus(4, Status.VEIL);
        assertEquals(List.of(new Infused(0, SOUR)), resolve(state, new Infuse(9, 0, SOUR)));
        assertEquals(List.of(), resolve(state, new Infuse(9, 0, SOUR)), "once");
        resolve(state, new Infuse(9, 1, SOUR));
        resolve(state, new Infuse(9, 2, SOUR));
        resolve(state, new Infuse(9, 3, SOUR));
        resolve(state, new Infuse(9, 4, SOUR));
        assertEquals(List.of(true, true, true, false, false),
                List.of(state.infused(0), state.infused(1), state.infused(2), state.infused(3), state.infused(4)));
    }

    @Test
    void anInfusedReactionRunsUnlessLockedAndPurifyRemovesIt() {
        var state = Given.state().melee(0, unit(1, 5)).build();
        resolve(state, new Infuse(9, 0, SOUR));
        resolve(state, new Boost(9, 0, 3));
        assertEquals(7, state.power(0), "boost 3, then damage 1");
        state.addStatus(0, Status.LOCK);
        resolve(state, new Boost(9, 0, 1));
        assertEquals(8, state.power(0), "Lock disables Infused abilities");
        state.removeStatus(0, Status.LOCK);
        assertTrue(resolve(state, new Purify(9, 0)).contains(new InfusionRemoved(0)));
        resolve(state, new Boost(9, 0, 1));
        assertEquals(9, state.power(0));
    }

    @Test
    void infusedTurnEndAndDeploy() {
        // p0: 0 (hand, legacy + growing), 1 | p1: 2, 3
        var state = Given.state().hand(0, unit(1, 3), unit(2, 1)).hand(1, unit(3, 1), unit(4, 1)).build();
        resolve(state, new Infuse(9, 0, LEGACY));
        resolve(state, new Infuse(9, 0, GROWING));
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(6, state.power(0), "played: +2, then turn end: +1");
    }

    @Test
    void anInfusedDeathwishRunsAfterTheCardLeftAndTheInfusionIsGone() {
        // p0: 0 legacy, 1 (melee)
        var state = Given.state().melee(0, unit(1, 3), unit(2, 3)).build();
        resolve(state, new Infuse(9, 0, LEGACY));
        resolve(state, new Destroy(9, 0));
        assertEquals(4, state.power(1), "Deathwish boosted the ally");
        assertFalse(state.infused(0), "left the board: infusion lost");
    }

    @Test
    void anInfusedSummonFiresAfterTheSummon() {
        var state = Given.state().deck(0, unit(1, 3)).build();
        resolve(state, new Infuse(9, 0, LEGACY));
        resolve(state, new Summon(9, 0, 0, Row.RANGED));
        assertEquals(5, state.power(0));
        assertTrue(state.infused(0), "the infusion went with the card");
    }

    @Test
    void shufflingAndTransformingClearTheInfusion() {
        var state = Given.state().melee(0, unit(1, 3)).hand(0, unit(2, 3)).build();
        resolve(state, new Infuse(9, 0, SOUR));
        resolve(state, new AddCategory(9, 1, "Cultist"));
        resolve(state, new ShuffleIntoDeck(9, 0));
        resolve(state, new Transform(9, 1, TOKEN.id()));
        assertEquals(List.of(false, false), List.of(state.infused(0), state.infused(1)));
    }

    @Test
    void addedCategoriesCountAsTheCardsOwn() {
        var state = Given.state().melee(0, unit(1, 3)).hand(0, unit(2, 3)).build();
        assertEquals(List.of(new CategoryAdded(0, "Cultist")), resolve(state, new AddCategory(9, 0, "Cultist")));
        assertEquals(List.of(), resolve(state, new AddCategory(9, 0, "Cultist")));
        assertTrue(state.hasCategory(0, "Cultist"));
        assertFalse(state.hasCategory(1, "Cultist"));
        resolve(state, new Spawn(9, TOKEN.id(), 0, Row.MELEE, -1, -1, 0, "Witcher"));
        int spawned = state.cardAt(0, Zone.MELEE, 1);
        assertTrue(state.hasCategory(spawned, "Witcher"));
        assertEquals(List.of("Witcher"), state.addedCategories(spawned));

        var copy = state.copy();
        assertEquals(state.hash(), copy.hash());
        copy.addCategory(1, "Witcher");
        assertNotEquals(state.hash(), copy.hash());
        assertTrue(copy.hasCategory(1, "Witcher"));
        assertFalse(state.hasCategory(1, "Witcher"), "copies are independent");
    }

    @Test
    void reactionsToPassingAndToDeckChanges() {
        // p0: 0 (melee, doom), 1 | p1: 2 passed
        var state = Given.state().melee(0, unit(1, 6)).hand(0, unit(2, 1)).hand(1, unit(3, 1)).passed(1).build();
        resolve(state, new Infuse(9, 0, DOOM));
        assertEquals(6, state.power(0));
        var events = apply(state, new Pass());
        assertEquals(2, state.roundScore(1, 0), "damaged by 4 before the round was scored");
        assertTrue(events.stream().anyMatch(e -> e instanceof RoundEnded));

        // p0: 0 watcher (hand), 1 (melee), deck 2
        var watched = Given.state().hand(0, unit(1, 1)).melee(0, unit(2, 1)).deck(0, unit(3, 1)).build();
        resolve(watched, new Infuse(9, 0, WATCHER));
        resolve(watched, new ShuffleIntoDeck(9, 1));
        resolve(watched, new Draw(9, 0));
        assertEquals(3, watched.power(0), "one card in, one out");
    }

    @Test
    void infusionIdsAreBounded() {
        assertThrows(IllegalArgumentException.class,
                () -> CardScripts.of(Map.of(), Map.of(CardScripts.MAX_INFUSIONS, CardScript.builder().build())));
        QueuedEffect infuse = new Infuse(1, 2, 3);
        assertNotEquals(infuse.stableHash(), new Infuse(1, 2, 4).stableHash());
    }

    @Test
    void aContextLooksUpTheScriptOfACard() {
        var flanker = unit(802, 2);
        var scripts = CardScripts.of(Map.of(flanker.id(), CardScript.builder().flanking().build()));
        var state = Given.state().melee(0, flanker, unit(3, 1)).build();
        var ctx = new EffectContext(ScriptTable.of(scripts), state, 1, 0, Zone.MELEE, new ArrayList<>(),
                PendingChoice.NO_MEMO);
        assertTrue(ctx.script(0).orElseThrow().flanking());
        assertTrue(ctx.script(1).isEmpty());
        assertTrue(new EffectContext(state, 1, 0, Zone.MELEE, new ArrayList<>()).script(0).isEmpty(), "no table");
    }
}
