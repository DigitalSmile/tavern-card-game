package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Conditions;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.roweffect.RowEffect;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.RowRef;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Neutral cards of the Way of the Witcher set (ADR 0027; Maxii van Dekkar: ADR 0034) and the Witcher
/// Student that the witcher schools' cards spawn; Alzur's Counter (ADR 0018).
public final class NeutralWayOfTheWitcherCards {

    public static final int SNOWDROP = 202778;
    public static final int COSIMO_MALASPINA = 202779;
    public static final int IDARRAN_OF_ULIVO = 202780;
    public static final int SELECTIVE_MUTATION = 202782;
    public static final int MADOC = 202879;
    public static final int MAXII_VAN_DEKKAR = 202786;
    public static final int WITCHER_STUDENT = 202787;
    public static final int TRIANGLE_WITHIN_A_TRIANGLE = 202783;
    public static final int LEO = 202785;
    public static final int GERALT_QUEN = 202781;
    public static final int ALZUR = 202776;

    private static final int MAXII_SHUFFLE = 80;
    private static final int MAXII_BOTTOM = 81;

    private static final int SNOWDROP_DRAWS = 2;
    private static final int SNOWDROP_BOOST = 2;
    private static final String ADRENALINE = "adrenaline";
    private static final String BOMB = "Bomb";
    private static final int CATACLYSM_TURNS = 1;
    private static final int ALZUR_COUNTER = 3;
    /// Alzur: "Whenever you play a Spell, Spawn a random unit with the same provision cost on this row."
    private static final ReactionAbility ALZUR_SPELL = (ctx, player, spell, _) -> {
        var def = ctx.state().def(spell);
        if (player == ctx.side() && ctx.state().hasCategory(spell, "Spell") && ctx.counter() < ALZUR_COUNTER) {
            ctx.createRandom(1, def.provision());
            ctx.addCounter(ctx.self(), 1);
        }
    };

    private NeutralWayOfTheWitcherCards() {
    }

    public static List<ScriptedCard> all() {
        return Stream.concat(setCards().stream(), lastCards().stream()).toList();
    }

    private static List<ScriptedCard> setCards() {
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
                        })),
                // Doomed.
                card(WITCHER_STUDENT, CardScript.builder()
                        .statuses(Status.DOOMED)),
                // Boost an allied unit by its provision cost, or damage an enemy unit by its provision cost.
                card(TRIANGLE_WITHIN_A_TRIANGLE, CardScript.builder()
                        .deployTarget(Targets::anyUnit, (ctx, target) -> {
                            int provision = ctx.state().def(target).provision();
                            if (ctx.state().sideOf(target) == ctx.side()) {
                                ctx.boost(target, provision);
                            } else {
                                ctx.damage(target, provision);
                            }
                        })),
                // Deploy: Boost self by 1 for each Witcher you control.
                card(LEO, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), Targets.alliedWithCategory(ctx, "Witcher").size()))),
                // Shield. Deploy: Play a Witcher from your deck. Adrenaline 4: Also give it a Shield.
                card(GERALT_QUEN, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .deployTarget(ctx -> Targets.deck(ctx, Targets.category("Witcher")), (ctx, target) -> {
                            ctx.playFromDeck(target);
                            if (Conditions.adrenaline(ctx, 4)) {
                                ctx.give(target, Status.SHIELD);
                            }
                        })),
                // Whenever you play a Spell, Spawn a random unit with the same provision cost on this row.
                // Counter: 3
                card(ALZUR, CardScript.builder()
                        .whenever(Reaction.SPECIAL_PLAYED, ALZUR_SPELL)
                        .whenever(Reaction.ARTIFACT_PLAYED, ALZUR_SPELL)
                        .creation(1, (ctx, catalog) -> catalog.creatable().stream()
                                        .filter(Sources.unit()).filter(def -> def.provision() == ctx.memo()).toList(),
                                (ctx, cardId) -> ctx.spawn(cardId, ctx.side(), ctx.row().orElseThrow()))));
    }

    /// The last in-scope cards (ADR 0034).
    private static List<ScriptedCard> lastCards() {
        return List.of(
                // Deploy: Look at your deck in order from top to bottom. You may shuffle your deck, then move a card
                // to the bottom of it.
                card(MAXII_VAN_DEKKAR, CardScript.builder()
                        .deploy(ctx -> ctx.ask(MAXII_SHUFFLE))
                        .choice(MAXII_SHUFFLE, _ -> EffectContext.YES_NO, (ctx, yes) -> {
                            if (yes == 1) {
                                ctx.shuffleDeck(ctx.side());
                            }
                            ctx.choose(MAXII_BOTTOM);
                        })
                        .choice(MAXII_BOTTOM, ctx -> ctx.deck().reversed(), (ctx, card) -> ctx.putOnBottom(card))));
    }
}
