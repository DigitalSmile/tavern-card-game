package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.deck.Deck;
import io.github.digitalsmile.gwent.rules.effect.Effect;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveInDeck;
import io.github.digitalsmile.gwent.rules.effect.Effect.MoveInHand;
import io.github.digitalsmile.gwent.rules.effect.Effect.SortDeck;
import io.github.digitalsmile.gwent.rules.effect.EffectResolver;
import io.github.digitalsmile.gwent.rules.event.Event;
import io.github.digitalsmile.gwent.rules.event.Event.CoinFlipped;
import io.github.digitalsmile.gwent.rules.event.Event.DeckSorted;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.fixture.TestCards;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The primitives of M2 slice 14 (ADR 0024): start placement after the shuffle, moves inside a deck
/// or hand, sorting a deck, the turn-started reaction and repeating a Deploy. Ids: player 0's cards
/// in the order added, then player 1's.
class PlacementMechanicsTest {

    /// "This card starts in your hand": on top of the deck after the shuffle.
    private static final CardDef OPENER = unit(921, 3);
    /// In hand: "At the start of your turn, move self one position to the right".
    private static final CardDef WANDERER = unit(922, 1);
    /// "Deploy: Boost self by 2"; another card repeats it.
    private static final CardDef GROWER = unit(923, 1);
    /// "Deploy: Repeat the Deploy of the unit to the left".
    private static final CardDef ECHOER = unit(924, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            OPENER.id(), CardScript.builder().startPlacement(ctx -> ctx.putOnTop(ctx.self())).build(),
            WANDERER.id(), CardScript.builder()
                    .wheneverIn(Zone.HAND, Reaction.TURN_STARTED, (ctx, player, _, _) -> {
                        if (player == ctx.side()) {
                            ctx.moveInHand(ctx.self(), 1);
                        }
                    }).build(),
            GROWER.id(), CardScript.builder().deploy(ctx -> ctx.boost(ctx.self(), 2)).build(),
            ECHOER.id(), CardScript.builder()
                    .deploy(ctx -> ctx.adjacent().stream().findFirst().ifPresent(ctx::repeatDeploy)).build()));

    private static final CardCatalog CATALOG = CardCatalog.of(List.of(OPENER, WANDERER, GROWER, ECHOER));

    private final Engine engine = new Engine(SCRIPTS, CATALOG);
    private final EffectResolver resolver = new EffectResolver(SCRIPTS, CATALOG);

    private List<Event> apply(GameState state, Action action) {
        var events = engine.apply(state, action);
        InvariantChecker.requireValid(state);
        return events;
    }

    private List<Event> resolve(GameState state, Effect effect) {
        var events = new ArrayList<Event>();
        resolver.resolve(state, effect, 0, new ArrayList<>(), events);
        InvariantChecker.requireValid(state);
        return events;
    }

    @Test
    void aStartPlacementRunsAfterTheShuffleAndBeforeTheCoinFlip() {
        for (long seed = 1; seed <= 20; seed++) {
            var cards = new ArrayList<CardDef>();
            for (int i = 0; i < 24; i++) {
                cards.add(unit(700 + i, 1 + i % 8));
            }
            cards.add(OPENER);
            var deck = new Deck(TestCards.LEADER, TestCards.STRATAGEM, cards);
            var match = engine.newMatch(new MatchSetup(RuleSet.STANDARD, seed, deck, deck));
            var state = match.state();
            InvariantChecker.requireValid(state);
            for (int player = 0; player < GameState.PLAYERS; player++) {
                int opener = player * 25 + 24;
                assertEquals(OPENER.id(), state.def(opener).id());
                assertEquals(Zone.HAND, state.zoneOf(opener), "seed " + seed + ": always in the opening hand");
            }
            assertTrue(match.events().stream().anyMatch(CoinFlipped.class::isInstance));
        }
    }

    @Test
    void moveInDeckAndHandStopAtTheEnds() {
        // p0: deck 0, 1, 2 (top), hand 3, 4, 5 | p1: 6
        var state = Given.state().deck(0, unit(0, 1), unit(1, 1), unit(2, 1)).hand(0, unit(3, 1), unit(4, 1), unit(5, 1))
                .hand(1, unit(6, 1)).build();
        resolve(state, new MoveInDeck(9, 0, 1));
        assertEquals(List.of(1, 0, 2), ids(state, Zone.DECK));
        resolve(state, new MoveInDeck(9, 0, 5));
        assertEquals(List.of(1, 2, 0), ids(state, Zone.DECK), "up to the top");
        resolve(state, new MoveInHand(9, 3, 1));
        assertEquals(List.of(4, 3, 5), ids(state, Zone.HAND));
        resolve(state, new MoveInHand(9, 3, -4));
        assertEquals(List.of(3, 4, 5), ids(state, Zone.HAND), "back to the left end");
    }

    @Test
    void sortDeckPutsTheHighestCostOnTopAndKeepsTies() {
        var cheap = unit(0, 1, Faction.NORTHERN_REALMS, CardColor.BRONZE, 4);
        var dear = unit(1, 1, Faction.NORTHERN_REALMS, CardColor.GOLD, 10);
        var mid = unit(2, 1, Faction.NORTHERN_REALMS, CardColor.BRONZE, 6);
        var cheap2 = unit(3, 1, Faction.NORTHERN_REALMS, CardColor.BRONZE, 4);
        // p0: deck 0 (4), 1 (10), 2 (6), 3 (4) | p1: 4
        var state = Given.state().deck(0, cheap, dear, mid, cheap2).hand(0, unit(9, 1)).hand(1, unit(4, 1)).build();
        var events = resolve(state, new SortDeck(9, 0));
        assertEquals(List.of(0, 3, 2, 1), ids(state, Zone.DECK), "bottom to top");
        assertTrue(events.contains(new DeckSorted(0)));
    }

    @Test
    void aHandCardReactsToTheStartOfItsOwnersTurn() {
        // p0: 0, 1 | p1: 2 wanderer, 3, 4
        var state = Given.state().hand(0, unit(0, 1), unit(1, 1)).hand(1, WANDERER, unit(3, 1), unit(4, 1)).build();
        apply(state, new PlayCard(0, Row.MELEE, 0));
        assertEquals(List.of(3, 2, 4), ids(state, 1, Zone.HAND));
    }

    @Test
    void repeatDeployRunsTheOtherUnitsDeployAgain() {
        // p0: 0 grower (1) melee, 1 echoer, 2 | p1: 3
        var state = Given.state().melee(0, GROWER).hand(0, ECHOER, unit(2, 1)).hand(1, unit(3, 1)).build();
        apply(state, new PlayCard(1, Row.MELEE, 1));
        assertEquals(3, state.power(0));
    }

    private static List<Integer> ids(GameState state, Zone zone) {
        return ids(state, 0, zone);
    }

    private static List<Integer> ids(GameState state, int side, Zone zone) {
        return Arrays.stream(state.cards(side, zone)).boxed().toList();
    }
}
