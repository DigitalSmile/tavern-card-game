package io.github.digitalsmile.tavern.cards.script.common;

import io.github.digitalsmile.tavern.rules.query.Board;
import io.github.digitalsmile.tavern.rules.script.EffectContext;
import io.github.digitalsmile.tavern.rules.script.ReactionAbility;
import io.github.digitalsmile.tavern.rules.state.GameView;
import io.github.digitalsmile.tavern.rules.state.Zone;
import io.github.digitalsmile.tavern.rules.status.Status;

import java.util.HashSet;
import java.util.Set;

/// Keyword conditions from the card text ("Crew: …", "Adrenaline 3: …"), checked when the
/// ability runs. Definitions follow the client's keyword glossary (dump 14.4.0).
public final class Conditions {

    /// Card id of Odrin ("Odrin is a one man Crew").
    public static final int ODRIN = 122213;
    /// Card id of Ciri: Nova, excluded from [#noCardOfTenProvisions(EffectContext)].
    public static final int CIRI_NOVA = 201626;
    /// Card id of Golden Nekker, excluded from [#noCardOfTenProvisions(EffectContext)].
    public static final int GOLDEN_NEKKER = 203123;

    private static final String SOLDIER = "Soldier";
    private static final int TEN_PROVISIONS = 10;
    private static final Set<Integer> TEN_PROVISIONS_EXCLUDED = Set.of(CIRI_NOVA, GOLDEN_NEKKER);

    private Conditions() {
    }

    /// `Crew`: this unit is between two Soldiers, or next to Odrin, who counts as a whole crew.
    public static boolean crew(EffectContext ctx) {
        var neighbours = Board.adjacent(ctx.state(), ctx.self());
        if (neighbours.stream().anyMatch(id -> ctx.state().def(id).id() == ODRIN)) {
            return true;
        }
        return neighbours.size() == 2
                && neighbours.stream().allMatch(id -> ctx.state().hasCategory(id, SOLDIER));
    }

    /// `Adrenaline n`: the controller has `n` or fewer cards in hand.
    public static boolean adrenaline(EffectContext ctx, int n) {
        return ctx.state().zoneSize(ctx.side(), Zone.HAND) <= n;
    }

    /// `Bonded`: the controller has another copy of this card on the board.
    public static boolean bonded(EffectContext ctx) {
        int cardId = ctx.state().def(ctx.self()).id();
        return Board.cards(ctx.state(), ctx.side()).stream()
                .anyMatch(id -> id != ctx.self() && ctx.state().def(id).id() == cardId);
    }

    /// `Initiative`: the controller has not used an Order or their leader ability this turn.
    public static boolean initiative(EffectContext ctx) {
        return !ctx.state().orderUsed();
    }

    /// Whether the controller has a card of `category` in hand.
    public static boolean inHand(EffectContext ctx, String category) {
        return ctx.hand().stream().anyMatch(id -> ctx.state().hasCategory(id, category));
    }

    /// Whether the controller has a card with id `cardId` in hand.
    public static boolean cardInHand(EffectContext ctx, int cardId) {
        return ctx.hand().stream().anyMatch(id -> ctx.state().def(id).id() == cardId);
    }

    /// Whether the controller has a card with id `cardId` on the board.
    public static boolean controls(EffectContext ctx, int cardId) {
        return ctx.allyUnits().stream().anyMatch(id -> ctx.state().def(id).id() == cardId);
    }

    /// "When you lose a round": the controller scored less than the opponent in the round before the
    /// current one (a tie is no loss).
    public static boolean lostLastRound(EffectContext ctx) {
        var state = ctx.state();
        int last = state.round() - 1;
        return last >= 1 && state.roundScore(last, ctx.side()) < state.roundScore(last, ctx.enemy());
    }

    /// "When you lose a round", checked at the end of the round (scores recorded, board not cleared
    /// yet): the controller scored less than the opponent in the current round (a tie is no loss).
    public static boolean lostThisRound(EffectContext ctx) {
        var state = ctx.state();
        return state.roundScore(state.round(), ctx.side()) < state.roundScore(state.round(), ctx.enemy());
    }

    /// "After you win a round": the controller won the round before the current one (a tie is a win
    /// when the ruleset gives both players the round).
    public static boolean wonLastRound(EffectContext ctx) {
        var state = ctx.state();
        int last = state.round() - 1;
        if (last < 1) {
            return false;
        }
        int own = state.roundScore(last, ctx.side());
        int theirs = state.roundScore(last, ctx.enemy());
        return own > theirs || (own == theirs && state.rules().tieGivesBothRoundWin());
    }

    /// "If your starting deck does not have cards with a provision cost of 10 or more. Ciri: Nova and
    /// Golden Nekker are excluded from this condition."
    public static boolean noCardOfTenProvisions(EffectContext ctx) {
        return ctx.startingDeck(ctx.side()).stream().map(id -> ctx.state().def(id))
                .noneMatch(def -> def.provision() >= TEN_PROVISIONS && !TEN_PROVISIONS_EXCLUDED.contains(def.id()));
    }

    /// `Barricade`: this unit has armor.
    public static boolean barricade(EffectContext ctx) {
        return ctx.state().armor(ctx.self()) > 0;
    }

    /// `Conspiracy`: the target has Spying.
    public static boolean conspiracy(GameView state, int target) {
        return state.hasStatus(target, Status.SPYING);
    }

    /// `Devotion`: the controller's starting deck has no Neutral and no Off-faction cards: every one is of
    /// the Home faction, its leader ability's (game-flow 3.2, ADR 0180).
    public static boolean devotion(EffectContext ctx) {
        var state = ctx.state();
        var home = state.leader(ctx.side()).faction();
        for (int id = 0; id < state.instanceCount(); id++) {
            if (state.fromStartingDeck(id) && state.owner(id) == ctx.side() && state.def(id).faction() != home) {
                return false;
            }
        }
        return true;
    }

    /// "If your starting deck has no duplicates": no two of the controller's starting deck cards share
    /// a card id (by their definitions, like [Abilities#lineage(EffectContext)]).
    public static boolean noDuplicates(EffectContext ctx) {
        var seen = new HashSet<Integer>();
        return ctx.startingDeck(ctx.side()).stream().allMatch(id -> seen.add(ctx.state().def(id).id()));
    }

    /// `Assimilate n` as a reaction: boost self by `n` whenever the controller plays a card that is
    /// not from their starting deck. [Abilities#assimilate] registers it for units and specials.
    public static ReactionAbility assimilate(int n) {
        return (ctx, player, subject, _) -> {
            if (player == ctx.side() && !ctx.state().fromStartingDeck(subject)) {
                ctx.boost(ctx.self(), n);
            }
        };
    }
}
