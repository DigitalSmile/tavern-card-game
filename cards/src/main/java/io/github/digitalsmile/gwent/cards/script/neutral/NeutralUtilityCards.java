package io.github.digitalsmile.gwent.cards.script.neutral;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardColor;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.artifact;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NEUTRAL;

/// Neutral cards of M2 batch 6: artifacts, plays from the hand, deck and graveyards, Transform,
/// Initiative. Each entry quotes the card text it implements.
public final class NeutralUtilityCards {

    public static final int THUNDERBOLT = 113311;
    public static final int PETRIS_PHILTER = 200008;
    public static final int ARMORY = 202405;
    public static final int GARRISON = 201639;
    public static final int PORTAL = 202201;
    public static final int MANDRAKE = 200223;
    public static final int GLORIOUS_HUNT = 201635;
    public static final int SCORCH = 113309;
    public static final int BLIZZARD = 113206;
    public static final int NECROMANCY = 200020;
    public static final int RENEW = 113316;
    public static final int HANMARVYNS_BLUE_DREAM = 200079;
    public static final int OFFERING = 202601;
    public static final int AVALLACH_SAGE = 112112;
    public static final int DUDU = 112201;
    public static final int PRIZE_WINNING_COW = 112209;
    public static final int CHORT = 200320;
    public static final int UNICORN = 112401;
    public static final int CHIRONEX = 112402;
    public static final int CARLO_VARESE = 122216;
    public static final int VESEMIR_MENTOR = 200237;
    public static final int GERALT_YRDEN = 201523;
    public static final int CIRI_NOVA = 201626;
    public static final int GERALT_PROFESSIONAL = 201772;
    public static final int DANDELION_POET = 201776;
    public static final int EYCK_OF_DENESLE = 202098;
    public static final int PRINCE_VILLEM = 202100;
    public static final int XAVIER_LEMMENS = 202102;
    public static final int SQUIRREL = 202600;
    public static final int BOMB_HEAVER = 202122;
    public static final int OXENFURT_SCHOLAR = 202218;
    public static final int ETHEREAL = 202593;
    public static final int GERALT_QUEN = 202781;

    /// Golden Nekker: excluded from Ciri: Nova's condition together with Ciri: Nova herself.
    private static final int GOLDEN_NEKKER = 203123;

    private NeutralUtilityCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Boost an allied unit by 3. Order: Boost an allied unit by 3.
                artifact(THUNDERBOLT, "Thunderbolt", NEUTRAL, BRONZE, 5, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 3))),
                // Deploy: Boost an allied unit by 3. Order: Give an allied unit Zeal.
                artifact(PETRIS_PHILTER, "Petri's Philter", NEUTRAL, BRONZE, 5, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 3))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.give(target, Status.ZEAL))),
                // Resilience. Deploy: Boost an allied unit by 6. Order: Give an allied unit 3 Armor.
                artifact(ARMORY, "Armory", NEUTRAL, GOLD, 6, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.choose(1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, 6))
                        .choice(2, Targets::alliedUnit, (ctx, target) -> ctx.gainArmor(target, 3))),
                // Resilience. Deploy: Spawn and play a base copy of a bronze Soldier from your starting deck.
                // Order: Boost an allied Soldier and all its copies by 1 and give them 1 Armor.
                artifact(GARRISON, "Garrison", NEUTRAL, GOLD, 11, CardScript.builder()
                        .statuses(Status.RESILIENCE)
                        .deploy(ctx -> ctx.chooseCard(1))
                        .creation(1, Sources.startingDeck(false, Sources.bronze().and(Sources.unit())
                                .and(Sources.category("Soldier"))), EffectContext::createAndPlay)
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets.where(Targets::alliedUnit, Targets.category("Soldier")),
                                (ctx, target) -> ctx.allyUnits().stream()
                                        .filter(id -> ctx.state().def(id).id() == ctx.state().def(target).id())
                                        .forEach(id -> {
                                            ctx.boost(id, 1);
                                            ctx.gainArmor(id, 1);
                                        }))),
                // Deploy: Summon a random 4-provision cost unit from your deck to the left of this card.
                // Timer 3: Summon a random 4-provision cost unit from your deck to the right of this card.
                artifact(PORTAL, "Portal", NEUTRAL, GOLD, 10, CardScript.builder()
                        .deploy(NeutralUtilityCards::summonFourProvisionUnit)
                        .timer(3, NeutralUtilityCards::summonFourProvisionUnit)),
                // Reset a unit.
                special(MANDRAKE, "Mandrake", NEUTRAL, GOLD, 6, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.reset(target))),
                // Destroy the unit with the highest base power.
                special(GLORIOUS_HUNT, "Glorious Hunt", NEUTRAL, GOLD, 8, CardScript.builder()
                        .deploy(ctx -> ctx.allUnits().stream()
                                .max(Comparator.comparingInt(id -> ctx.state().def(id).power()))
                                .ifPresent(ctx::destroy))),
                // Destroy the highest-power unit. Initiative: Destroy all highest-power units instead.
                special(SCORCH, "Scorch", NEUTRAL, GOLD, 11, CardScript.builder()
                        .deploy(ctx -> extremes(ctx, Board.highestPower(ctx.state(), ctx.allUnits())))),
                // Destroy the lowest-power unit. Initiative: Destroy all lowest-power units instead.
                special(BLIZZARD, "Blizzard", NEUTRAL, GOLD, 8, CardScript.builder()
                        .deploy(ctx -> extremes(ctx, Board.lowestPower(ctx.state(), ctx.allUnits())))),
                // Play a bronze unit from your graveyard and give it Doomed.
                special(NECROMANCY, "Necromancy", NEUTRAL, GOLD, 7, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(), (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)),
                                NeutralUtilityCards::playDoomed)),
                // Play a unit from your graveyard with a provision cost of 9 or less and give it Doomed.
                special(RENEW, "Renew", NEUTRAL, GOLD, 12, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.side(),
                                (s, id) -> Targets.unit(s, id) && s.def(id).provision() <= 9), NeutralUtilityCards::playDoomed)),
                // Play a unit from your opponent's graveyard with a provision cost of 9 or less and give it Doomed.
                special(HANMARVYNS_BLUE_DREAM, "Hanmarvyn's Blue Dream", NEUTRAL, GOLD, 11, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(),
                                (s, id) -> Targets.unit(s, id) && s.def(id).provision() <= 9), NeutralUtilityCards::playDoomed)),
                // Destroy a unit with 4 or less power, then boost a unit in your deck by 2.
                special(OFFERING, "Offering", NEUTRAL, BRONZE, 5, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::anyUnit, (s, id) -> s.power(id) <= 4), (ctx, target) -> {
                            ctx.destroy(target);
                            ctx.random(Targets.deck(ctx, Targets::unit)).ifPresent(id -> ctx.boost(id, 2));
                        })),
                // Deploy (Ranged): Play an artifact from your deck.
                unit(AVALLACH_SAGE, "Avallac'h: Sage", NEUTRAL, GOLD, 1, 0, 8, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, ctx -> Targets.deck(ctx, (s, id) -> s.def(id).type() == CardType.ARTIFACT),
                                (ctx, target) -> ctx.playFromDeck(target))),
                // Deploy: Transform into a base copy of an enemy unit.
                unit(DUDU, "Dudu", NEUTRAL, GOLD, 1, 0, 8, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.transform(ctx.self(), ctx.state().def(target).id()))),
                // Order: Transform into Chort.
                unit(PRIZE_WINNING_COW, "Prize-Winning Cow", NEUTRAL, GOLD, 1, 0, 6, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.transform(ctx.self(), CHORT))),
                // No ability.
                unit(CHORT, "Chort", NEUTRAL, GOLD, 10, 0, 6, CardScript.builder()),
                // Deploy: Boost an allied unit by 3. If you control Chironex, boost it by 6 instead. If you have
                // Chironex in your hand, also play it, then draw a card.
                unit(UNICORN, "Unicorn", NEUTRAL, GOLD, 4, 0, 9, CardScript.builder()
                        .deploy(ctx -> pair(ctx, CHIRONEX))
                        .choice(1, Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, Conditions.controls(ctx, CHIRONEX) ? 6 : 3))),
                // Deploy: Damage an enemy unit by 3. If you control Unicorn, damage it by 6 instead. If you have
                // Unicorn in your hand, also play it, then draw a card.
                unit(CHIRONEX, "Chironex", NEUTRAL, GOLD, 4, 0, 9, CardScript.builder()
                        .deploy(ctx -> pair(ctx, UNICORN))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, Conditions.controls(ctx, UNICORN) ? 6 : 3))),
                // Deploy (Melee): Damage an enemy unit by 1 for each card in your hand.
                unit(CARLO_VARESE, "Carlo Varese", NEUTRAL, GOLD, 3, 0, 9, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.choose(1)))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.hand().size()))),
                // Deploy: Boost all Witchers you control by 1. Adrenaline 4: Also boost all Witchers in your hand and deck.
                unit(VESEMIR_MENTOR, "Vesemir: Mentor", NEUTRAL, GOLD, 3, 0, 9, CardScript.builder()
                        .deploy(ctx -> {
                            Targets.alliedWithCategory(ctx, "Witcher").forEach(id -> ctx.boost(id, 1));
                            if (Conditions.adrenaline(ctx, 4)) {
                                Targets.hand(ctx, Targets.category("Witcher")).forEach(id -> ctx.boost(id, 1));
                                Targets.deck(ctx, Targets.category("Witcher")).forEach(id -> ctx.boost(id, 1));
                            }
                        })),
                // Deploy (Melee): Reset the power of all units on a row. Adrenaline 2: Reset the power of all
                // units on an allied row instead.
                unit(GERALT_YRDEN, "Geralt: Yrden", NEUTRAL, GOLD, 2, 0, 11, CardScript.builder()
                        .deploy(Abilities.on(Row.MELEE, ctx -> ctx.chooseRow(1)))
                        .choice(1, ctx -> Conditions.adrenaline(ctx, 2) ? ctx.rows(ctx.side()) : ctx.allRows(),
                                (ctx, row) -> ctx.unitsOn(row).forEach(ctx::reset))),
                // Deploy: If your starting deck does not have cards with a provision cost of 10 or more, gain
                // Resilience, Shield, and Veil. Ciri: Nova and Golden Nekker are excluded from this condition.
                unit(CIRI_NOVA, "Ciri: Nova", NEUTRAL, GOLD, 8, 0, 9, CardScript.builder()
                        .deploy(ctx -> {
                            boolean expensive = ctx.startingDeck(ctx.side()).stream().map(id -> ctx.state().def(id))
                                    .anyMatch(def -> def.provision() >= 10 && !Set.of(CIRI_NOVA, GOLDEN_NEKKER).contains(def.id()));
                            if (!expensive) {
                                ctx.give(ctx.self(), Status.RESILIENCE);
                                ctx.give(ctx.self(), Status.SHIELD);
                                ctx.give(ctx.self(), Status.VEIL);
                            }
                        })),
                // Deploy: Damage 3 units by 1. If you control another Witcher, also gain Zeal.
                // Order: Damage an enemy unit by 3. If its power is a multiple of 3, destroy it instead.
                unit(GERALT_PROFESSIONAL, "Geralt: Professional", NEUTRAL, GOLD, 3, 0, 11, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.chooseUpTo(1, 3);
                            if (ctx.otherAllyUnits().stream()
                                    .anyMatch(id -> ctx.state().def(id).categories().contains("Witcher"))) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .choice(1, Targets::anyUnit, (ctx, target) -> ctx.damage(target, 1))
                        .order(OrderSpec.once(), ctx -> ctx.choose(2))
                        .choice(2, Targets::enemyUnit, (ctx, target) -> {
                            if (ctx.state().power(target) % 3 == 0) {
                                ctx.destroy(target);
                            } else {
                                ctx.damage(target, 3);
                            }
                        })),
                // Deploy: Draw a card, then play a card.
                unit(DANDELION_POET, "Dandelion: Poet", NEUTRAL, GOLD, 5, 0, 11, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.draw(ctx.side());
                            ctx.choose(1);
                        })
                        .choice(1, ctx -> Targets.hand(ctx, NeutralUtilityCards::playable),
                                (ctx, target) -> ctx.playFromHand(target))),
                // Deploy: If you have a Dragon in your hand, gain Zeal. Order: Destroy an enemy unit with 9 or more power.
                unit(EYCK_OF_DENESLE, "Eyck of Denesle", NEUTRAL, GOLD, 3, 0, 8, CardScript.builder()
                        .deploy(ctx -> {
                            if (Conditions.inHand(ctx, "Dragon")) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, Targets.where(Targets::enemyUnit, (s, id) -> s.power(id) >= 9),
                                (ctx, target) -> ctx.destroy(target))),
                // Disloyal. Deploy: Play a random gold card from your deck.
                unit(PRINCE_VILLEM, "Prince Villem", NEUTRAL, GOLD, 1, 0, 6, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> ctx.random(Targets.deck(ctx, (s, id) -> s.def(id).color() == CardColor.GOLD
                                && playable(s, id))).ifPresent(ctx::playFromDeck))),
                // Zeal. Order (Melee): Banish a card from your opponent's graveyard. Order (Ranged): Banish a card
                // from your graveyard. Cooldown: 1.
                unit(XAVIER_LEMMENS, "Xavier Lemmens", NEUTRAL, GOLD, 6, 0, 6, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.cooldown(1), ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(), (_, _) -> true), (ctx, target) -> ctx.banish(target))
                        .choice(2, ctx -> Targets.graveyard(ctx, ctx.side(), (_, _) -> true), (ctx, target) -> ctx.banish(target))),
                // Deploy: Banish a card from your opponent's graveyard.
                unit(SQUIRREL, "Squirrel", NEUTRAL, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.graveyard(ctx, ctx.enemy(), (_, _) -> true), (ctx, target) -> ctx.banish(target))),
                // Deploy: Damage an enemy unit by 1. If you have a Bomb in your hand, damage by 3 instead.
                unit(BOMB_HEAVER, "Bomb Heaver", NEUTRAL, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, Conditions.inHand(ctx, "Bomb") ? 3 : 1))),
                // Deploy: Boost self by 1 for each card with a provision cost of 11 or higher in your starting deck.
                unit(OXENFURT_SCHOLAR, "Oxenfurt Scholar", NEUTRAL, BRONZE, 3, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.boost(ctx.self(), (int) ctx.startingDeck(ctx.side()).stream()
                                .filter(id -> ctx.state().def(id).provision() >= 11).count()))),
                // Doomed. Deploy: Gain Zeal. Order: Transform unit to the right into base copy of self.
                unit(ETHEREAL, "Ethereal", NEUTRAL, GOLD, 5, 0, 8, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> ctx.give(ctx.self(), Status.ZEAL))
                        .order(OrderSpec.once(), ctx -> Board.rightOf(ctx.state(), ctx.self())
                                .ifPresent(id -> ctx.transform(id, ETHEREAL)))),
                // Shield. Deploy: Play a Witcher from your deck. Adrenaline 4: Also give it a Shield.
                unit(GERALT_QUEN, "Geralt: Quen", NEUTRAL, GOLD, 1, 0, 9, CardScript.builder()
                        .statuses(Status.SHIELD)
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.deck(ctx, Targets.category("Witcher")), (ctx, target) -> {
                            ctx.playFromDeck(target);
                            if (Conditions.adrenaline(ctx, 4)) {
                                ctx.give(target, Status.SHIELD);
                            }
                        })));
    }

    private static void summonFourProvisionUnit(EffectContext ctx) {
        ctx.random(Targets.deck(ctx, (s, id) -> Targets.unit(s, id) && s.def(id).provision() == 4))
                .ifPresent(id -> ctx.row().ifPresent(row -> ctx.summon(id, row)));
    }

    /// Scorch and Blizzard: the first of `units` (board order), or all of them with Initiative.
    private static void extremes(EffectContext ctx, List<Integer> units) {
        if (Conditions.initiative(ctx)) {
            units.forEach(ctx::destroy);
        } else if (!units.isEmpty()) {
            ctx.destroy(units.getFirst());
        }
    }

    private static void playDoomed(EffectContext ctx, int target) {
        ctx.playFromGraveyard(target);
        ctx.give(target, Status.DOOMED);
    }

    /// Unicorn and Chironex: their own choice, then the partner from the hand and a draw.
    private static void pair(EffectContext ctx, int partner) {
        ctx.choose(1);
        ctx.hand().stream().filter(id -> ctx.state().def(id).id() == partner).findFirst().ifPresent(id -> {
            ctx.playFromHand(id);
            ctx.draw(ctx.side());
        });
    }

    /// Cards an ability may play: units, specials and artifacts. Deck cards are implemented (the
    /// coverage gate), so their specials and artifacts have scripts.
    static boolean playable(GameState state, int id) {
        return state.def(id).type() == CardType.UNIT || state.def(id).type() == CardType.SPECIAL
                || state.def(id).type() == CardType.ARTIFACT;
    }
}
