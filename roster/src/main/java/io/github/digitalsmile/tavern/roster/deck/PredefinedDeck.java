package io.github.digitalsmile.tavern.roster.deck;

import io.github.digitalsmile.tavern.ai.habit.Habit;
import io.github.digitalsmile.tavern.ai.habit.Prior;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/// One deck of game-flow's deck pool (section 5, ADR 0098): a fixed list that a Classic player picks
/// and a Character plays.
///
/// @param id      game-flow's id: `nr-siege`, `ng-starter`
/// @param faction its leader ability's faction
/// @param names   its name by language code (`en`, `ru`)
/// @param plan    its Round strategy; none for a starter deck
/// @param habits  what a Character playing it prefers: the search's prior (ADR 0103)
/// @param list    leader ability, stratagem and cards
public record PredefinedDeck(String id, Faction faction, Map<String, String> names, Optional<Plan> plan,
                             List<Habit> habits, DeckList list) {

    /// The language a name falls back to.
    public static final String ENGLISH = "en";

    public PredefinedDeck {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(faction, "faction");
        names = Map.copyOf(names);
        if (!names.containsKey(ENGLISH)) {
            throw new IllegalArgumentException(id + " has no English name");
        }
        Objects.requireNonNull(plan, "plan");
        habits = List.copyOf(habits);
        Objects.requireNonNull(list, "list");
    }

    /// Its name in the language `code`, English when it has none in it.
    public String name(String code) {
        return names.getOrDefault(code, names.get(ENGLISH));
    }

    /// Whether it is its faction's starter deck (ADR 0013).
    public boolean starter() {
        return plan.isEmpty();
    }

    /// The prior its Habits give the search.
    public Prior prior() {
        return Prior.of(habits);
    }

    /// The same deck holding `value` instead (ADR 0183): a Modern deck built around this one, which keeps its
    /// id, faction, names, Plan and Habits. Its leader ability must stay, so the Home faction does.
    ///
    /// @throws IllegalArgumentException when `value` has another leader ability
    public PredefinedDeck withList(DeckList value) {
        if (value.leaderId() != list.leaderId()) {
            throw new IllegalArgumentException(id + " is built around leader " + list.leaderId() + ", not "
                    + value.leaderId());
        }
        return new PredefinedDeck(id, faction, names, plan, habits, value);
    }

    /// The deck with `catalog`'s definitions.
    public Deck deck(CardCatalog catalog) {
        return list.resolve(catalog);
    }
}
