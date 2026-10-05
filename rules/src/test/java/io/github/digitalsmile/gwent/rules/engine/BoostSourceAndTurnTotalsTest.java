package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.Boost;
import io.github.digitalsmile.gwent.rules.effect.Effect.ChangeVitality;
import io.github.digitalsmile.gwent.rules.effect.Effect.Damage;
import io.github.digitalsmile.gwent.rules.effect.Effect.SetCreateOffers;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.PowerChanged;
import io.github.digitalsmile.gwent.rules.event.PowerChangeCause;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The primitives of M2 slice 19 (the Cursed Toad set, ADR 0031): boosts know their source ("a boost
/// from other abilities"), units react to their damage, the turn's damage and boost totals, and a
/// player's Create offers. Ids: player 0's cards in the order added, then player 1's.
class BoostSourceAndTurnTotalsTest {

    /// On the board or in the deck: "Whenever this unit receives a boost from other abilities, its
    /// counter grows by the boost".
    private static final CardDef ECHO = unit(911, 2);
    /// "When this unit takes damage, destroy self."
    private static final CardDef ILLUSION = unit(912, 4);
    /// Deploy: "Your Create effects offer 5 cards", then Create a unit.
    private static final CardDef RUNIC = unit(913, 1);
    private static final CardDef OTHER = unit(914, 3);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            ECHO.id(), CardScript.builder()
                    .whenever(Reaction.BOOSTED_BY_OTHER, (ctx, _, subject, amount) -> {
                        if (subject == ctx.self()) {
                            ctx.addCounter(ctx.self(), amount);
                        }
                    })
                    .wheneverIn(Zone.DECK, Reaction.BOOSTED_BY_OTHER, (ctx, _, subject, amount) -> {
                        if (subject == ctx.self()) {
                            ctx.addCounter(ctx.self(), amount);
                        }
                    })
                    .build(),
            ILLUSION.id(), CardScript.builder()
                    .whenever(Reaction.UNIT_DAMAGED, (ctx, _, subject, _) -> {
                        if (subject == ctx.self()) {
                            ctx.destroy(ctx.self());
                        }
                    })
                    .build(),
            RUNIC.id(), CardScript.builder()
                    .deploy(ctx -> {
                        ctx.setCreateOffers(5);
                        ctx.then(1);
                    })
                    .step(1, ctx -> ctx.create(2))
                    .creation(2, (_, catalog) -> catalog.creatable(), (ctx, cardId) -> ctx.createAndPlay(cardId))
                    .build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(ECHO, ILLUSION, RUNIC, OTHER,
            unit(921, 1), unit(922, 1), unit(923, 1), unit(924, 1), unit(925, 1)));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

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
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void aBoostRecordsItsSource() {
        // p0: 0 echo melee, 1 | p1: 2
        var state = Given.state().melee(0, ECHO).hand(0, OTHER).hand(1, OTHER).build();
        var events = resolve(state, new Boost(1, 0, 2));
        assertTrue(events.contains(new PowerChanged(0, 2, 4, PowerChangeCause.BOOST, 1)), events.toString());
    }

    @Test
    void onlyABoostFromAnotherCardIsABoostFromOtherAbilities() {
        // p0: 0 echo melee, 1 | p1: 2
        var state = Given.state().melee(0, ECHO).hand(0, OTHER).hand(1, OTHER).build();
        resolve(state, new Boost(1, 0, 2));
        assertEquals(2, state.counter(0));
        resolve(state, new Boost(0, 0, 3));
        assertEquals(2, state.counter(0), "its own boost doesn't count");
        resolve(state, new ChangeVitality(1, 0, 1));
        state.setActivePlayer(0);
        apply(state, new PlayCard(1, Row.RANGED, 0));
        assertEquals(2 + 1, state.counter(0), "Vitality is another ability's boost");
    }

    @Test
    void aDeckCardHearsItsOwnBoostFromOthers() {
        // p0: 0 echo deck, 1 | p1: 2
        var state = Given.state().deck(0, ECHO).hand(0, OTHER).hand(1, OTHER).build();
        resolve(state, new Boost(1, 0, 3));
        assertEquals(3, state.counter(0));
    }

    @Test
    void aUnitReactsToTheDamageItTakesButNotToArmorOrAShield() {
        // p0: 0 illusion, 1 illusion (armor 2), 2 illusion (Shield) melee, 3 | p1: 4
        var state = Given.state().melee(0, ILLUSION, ILLUSION, ILLUSION).hand(0, OTHER).hand(1, OTHER).build();
        state.setArmor(1, 2);
        state.addStatus(2, Status.SHIELD);
        resolve(state, new Damage(4, 1, 2, false));
        resolve(state, new Damage(4, 2, 1, false));
        assertEquals(List.of(Zone.MELEE, Zone.MELEE), List.of(state.zoneOf(1), state.zoneOf(2)));
        resolve(state, new Damage(4, 0, 1, false));
        assertEquals(Zone.GRAVEYARD, state.zoneOf(0), "1 damage taken, then destroyed by itself");
    }

    @Test
    void theTurnCountsDamageAndBoostPerSideUntilTheNextTurn() {
        // p0: 0 melee, 1, 2 hand | p1: 3 (armor 1) melee, 4
        var state = Given.state().melee(0, OTHER).hand(0, OTHER, OTHER).melee(1, OTHER).hand(1, OTHER).build();
        state.setArmor(3, 1);
        resolve(state, new Damage(0, 3, 2, false));
        resolve(state, new Boost(0, 0, 4));
        resolve(state, new Boost(0, 1, 5));
        assertEquals(List.of(0, 2, 4, 0), List.of(state.damageThisTurn(0), state.damageThisTurn(1),
                state.boostThisTurn(0), state.boostThisTurn(1)), "armor counts, a hand boost doesn't");
        apply(state, new PlayCard(2, Row.MELEE, 1));
        assertEquals(1, state.activePlayer());
        assertEquals(List.of(0, 0), List.of(state.damageThisTurn(1), state.boostThisTurn(0)));
    }

    @Test
    void aPlayersCreateEffectsOfferMoreCardsForTheRestOfTheGame() {
        // p0: 0 runic, 1 | p1: 2
        var state = Given.state().hand(0, RUNIC, OTHER).hand(1, OTHER).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(5, state.pendingChoice().orElseThrow().options().size());
        assertEquals(List.of(5, GameState.DEFAULT_CREATE_OFFERS), List.of(state.createOffers(0), state.createOffers(1)));
        resolve(state, new SetCreateOffers(2, 1, 4));
        assertEquals(4, state.createOffers(1));
    }
}
