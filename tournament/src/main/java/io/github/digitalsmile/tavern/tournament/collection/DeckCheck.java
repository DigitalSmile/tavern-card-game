package io.github.digitalsmile.tavern.tournament.collection;

import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.deck.DeckRules;
import io.github.digitalsmile.tavern.rules.deck.DeckValidator;
import io.github.digitalsmile.tavern.rules.deck.OffFaction;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// Checks a person's deck in a Modern Run (game-flow 7.3, ADR 0183): legal under the Cup's `off-faction` value
/// at the person's allowance, and within their Collection. Each deck of a Lineup is checked on its own, so
/// decks may share cards.
///
/// @param rules the rule set's deck size, units and copy limits
public record DeckCheck(RuleSet rules) {

    public DeckCheck {
        Objects.requireNonNull(rules, "rules");
    }

    /// What keeps `deck` out of a Cup played under `offFaction` by someone who holds `holding`; empty when
    /// nothing does.
    public List<DeckProblem> problems(Deck deck, Holding holding, OffFaction offFaction) {
        var problems = new ArrayList<DeckProblem>();
        new DeckValidator(rules).validate(deck, new DeckRules(offFaction, holding.allowance()))
                .forEach(violation -> problems.add(new DeckProblem.Illegal(violation)));
        var wanted = CardStock.of(DeckList.of(deck));
        var all = holding.collection().all();
        holding.collection().missing(DeckList.of(deck)).forEach((card, lacking) ->
                problems.add(new DeckProblem.NotOwned(card, wanted.of(card), all.of(card))));
        return List.copyOf(problems);
    }
}
