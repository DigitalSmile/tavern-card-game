package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Scenarios;
import io.github.digitalsmile.tavern.cards.script.common.Statuses;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCrimsonCurseCards.FANGS_OF_THE_EMPIRE;

/// The Nilfgaard cards of the Merchants of Ofir set: the van Moorlehem family and their household, the
/// Masquerade Ball Scenario and Collar, the Nilfgaard stratagem. Each entry quotes the card text it
/// implements.
public final class NilfgaardMerchantsOfOfirCards {

    public static final int VINCENT_VAN_MOORLEHEM = 202543;
    public static final int VAN_MOORLEHEM_HUNTER = 202547;
    public static final int THIRSTY_DAME = 202551;
    public static final int COLLAR = 202542;
    public static final int VAN_MOORLEHEMS_CUPBEARER = 202546;
    public static final int PHILIPPE_VAN_MOORLEHEM = 202545;
    public static final int HUNTING_PACK = 202549;
    public static final int MASQUERADE_BALL = 202544;
    public static final int VAN_MOORLEHEM_SERVANT = 202550;

    private NilfgaardMerchantsOfOfirCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Deploy: Destroy an enemy unit with a status.
                card(VINCENT_VAN_MOORLEHEM, CardScript.builder()
                        .deployTarget(Targets.where(Targets::enemyUnit, Statuses::any),
                                (ctx, target) -> ctx.destroy(target))),
                // Deploy (Melee): Give an enemy unit Bleeding (2). Deploy (Ranged): Lock a unit.
                card(VAN_MOORLEHEM_HUNTER, CardScript.builder()
                        .deploy(ctx -> ctx.choose(ctx.row().orElse(Row.MELEE) == Row.MELEE ? 1 : 2))
                        .choice(1, Targets::enemyUnit, (ctx, target) -> ctx.giveBleeding(target, 2))
                        .choice(2, Targets::anyUnit, (ctx, target) -> ctx.give(target, Status.LOCK))),
                // Whenever an enemy unit receives a status, boost self by 1.
                card(THIRSTY_DAME, CardScript.builder()
                        .whenever(Reaction.STATUS_GAINED, (ctx, player, _, _) -> {
                            if (player == ctx.enemy()) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Order: Lock an enemy unit and damage it by 3.
                card(COLLAR, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.damage(target, 3);
                        })),
                // Assimilate. Deploy (Melee): Poison a unit. Deploy (Ranged): Purify a unit.
                card(VAN_MOORLEHEMS_CUPBEARER, Abilities.assimilate(1, CardScript.builder()
                                .deploy(ctx -> ctx.choose(ctx.row().orElseThrow() == Row.MELEE ? 1 : 2))
                                .choice(1, Targets::anyUnit, (ctx, target) -> ctx.poison(target))
                                .choice(2, Targets::anyUnit, (ctx, target) -> ctx.purify(target)))),
                // Deploy: If you control a Vampire, gain Zeal. Order: Give an enemy unit Doomed. If it already
                // has a status, Lock it instead. If it already has more than 1 status, Poison it instead. Cooldown: 1.
                card(PHILIPPE_VAN_MOORLEHEM, CardScript.builder()
                        .deploy(ctx -> {
                            if (ctx.otherAllyUnits().stream()
                                    .anyMatch(id -> ctx.state().hasCategory(id, "Vampire"))) {
                                ctx.give(ctx.self(), Status.ZEAL);
                            }
                        })
                        .orderTarget(OrderSpec.cooldown(1), Targets::enemyUnit, (ctx, target) -> {
                            int statuses = Statuses.count(ctx.state(), target);
                            ctx.give(target, statuses == 0 ? Status.DOOMED : statuses == 1 ? Status.LOCK : Status.POISON);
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
                // Doomed. Scenario: Progress whenever you play an Aristocrat on your side of the battlefield.
                // Prologue: Spawn a Thirsty Dame on this row. Chapter 1: Spawn and play Fangs of the Empire.
                // Chapter 2: Spawn and play Fangs of the Empire.
                card(MASQUERADE_BALL, Scenarios.scenario(
                                (ctx, unit) -> ctx.state().sideOf(unit) == ctx.side()
                                        && ctx.state().hasCategory(unit, "Aristocrat"),
                                ctx -> ctx.spawn(THIRSTY_DAME, ctx.side(), ctx.row().orElseThrow()),
                                ctx -> ctx.createAndPlay(FANGS_OF_THE_EMPIRE),
                                ctx -> ctx.createAndPlay(FANGS_OF_THE_EMPIRE))
                        .statuses(Status.DOOMED)),
                // Deploy: Copy all statuses (excluding Infused) from an enemy unit to another enemy unit. Boost
                // self by the number of status copied that way.
                card(VAN_MOORLEHEM_SERVANT, CardScript.builder()
                        .deployTarget(Targets::enemyUnit, (ctx, from) -> ctx.choose(2, from))
                        .choice(2, ctx -> ctx.enemyUnits().stream().filter(id -> id != ctx.memo()).toList(), (ctx, to) -> {
                            int copied = 0;
                            for (var status : Status.values()) {
                                if (ctx.state().hasStatus(ctx.memo(), status)) {
                                    ctx.give(to, status);
                                    copied++;
                                }
                            }
                            ctx.boost(ctx.self(), copied);
                        })));
    }
}
