package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Conditions;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.query.Board;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.Row;
import io.github.digitalsmile.gwent.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.leader;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.special;
import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.unit;
import static io.github.digitalsmile.gwent.rules.card.CardColor.BRONZE;
import static io.github.digitalsmile.gwent.rules.card.CardColor.GOLD;
import static io.github.digitalsmile.gwent.rules.card.Faction.NILFGAARD;

/// Nilfgaard cards of M2 batch 7: what the Nilfgaard starter deck still needed (a two-step leader,
/// game-start spawns, Flanking, triggered turn ends, the top of the deck), plus the reveal cards,
/// Alchemist and Coup de Grâce (Echo). Each entry quotes the card text it implements.
public final class NilfgaardStarterCards {

    public static final int IMPERIAL_FORMATION = 200163;
    public static final int DAERLAN_SOLDIER = 162301;
    public static final int VICOVARO_NOVICE = 122403;
    public static final int SLAVE_HUNTER = 201609;
    public static final int ALBA_PIKEMAN = 162311;
    public static final int OINTMENT = 201619;
    public static final int VRYGHEFF = 201664;
    public static final int ALBRICH = 162201;
    public static final int SHILARD_FITZ_OESTERLEN = 200071;
    public static final int JOACHIM_DE_WETT = 162211;
    public static final int ALCHEMIST = 162316;
    public static final int KINGSLAYER = 200124;
    public static final int IMPERIAL_GOLEM = 132407;
    public static final int XARTHISIUS = 162108;
    public static final int COUP_DE_GRACE = 202659;

    private static final String SOLDIER = "Soldier";

    private NilfgaardStarterCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Boost 2 allied units by 1 and swap their positions, then give 1 Armor to each targeted
                // Soldier. Charges: 4
                leader(IMPERIAL_FORMATION, "Imperial Formation", NILFGAARD, 16, CardScript.builder()
                        .order(OrderSpec.charges(4), ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, first) -> {
                            if (ctx.allyUnits().stream().anyMatch(id -> id != first)) {
                                ctx.choose(2, first);
                            } else {
                                formation(ctx, List.of(first));
                            }
                        })
                        .choice(2, ctx -> ctx.allyUnits().stream().filter(id -> id != ctx.memo()).toList(),
                                (ctx, second) -> formation(ctx, List.of(ctx.memo(), second)))),
                // Deploy: If you control a Soldier, Summon all copies of self from your deck to this row. At the start
                // of the game, Spawn a copy of self in your deck.
                unit(DAERLAN_SOLDIER, "Daerlan Soldier", NILFGAARD, BRONZE, 2, 0, 4, CardScript.builder()
                        .gameStart(ctx -> ctx.createInDeck(DAERLAN_SOLDIER))
                        .deploy(ctx -> {
                            if (ctx.otherAllyUnits().stream().anyMatch(id -> Targets.category(SOLDIER).test(ctx.state(), id))) {
                                var row = ctx.row().orElseThrow();
                                Targets.deck(ctx, (s, id) -> s.def(id).id() == DAERLAN_SOLDIER).forEach(id -> ctx.summon(id, row));
                            }
                        })),
                // Deploy (Ranged): Draw a card, then move a card from your hand to the top of your deck.
                unit(VICOVARO_NOVICE, "Vicovaro Novice", NILFGAARD, BRONZE, 5, 0, 4, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> {
                            ctx.draw(ctx.side());
                            ctx.choose(1);
                        }))
                        .choice(1, EffectContext::hand, (ctx, target) -> ctx.putOnTop(target))),
                // Deploy: Damage an enemy unit by 1. Increase the damage by 1 for each adjacent Soldier. If the target
                // is left at 1 power, Spawn a 1-power Locked copy of it to the right of self.
                unit(SLAVE_HUNTER, "Slave Hunter", NILFGAARD, BRONZE, 4, 0, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            long soldiers = ctx.adjacent().stream()
                                    .filter(id -> Targets.category(SOLDIER).test(ctx.state(), id)).count();
                            ctx.damage(target, 1 + (int) soldiers);
                            ctx.then(1, target);
                        })
                        .step(1, ctx -> {
                            var state = ctx.state();
                            int target = ctx.memo();
                            if (state.zoneOf(target).isRow() && state.power(target) == 1 && Board.isOnBoard(state, ctx.self())) {
                                ctx.spawnAt(state.def(target).id(), state.sideOf(ctx.self()),
                                        state.zoneOf(ctx.self()).row().orElseThrow(), state.indexOf(ctx.self()) + 1, 1,
                                        Status.LOCK);
                            }
                        })),
                // Flanking. Order: Give an enemy unit Bleeding (1). Charges: 0. At the end of your turn, gain 1 Charge.
                // If this unit has at least 3 Charges, gain 1 Armor instead.
                unit(ALBA_PIKEMAN, "Alba Pikeman", NILFGAARD, BRONZE, 4, 0, 5, CardScript.builder()
                        .flanking()
                        .order(OrderSpec.charges(0), ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 1))
                        .turnEnd(ctx -> {
                            if (ctx.state().charges(ctx.self()) >= 3) {
                                ctx.gainArmor(ctx.self(), 1);
                            } else {
                                ctx.gainCharges(ctx.self(), 1);
                            }
                        })),
                // Boost an allied unit by 5. If it was a bronze Soldier, trigger its end of turn ability.
                special(OINTMENT, "Ointment", NILFGAARD, BRONZE, 4, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::alliedUnit, (ctx, target) -> {
                            ctx.boost(target, 5);
                            if (bronzeSoldier(ctx, target)) {
                                ctx.triggerTurnEnd(target);
                            }
                        })),
                // Zeal. Order: Trigger the end of turn abilities of 2 allied bronze Soldiers.
                unit(VRYGHEFF, "Vrygheff", NILFGAARD, GOLD, 7, 0, 6, CardScript.builder()
                        .statuses(Status.ZEAL)
                        .order(OrderSpec.once(), ctx -> ctx.chooseUpTo(1, 2))
                        .choice(1, ctx -> Targets.alliedUnit(ctx).stream().filter(id -> bronzeSoldier(ctx, id)).toList(),
                                (ctx, target) -> ctx.triggerTurnEnd(target))),
                // When moved to the top of your deck, boost a random allied unit by 2 and boost self by 2.
                unit(ALBRICH, "Albrich", NILFGAARD, GOLD, 3, 0, 7, CardScript.builder()
                        .topOfDeck(ctx -> {
                            ctx.random(ctx.allyUnits()).ifPresent(id -> ctx.boost(id, 2));
                            ctx.boost(ctx.self(), 2);
                        })),
                // Deploy: Set the power of the highest-power unit in your opponent's hand to 1.
                unit(SHILARD_FITZ_OESTERLEN, "Shilard Fitz-Oesterlen", NILFGAARD, GOLD, 5, 0, 9, CardScript.builder()
                        .deploy(ctx -> Board.highestPower(ctx.state(), Board.handUnits(ctx.state(), ctx.enemy())).stream()
                                .findFirst().ifPresent(id -> ctx.setPower(id, 1)))),
                // Disloyal. Deploy: Play the top non-Disloyal unit from your deck and boost it by 8.
                unit(JOACHIM_DE_WETT, "Joachim de Wett", NILFGAARD, GOLD, 3, 0, 11, CardScript.builder()
                        .disloyal()
                        .deploy(ctx -> Targets.topOfDeck(ctx, ctx.side(),
                                        (s, id) -> Targets.unit(s, id) && !Targets.keyword("disloyal").test(s, id))
                                .ifPresent(id -> {
                                    ctx.playFromDeck(id);
                                    ctx.boost(id, 8);
                                }))),
                // Deploy (Ranged): Swap the power of 2 allied units.
                unit(ALCHEMIST, "Alchemist", NILFGAARD, BRONZE, 5, 0, 4, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.choose(1)))
                        .choice(1, Targets::alliedUnit, (ctx, first) -> ctx.choose(2, first))
                        .choice(2, ctx -> Targets.alliedUnit(ctx).stream().filter(id -> id != ctx.memo()).toList(),
                                (ctx, second) -> {
                                    int first = ctx.memo();
                                    int firstPower = ctx.state().power(first);
                                    ctx.setPower(first, ctx.state().power(second));
                                    ctx.setPower(second, firstPower);
                                })),
                // Deploy: Reveal the top card from your opponent's deck and Banish it.
                unit(KINGSLAYER, "Kingslayer", NILFGAARD, BRONZE, 3, 0, 6, CardScript.builder()
                        .deploy(ctx -> Targets.topOfDeck(ctx, ctx.enemy(), 1).forEach(id -> {
                            ctx.reveal(id);
                            ctx.banish(id);
                        }))),
                // Deploy: Reveal the top unit from your opponent's deck and damage self by its power, then shuffle it
                // back.
                unit(IMPERIAL_GOLEM, "Imperial Golem", NILFGAARD, GOLD, 13, 0, 6, CardScript.builder()
                        .deploy(ctx -> Targets.topOfDeck(ctx, ctx.enemy(), Targets::unit).ifPresent(id -> {
                            ctx.reveal(id);
                            ctx.damage(ctx.self(), ctx.state().power(id));
                        }))),
                // Deploy: Reveal a random card in your deck. If it's a unit, boost self by its power and shuffle it
                // back. If it's an artifact or a special card, play it.
                unit(XARTHISIUS, "Xarthisius", NILFGAARD, GOLD, 5, 0, 9, CardScript.builder()
                        .deploy(ctx -> ctx.random(ctx.deck()).ifPresent(id -> {
                            ctx.reveal(id);
                            if (ctx.state().def(id).type() == CardType.UNIT) {
                                ctx.boost(ctx.self(), ctx.state().power(id));
                            } else {
                                ctx.playFromDeck(id);
                            }
                        }))),
                // Echo. Damage an enemy unit by 3. Deathblow: Spawn and play a base copy of it. Conspiracy: Always
                // trigger the Deathblow ability.
                special(COUP_DE_GRACE, "Coup de Grâce", NILFGAARD, GOLD, 9, Abilities.echo(CardScript.builder())
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> {
                            boolean conspiracy = Conditions.conspiracy(ctx.state(), target);
                            ctx.damage(target, 3);
                            if (conspiracy) {
                                ctx.then(1, target);
                            }
                        })
                        .step(1, ctx -> {
                            if (Board.isOnBoard(ctx.state(), ctx.memo())) {
                                ctx.createAndPlay(ctx.state().def(ctx.memo()).id());
                            }
                        })
                        .deathblow((ctx, kill) -> ctx.createAndPlay(ctx.state().def(kill.victim()).id()))));
    }

    /// Imperial Formation on its targets: boost each by 1, swap two of them, then 1 armor per Soldier.
    private static void formation(EffectContext ctx, List<Integer> targets) {
        targets.forEach(id -> ctx.boost(id, 1));
        if (targets.size() == 2) {
            ctx.swap(targets.get(0), targets.get(1));
        }
        targets.stream().filter(id -> Targets.category(SOLDIER).test(ctx.state(), id)).forEach(id -> ctx.gainArmor(id, 1));
    }

    private static boolean bronzeSoldier(EffectContext ctx, int id) {
        return Targets.bronze(ctx.state(), id) && Targets.category(SOLDIER).test(ctx.state(), id);
    }
}
