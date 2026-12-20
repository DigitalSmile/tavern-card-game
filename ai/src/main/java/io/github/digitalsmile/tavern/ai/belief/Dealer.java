package io.github.digitalsmile.tavern.ai.belief;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.random.Pcg32;

import java.util.ArrayList;
import java.util.List;

/// Deals one search's samples of the opponent's unknown cards ([Belief#prepare]): a pool for each deck
/// the belief holds equally likely, and an extra pool a share of the cards come from (the faction's
/// other cards after an off-list card was seen, or a paranoid Character's threats).
public final class Dealer {

    /// Deals what is really left (the `Determinizer`'s own way).
    public static final Dealer EXACT = new Dealer(List.of(), List.of(), 0);

    private final List<List<CardDef>> pools;
    private final List<CardDef> extra;
    private final double share;

    Dealer(List<List<CardDef>> pools, List<CardDef> extra, double share) {
        this.pools = pools.stream().map(List::copyOf).toList();
        this.extra = List.copyOf(extra);
        this.share = extra.isEmpty() ? 0 : share;
    }

    /// Whether it deals what is really left.
    public boolean exact() {
        return pools.isEmpty();
    }

    /// The pools, one per deck held equally likely.
    public List<List<CardDef>> pools() {
        return pools;
    }

    /// The pool a share of the cards comes from.
    List<CardDef> extra() {
        return extra;
    }

    /// The chance of a card to come from [#extra].
    double share() {
        return share;
    }

    /// `count` cards: one pool picked at random, drawn without replacement while it lasts (then again
    /// from all of it), each card coming from the extra pool with its share's chance.
    public List<CardDef> deal(int count, Pcg32 rng) {
        if (exact()) {
            throw new IllegalStateException("an exact dealer deals the real cards");
        }
        var pool = pools.get(pools.size() == 1 ? 0 : rng.nextInt(pools.size()));
        int[] order = new int[pool.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        rng.shuffle(order, 0, order.length);
        var dealt = new ArrayList<CardDef>(count);
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (share > 0 && rng.nextDouble() < share) {
                dealt.add(extra.get(rng.nextInt(extra.size())));
            } else if (next < order.length) {
                dealt.add(pool.get(order[next++]));
            } else if (!pool.isEmpty()) {
                dealt.add(pool.get(rng.nextInt(pool.size())));
            } else {
                dealt.add(extra.get(rng.nextInt(extra.size())));
            }
        }
        return dealt;
    }
}
