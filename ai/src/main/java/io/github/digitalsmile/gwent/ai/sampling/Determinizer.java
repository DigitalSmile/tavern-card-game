package io.github.digitalsmile.gwent.ai.sampling;

import io.github.digitalsmile.gwent.ai.belief.Dealer;
import io.github.digitalsmile.gwent.rules.random.Pcg32;
import io.github.digitalsmile.gwent.rules.state.GameState;
import io.github.digitalsmile.gwent.rules.state.Zone;

import java.util.Arrays;

import static io.github.digitalsmile.gwent.rules.state.GameState.opponent;

/// Hides what a player cannot know before an AI searches a state (plan section 7: hidden
/// information is sampled, not read).
///
/// The sample is a copy of the real state in which
/// - the player's own deck is in a random order (the contents are their own deck list);
/// - the opponent's hand and deck are pooled and dealt again at random, keeping both sizes, so
///   the AI knows which cards the opponent has left but not which of them are in hand;
/// - the match PRNG is replaced, so random effects don't foresee the real outcome.
///
/// Board, graveyards, banished cards and the command zone are public and stay as they are. The
/// sample depends only on what the player may know and on `rng`: two states that differ only in
/// hidden order or in which of the opponent's cards are in hand give the same sample.
///
/// With a [Dealer] from a Character's belief (ADR 0104) the opponent's hidden cards are not the real
/// ones at all: each takes a card the dealer deals, at that card's own power and armor, and their
/// deck is put in a random order.
public final class Determinizer {

    private Determinizer() {
    }

    /// A sampled copy of `state` as `player` may see it; `rng` drives the sampling.
    public static GameState sample(GameState state, int player, Pcg32 rng) {
        return sample(state, player, rng, Dealer.EXACT);
    }

    /// A sampled copy of `state` as `player` may see it, the opponent's hidden cards dealt by `dealer`.
    public static GameState sample(GameState state, int player, Pcg32 rng, Dealer dealer) {
        if (!dealer.exact()) {
            return believed(state, player, rng, dealer);
        }
        var copy = state.copy();
        permute(copy, player, Zone.DECK, rng);
        int opp = opponent(player);
        int handSize = copy.zoneSize(opp, Zone.HAND);
        for (int id : copy.cards(opp, Zone.HAND)) {
            copy.moveCard(id, opp, Zone.DECK);
        }
        permute(copy, opp, Zone.DECK, rng);
        for (int i = 0; i < handSize; i++) {
            copy.moveCard(copy.cardAt(opp, Zone.DECK, copy.zoneSize(opp, Zone.DECK) - 1), opp, Zone.HAND);
        }
        copy.setRng(Pcg32.seeded(rng.nextLong()));
        return copy;
    }

    private static GameState believed(GameState state, int player, Pcg32 rng, Dealer dealer) {
        var copy = state.copy();
        permute(copy, player, Zone.DECK, rng);
        int opp = opponent(player);
        int[] hand = copy.cards(opp, Zone.HAND);
        int[] deck = copy.cards(opp, Zone.DECK);
        int[] hidden = new int[hand.length + deck.length];
        System.arraycopy(hand, 0, hidden, 0, hand.length);
        System.arraycopy(deck, 0, hidden, hand.length, deck.length);
        Arrays.sort(hidden);
        var dealt = dealer.deal(hidden.length, rng);
        for (int i = 0; i < hidden.length; i++) {
            var def = dealt.get(i);
            if (copy.def(hidden[i]) != def) {
                copy.setDef(hidden[i], def);
                copy.setPower(hidden[i], def.power());
                copy.setArmor(hidden[i], def.armor());
            }
        }
        permute(copy, opp, Zone.DECK, rng);
        copy.setRng(Pcg32.seeded(rng.nextLong()));
        return copy;
    }

    /// Puts one zone in a random order with `rng`; the zone keeps its instances. The zone is
    /// sorted by instance id first, so the result doesn't depend on the real (hidden) order.
    static void permute(GameState state, int side, Zone zone, Pcg32 rng) {
        int[] order = state.cards(side, zone);
        Arrays.sort(order);
        rng.shuffle(order, 0, order.length);
        for (int i = 0; i < order.length; i++) {
            state.moveCard(order[i], side, zone, i);
        }
    }
}
