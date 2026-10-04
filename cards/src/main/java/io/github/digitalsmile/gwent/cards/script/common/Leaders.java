package io.github.digitalsmile.gwent.cards.script.common;

import io.github.digitalsmile.gwent.rules.card.CardType;
import io.github.digitalsmile.gwent.rules.script.Ability;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.ReactionAbility;

/// Leader ability text as reusable pieces (M2 slice 10, ADR 0020): "once all leader Charges are
/// used up", "the base version of your leader ability", starting deck counts.
public final class Leaders {

    private Leaders() {
    }

    /// "Once all leader Charges are used up, …" as an `ORDER_USED` reaction: runs `ability` when the
    /// controller's leader ability spends its last charge. A Cooldown leader ability has unlimited
    /// uses and never runs out.
    public static ReactionAbility onChargesUsedUp(Ability ability) {
        return (ctx, player, card, _) -> {
            if (player == ctx.side() && card == ctx.leader() && ctx.state().charges(card) == 0) {
                ability.run(ctx);
            }
        };
    }

    /// The charges of the base version of the controller's leader ability (its script's Order,
    /// `OrderSpec.charges()`); `-1` for a Cooldown leader ability, `0` without one.
    public static int baseCharges(EffectContext ctx) {
        return ctx.script(ctx.leader()).flatMap(CardScript::order).map(order -> order.spec().charges()).orElse(0);
    }

    /// Units in the controller's starting deck ("if your starting deck has at least 25 units").
    public static int startingDeckUnits(EffectContext ctx) {
        return (int) ctx.startingDeck(ctx.side()).stream()
                .filter(id -> ctx.state().def(id).type() == CardType.UNIT).count();
    }

    /// Cards of `category` in the controller's starting deck ("for every 4 Tactic cards in your
    /// starting deck"), by their definitions.
    public static int startingDeckCards(EffectContext ctx, String category) {
        return (int) ctx.startingDeck(ctx.side()).stream()
                .filter(id -> ctx.state().def(id).categories().contains(category)).count();
    }

    /// The id the next card spawned or created in the match gets: a script that Spawns a card and
    /// then boosts it passes this to a continuation, which finds the new card there.
    public static int nextInstance(EffectContext ctx) {
        return ctx.state().instanceCount();
    }

    /// The continuation's half of [#nextInstance]: boosts the card at `copy` by `amount` if it was
    /// spawned (the Spawn fizzles on a full row).
    public static void boostSpawned(EffectContext ctx, int copy, int amount) {
        if (copy < ctx.state().instanceCount() && ctx.state().zoneOf(copy).isRow()) {
            ctx.boost(copy, amount);
        }
    }
}
