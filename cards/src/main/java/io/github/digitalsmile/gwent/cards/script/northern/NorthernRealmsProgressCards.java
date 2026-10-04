package io.github.digitalsmile.gwent.cards.script.northern;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Scenarios;
import io.github.digitalsmile.gwent.cards.script.common.Sources;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.script.Reaction;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.state.Zone;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsKeywordCards.REINFORCED_TREBUCHET;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStandardCards.MAD_CHARGE;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsStarterCards.BOMBARDMENT;
import static io.github.digitalsmile.gwent.cards.script.northern.NorthernRealmsUtilityCards.BATTERING_RAM;

/// Northern Realms cards of M2 slice 8 (ADR 0018): the Ban Ard and Aretuza mages with Patience,
/// a Counter, the evolving Viraxas and two Scenarios. A Patience value is the card's base value
/// (the number in brackets) plus its counter.
public final class NorthernRealmsProgressCards {

    public static final int KEIRA_METZ = 122108;
    public static final int ARETUZA_ADEPT = 200033;
    public static final int GERHART_OF_AELLE = 202917;
    public static final int ISTREDD = 202918;
    public static final int BAN_ARD_STUDENT = 202920;
    public static final int LETICIA_CHARBONNEAU = 202990;
    public static final int PRACTICE_MAKES_PERFECT = 202991;
    public static final int ARETUZA_STUDENT = 202992;
    public static final int ALUMNI = 203051;
    public static final int MEDITATING_MAGE = 203052;
    public static final int HUBERT_REJK = 200088;
    public static final int VIRAXAS_PRINCE = 202642;
    public static final int VIRAXAS_OUTCAST = 202643;
    public static final int VIRAXAS_KING = 202644;
    public static final int SIEGE = 202504;
    public static final int DAMSEL_IN_DISTRESS = 203075;

    private static final String SPELL = "Spell";
    private static final String MAGE = "Mage";
    private static final String KNIGHT = "Knight";
    private static final int HUBERT_COUNTER = 10;
    private static final int ISTREDD_SHUFFLE = 3;

    private NorthernRealmsProgressCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Patience. Order: Play [0] unique bronze Spell(s) from your graveyard and give it/them Doomed.
                card(KEIRA_METZ, CardScript.builder()
                        .patience()
                        .order(OrderSpec.once(), ctx -> {
                            var spells = new ArrayList<>(Targets.graveyard(ctx, ctx.side(),
                                    (s, id) -> Targets.bronze(s, id) && isSpell(s, id)
                                            && s.def(id).type() == CardType.SPECIAL));
                            var played = new HashSet<Integer>();
                            for (int i = 0; i < ctx.counter() && !spells.isEmpty(); i++) {
                                int spell = ctx.random(spells).orElseThrow();
                                played.add(ctx.state().def(spell).id());
                                spells.removeIf(id -> played.contains(ctx.state().def(id).id()));
                                ctx.give(spell, Status.DOOMED);
                                ctx.playFromGraveyard(spell);
                            }
                        })),
                // Whenever an allied unit's Patience is triggered, boost self by 1.
                card(ARETUZA_ADEPT, CardScript.builder()
                        .whenever(Reaction.PATIENCE_TRIGGERED, (ctx, _, unit, _) -> {
                            if (ctx.state().sideOf(unit) == ctx.side()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Patience. Zeal. Order: Create and play a [4]-provision cost Spell.
                card(GERHART_OF_AELLE, CardScript.builder()
                        .patience()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.create(1))
                        .creation(1, (ctx, catalog) -> catalog.creatable().stream()
                                        .filter(Sources.category(SPELL))
                                        .filter(def -> def.provision() == 4 + ctx.counter()).toList(),
                                EffectContext::createAndPlay)),
                // Patience. Zeal. Order: Draw up to [1] card(s), then shuffle the same number of cards back
                // into your deck. Whenever you draw a unit card, boost it by 1, if it's not a unit, boost self
                // by 1 instead.
                card(ISTREDD, CardScript.builder()
                        .patience()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> {
                            int draws = Math.min(1 + ctx.counter(), ctx.deck().size());
                            for (int i = 0; i < draws; i++) {
                                ctx.draw(ctx.side());
                            }
                            if (draws > 0) {
                                ctx.then(ISTREDD_SHUFFLE, draws);
                            }
                        })
                        .step(ISTREDD_SHUFFLE, ctx -> ctx.chooseUpTo(2, ctx.memo()))
                        .choice(2, EffectContext::hand, (ctx, card) -> ctx.shuffleIntoDeck(card))
                        .whenever(Reaction.CARD_DRAWN, (ctx, player, drawn, _) -> {
                            if (player == ctx.side()) {
                                ctx.boost(Targets.unit(ctx.state(), drawn) ? drawn : ctx.self(), 1);
                            }
                        })),
                // Patience (Melee). Order (Melee): Damage an enemy unit by [0].
                card(BAN_ARD_STUDENT, CardScript.builder()
                        .patience(Abilities.ON_MELEE)
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.damage(target, ctx.counter()))),
                // Patience. Order (Ranged): At the end of this turn, the Patience value of allied units is
                // increased by [1] instead. (The extra value is given right away, ADR 0018.)
                card(LETICIA_CHARBONNEAU, CardScript.builder()
                        .patience()
                        .order(OrderSpec.once(), Abilities.ON_RANGED, ctx -> {
                            int extra = ctx.counter();
                            if (extra > 0) {
                                ctx.otherAllyUnits().stream()
                                        .filter(id -> hasPatience(ctx, id) && ctx.state().charges(id) != 0)
                                        .forEach(id -> ctx.addCounter(id, extra));
                            }
                        })),
                // Shuffle an allied bronze Mage back into your deck, then play a random bronze Mage from your
                // deck and boost it by 0. Increase the boost by 1 for each unit with Patience you played this
                // game.
                card(PRACTICE_MAKES_PERFECT, CardScript.builder()
                        .deploy(ctx -> {
                            ctx.choose(1);
                            ctx.then(2);
                        })
                        .choice(1, Targets.where(Targets::alliedUnit, (s, id) -> Targets.bronze(s, id) && isMage(s, id)),
                                (ctx, mage) -> ctx.shuffleIntoDeck(mage))
                        .step(2, ctx -> ctx.random(Targets.deck(ctx,
                                        (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id) && isMage(s, id)))
                                .ifPresent(mage -> {
                                    ctx.playFromDeck(mage);
                                    ctx.boost(mage, patienceUnitsPlayed(ctx));
                                }))),
                // Patience (Ranged). Order (Ranged): Boost an allied unit by [0].
                card(ARETUZA_STUDENT, CardScript.builder()
                        .patience(Abilities.ON_RANGED)
                        .order(OrderSpec.once(), Abilities.ON_RANGED, ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> ctx.boost(target, ctx.counter()))),
                // Deploy: If the damage and boost values are equal to, or higher than 4, gain Zeal. Order (Melee):
                // Damage an enemy unit by 0. Order (Ranged): Boost an allied unit by 0. The damage and boost
                // values correspond to the highest Patience achieved by your Ban Ard Students or Aretuza
                // Students this game, respectively.
                card(ALUMNI, CardScript.builder()
                        .deploy(ctx -> {
                            if (highestPatience(ctx, BAN_ARD_STUDENT) >= 4 && highestPatience(ctx, ARETUZA_STUDENT) >= 4) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .order(OrderSpec.once(), ctx -> ctx.choose(ctx.state().zoneOf(ctx.self()) == Zone.MELEE ? 1 : 2))
                        .choice(1, Targets::enemyUnit,
                                (ctx, target) -> ctx.damage(target, highestPatience(ctx, BAN_ARD_STUDENT)))
                        .choice(2, Targets::alliedUnit,
                                (ctx, target) -> ctx.boost(target, highestPatience(ctx, ARETUZA_STUDENT)))),
                // Patience. Order: Gain Vitality [0]. Bonded: Also gain Resilience.
                card(MEDITATING_MAGE, CardScript.builder()
                        .patience()
                        .order(OrderSpec.once(), ctx -> {
                            if (ctx.counter() > 0) {
                                ctx.giveVitality(ctx.self(), ctx.counter());
                            }
                            if (Conditions.bonded(ctx)) {
                                ctx.give(ctx.self(), Status.RESILIENCE);
                            }
                        })),
                // Whenever you use an Order ability while this card is in your deck, remove a Counter from it.
                // When the Counter reaches 0, Summon this card from your deck to your Ranged row. Counter: 10
                card(HUBERT_REJK, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.ORDER_USED, (ctx, player, _, _) -> {
                            if (player != ctx.side()) {
                                return;
                            }
                            ctx.addCounter(ctx.self(), 1);
                            if (ctx.counter() + 1 >= HUBERT_COUNTER) {
                                ctx.summon(ctx.self(), Row.RANGED);
                            }
                        })),
                // Order: Reset an allied non-Neutral unit's Order ability. At the start of the round, while
                // in hand or deck, evolve.
                card(VIRAXAS_PRINCE, Abilities.evolve(VIRAXAS_OUTCAST, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, NorthernRealmsProgressCards::otherAlliedOrders, (ctx, target) -> ctx.resetOrder(target)))),
                // Formation. Order: Reset an allied non-Neutral unit's Order ability and give it Zeal. Devotion:
                // At the start of the round, while in hand or deck, evolve.
                card(VIRAXAS_OUTCAST, Abilities.evolveWithDevotion(VIRAXAS_KING, CardScript.builder()
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, NorthernRealmsProgressCards::otherAlliedOrders, NorthernRealmsProgressCards::resetWithZeal))),
                // Veil. Formation. Order: Reset an allied non-Neutral unit's Order ability and give it Zeal.
                // Whenever you play a Soldier, boost it by 1.
                card(VIRAXAS_KING, CardScript.builder()
                        .statuses(Status.VEIL)
                        .deploy(Abilities.formation())
                        .order(OrderSpec.once(), ctx -> ctx.choose(1))
                        .choice(1, NorthernRealmsProgressCards::otherAlliedOrders, NorthernRealmsProgressCards::resetWithZeal)
                        .whenever(Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            if (player == ctx.side() && ctx.state().hasCategory(unit, "Soldier")) {
                                ctx.boost(unit, 1);
                            }
                        })),
                // Doomed. Scenario: Progress whenever you play a Siege Engine. Prologue: Spawn a reinforced
                // Trebuchet on your Ranged row. Chapter 1: Spawn a Battering Ram on your Ranged row. Chapter 2:
                // Spawn and play Bombardment.
                card(SIEGE, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().hasCategory(unit, "Siege Engine"),
                                ctx -> ctx.spawn(REINFORCED_TREBUCHET, ctx.side(), Row.RANGED),
                                ctx -> ctx.spawn(BATTERING_RAM, ctx.side(), Row.RANGED),
                                ctx -> ctx.createAndPlay(BOMBARDMENT))
                        .statuses(Status.DOOMED)),
                // Doomed. Scenario: Progress whenever you play a Knight. Prologue: Summon a bronze Knight from
                // your deck to this row. Chapter 1: Whenever an allied unit triggers Grace, boost its adjacent
                // units by 2. Chapter 2: Spawn and play Mad Charge.
                card(DAMSEL_IN_DISTRESS, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().hasCategory(unit, KNIGHT),
                                ctx -> Targets.topOfDeck(ctx, ctx.side(),
                                                (s, id) -> Targets.unit(s, id) && Targets.bronze(s, id)
                                                        && s.hasCategory(id, KNIGHT))
                                        .ifPresent(knight -> ctx.summon(knight, ctx.row().orElseThrow())),
                                _ -> {
                                },
                                ctx -> ctx.createAndPlay(MAD_CHARGE))
                        .statuses(Status.DOOMED)
                        .whenever(Reaction.GRACE_TRIGGERED, (ctx, _, unit, _) -> {
                            if (ctx.counter() >= 1 && ctx.state().sideOf(unit) == ctx.side()) {
                                Board.adjacent(ctx.state(), unit).forEach(id -> ctx.boost(id, 2));
                            }
                        })));
    }

    private static boolean isSpell(GameState state, int id) {
        return state.hasCategory(id, SPELL);
    }

    private static boolean isMage(GameState state, int id) {
        return state.hasCategory(id, MAGE);
    }

    /// Whether the card has Patience: its script says so (the keyword also marks cards that only
    /// mention Patience, such as Aretuza Adept).
    private static boolean hasPatience(EffectContext ctx, int id) {
        return ctx.script(id).flatMap(CardScript::patience).isPresent();
    }

    /// Allied non-Neutral units with an Order, other than the card itself.
    private static List<Integer> otherAlliedOrders(EffectContext ctx) {
        return ctx.otherAllyUnits().stream()
                .filter(id -> ctx.state().def(id).faction() != Faction.NEUTRAL
                        && ctx.script(id).flatMap(CardScript::order).isPresent())
                .toList();
    }

    private static void resetWithZeal(EffectContext ctx, int target) {
        ctx.resetOrder(target);
        ctx.give(target, Status.ZEAL);
    }

    /// Units with Patience the controller played this game: their own Patience units that left the
    /// hand and deck for the board, the graveyard or banishment (ADR 0018).
    private static int patienceUnitsPlayed(EffectContext ctx) {
        var state = ctx.state();
        int count = 0;
        for (int id = 0; id < state.instanceCount(); id++) {
            var zone = state.zoneOf(id);
            if (state.owner(id) == ctx.side() && state.def(id).type() == CardType.UNIT && hasPatience(ctx, id)
                    && (zone.isRow() || zone == Zone.GRAVEYARD || zone == Zone.BANISHED)) {
                count++;
            }
        }
        return count;
    }

    /// The highest Patience any of the controller's copies of `student` reached this game. Counters
    /// never shrink, so the current highest is the highest ever reached.
    private static int highestPatience(EffectContext ctx, int student) {
        var state = ctx.state();
        int highest = 0;
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.owner(id) == ctx.side() && state.def(id).id() == student) {
                highest = Math.max(highest, state.counter(id));
            }
        }
        return highest;
    }
}
