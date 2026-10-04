package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;


/// Nilfgaard cards of M2 batch 6: plays from the hand, deck and graveyards, Tactic synergies,
/// Transform. Each entry quotes the card text it implements.
public final class NilfgaardUtilityCards {

    public static final int EXPERIMENTAL_REMEDY = 162304;
    public static final int ROT_TOSSER = 162302;
    public static final int COW_CARCASS = 162402;
    public static final int FIRE_SCORPION = 162306;
    public static final int HEFTY_HELGE = 200041;
    public static final int MAGNE_DIVISION = 200044;
    public static final int VENENDAL_ELITE = 200518;
    public static final int MENAGERIE_KEEPER = 202245;
    public static final int HUNTING_PACK = 202549;
    public static final int VIPER_WITCHER_ADEPT = 202799;
    public static final int MENNO_COEHOORN = 162102;
    public static final int SERRIT = 162209;
    public static final int AUCKES = 162208;
    public static final int LETHO_KINGSLAYER = 201603;
    public static final int FERCART = 202978;
    public static final int SLAVE_INFANTRY = 201610;

    private static final String TACTIC = "Tactic";

    private NilfgaardUtilityCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Play a Bronze unit from your opponent's graveyard.
                card(EXPERIMENTAL_REMEDY, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(), (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, target) -> ctx.playFromGraveyard(target))),
                // Order: Spawn and play a Cow Carcass. Charge: 1.
                card(ROT_TOSSER, CardScript.builder()
                        .order(OrderSpec.charges(1), ctx -> ctx.createAndPlay(COW_CARCASS))),
                // Doomed. Disloyal. At the end of your turn, Poison adjacent units and destroy self.
                card(COW_CARCASS, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .disloyal()
                        .turnEnd(ctx -> {
                            ctx.adjacent().forEach(ctx::poison);
                            ctx.destroy(ctx.self());
                        })),
                // Order: Damage a unit by 1. Charge: 1. Whenever you play a Tactic, gain 1 Charge.
                card(FIRE_SCORPION, CardScript.builder()
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .whenever(Reaction.SPECIAL_PLAYED, chargeOnTactic())),
                // Shield. Order: Damage a unit by 2. Charge: 1. Whenever you play a Tactic, gain 1 Charge.
                card(HEFTY_HELGE, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .order(OrderSpec.charges(1), ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 2))
                        .whenever(Reaction.SPECIAL_PLAYED, chargeOnTactic())),
                // Deploy: Play a Tactic from your hand, then draw a card.
                card(MAGNE_DIVISION, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.draw(ctx.side());
                        })
                        .choice(1, ctx -> Targets.hand(ctx, Targets.category(TACTIC)), (ctx, target) -> ctx.playFromHand(target))),
                // Deploy: Boost self by 1 for each Tactic in your hand.
                card(VENENDAL_ELITE, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), Targets.hand(ctx, Targets.category(TACTIC)).size()))),
                // Deploy: Damage an enemy unit by 2. If you have a Tactic in your hand, also give it Bleeding (2).
                card(MENAGERIE_KEEPER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 2);
                            if (Conditions.inHand(ctx, TACTIC)) {
                                ctx.giveBleeding(target, 2);
                            }
                        })),
                // Deploy: If an enemy unit has a status, Summon all copies of self from your deck to this row.
                card(HUNTING_PACK, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.enemyUnits().stream().anyMatch(id -> ctx.state().statuses(id) != 0
                                    || ctx.state().vitality(id) != 0)) {
                                var row = ctx.row().orElseThrow();
                                Targets.deck(ctx, (s, id) -> s.def(id).id() == HUNTING_PACK).forEach(id -> ctx.summon(id, row));
                            }
                        })),
                // At the end of your turn, boost self by 1 if your opponent has more cards in the deck than you.
                card(VIPER_WITCHER_ADEPT, CardScript.builder()
                        .turnEnd(ctx -> {
                            if (ctx.state().zoneSize(ctx.enemy(), Zone.DECK) > ctx.state().zoneSize(ctx.side(), Zone.DECK)) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Deploy (Ranged): Play a Tactic from your deck.
                card(MENNO_COEHOORN, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category(TACTIC)), (ctx, target) -> ctx.playFromDeck(target))),
                // Deploy: Damage an enemy unit by 2. If Auckes is in your hand, damage that unit by 4 instead.
                card(SERRIT, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, Conditions.cardInHand(ctx, AUCKES) ? 4 : 2))),
                // Deploy: Lock an enemy unit. If Serrit is in your hand, Lock all copies of that unit on your
                // opponent's side instead.
                card(AUCKES, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            if (Conditions.cardInHand(ctx, SERRIT)) {
                                ctx.enemyUnits().stream().filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                        .forEach(id -> ctx.give(id, Status.LOCK));
                            } else {
                                ctx.give(target, Status.LOCK);
                            }
                        })),
                // Deploy: Transform into a base copy of a unit without changing power.
                card(LETHO_KINGSLAYER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> {
                            int power = ctx.state().power(ctx.self());
                            ctx.transform(ctx.self(), ctx.state().def(target).id());
                            ctx.setPower(ctx.self(), power);
                        })),
                // Deploy: Play a special card from your hand, then draw a card. Whenever you play a special
                // card, give Spying to a random non-Spying enemy unit.
                card(FERCART, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.draw(ctx.side());
                        })
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> s.def(id).type() == CardType.SPECIAL),
                                (ctx, target) -> ctx.playFromHand(target))
                        .whenever(Reaction.SPECIAL_PLAYED, (ctx, player, _, _) -> {
                            if (player == ctx.side()) {
                                ctx.random(ctx.enemyUnits().stream()
                                        .filter(id -> !ctx.state().hasStatus(id, Status.SPYING)).toList())
                                        .ifPresent(id -> ctx.give(id, Status.SPYING));
                            }
                        })),
                // Deploy: Transform an allied unit into Slave Infantry.
                card(SLAVE_INFANTRY, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.transform(target, SLAVE_INFANTRY))));
    }

    /// "Whenever you play a Tactic, gain 1 Charge."
    private static ReactionAbility chargeOnTactic() {
        return (ctx, player, subject, _) -> {
            if (player == ctx.side() && ctx.state().def(subject).categories().contains(TACTIC)) {
                ctx.gainCharges(ctx.self(), 1);
            }
        };
    }
}
