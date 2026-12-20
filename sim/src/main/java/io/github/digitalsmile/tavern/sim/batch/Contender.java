package io.github.digitalsmile.tavern.sim.batch;

import io.github.digitalsmile.tavern.ai.agent.Tier;
import io.github.digitalsmile.tavern.host.seat.CharacterOccupant;
import io.github.digitalsmile.tavern.host.seat.Occupant;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.rules.engine.Engine;

import java.util.Locale;

/// Who sits at a Seat of a batch match (ADR 0093): a Character of an AI tier, run by the host on its
/// state, or a random player that sees only its View and acts in aliases.
public enum Contender {
    /// Tier 0 as a Character.
    RANDOM,
    /// Tier 1 as a Character.
    LOOKAHEAD,
    /// Tier 2, the search, as a Character.
    SEARCH,
    /// Tier 0 played from the Seat's Views ([RandomPlayer]).
    VIEW;

    /// A new occupant for a match run by `engine`.
    public Occupant occupant(Engine engine, long seed) {
        return switch (this) {
            case RANDOM -> new CharacterOccupant(Tier.RANDOM.create(engine, seed));
            case LOOKAHEAD -> new CharacterOccupant(Tier.LOOKAHEAD.create(engine, seed));
            case SEARCH -> new CharacterOccupant(Tier.SEARCH.create(engine, seed));
            case VIEW -> new RandomPlayer(seed);
        };
    }

    /// The Character of `tier`.
    public static Contender of(Tier tier) {
        return switch (tier) {
            case RANDOM -> RANDOM;
            case LOOKAHEAD -> LOOKAHEAD;
            case SEARCH -> SEARCH;
        };
    }

    /// A label for the summary: `tier 0 (random)`, `tier 1 (lookahead)`, `tier 0 (from views)`.
    public String label() {
        return switch (this) {
            case RANDOM, LOOKAHEAD, SEARCH -> {
                var tier = Tier.valueOf(name());
                yield "tier " + tier.number() + " (" + tier.name().toLowerCase(Locale.ROOT) + ")";
            }
            case VIEW -> "tier 0 (from views)";
        };
    }

    /// An AI tier (`random`/`0`, `lookahead`/`1`) or `view`, case-insensitive.
    public static Contender parse(String text) {
        return text.strip().equalsIgnoreCase("view") ? VIEW : of(Tier.parse(text));
    }
}
