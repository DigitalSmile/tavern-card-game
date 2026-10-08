package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.Persona;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.character.rule.PassAtLead;
import io.github.digitalsmile.gwent.ai.character.rule.SignatureRule;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.engine.Engine;

import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Character of the roster (game-flow section 6, ADR 0099): who they are and the Profile they play
/// by. The Budget and the Habits' prior are the search's (M10); the deck's Plan and Habits travel
/// with the deck.
///
/// @param id        `zyvik`, `irina-renarde`
/// @param name      their name
/// @param title     what they are: "Kaedweni sergeant"
/// @param origin    the game they come from
/// @param tier      their strength band
/// @param deck      the Predefined deck they play
/// @param values    their Values
/// @param signature their Signature rules, at most two
/// @param flaws     their Flaws, one or two
/// @param memory    the Dossier keys they record and read; none for one who does not adapt
public record CharacterProfile(String id, Localized name, Localized title, Origin origin, StrengthTier tier,
                               PredefinedDeck deck, Values values, List<Signature> signature, List<Flaw> flaws,
                               List<MemoryKey> memory) {

    /// The most Signature rules a Character has (game-flow glossary).
    public static final int MAX_SIGNATURE = 2;
    /// The most Flaws a Character has (game-flow 2.2).
    public static final int MAX_FLAWS = 2;

    public CharacterProfile {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(origin, "origin");
        Objects.requireNonNull(tier, "tier");
        Objects.requireNonNull(deck, "deck");
        Objects.requireNonNull(values, "values");
        signature = List.copyOf(signature);
        flaws = List.copyOf(flaws);
        memory = List.copyOf(memory);
        if (signature.size() > MAX_SIGNATURE) {
            throw new IllegalArgumentException(id + " has " + signature.size() + " Signature rules");
        }
        if (flaws.isEmpty() || flaws.size() > MAX_FLAWS) {
            throw new IllegalArgumentException(id + " has " + flaws.size() + " Flaws");
        }
        if (memory.stream().distinct().count() != memory.size()) {
            throw new IllegalArgumentException(id + " names a Memory key twice");
        }
    }

    /// The faction of their deck.
    public Faction faction() {
        return deck.faction();
    }

    /// How they play on tier 1 against a player they know nothing of: their Values, the terms their
    /// Flaws mask, and the Signature rules tier 1 keeps.
    public Persona persona() {
        return persona(Dossier.EMPTY);
    }

    /// How they play on tier 1 against the player `known` describes (ADR 0100). Of the rules tier 1
    /// keeps, one reads the Dossier: a [PassAtLead] whose Character remembers `max-burst` waits for a
    /// lead past the player's largest burst, never below its own threshold.
    public Persona persona(Dossier known) {
        var masked = EnumSet.noneOf(Mask.class);
        flaws.forEach(flaw -> masked.addAll(flaw.masked()));
        List<ActionFilter> rules = signature.stream().map(Signature::rule).flatMap(Optional::stream)
                .map(rule -> read(rule, known)).toList();
        return new Persona(values, masked, rules);
    }

    /// Their Seat's agent for a match run by `engine`; `seed` reproduces its play.
    public Agent agent(Engine engine, long seed) {
        return persona().agent(engine, seed);
    }

    /// Their Seat's agent against the player `known` describes.
    public Agent agent(Engine engine, long seed, Dossier known) {
        return persona(known).agent(engine, seed);
    }

    private ActionFilter read(SignatureRule rule, Dossier known) {
        if (rule instanceof PassAtLead(int round, int lead) && memory.contains(MemoryKey.MAX_BURST)
                && known.maxBurst().isPresent()) {
            return new PassAtLead(round, Math.max(lead, known.maxBurst().getAsInt()));
        }
        return rule;
    }
}
