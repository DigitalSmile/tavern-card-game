package io.github.digitalsmile.tavern.rules.script;

import java.util.List;
import java.util.Objects;

/// One question a script can ask: which values may be chosen, and what happens with the answer.
///
/// @param targets lists the options when the question is reached (empty = the ability fizzles)
/// @param chosen  queues the effects for the selected option
public record Choice(Targets targets, Chosen chosen) {

    public Choice {
        Objects.requireNonNull(targets, "targets");
        Objects.requireNonNull(chosen, "chosen");
    }

    @FunctionalInterface
    public interface Targets {

        /// Options in a deterministic order, usually instance ids.
        List<Integer> list(EffectContext ctx);
    }

    @FunctionalInterface
    public interface Chosen {

        void accept(EffectContext ctx, int selection);
    }
}
