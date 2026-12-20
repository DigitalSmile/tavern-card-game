package io.github.digitalsmile.tavern.cards.script.nilfgaard;

import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.script.common.Abilities;
import io.github.digitalsmile.tavern.cards.script.common.Leaders;
import io.github.digitalsmile.tavern.cards.script.common.Targets;
import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.CardScript;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.OrderSpec;
import io.github.digitalsmile.tavern.rules.script.Reaction;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.Arrays;
import java.util.List;

import static io.github.digitalsmile.tavern.cards.script.ScriptedCard.card;
import static io.github.digitalsmile.tavern.cards.script.nilfgaard.NilfgaardCursedToadCards.BUHURT;

/// Nilfgaard cards around the leader ability (ADR 0020): six leader abilities with Morvran Voorhis, and the
/// units that reset, copy or follow the leader ability.
public final class NilfgaardLeaderCards {

    public static final int TACTICAL_DECISION = 200164;
    public static final int MORVRAN_VOORHIS = 202707;
    public static final int TOUSSAINTOIS_HOSPITALITY = 201580;
    public static final int ENSLAVE = 202118;
    public static final int DOUBLE_CROSS = 202186;
    public static final int IMPOSTER = 202573;
    public static final int DAMIEN_DE_LA_TOUR = 202236;
    public static final int ANNA_HENRIETTA = 202880;
    public static final int AFFAN_HILLERGRAND = 202445;
    public static final int DUCAL_GUARD = 202244;
    public static final int IMPRISONMENT = 200162;

    private static final String SOLDIER = "Soldier";
    private static final String TACTIC = "Tactic";
    private static final String ARISTOCRAT = "Aristocrat";
    private static final int MORVRAN_DRAWS = 3;
    private static final int ENSLAVE_POWER = 3;
    private static final int TACTICS_PER_POWER = 4;
    private static final int IMPOSTER_STATUSES = 4;
    private static final int AFFAN_FLANKING = 4;
    private static final int MORVRAN_RETURN = 2;
    /// Imposter's memo: the copy's id above the boost.
    private static final int BOOST_BITS = 8;
    private static final int BOOST_MASK = (1 << BOOST_BITS) - 1;

    private NilfgaardLeaderCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order: Spawn and play Morvran Voorhis.
                card(TACTICAL_DECISION, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(MORVRAN_VOORHIS))),
                // Doomed. Deploy: Draw up to 3 cards, then move the same number of cards back to the top of your
                // deck. (As many as the deck and the hand allow.)
                card(MORVRAN_VOORHIS, CardScript.builder()
                        .statuses(Status.DOOMED)
                        .deploy(ctx -> {
                            int room = ctx.state().rules().handLimit() - ctx.hand().size();
                            int draws = Math.min(MORVRAN_DRAWS, Math.min(ctx.deck().size(), room));
                            for (int i = 0; i < draws; i++) {
                                ctx.draw(ctx.side());
                            }
                            if (draws > 0) {
                                ctx.then(MORVRAN_RETURN, draws);
                            }
                        })
                        .step(MORVRAN_RETURN, ctx -> ctx.chooseUpTo(1, ctx.memo()))
                        .choice(1, EffectContext::hand, (ctx, card) -> ctx.putOnTop(card))),
                // Order: Spawn and play Buhurt. Whenever you boost one or more enemy units during your turn,
                // boost a random allied unit by 1. (Once per boosted enemy unit, ADR 0020.)
                card(TOUSSAINTOIS_HOSPITALITY, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.createAndPlay(BUHURT))
                        .wheneverIn(Zone.COMMAND, Reaction.BOOSTED, (ctx, player, _, _) -> {
                            if (player == ctx.enemy() && ctx.state().activePlayer() == ctx.side()) {
                                ctx.random(ctx.allyUnits()).ifPresent(id -> ctx.boost(id, 1));
                            }
                        })),
                // Order: Seize an enemy unit with 3 power or less. This value is raised by 1 for every 4 Tactic
                // cards in your starting deck.
                card(ENSLAVE, CardScript.builder()
                        .orderTarget(OrderSpec.once(), ctx -> {
                            int limit = ENSLAVE_POWER + Leaders.startingDeckCards(ctx, TACTIC) / TACTICS_PER_POWER;
                            return ctx.enemyUnits().stream().filter(id -> ctx.state().power(id) <= limit).toList();
                        }, (ctx, target) -> ctx.seize(target))),
                // Order: Create and play a card from your opponent's hand.
                card(DOUBLE_CROSS, CardScript.builder()
                        .order(OrderSpec.once(), ctx -> ctx.create(1))
                        .creation(1, (ctx, _) -> Arrays.stream(ctx.state().cards(ctx.enemy(), Zone.HAND)).boxed()
                                        .map(id -> ctx.state().def(id)).toList(),
                                EffectContext::createAndPlay)),
                // Order: Lock an enemy unit, then Spawn its base copy on the opposite row and boost it by the number
                // of enemy units with a status on the Locked unit's row. Whenever you play an Aristocrat on your
                // side of the battlefield, if there are at least 4 different statuses on your opponent's side of
                // the battlefield, boost it by 1.
                card(IMPOSTER, CardScript.builder()
                        .orderTarget(OrderSpec.once(), Targets::enemyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.then(2, target);
                        })
                        .step(2, ctx -> {
                            int locked = ctx.memo();
                            var state = ctx.state();
                            if (!state.zoneOf(locked).isRow()) {
                                return;
                            }
                            var row = state.zoneOf(locked).row().orElseThrow();
                            int withStatus = (int) Board.row(state, state.sideOf(locked), row).stream()
                                    .filter(id -> hasStatus(state, id)).count();
                            int copy = Leaders.nextInstance(ctx);
                            ctx.spawn(state.def(locked).id(), ctx.side(), row);
                            ctx.then(3, copy << BOOST_BITS | withStatus);
                        })
                        .step(3, ctx -> Leaders.boostSpawned(ctx, ctx.memo() >>> BOOST_BITS, ctx.memo() & BOOST_MASK))
                        .wheneverIn(Zone.COMMAND, Reaction.UNIT_PLAYED, (ctx, player, unit, _) -> {
                            var state = ctx.state();
                            if (player == ctx.side() && state.sideOf(unit) == ctx.side()
                                    && state.hasCategory(unit, ARISTOCRAT)
                                    && distinctStatuses(state, ctx.enemy()) >= IMPOSTER_STATUSES) {
                                ctx.boost(unit, 1);
                            }
                        })),
                // Order (Melee): Reset your leader ability.
                card(DAMIEN_DE_LA_TOUR, CardScript.builder()
                        .order(OrderSpec.once(), Abilities.ON_MELEE, ctx -> ctx.resetOrder(ctx.leader()))),
                // Deploy (Ranged): Replace your leader ability with a base copy of your opponent's leader ability.
                card(ANNA_HENRIETTA, CardScript.builder()
                        .deploy(Abilities.on(Row.RANGED, ctx -> ctx.transform(ctx.leader(),
                                ctx.state().def(ctx.state().leaderInstance(ctx.enemy())).id())))),
                // Once all leader Charges are used up, Summon self from your deck to a random allied row. If you
                // control at least 4 units with Flanking, play self instead and gain Zeal. Order: Boost all allied
                // Soldiers with Armor by 1.
                card(AFFAN_HILLERGRAND, CardScript.builder()
                        .wheneverIn(Zone.DECK, Reaction.ORDER_USED, Leaders.onChargesUsedUp(ctx -> {
                            if (flankingUnits(ctx) >= AFFAN_FLANKING) {
                                ctx.playFromDeck(ctx.self());
                                ctx.give(ctx.self(), Status.ZEAL);
                            } else {
                                var row = Row.values()[ctx.random(List.of(0, 1)).orElseThrow()];
                                ctx.summon(ctx.self(), row);
                            }
                        }))
                        .order(OrderSpec.once(), ctx -> ctx.allyUnits().stream()
                                .filter(id -> ctx.state().hasCategory(id, SOLDIER) && ctx.state().armor(id) > 0)
                                .forEach(id -> ctx.boost(id, 1)))),
                // Flanking. At the end of your turn, boost self by 1 if you used your leader ability this turn.
                card(DUCAL_GUARD, CardScript.builder()
                        .flanking()
                        .turnEnd(ctx -> {
                            if (ctx.state().leaderUsedThisTurn(ctx.side())) {
                                ctx.boost(ctx.self(), 1);
                            }
                        })),
                // Order: Lock an enemy unit and damage it by 3. Charges: 2
                card(IMPRISONMENT, CardScript.builder()
                        .orderTarget(OrderSpec.charges(2), Targets::enemyUnit, (ctx, target) -> {
                            ctx.give(target, Status.LOCK);
                            ctx.damage(target, 3);
                        })));
    }

    /// Statuses count Vitality and Bleeding too ("a unit with a status").
    private static boolean hasStatus(GameView state, int id) {
        return state.statuses(id) != 0 || state.vitality(id) != 0;
    }

    /// Different statuses among `side`'s units, Vitality and Bleeding included.
    private static int distinctStatuses(GameView state, int side) {
        int mask = 0;
        boolean vitality = false;
        boolean bleeding = false;
        for (int id : Board.units(state, side)) {
            mask |= state.statuses(id);
            vitality |= state.vitality(id) > 0;
            bleeding |= state.vitality(id) < 0;
        }
        return Integer.bitCount(mask) + (vitality ? 1 : 0) + (bleeding ? 1 : 0);
    }

    /// Allied units with Flanking, by their scripts (the keyword also marks cards that only
    /// mention Flanking).
    private static int flankingUnits(EffectContext ctx) {
        return (int) ctx.allyUnits().stream()
                .filter(id -> ctx.script(id).map(CardScript::flanking).orElse(false)).count();
    }
}
