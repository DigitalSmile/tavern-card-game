package io.github.digitalsmile.gwent.cards.script.nilfgaard;

import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.script.common.Abilities;
import io.github.digitalsmile.gwent.cards.script.common.Targets;
import io.github.digitalsmile.gwent.rules.script.CardScript;
import io.github.digitalsmile.gwent.rules.script.CardScript.Availability;
import io.github.digitalsmile.gwent.rules.script.EffectContext;
import io.github.digitalsmile.gwent.rules.script.OrderSpec;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.ArrayList;
import java.util.List;

import static io.github.digitalsmile.gwent.cards.script.ScriptedCard.card;

/// Nilfgaard cards of M2 slice 20 (ADR 0032): the Thronebreaker set's unscripted Nilfgaard cards.
public final class NilfgaardThronebreakerCards {

    public static final int ISBEL_OF_HAGGE = 202108;
    public static final int TRAHEAERN_VAR_VDYFFIR = 202111;

    private static final int TRAHEAERN_LOOK = 3;
    /// `Order (Ranged)` while the opponent's hand is not full.
    private static final Availability ISBEL = (state, self) -> Abilities.ON_RANGED.test(state, self)
            && state.zoneSize(GameState.opponent(state.sideOf(self)), Zone.HAND) < state.rules().handLimit();

    private NilfgaardThronebreakerCards() {
    }

    public static List<ScriptedCard> all() {
        return List.of(
                // Order (Ranged): If your opponent's hand is not full, look at the top card from both decks. Keep one
                // and give the other to your opponent.
                card(ISBEL_OF_HAGGE, CardScript.builder()
                        .order(OrderSpec.once(), ISBEL, ctx -> ctx.choose(1))
                        .choice(1, NilfgaardThronebreakerCards::tops, (ctx, kept) -> {
                            ctx.moveToHand(kept, ctx.side());
                            tops(ctx).stream().filter(id -> id != kept).forEach(other -> ctx.moveToHand(other, ctx.enemy()));
                        })),
                // Deploy: Look at the top 3 cards in your opponent's deck and move 1 to their graveyard.
                card(TRAHEAERN_VAR_VDYFFIR, CardScript.builder()
                        .deploy(ctx -> ctx.choose(1))
                        .choice(1, ctx -> Targets.topOfDeck(ctx, ctx.enemy(), TRAHEAERN_LOOK),
                                (ctx, card) -> ctx.moveToGraveyard(card))));
    }

    /// The top card of the controller's deck, then the top card of the opponent's (each if any).
    private static List<Integer> tops(EffectContext ctx) {
        var tops = new ArrayList<>(Targets.topOfDeck(ctx, ctx.side(), 1));
        tops.addAll(Targets.topOfDeck(ctx, ctx.enemy(), 1));
        return tops;
    }
}
