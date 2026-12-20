package io.github.digitalsmile.tavern.rules.deck;

import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ForeignFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NeutralLeader;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.NotImplemented;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.Slot;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewCards;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooFewUnits;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyOffFaction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.TooManyCopies;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.WrongCardType;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

/// Checks a [Deck] against the deck building rules of a [RuleSet] (plan section 3) and an entrant's
/// [DeckRules] (game-flow 3.2 and 4.4, ADR 0180).
///
/// Rules, in report order:
/// 1. the leader slot holds a leader ability of a faction (not Neutral): the deck's Home faction; the
///    stratagem slot a stratagem; main cards are units, specials or artifacts;
/// 2. the Off-faction cards (neither Home nor Neutral, the stratagem included) as `off-faction` allows:
///    none under `none`, at most six under `limited`, any number under `free`;
/// 3. at least `minDeckSize` main cards and `minUnits` units (the stratagem is not counted);
/// 4. provisions of the main cards plus the stratagem, plus one for each Off-faction card under `limited`,
///    ≤ the entrant's allowance + the leader's provision value (its bonus);
/// 5. copies per card id ≤ `maxCopies(color)` (bronze ×2, gold ×1);
/// 6. every card is implemented (coverage gate, plan section 5).
///
/// "One stratagem" is structural: [Deck] has exactly one stratagem slot.
/// Violations are returned, never thrown; an empty list means the deck is legal.
public final class DeckValidator {

    private final RuleSet rules;

    public DeckValidator(RuleSet rules) {
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /// All violations of `deck` under Classic's rules, empty if the deck is legal.
    public List<DeckViolation> validate(Deck deck) {
        return validate(deck, DeckRules.classic(rules));
    }

    /// All violations of `deck` under `deckRules`, empty if the deck is legal.
    public List<DeckViolation> validate(Deck deck, DeckRules deckRules) {
        var violations = new ArrayList<DeckViolation>();
        var leader = deck.leader();
        if (leader.type() != CardType.LEADER_ABILITY) {
            violations.add(new WrongCardType(Slot.LEADER, leader.id(), leader.type()));
        }
        if (leader.faction() == Faction.NEUTRAL) {
            violations.add(new NeutralLeader(leader.id()));
        }
        var stratagem = deck.stratagem();
        if (stratagem.type() != CardType.STRATAGEM) {
            violations.add(new WrongCardType(Slot.STRATAGEM, stratagem.id(), stratagem.type()));
        }
        for (var card : deck.cards()) {
            if (card.type() == CardType.LEADER_ABILITY || card.type() == CardType.STRATAGEM) {
                violations.add(new WrongCardType(Slot.MAIN, card.id(), card.type()));
            }
        }

        var faction = leader.faction();
        var offFaction = faction == Faction.NEUTRAL ? List.<CardDef>of() : withStratagem(deck).stream()
                .filter(card -> card.faction() != faction && card.faction() != Faction.NEUTRAL).toList();
        switch (deckRules.offFaction()) {
            case NONE -> offFaction.forEach(card -> violations.add(new ForeignFaction(card.id(), card.faction(), faction)));
            case LIMITED -> {
                if (offFaction.size() > OffFaction.LIMIT) {
                    violations.add(new TooManyOffFaction(offFaction.size(), OffFaction.LIMIT));
                }
            }
            case FREE -> {
            }
        }

        int count = deck.cards().size();
        if (count < rules.minDeckSize()) {
            violations.add(new TooFewCards(count, rules.minDeckSize()));
        }
        int units = (int) deck.cards().stream().filter(card -> card.type() == CardType.UNIT).count();
        if (units < rules.minUnits()) {
            violations.add(new TooFewUnits(units, rules.minUnits()));
        }

        int provisions = withStratagem(deck).stream().mapToInt(CardDef::provision).sum();
        if (deckRules.offFaction() == OffFaction.LIMITED) {
            provisions += OffFaction.COST * offFaction.size();
        }
        int limit = deckRules.allowance() + leader.provision();
        if (provisions > limit) {
            violations.add(new ProvisionsExceeded(provisions, limit));
        }

        var copies = new LinkedHashMap<Integer, List<CardDef>>();
        for (var card : withStratagem(deck)) {
            copies.computeIfAbsent(card.id(), _ -> new ArrayList<>()).add(card);
        }
        for (var group : copies.values()) {
            var card = group.getFirst();
            int maximum = rules.maxCopies(card.color());
            if (group.size() > maximum) {
                violations.add(new TooManyCopies(card.id(), card.color(), group.size(), maximum));
            }
        }

        var all = new ArrayList<CardDef>();
        all.add(leader);
        all.addAll(withStratagem(deck));
        for (var card : all) {
            if (!card.implemented()) {
                violations.add(new NotImplemented(card.id()));
            }
        }
        return List.copyOf(violations);
    }

    private static List<CardDef> withStratagem(Deck deck) {
        var cards = new ArrayList<CardDef>(deck.cards().size() + 1);
        cards.add(deck.stratagem());
        cards.addAll(deck.cards());
        return cards;
    }
}
