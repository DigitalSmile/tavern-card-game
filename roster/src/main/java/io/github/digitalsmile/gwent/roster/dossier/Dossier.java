package io.github.digitalsmile.gwent.roster.dossier;

import io.github.digitalsmile.gwent.rules.replay.DeckList;
import io.github.digitalsmile.gwent.rules.state.Row;

import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.TreeMap;

/// What one Character has recorded about the player across Matches (game-flow glossary and 2.4, ADR
/// 0100): the keys of its Memory, each kept as a tally that grows by a match's [Observation]. A
/// Character records only the keys it remembers; `answer-kept` and `trap-triggers` wait for card
/// classes and traps (M10, M14).
///
/// @param matches         the matches recorded
/// @param decklist        the player's deck in the last one
/// @param passPoint       the player's hand when they passed, by round
/// @param bleedRate       the cards the player played in a round they began a round win up
/// @param maxBurst        the player's largest gain of lead in one turn
/// @param rowPreference   the units the player played to each row
/// @param engineList      the player's units that stood tallest at a round's end: card id to the times
/// @param mulliganPattern the cards the player sent back: card id to the times
public record Dossier(int matches, Optional<DeckList> decklist, Map<Integer, Tally> passPoint, Tally bleedRate,
                      OptionalInt maxBurst, Map<Row, Integer> rowPreference, Map<Integer, Integer> engineList,
                      Map<Integer, Integer> mulliganPattern) {

    /// Nothing recorded yet.
    public static final Dossier EMPTY = new Dossier(0, Optional.empty(), Map.of(), Tally.EMPTY, OptionalInt.empty(),
            Map.of(), Map.of(), Map.of());
    /// The most cards the engine list and the mulligan pattern keep, the most frequent first.
    public static final int KEPT = 10;

    public Dossier {
        if (matches < 0) {
            throw new IllegalArgumentException("negative matches: " + matches);
        }
        Objects.requireNonNull(decklist, "decklist");
        passPoint = Map.copyOf(passPoint);
        Objects.requireNonNull(bleedRate, "bleedRate");
        Objects.requireNonNull(maxBurst, "maxBurst");
        rowPreference = rowPreference.isEmpty() ? Map.of() : Map.copyOf(new EnumMap<>(rowPreference));
        engineList = Map.copyOf(engineList);
        mulliganPattern = Map.copyOf(mulliganPattern);
    }

    /// This Dossier with `seen` recorded under the keys `remembered`.
    public Dossier record(Observation seen, Collection<MemoryKey> remembered) {
        var deck = decklist;
        var passes = new TreeMap<>(passPoint);
        var bleed = bleedRate;
        var burst = maxBurst;
        var rows = new EnumMap<Row, Integer>(Row.class);
        rows.putAll(rowPreference);
        var engines = new HashMap<>(engineList);
        var mulligans = new HashMap<>(mulliganPattern);
        for (var key : remembered) {
            switch (key) {
                case DECKLIST -> deck = Optional.of(seen.decklist());
                case PASS_POINT -> seen.passHands().forEach((round, hand) ->
                        passes.merge(round, Tally.EMPTY.add(hand), (old, _) -> old.add(hand)));
                case BLEED_RATE -> {
                    if (seen.bleed().isPresent()) {
                        bleed = bleed.add(seen.bleed().getAsInt());
                    }
                }
                case MAX_BURST -> burst = OptionalInt.of(Math.max(burst.orElse(0), seen.maxBurst()));
                case ROW_PREFERENCE -> seen.rows().forEach((row, count) -> rows.merge(row, count, Integer::sum));
                case ENGINE_LIST -> seen.engines().keySet().forEach(card -> engines.merge(card, 1, Integer::sum));
                case MULLIGAN_PATTERN -> seen.mulligans().forEach(card -> mulligans.merge(card, 1, Integer::sum));
                case ANSWER_KEPT, TRAP_TRIGGERS -> {
                }
            }
        }
        return new Dossier(matches + 1, deck, passes, bleed, burst, rows, mostFrequent(engines),
                mostFrequent(mulligans));
    }

    /// The player's mean hand when they passed in `round`.
    public OptionalDouble passPoint(int round) {
        return passPoint.getOrDefault(round, Tally.EMPTY).mean();
    }

    /// The row the player plays most units to, if they played any.
    public Optional<Row> preferredRow() {
        return rowPreference.entrySet().stream().max(Map.Entry.<Row, Integer>comparingByValue()
                .thenComparing(Map.Entry.comparingByKey(Comparator.reverseOrder()))).map(Map.Entry::getKey);
    }

    /// The `count` cards (ids) most often among the player's tallest, the most frequent first.
    public List<Integer> engines(int count) {
        return ranked(engineList).stream().limit(count).toList();
    }

    private static Map<Integer, Integer> mostFrequent(Map<Integer, Integer> counts) {
        var kept = new HashMap<Integer, Integer>();
        ranked(counts).stream().limit(KEPT).forEach(card -> kept.put(card, counts.get(card)));
        return kept;
    }

    /// Card ids by falling count, then by rising id.
    private static List<Integer> ranked(Map<Integer, Integer> counts) {
        return counts.entrySet().stream().sorted(Map.Entry.<Integer, Integer>comparingByValue().reversed()
                .thenComparing(Map.Entry.comparingByKey())).map(Map.Entry::getKey).toList();
    }
}
