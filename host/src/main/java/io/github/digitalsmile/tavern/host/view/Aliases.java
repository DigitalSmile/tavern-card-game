package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.random.Pcg32;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.OptionalInt;

/// The ids a View uses for card instances (ADR 0093). The engine numbers instances in deck-list
/// order, so a raw id would tell which card of a known list sits in the other hand. An alias is
/// drawn at random from the host's own generator, never the match's, and a card gets a new one each
/// time it goes into a deck, so neither its list position nor its past follows it there.
///
/// Negative ids (no instance, a declined choice) stay as they are.
final class Aliases {

    /// Aliases are drawn from `0 ..< BOUND`.
    static final int BOUND = 1 << 20;
    private static final int NONE = -1;

    private final Pcg32 rng;
    private final Map<Integer, Integer> instances = new HashMap<>();
    private int[] aliases;

    /// Aliases for the instances `0 ..< count`, drawn in instance order.
    Aliases(Pcg32 rng, int count) {
        this.rng = rng;
        aliases = new int[Math.max(8, count)];
        Arrays.fill(aliases, NONE);
        for (int id = 0; id < count; id++) {
            of(id);
        }
    }

    /// The alias of `instance`; a new instance gets one now.
    int of(int instance) {
        if (instance < 0) {
            return instance;
        }
        if (instance >= aliases.length) {
            int old = aliases.length;
            aliases = Arrays.copyOf(aliases, Math.max(instance + 1, old * 2));
            Arrays.fill(aliases, old, aliases.length, NONE);
        }
        if (aliases[instance] == NONE) {
            aliases[instance] = draw(instance);
        }
        return aliases[instance];
    }

    /// The instance behind `alias`, empty if no instance has it now.
    OptionalInt instance(int alias) {
        var instance = instances.get(alias);
        return instance == null ? OptionalInt.empty() : OptionalInt.of(instance);
    }

    /// Gives `instance` a new alias; the old one names nothing from now on. Returns the old alias.
    int renew(int instance) {
        int old = of(instance);
        instances.remove(old);
        aliases[instance] = draw(instance);
        return old;
    }

    private int draw(int instance) {
        int alias;
        do {
            alias = rng.nextInt(BOUND);
        } while (instances.containsKey(alias));
        instances.put(alias, instance);
        return alias;
    }
}
