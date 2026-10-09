package io.github.digitalsmile.gwent.rules.engine;

import io.github.digitalsmile.gwent.rules.action.Action.PlayCard;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.fixture.Given;
import io.github.digitalsmile.gwent.rules.invariant.InvariantChecker;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScripts;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static io.github.digitalsmile.gwent.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;

/// `EffectContext.summonedFrom()` (slice 3d): a Summoned ability knows the zone the card came from ("when
/// Summoned from the graveyard", Rioghan the Undying). Ids: player 0's cards in the order added, then player 1's.
class SummonedFromTest {

    /// "Deploy: Summon every Riser from your graveyard and your deck to this row."
    private static final CardDef CALLER = unit(995, 1);
    /// "When Summoned from the graveyard, boost self by 10; from elsewhere, by 1."
    private static final CardDef RISER = unit(996, 1);

    private static final CardScripts SCRIPTS = CardScripts.of(Map.of(
            CALLER.id(), CardScript.builder()
                    .deploy(ctx -> {
                        var row = ctx.row().orElseThrow();
                        for (var zone : List.of(Zone.GRAVEYARD, Zone.DECK)) {
                            for (int id : ctx.state().cards(ctx.side(), zone)) {
                                if (ctx.state().def(id).id() == RISER.id()) {
                                    ctx.summonFrom(id, zone, row, -1);
                                }
                            }
                        }
                    }).build(),
            RISER.id(), CardScript.builder()
                    .summoned(ctx -> ctx.boost(ctx.self(),
                            ctx.summonedFrom().equals(Optional.of(Zone.GRAVEYARD)) ? 10 : 1))
                    .build()));

    private final Engine engine = new Engine(SCRIPTS, CardCatalog.of(List.of(CALLER, RISER)));

    @Test
    void theSummonedAbilityKnowsWhereTheCardCameFrom() {
        // p0: 0 caller, 1, graveyard 2 riser, deck 3 riser | p1: 4
        var state = Given.state().hand(0, CALLER, unit(1, 1)).graveyard(0, RISER).deck(0, RISER).hand(1, unit(4, 1))
                .build();
        play(state, 0);
        assertEquals(List.of(Zone.MELEE, Zone.MELEE), List.of(state.zoneOf(2), state.zoneOf(3)));
        assertEquals(List.of(1 + 10, 1 + 1), List.of(state.power(2), state.power(3)));
    }

    private void play(GameState state, int id) {
        engine.apply(state, new PlayCard(id, Row.MELEE, state.zoneSize(state.activePlayer(), Row.MELEE.zone())));
        InvariantChecker.requireValid(state);
    }
}
