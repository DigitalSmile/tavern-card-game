package io.github.digitalsmile.tavern.ai.sampling;

import io.github.digitalsmile.tavern.ai.belief.Dealer;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// Hides what a player cannot know before an AI searches a state (plan section 7: hidden
/// information is sampled, not read).
///
/// The sample is a copy of the real state in which
/// - the player's own deck is in a random order (the contents are their own deck list);
/// - the opponent's hand and deck are pooled and dealt again at random, keeping both sizes, so
///   the AI knows which cards the opponent has left but not which of them are in hand;
/// - the match PRNG is replaced, so random effects don't foresee the real outcome.
///
/// Board, graveyards, banished cards and the command zone are public and stay as they are, except the
/// opponent's face-down cards (`Ambush`, ADR 0111): they trade identities at random with the
/// opponent's hidden Ambush cards, so the AI knows a trap lies there but not which. The sample depends
/// only on what the player may know and on `rng`: two states that differ only in hidden order or in
/// which of the opponent's cards are in hand give the same sample.
///
/// With a [Dealer] from a Character's belief (ADR 0104) the opponent's hidden cards are not the real
/// ones at all: each takes a card the dealer deals, at that card's own power and armor, and their
/// deck is put in a random order.
public final class Determinizer {

    /// The dump's keyword key of Ambush.
    static final String AMBUSH = "ambush";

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
        shuffleFaceDown(copy, opp, rng, List.of());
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
        var believedTraps = dealer.pools().stream().flatMap(List::stream).filter(Determinizer::ambush).distinct()
                .sorted(Comparator.comparingInt(CardDef::id)).toList();
        shuffleFaceDown(copy, opp, rng, believedTraps);
        copy.setRng(Pcg32.seeded(rng.nextLong()));
        return copy;
    }

    /// The opponent's face-down cards and their hidden Ambush cards (hand and deck) trade definitions
    /// at random; with none hidden, a face-down card takes one of `believed` (the traps of the decks a
    /// belief holds) when there are any.
    static void shuffleFaceDown(GameState state, int opp, Pcg32 rng, List<CardDef> believed) {
        var faceDown = new ArrayList<Integer>();
        for (var zone : List.of(Zone.MELEE, Zone.RANGED)) {
            for (int id : state.cards(opp, zone)) {
                if (state.faceDown(id)) {
                    faceDown.add(id);
                }
            }
        }
        if (faceDown.isEmpty()) {
            return;
        }
        var pool = new ArrayList<>(faceDown);
        for (var zone : List.of(Zone.HAND, Zone.DECK)) {
            for (int id : state.cards(opp, zone)) {
                if (ambush(state.def(id))) {
                    pool.add(id);
                }
            }
        }
        pool.sort(null);
        if (pool.size() == faceDown.size()) {
            if (!believed.isEmpty()) {
                for (int id : faceDown) {
                    state.setDef(id, believed.get(rng.nextInt(believed.size())));
                }
            }
            return;
        }
        var defs = new ArrayList<CardDef>(pool.size());
        for (int id : pool) {
            defs.add(state.def(id));
        }
        int[] order = new int[defs.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        rng.shuffle(order, 0, order.length);
        for (int i = 0; i < pool.size(); i++) {
            var def = defs.get(order[i]);
            state.setDef(pool.get(i), def);
            state.setPower(pool.get(i), def.power());
            state.setArmor(pool.get(i), def.armor());
        }
    }

    private static boolean ambush(CardDef def) {
        return def.type() == CardType.ARTIFACT && def.keywords().contains(AMBUSH);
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
