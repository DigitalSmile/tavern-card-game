package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.roweffect.RowEffect;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.RowRef;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.neutral.NeutralStandardCards.WITCHER_STUDENT;

/// Neutral cards of M2 slice 15 (ADR 0027): the Way of the Witcher set's unscripted Neutral cards
/// (Maxii van Dekkar, a "you may" choice, waits for optional choices).
public final class NeutralWayOfTheWitcherCards {

    public static final int SNOWDROP = 202778;
    public static final int COSIMO_MALASPINA = 202779;
    public static final int IDARRAN_OF_ULIVO = 202780;
    public static final int SELECTIVE_MUTATION = 202782;
    public static final int MADOC = 202879;

    private static final int SNOWDROP_DRAWS = 2;
    private static final int SNOWDROP_BOOST = 2;
    private static final String ADRENALINE = "adrenaline";
    private static final String BOMB = "Bomb";
    private static final int CATACLYSM_TURNS = 1;

    private NeutralWayOfTheWitcherCards() {
    }

    public static List<ScriptedCard> all() {
        // Madoc reacts from the deck and from the graveyard alike.
        ReactionAbility madoc = (ctx, player, card, _) -> {
            if (player == ctx.side() && ctx.state().hasCategory(card, BOMB)) {
                ctx.summonFrom(ctx.self(), ctx.zone(), Targets.randomRow(ctx), -1);
            }
        };
        return List.of(
                // Zeal. Order: Draw up to 2 cards, then shuffle the same number of cards back into your deck.
                // Whenever you draw a card, boost self by 2. (The step counts the cards that arrived.)
                card(SNOWDROP, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            for (int i = 0; i < SNOWDROP_DRAWS; i++) {
                                ctx.draw(ctx.side());
                            }
                            ctx.then(1, ctx.hand().size());
                        })
                        .step(1, ctx -> {
                            int drawn = ctx.hand().size() - ctx.memo();
                            if (drawn > 0) {
                                ctx.chooseUpTo(2, drawn);
                            }
                        })
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))
                        .whenever(Reaction.CARD_DRAWN, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.boost(ctx.self(), SNOWDROP_BOOST);
                            }
                        })),
                // Deploy: Transform adjacent units into random units that cost 1 provision more.
                card(COSIMO_MALASPINA, CardScript.builder()
                        .deploy(ctx -> ctx.adjacent().forEach(unit -> ctx.createRandom(1, unit)))
                        .creation(1, (ctx, catalog) -> catalog.creatable().stream().filter(Sources.unit())
                                        .filter(def -> def.provision() == ctx.state().def(ctx.memo()).provision() + 1)
                                        .toList(),
                                (ctx, cardId) -> ctx.transform(ctx.memo(), cardId))),
                // The first time you Spawn a unit on your side of the battlefield each turn, Spawn a 1-power copy
                // of it on this row, then give it Doomed. (The counter keeps the turn it last did.)
                card(IDARRAN_OF_ULIVO, CardScript.builder()
                        .whenever(Reaction.UNIT_SPAWNED, (ctx, side, unit, _) -> {
                            var state = ctx.state();
                            if (side == ctx.side() && unit != ctx.self() && Targets.unit(state, unit)
                                    && ctx.counter() != state.turn()) {
                                ctx.addCounter(ctx.self(), state.turn() - ctx.counter());
                                ctx.spawnAt(state.def(unit).id(), ctx.side(), ctx.row().orElseThrow(), -1, 1,
                                        Status.DOOMED);
                            }
                        })),
                // Draw a card with Adrenaline of your choice, then shuffle a card from your hand back into your
                // deck. Spawn a Witcher Student on each allied row.
                card(SELECTIVE_MUTATION, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.deck(ctx, Targets.keyword(ADRENALINE)), (ctx, card) -> ctx.drawCard(card))
                        .step(2, ctx -> {
                            ctx.choose(3);
                            for (var row : Row.values()) {
                                ctx.spawn(WITCHER_STUDENT, ctx.side(), row);
                            }
                        })
                        .choice(3, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))),
                // Whenever you play a Bomb, Summon self from your deck or graveyard to a random allied row. Order:
                // Spawn Cataclysm on the opposite row for 1 turn, then destroy self.
                card(MADOC, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.SPECIAL_PLAYED, madoc)
                        .wheneverIn(Zone.GRAVEYARD, Reaction.SPECIAL_PLAYED, madoc)
                        .order(OrderSpec.once(), ctx -> {
                            ctx.spawnRowEffect(new RowRef(ctx.enemy(), ctx.row().orElseThrow()).code(),
                                    RowEffect.CATACLYSM, CATACLYSM_TURNS);
                            ctx.destroy(ctx.self());
                        })));
    }
}
