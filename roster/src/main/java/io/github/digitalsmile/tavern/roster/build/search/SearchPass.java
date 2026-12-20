package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.random.SplitMix;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;

/// The Deck builder's search pass and tech slots (game-flow 3.3, ADR 0187): swaps proposed around a deck, each
/// tested in the same headless Matches as the deck itself, and the best one kept "only if the win rate rises by
/// a set margin". A pass may go on for several rounds, each from the deck the last one kept, and never undoes a
/// swap it made: a card it took out does not come back, a card it put in does not leave.
///
/// @param trials    plays the Matches: [Trials] in the game
/// @param proposals proposes the swaps
/// @param settings  the Matches and the margin
public record SearchPass(Scorer trials, SwapProposals proposals, SearchSettings settings) {

    public SearchPass {
        Objects.requireNonNull(trials, "trials");
        Objects.requireNonNull(proposals, "proposals");
        Objects.requireNonNull(settings, "settings");
    }

    /// What a pass made of a deck.
    ///
    /// @param deck   the deck it ends with
    /// @param kept   the swaps it kept, in order
    /// @param before the first deck's win rate
    /// @param after  the last deck's win rate, as its own round measured it
    public record Searched(Deck deck, List<Swap> kept, double before, double after) {

        public Searched {
            Objects.requireNonNull(deck, "deck");
            kept = List.copyOf(kept);
        }
    }

    /// One pass from `deck`: up to `rounds` rounds of at most `candidates` swaps out of `stock` under `deckRules`
    /// (with `pairs`, two-card swaps too), proposed by `value`, the decks played by `player`'s agents against
    /// `gauntlet`, from `seed`.
    public Searched improve(Deck deck, Function<Deck, AgentFactory> player, CardStock stock, DeckRules deckRules,
                            ToDoubleFunction<CardDef> value, List<Opponent> gauntlet, int candidates, boolean pairs,
                            int rounds, long seed) {
        var current = deck;
        var kept = new ArrayList<Swap>();
        var cameIn = new HashSet<Integer>();
        var wentOut = new HashSet<Integer>();
        double before = Double.NaN;
        double after = Double.NaN;
        for (int round = 0; round < rounds; round++) {
            var swaps = proposals.propose(current, stock, deckRules, value, candidates, pairs).stream()
                    .filter(swap -> swap.out().stream().noneMatch(card -> cameIn.contains(card.id()))
                            && swap.in().stream().noneMatch(card -> wentOut.contains(card.id())))
                    .toList();
            if (swaps.isEmpty()) {
                break;
            }
            var from = current;
            var decks = new ArrayList<Deck>();
            decks.add(from);
            swaps.forEach(swap -> decks.add(swap.apply(from)));
            var scores = trials.scores(decks, player, gauntlet, settings.matches(), SplitMix.at(seed, round));
            double base = scores.getFirst();
            if (round == 0) {
                before = base;
            }
            after = base;
            int best = 1;
            for (int i = 2; i < scores.size(); i++) {
                best = scores.get(i) > scores.get(best) ? i : best;
            }
            if (scores.get(best) < base + settings.margin() - 1e-9) {
                break;
            }
            var swap = swaps.get(best - 1);
            kept.add(swap);
            swap.in().forEach(card -> cameIn.add(card.id()));
            swap.out().forEach(card -> wentOut.add(card.id()));
            current = decks.get(best);
            after = scores.get(best);
        }
        return new Searched(current, kept, before, after);
    }
}
