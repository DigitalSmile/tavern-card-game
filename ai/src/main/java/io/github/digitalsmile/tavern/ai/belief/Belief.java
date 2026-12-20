package io.github.digitalsmile.tavern.ai.belief;

import io.github.digitalsmile.tavern.rules.card.CardColor;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.state.GameState;
import io.github.digitalsmile.tavern.rules.state.Row;
import io.github.digitalsmile.tavern.rules.state.Zone;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.state.GameState.opponent;

/// What a Character believes the opponent's unknown cards are (game-flow 2.3, ADR 0104): the cards in
/// their hand and deck, which no Character reads, are sampled from the belief instead.
///
/// | Tier | Source | Counting |
/// |---|---|---|
/// | T1 | the Home faction's decks, all at once | the cards seen leave the pool |
/// | T2 | the archetype: the faction's deck that best explains the leader and the cards seen | no |
/// | T3 | the archetype | yes: its list minus the cards seen |
/// | T4 | the Dossier's list while the opponent plays its faction, else the archetype | yes |
/// | T5 | what is really left (the mirror) | — |
///
/// A card seen that the list believed in does not hold (a tech card) makes room for the faction's other
/// cards: that share of the unknown cards comes from the faction's pool, unless the Character
/// [BeliefFlaw#CONSISTENT] assumes a consistent list. A [BeliefFlaw#PARANOID] Character deals a third of
/// them from the faction's golds the list does not hold. A belief that knows no deck of the opponent's
/// faction deals what is really left.
///
/// The cards seen are the opponent's own starting cards on the rows, in a graveyard and banished.
/// Everything read is public, so a belief's samples depend only on what the Character may know.
///
/// @param source     where the unknown cards come from
/// @param knowledge  the decks the Character knows of
/// @param remembered the list the Dossier holds, if any
/// @param counting   whether the cards seen leave the belief
/// @param flaws      what the Character gets wrong
public record Belief(Source source, Knowledge knowledge, Optional<Archetype> remembered, boolean counting,
                     Set<BeliefFlaw> flaws) {

    /// What is really left: tier 1's sampling and T5's mirror.
    public static final Belief EXACT = new Belief(Source.EXACT, Knowledge.NONE, Optional.empty(), true, Set.of());
    /// The share of a paranoid Character's unknown cards dealt from the threats.
    static final double PARANOIA = 1.0 / 3;

    public Belief {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(knowledge, "knowledge");
        Objects.requireNonNull(remembered, "remembered");
        flaws = flaws.isEmpty() ? Set.of() : Set.copyOf(EnumSet.copyOf(flaws));
    }

    /// The dealer for searches of `me`'s decisions in `state`.
    public Dealer prepare(GameState state, int me) {
        if (source == Source.EXACT) {
            return Dealer.EXACT;
        }
        int opp = opponent(me);
        var faction = state.leader(opp).faction();
        var pool = knowledge.pool(faction);
        if (pool.isEmpty()) {
            return Dealer.EXACT;
        }
        var seen = seen(state, opp);
        boolean counts = counting && !flaws.contains(BeliefFlaw.NO_COUNTING)
                && !(flaws.contains(BeliefFlaw.FROZEN) && state.round() > 1);
        List<List<CardDef>> lists = switch (source) {
            case FACTION -> List.of(pool);
            case REMEMBERED -> remembered.filter(list -> list.faction() == faction).map(list -> List.of(list.cards()))
                    .orElseGet(() -> archetypes(state.leader(opp).id(), faction, seen));
            case ARCHETYPE -> archetypes(state.leader(opp).id(), faction, seen);
            case EXACT -> throw new IllegalStateException();
        };
        var pools = lists.stream().map(list -> counts ? without(list, seen) : list).toList();
        if (flaws.contains(BeliefFlaw.PARANOID)) {
            return new Dealer(pools, threats(pool, lists), PARANOIA);
        }
        if (source == Source.FACTION || flaws.contains(BeliefFlaw.CONSISTENT)) {
            return new Dealer(pools, List.of(), 0);
        }
        int total = seen.values().stream().mapToInt(Integer::intValue).sum();
        int off = total - explained(lists.getFirst(), seen);
        return new Dealer(pools, off > 0 ? pool : List.of(), total == 0 ? 0 : (double) off / total);
    }

    /// The faction's decks that best explain the leader and the cards seen; all of them alike when
    /// nothing tells them apart.
    private List<List<CardDef>> archetypes(int leader, Faction faction, Map<Integer, Integer> seen) {
        var decks = knowledge.decks(faction);
        int best = Integer.MIN_VALUE;
        var chosen = new ArrayList<List<CardDef>>();
        for (var deck : decks) {
            int score = (deck.leader() == leader ? 1_000 : 0) + explained(deck.cards(), seen);
            if (score > best) {
                best = score;
                chosen.clear();
            }
            if (score == best) {
                chosen.add(deck.cards());
            }
        }
        return chosen.isEmpty() ? List.of(knowledge.pool(faction)) : chosen;
    }

    /// How many of the cards seen `list` holds, copy for copy.
    private static int explained(List<CardDef> list, Map<Integer, Integer> seen) {
        var left = new HashMap<>(seen);
        int explained = 0;
        for (var card : list) {
            int count = left.getOrDefault(card.id(), 0);
            if (count > 0) {
                left.put(card.id(), count - 1);
                explained++;
            }
        }
        return explained;
    }

    /// `list` without one copy per card seen; all of `list` when nothing would be left.
    private static List<CardDef> without(List<CardDef> list, Map<Integer, Integer> seen) {
        var left = new HashMap<>(seen);
        var kept = new ArrayList<CardDef>(list.size());
        for (var card : list) {
            int count = left.getOrDefault(card.id(), 0);
            if (count > 0) {
                left.put(card.id(), count - 1);
            } else {
                kept.add(card);
            }
        }
        return kept.isEmpty() ? list : kept;
    }

    /// The golds of `pool` that none of `lists` holds; all its golds when every one is held.
    private static List<CardDef> threats(List<CardDef> pool, List<List<CardDef>> lists) {
        var held = new HashSet<Integer>();
        lists.forEach(list -> list.forEach(card -> held.add(card.id())));
        var golds = pool.stream().filter(card -> card.color() == CardColor.GOLD).toList();
        var outside = golds.stream().filter(card -> !held.contains(card.id())).toList();
        return outside.isEmpty() ? golds : outside;
    }

    /// The opponent's starting cards in public zones, by card id.
    static Map<Integer, Integer> seen(GameState state, int opp) {
        var seen = new HashMap<Integer, Integer>();
        for (int side = 0; side < GameState.PLAYERS; side++) {
            for (var row : Row.values()) {
                count(state, opp, state.cards(side, row.zone()), seen);
            }
            count(state, opp, state.cards(side, Zone.GRAVEYARD), seen);
            count(state, opp, state.cards(side, Zone.BANISHED), seen);
        }
        return seen;
    }

    private static void count(GameState state, int opp, int[] ids, Map<Integer, Integer> seen) {
        for (int id : ids) {
            if (state.owner(id) == opp && state.fromStartingDeck(id)) {
                seen.merge(state.def(id).id(), 1, Integer::sum);
            }
        }
    }
}
