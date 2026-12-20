package io.github.digitalsmile.tavern.cards.script;

import java.util.Set;

/// Which cards have a scripted ability (plan section 5, "Scripts"): the coverage gate's view of
/// the [ScriptRegistry]. A card with ability text and no script is not implemented.
@FunctionalInterface
public interface AbilityScripts {

    AbilityScripts NONE = _ -> false;

    boolean covers(int cardId);

    static AbilityScripts of(Set<Integer> cardIds) {
        var ids = Set.copyOf(cardIds);
        return ids::contains;
    }
}
