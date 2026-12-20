package io.github.digitalsmile.tavern.tools.pool;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.script.ScriptedCard;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.json.Words;
import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.util.LinkedHashSet;
import java.util.List;

/// The cards a report covers (`--pool`): the coverage reports of `vfx` (ADR 0070) and
/// `premium-coverage` (ADR 0146) read the same pools.
public enum ToolPool {

    /// The five starter decks: leaders, stratagems and cards.
    STARTER,
    /// Every scripted card of the dump: every card the game puts on the table.
    SCRIPTED;

    /// The pool's name on the command line: `starter`, `scripted`.
    public String word() {
        return Words.of(this);
    }

    /// The pool's cards in `data`: the starters in the decks' order (leader, stratagem, cards), the
    /// scripted cards in the registry's.
    public List<CardDef> cards(CardData data, ScriptRegistry registry) {
        var ids = new LinkedHashSet<Integer>();
        switch (this) {
            case STARTER -> StarterDecks.all().forEach(deck -> {
                ids.add(deck.list().leaderId());
                ids.add(deck.list().stratagemId());
                ids.addAll(deck.list().cardIds());
            });
            case SCRIPTED -> registry.cards().stream().map(ScriptedCard::id).forEach(ids::add);
        }
        return ids.stream().flatMap(id -> data.pool().find(id).stream()).toList();
    }
}
