package io.github.digitalsmile.tavern.roster.build;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/// The Deck builder's greedy pass (game-flow 3.3: "Fill the deck from the Collection by `rating + μ · taste`
/// per provision, subject to deck size, provision limit and copy limits", ADR 0181). The ratings are already
/// per provision, so the cards are taken by their value, best first. A card is taken only when the slots
/// left can still be filled within the provision limit and with the units the rules ask for, so the deck it
/// builds is always legal; it builds none when the stock cannot make one.
///
/// The leader ability and the stratagem stay as given: the leader sets the Home faction, and with it the
/// Character's Plan and Habits.
///
/// @param catalog the cards' definitions
/// @param rules   the deck size, units and copy limits
public record GreedyBuilder(CardCatalog catalog, RuleSet rules) {

    public GreedyBuilder {
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(rules, "rules");
    }

    /// One copy a deck may take; `index` tells two copies of one card apart.
    private record Option(int index, CardDef card, int cost, boolean offFaction, double value) {
    }

    /// The deck of `leader` and `stratagem` built from `stock` under `deckRules`, its cards ranked by `value`;
    /// none when the stock cannot fill a legal deck.
    public Optional<Deck> build(CardDef leader, CardDef stratagem, CardStock stock, DeckRules deckRules,
                                ToDoubleFunction<CardDef> value) {
        var home = leader.faction();
        boolean limited = deckRules.offFaction() == OffFaction.LIMITED;
        var options = new ArrayList<Option>();
        stock.copies().forEach((id, held) -> {
            var card = catalog.find(id).orElse(null);
            if (card == null || !card.implemented() || card.type() == CardType.LEADER_ABILITY
                    || card.type() == CardType.STRATAGEM) {
                return;
            }
            boolean off = card.faction() != home && card.faction() != Faction.NEUTRAL;
            if (off && deckRules.offFaction() == OffFaction.NONE) {
                return;
            }
            int cost = card.provision() + (off && limited ? OffFaction.COST : 0);
            double worth = value.applyAsDouble(card);
            for (int copy = 0; copy < Math.min(held, rules.maxCopies(card.color())); copy++) {
                options.add(new Option(options.size(), card, cost, off, worth));
            }
        });
        options.sort(Comparator.comparingDouble((Option option) -> -option.value())
                .thenComparingInt(Option::cost).thenComparingInt(option -> option.card().id()));
        int budget = deckRules.allowance() + leader.provision() - stratagem.provision()
                - (limited && stratagem.faction() != home && stratagem.faction() != Faction.NEUTRAL ? OffFaction.COST : 0);
        var taken = new ArrayList<Option>();
        // the options not looked at yet, the cheapest first: what the slots left could still be filled with
        var left = new ArrayList<>(options);
        left.sort(Comparator.comparingInt(Option::cost).thenComparingInt(Option::index));
        int spent = 0;
        int units = 0;
        int off = 0;
        for (var option : options) {
            if (taken.size() == rules.minDeckSize()) {
                break;
            }
            left.remove(option);
            if (option.offFaction() && limited && off == OffFaction.LIMIT) {
                continue;
            }
            boolean unit = option.card().type() == CardType.UNIT;
            boolean isOff = option.offFaction();
            int slots = rules.minDeckSize() - taken.size() - 1;
            int unitsNeeded = Math.max(0, rules.minUnits() - units - (unit ? 1 : 0));
            int offLeft = limited ? OffFaction.LIMIT - off - (isOff ? 1 : 0) : Integer.MAX_VALUE;
            if (fits(left, slots, unitsNeeded, offLeft, budget - spent - option.cost())) {
                taken.add(option);
                spent += option.cost();
                units += unit ? 1 : 0;
                off += isOff ? 1 : 0;
            }
        }
        if (taken.size() < rules.minDeckSize()) {
            return Optional.empty();
        }
        return Optional.of(new Deck(leader, stratagem, taken.stream().map(Option::card).toList()));
    }

    /// Whether `slots` more cards, `units` of them units and at most `offLeft` Off-faction, can come from `left`
    /// (the cheapest first) within `budget`: the cheapest units first, then the cheapest of the rest.
    private static boolean fits(List<Option> left, int slots, int units, int offLeft, int budget) {
        if (budget < 0 || units > slots) {
            return false;
        }
        int cost = 0;
        int taken = 0;
        int off = 0;
        var used = new boolean[left.size()];
        for (int i = 0; i < left.size() && taken < units; i++) {
            var option = left.get(i);
            if (option.card().type() == CardType.UNIT && (!option.offFaction() || off < offLeft)) {
                cost += option.cost();
                taken++;
                off += option.offFaction() ? 1 : 0;
                used[i] = true;
            }
        }
        if (taken < units) {
            return false;
        }
        for (int i = 0; i < left.size() && taken < slots; i++) {
            var option = left.get(i);
            if (!used[i] && (!option.offFaction() || off < offLeft)) {
                cost += option.cost();
                taken++;
                off += option.offFaction() ? 1 : 0;
            }
        }
        return taken == slots && cost <= budget;
    }
}
