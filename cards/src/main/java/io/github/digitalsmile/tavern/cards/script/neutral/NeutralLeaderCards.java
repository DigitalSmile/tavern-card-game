package io.github.digitalsmile.tavern.cards.script.neutral;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Leaders;
import io.github.digitalsmile.tavern.cards.script.common.Sources;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.cards.script.infusion.Infusions;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;
import java.util.stream.Stream;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;

/// Neutral cards around the leader ability (ADR 0020): Renfri, who replaces the leader ability with a curse and Infuses
/// it with a blessing, her gang, the curses and blessings, and the Neutral stratagems (Tactical Advantage and those of
/// Merchants of Ofir). A curse is a leader ability (`Order:` without charges: one use); a blessing card Infuses the
/// leader ability with its text ([Infusions#blessing]).
public final class NeutralLeaderCards {

    public static final int RENFRI = 203088;
    public static final int RENFRIS_GANG = 203089;
    public static final int CURSE_OF_LUST = 203172;
    public static final int CURSE_OF_GLUTTONY = 203173;
    public static final int CURSE_OF_GREED = 203174;
    public static final int CURSE_OF_SLOTH = 203175;
    public static final int CURSE_OF_ENVY = 203176;
    public static final int CURSE_OF_WRATH = 203177;
    public static final int CURSE_OF_PRIDE = 203178;
    public static final int BLESSING_OF_CHASTITY = 203179;
    public static final int BLESSING_OF_TEMPERANCE = 203180;
    public static final int BLESSING_OF_CHARITY = 203181;
    public static final int BLESSING_OF_DILIGENCE = 203182;
    public static final int BLESSING_OF_KINDNESS = 203183;
    public static final int BLESSING_OF_PATIENCE = 203184;
    public static final int BLESSING_OF_HUMILITY = 203185;
    public static final int ENCHANTED_ARMOR = 202497;
    public static final int CURSED_SCROLL = 202498;
    public static final int MAGIC_LAMP = 202501;
    public static final int LAMP_DJINN = 202566;
    public static final int TACTICAL_ADVANTAGE = 202140;
    public static final int CRYSTAL_SKULL = 202493;
    public static final int CEREMONIAL_DAGGER = 202500;
    public static final int BASILISK_VENOM = 202491;

    /// "If your starting deck has at least 25 units".
    private static final int GANG_UNITS = 25;
    private static final int PRIDE_LIMIT = 8;
    private static final int SLOTH_LOOK = 3;

    private NeutralLeaderCards() {
    }

    /// The curses Renfri offers, in card id order.
    public static List<Integer> curses() {
        return List.of(CURSE_OF_LUST, CURSE_OF_GLUTTONY, CURSE_OF_GREED, CURSE_OF_SLOTH, CURSE_OF_ENVY,
                CURSE_OF_WRATH, CURSE_OF_PRIDE);
    }

    /// The Neutral stratagems ("Create a Neutral stratagem"), in card id order.
    public static List<Integer> neutralStratagems() {
        return List.of(TACTICAL_ADVANTAGE, BASILISK_VENOM, CRYSTAL_SKULL, ENCHANTED_ARMOR, CURSED_SCROLL,
                CEREMONIAL_DAGGER, MAGIC_LAMP);
    }

    public static List<ScriptedCard> all() {
        return Stream.of(renfri(), curseCards(), blessingCards(), stratagems()).flatMap(List::stream).toList();
    }

    private static List<ScriptedCard> renfri() {
        return List.of(
                // Doomed. Deploy: If your starting deck has at least 25 units, Create a curse to replace your
                // leader ability, then Create a blessing and Infuse your leader ability with it.
                card(RENFRI, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> {
                            if (Leaders.startingDeckUnits(ctx) >= GANG_UNITS) {
                                ctx.create(1);
                            }
                        })
                        .creation(1, Sources.cards(ids(curses())), (ctx, curse) -> {
                            ctx.transform(ctx.leader(), curse);
                            ctx.create(2);
                        })
                        .creation(2, Sources.cards(ids(Infusions.blessings())),
                                (ctx, blessing) -> ctx.infuse(ctx.leader(), Infusions.blessing(blessing)))),
                // Deploy: If your starting deck has at least 25 units, Summon all copies of self from your deck
                // to this row.
                card(RENFRIS_GANG, CardScript.builder()
                        .deploy(ctx -> {
                            if (Leaders.startingDeckUnits(ctx) >= GANG_UNITS) {
                                var row = ctx.row().orElseThrow();
                                Targets.deck(ctx, (s, id) -> s.def(id).id() == RENFRIS_GANG)
                                        .forEach(id -> ctx.summon(id, row));
                            }
                        })));
    }

    private static List<ScriptedCard> curseCards() {
        return List.of(
                // Order: Spawn a base copy of an enemy unit on the opposite row.
                card(CURSE_OF_LUST, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit,
                                (ctx, target) -> ctx.spawn(ctx.state().def(target).id(),
                                ctx.side(), ctx.state().zoneOf(target).row().orElseThrow()))),
                // Order: Boost an allied unit by 2. Increase this value by the target's base power.
                card(CURSE_OF_GLUTTONY, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, 2 + ctx.state().def(target).power()))),
                // Order: Spawn your stratagem on your Melee row, then Create a Neutral stratagem and Spawn it on
                // your Ranged row.
                card(CURSE_OF_GREED, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            ctx.spawn(ctx.state().stratagem(ctx.side()).id(), ctx.side(), Row.MELEE);
                            ctx.create(1);
                        })
                        .creation(1, Sources.cards(ids(neutralStratagems())),
                                (ctx, stratagem) -> ctx.spawn(stratagem, ctx.side(), Row.RANGED))),
                // Order: Play a bronze unit from your hand, then look at the top 3 units from your deck and draw 1.
                card(CURSE_OF_SLOTH, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, ctx -> Targets.hand(ctx, (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                (ctx, unit) -> ctx.playFromHand(unit))
                        .step(2, ctx -> ctx.choose(3))
                        .choice(3, NeutralLeaderCards::topUnits, (ctx, unit) -> ctx.drawCard(unit))),
                // Order: Damage all enemy units by 1.
                card(CURSE_OF_ENVY, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.enemyUnits().forEach(id -> ctx.damage(id, 1)))),
                // Order: Damage an enemy unit by 6. Deathblow: Deal excess damage to adjacent units.
                card(CURSE_OF_WRATH, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> ctx.damage(target, 6))
                        .deathblow((ctx, kill) -> {
                            if (kill.excess() > 0) {
                                kill.adjacent().forEach(id -> ctx.damage(id, kill.excess()));
                            }
                        })),
                // Order: Destroy an enemy unit with 8 or less power.
                card(CURSE_OF_PRIDE, CardScript.builder()
                        .orderTarget(OrderSpec.once(),
                                Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) <= PRIDE_LIMIT),
                                (ctx, target) -> ctx.destroy(target))));
    }

    /// A blessing card Infuses the controller's leader ability with its text when it resolves; Renfri
    /// does the same without playing it.
    private static List<ScriptedCard> blessingCards() {
        return Infusions.blessings().stream()
                .map(blessing -> card(blessing, CardScript.builder()
                        .deploy(ctx -> ctx.infuse(ctx.leader(), Infusions.blessing(blessing)))))
                .toList();
    }

    private static List<ScriptedCard> stratagems() {
        return List.of(
                // Order: Boost a unit in your hand by 3 and give it 2 Armor.
                card(ENCHANTED_ARMOR, CardScript.builder()
                        .orderTarget(OrderSpec.once(), ctx -> Targets.hand(ctx, Targets::unit), (ctx, unit) -> {
                            ctx.boost(unit, 3);
                            ctx.gainArmor(unit, 2);
                        })),
                // Order: Draw a card of your choice, then move a card from your hand to the bottom of your deck.
                card(CURSED_SCROLL, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, EffectContext::deck, (ctx, card) -> ctx.drawCard(card))
                        .step(2, ctx -> ctx.choose(3))
                        .choice(3, EffectContext::hand, (ctx, card) -> ctx.putOnBottom(card))),
                // Order: Transform into Lamp Djinn.
                card(MAGIC_LAMP, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), LAMP_DJINN))),
                // Doomed.
                card(LAMP_DJINN, CardScript.builder().statuses(Status.DOOMED)),
                // Order: Boost an allied unit by 5.
                card(TACTICAL_ADVANTAGE, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 5))),
                // Order: Boost an allied unit by 4 and give it Veil.
                card(CRYSTAL_SKULL, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 4);
                            ctx.give(target, Status.VEIL);
                        })),
                // Order: Damage an enemy unit by 3 and give it Bleeding (2).
                card(CEREMONIAL_DAGGER, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> {
                            ctx.damage(target, 3);
                            ctx.giveBleeding(target, 2);
                        })),
                // Order: Poison a unit.
                card(BASILISK_VENOM, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::anyUnit, (ctx, target) -> ctx.poison(target))));
    }

    /// "the top 3 units from your deck", top first.
    private static List<Integer> topUnits(EffectContext ctx) {
        return Targets.deckUnits(ctx).reversed().stream().limit(SLOTH_LOOK).toList();
    }

    private static int[] ids(List<Integer> cardIds) {
        return cardIds.stream().mapToInt(Integer::intValue).toArray();
    }
}
