package io.github.digitalsmile.gwent.tools.pool;

import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.cards.script.ScriptedCard;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.rules.card.CardDef;
import io.github.digitalsmile.gwent.tools.cli.UsageException;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/// The cards a report covers (`--pool`): the coverage reports of `vfx` (ADR 0070) and
/// `premium-coverage` (ADR 0146) read the same pools.
public enum ToolPool {

    /// The five starter decks: leaders, stratagems and cards (M5's exit criterion, expansion slice 5d).
    STARTER,
    /// Every scripted card of the dump: every card the game puts on the table.
    SCRIPTED;

    /// `starter`, `scripted`.
    public static final Set<String> NAMES = Arrays.stream(values()).map(ToolPool::word)
            .collect(Collectors.toUnmodifiableSet());

    /// The pool's name on the command line.
    public String word() {
        return name().toLowerCase(Locale.ROOT);
    }

    /// The pool named `word`.
    ///
    /// @throws UsageException for another name
    public static ToolPool parse(String word) {
        return switch (word.strip().toLowerCase(Locale.ROOT)) {
            case "starter" -> STARTER;
            case "scripted" -> SCRIPTED;
            default -> throw new UsageException("--pool takes one of starter, scripted, got '" + word + "'");
        };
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
