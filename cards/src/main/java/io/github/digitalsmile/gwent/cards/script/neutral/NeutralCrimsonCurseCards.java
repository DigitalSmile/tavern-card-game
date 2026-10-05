package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.cards.script.common.Statuses;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.effect.Trigger;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Neutral cards of M2 slice 14 (ADR 0024): the Crimson Curse set's unscripted Neutral cards, and
/// Ring of Favor, which like Musicians of Blaviken decides where it starts.
public final class NeutralCrimsonCurseCards {

    public static final int SPRING_EQUINOX = 202219;
    public static final int HEN_GAIDTH_SWORD = 202192;
    public static final int LADY_OF_THE_LAKE = 202196;
    public static final int LAND_OF_A_THOUSAND_FABLES = 202193;
    public static final int MUSICIANS_OF_BLAVIKEN = 202200;
    public static final int REGIS_BLOODLUST = 202195;
    public static final int SYANNA = 202194;
    public static final int TESHAM_MUTNA_SWORD = 202191;
    public static final int VIVIENNE_ORIOLE = 202198;
    public static final int RING_OF_FAVOR = 203106;

    private static final String NATURE = "Nature";
    private static final String ECHO = "echo";
    private static final int SWORD_DAMAGE = 5;
    private static final int MUSICIANS_COST = 4;
    private static final int BLOODLUST_BANISH = 3;
    private static final int RING_BOOST = 3;
    private static final int RING_GROWTH = 2;

    private NeutralCrimsonCurseCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Doomed. Boost an allied unit by 0. Increase the boost by 1 for each Nature card other than Spring
                // Equinox in your starting deck.
                card(SPRING_EQUINOX, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target,
                                (int) ctx.startingDeck(ctx.side()).stream()
                                        .filter(id -> ctx.state().def(id).id() != SPRING_EQUINOX
                                                && ctx.state().def(id).categories().contains(NATURE)).count()))),
                // Echo. Damage an enemy unit by 5, then Spawn and play a base copy of the stored unit and give it
                // Doomed. Deathblow: Banish the unit and store its soul in the Hen Gaidth Sword. (The counter keeps
                // the stored card id; the copy is of the unit stored before this play.)
                card(HEN_GAIDTH_SWORD, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1, ctx.counter()))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, SWORD_DAMAGE);
                            if (ctx.memo() > 0) {
                                ctx.createAndPlay(ctx.memo(), -1, Status.DOOMED);
                            }
                        })
                        .deathblow((ctx, kill) -> {
                            ctx.banish(kill.victim());
                            ctx.addCounter(ctx.self(), ctx.state().def(kill.victim()).id() - ctx.counter());
                        })),
                // Deploy: Play an Echo card from your deck.
                card(LADY_OF_THE_LAKE, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.keyword(ECHO)), (ctx, card) -> ctx.playFromDeck(card))),
                // Resilience. Deploy: Play a special card from your deck. Order: Transform a special card in your
                // hand into a random unit of the same provision cost from the same faction.
                card(LAND_OF_A_THOUSAND_FABLES, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, NeutralCrimsonCurseCards::special),
                                (ctx, card) -> ctx.playFromDeck(card))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, ctx -> Targets.hand(ctx, NeutralCrimsonCurseCards::special),
                                (ctx, card) -> ctx.createRandom(3, card))
                        .creation(3, (ctx, catalog) -> {
                            var special = ctx.state().def(ctx.memo());
                            return catalog.creatable().stream().filter(def -> def.type() == CardType.UNIT
                                    && def.provision() == special.provision() && def.faction() == special.faction()).toList();
                        }, (ctx, cardId) -> ctx.transform(ctx.memo(), cardId))),
                // If you have no other 4-provision cost cards in your starting deck, start on your Ranged row.
                card(MUSICIANS_OF_BLAVIKEN, CardScript.builder()
                        .startPlacement(ctx -> {
                            if (ctx.startingDeck(ctx.side()).stream().noneMatch(id -> id != ctx.self()
                                    && ctx.state().def(id).provision() == MUSICIANS_COST)) {
                                ctx.summonFrom(ctx.self(), Zone.DECK, Row.RANGED, -1);
                            }
                        })),
                // When you lose a round while this card is: on the battlefield or in your graveyard - Banish the
                // top 3 cards from your deck; in your hand or deck - Banish self. (Checked at the start of the
                // next round, where a destroyed unit is in the graveyard.)
                card(REGIS_BLOODLUST, CardScript.builder()
                        .roundStart(ctx -> {
                            if (!Conditions.lostLastRound(ctx)) {
                                return;
                            }
                            if (ctx.zone() == Zone.HAND || ctx.zone() == Zone.DECK) {
                                ctx.banish(ctx.self());
                            } else if (ctx.zone().isRow() || ctx.zone() == Zone.GRAVEYARD) {
                                Targets.topOfDeck(ctx, ctx.side(), BLOODLUST_BANISH).forEach(ctx::banish);
                            }
                        })),
                // Order: Repeat the Deploy ability of the next unit you play during this turn. (The counter keeps
                // the turn + 1 the Order waits for.)
                card(SYANNA, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.addCounter(ctx.self(), ctx.state().turn() + 1 - ctx.counter()))
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && unit != ctx.self() && ctx.counter() == ctx.state().turn() + 1) {
                                ctx.addCounter(ctx.self(), -ctx.counter());
                                if (ctx.script(unit).map(script -> script.has(Trigger.DEPLOY)).orElse(false)) {
                                    ctx.repeatDeploy(unit);
                                }
                            }
                        })),
                // Damage an enemy unit by 5. Repeat once for each status it has. (Counted before the first hit;
                // Bleeding and Vitality only with rule variant BLEEDING_AND_VITALITY_ARE_STATUSES, ADR 0036.)
                card(TESHAM_MUTNA_SWORD, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            int hits = 1 + Statuses.count(ctx.state(), target);
                            for (int i = 0; i < hits; i++) {
                                ctx.damage(target, SWORD_DAMAGE);
                            }
                        })),
                // Deploy: Boost self by the provision cost of the card to the right of self.
                card(VIVIENNE_ORIOLE, CardScript.builder()
                        .deploy(ctx -> Board.rightOf(ctx.state(), ctx.self())
                                .ifPresent(right -> ctx.boost(ctx.self(), ctx.state().def(right).provision())))),
                // This card starts in your hand. Boost an allied unit by 3. While in hand, at the end of your turn,
                // increase the boost by 2. When your opponent passes, Banish self from hand and draw a card. When
                // moved to the deck, Banish self. (It starts on top of the deck; the counter keeps the increase.)
                card(RING_OF_FAVOR, CardScript.builder()
                        .startPlacement(ctx -> ctx.putOnTop(ctx.self()))
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, RING_BOOST + ctx.counter()))
                        .wheneverIn(Zone.HAND, Reaction.TURN_ENDED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.addCounter(ctx.self(), RING_GROWTH);
                            }
                        })
                        .wheneverIn(Zone.HAND, Reaction.PLAYER_PASSED, (ctx, player, _, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.banish(ctx.self());
                                ctx.draw(ctx.side());
                            }
                        })
                        .wheneverIn(Zone.DECK, Reaction.DECK_CHANGED, (ctx, _, card, _) -> {
                            if (card == ctx.self()) {
                                ctx.banish(ctx.self());
                            }
                        })));
    }

    private static boolean special(GameState state, int id) {
        return state.def(id).type() == CardType.SPECIAL;
    }
}
