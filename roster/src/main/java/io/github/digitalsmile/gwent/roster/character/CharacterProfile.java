package io.github.digitalsmile.gwent.roster.character;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.ai.belief.Archetype;
import io.github.digitalsmile.gwent.ai.belief.Belief;
import io.github.digitalsmile.gwent.ai.belief.BeliefFlaw;
import io.github.digitalsmile.gwent.ai.card.CardClasses;
import io.github.digitalsmile.gwent.ai.character.Mask;
import io.github.digitalsmile.gwent.ai.character.Persona;
import io.github.digitalsmile.gwent.ai.character.Values;
import io.github.digitalsmile.gwent.ai.character.rule.BleedToPassPoint;
import io.github.digitalsmile.gwent.ai.character.rule.FlawRule;
import io.github.digitalsmile.gwent.ai.character.rule.Grudge;
import io.github.digitalsmile.gwent.ai.character.rule.PassAtLead;
import io.github.digitalsmile.gwent.ai.character.rule.PassAtMargin;
import io.github.digitalsmile.gwent.ai.character.rule.SignatureRule;
import io.github.digitalsmile.gwent.ai.eval.RoundPlan;
import io.github.digitalsmile.gwent.ai.policy.ActionFilter;
import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.ai.tree.Conduct;
import io.github.digitalsmile.gwent.ai.tree.Recall;
import io.github.digitalsmile.gwent.roster.card.CardClassifier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.deck.Plan;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.roster.dossier.MemoryKey;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.deck.CardCatalog;
import io.github.digitalsmile.gwent.rules.engine.Engine;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.LongSupplier;

/// A Character of the roster (game-flow section 6, ADR 0099): who they are and the Profile they play
/// by. They think with the search (ADR 0103) on their Budget, steered by their deck's Habits; the
/// deck's Plan and Habits travel with the deck.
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
/// @param budget    how hard they think: their Tier's, unless the Profile moves it
public record CharacterProfile(String id, Localized name, Localized title, Origin origin, StrengthTier tier,
                               PredefinedDeck deck, Values values, List<Signature> signature, List<Flaw> flaws,
                               List<MemoryKey> memory, Budget budget) {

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
        Objects.requireNonNull(budget, "budget");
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

    /// The same Character thinking with `value` (ADR 0107: the calibration tries rungs).
    public CharacterProfile withBudget(Budget value) {
        return new CharacterProfile(id, name, title, origin, tier, deck, values, signature, flaws, memory, value);
    }

    /// The same Character playing `value`, one of a Tournament Lineup's other decks (game-flow 7.3, ADR 0166):
    /// with their Values, Signature rules and Flaws, and that deck's Habits and Plan.
    public CharacterProfile withDeck(PredefinedDeck value) {
        return new CharacterProfile(id, name, title, origin, tier, value, values, signature, flaws, memory, budget);
    }

    /// The faction of their deck.
    public Faction faction() {
        return deck.faction();
    }

    /// How they play against a player they know nothing of: their Values, the terms their Flaws mask,
    /// the Signature rules kept as filters, their deck's Habits and their Budget. The belief is the
    /// exact one until [#belief] gives theirs, as their Seat's agent does.
    public Persona persona() {
        return persona(Dossier.EMPTY);
    }

    /// How they play against the player `known` describes (ADR 0100). Of the rules kept as filters,
    /// three read the Dossier: a [PassAtLead] whose Character remembers `max-burst` waits for a lead past
    /// the player's largest burst, never below its own threshold; a [PassAtMargin] keeps a margin of that
    /// burst and two, never below its own; a [BleedToPassPoint] whose Character remembers `pass-point`
    /// bleeds to the player's mean hand at their round 2 pass (ADR 0116).
    public Persona persona(Dossier known) {
        return persona(known, CardClasses.NONE);
    }

    /// How they play against the player `known` describes, knowing what the cards do (ADR 0105): the
    /// Signature rules and Flaw rules that read card classes learn `classes`, a grudge holds against the
    /// player's card that scored most (`engine-list`), the conducts of the rules and Flaws combine, and
    /// the deck's Plan weighs the rounds.
    public Persona persona(Dossier known, CardClasses classes) {
        var masked = EnumSet.noneOf(Mask.class);
        flaws.forEach(flaw -> masked.addAll(flaw.masked()));
        var rules = new ArrayList<ActionFilter>();
        signature.stream().map(Signature::rule).flatMap(Optional::stream)
                .forEach(rule -> rules.add(read(rule, known).knowing(classes)));
        flaws.stream().map(Flaw::rule).flatMap(Optional::stream)
                .forEach(rule -> rules.add(read(rule, known).knowing(classes)));
        var conduct = Conduct.PLAIN;
        for (var rule : signature) {
            conduct = conduct.and(rule.conduct().orElse(Conduct.PLAIN));
        }
        for (var flaw : flaws) {
            conduct = conduct.and(flaw.conduct());
        }
        var plan = deck.plan().map(Plan::roundPlan).orElse(RoundPlan.EVEN);
        return new Persona(values, masked, rules, deck.prior(), Optional.of(thinking()), Belief.EXACT, classes, plan,
                conduct);
    }

    /// The Budget they think with: [#budget], its noise multiplied by their Flaws' (ADR 0116).
    public Budget thinking() {
        double noise = budget.noise();
        for (var flaw : flaws) {
            noise *= flaw.noise();
        }
        return noise == budget.noise() ? budget : budget.withNoise(noise);
    }

    /// What they believe the opponent's unknown cards are (game-flow 2.3, ADR 0104): their Tier's source
    /// over the deck pool's decks, the list `known` remembers if they read it, and their Flaws' mistakes.
    public Belief belief(CardCatalog catalog, Dossier known) {
        var flawed = EnumSet.noneOf(BeliefFlaw.class);
        flaws.forEach(flaw -> flawed.addAll(flaw.belief()));
        Optional<Archetype> remembered = memory.contains(MemoryKey.DECKLIST)
                ? known.decklist().flatMap(list -> DeckPool.archetype(list, catalog)) : Optional.empty();
        return new Belief(tier.source(), DeckPool.standard().knowledge(catalog), remembered, tier.counting(), flawed);
    }

    /// Their Seat's agent for a match run by `engine`, counting iterations alone; `seed` reproduces its
    /// play.
    public Agent agent(Engine engine, long seed) {
        return agent(engine, seed, Dossier.EMPTY);
    }

    /// Their Seat's agent against the player `known` describes, counting iterations alone.
    public Agent agent(Engine engine, long seed, Dossier known) {
        return agent(engine, seed, known, 1, null);
    }

    /// Their Seat's agent in the game: against the player `known` describes, with `effort` times their
    /// iterations (at least one), keeping to their time cap by `clock` (`null` for none).
    public Agent agent(Engine engine, long seed, Dossier known, double effort, LongSupplier clock) {
        return agent(engine, seed, known, effort, clock, Recall.NONE);
    }

    /// Like [#agent(Engine, long, Dossier, double, LongSupplier)], keeping what `recall` says between
    /// decisions: the game's Characters ponder (ADR 0106).
    public Agent agent(Engine engine, long seed, Dossier known, double effort, LongSupplier clock, Recall recall) {
        var thinking = thinking().withIterations(Math.max(1, (int) Math.round(budget.iterations() * effort)));
        return persona(known, CardClassifier.standard()).withBudget(thinking)
                .withBelief(belief(engine.catalog(), known)).agent(engine, seed, clock, recall);
    }

    private FlawRule read(FlawRule rule, Dossier known) {
        if (rule instanceof Grudge && memory.contains(MemoryKey.ENGINE_LIST)) {
            return new Grudge(Set.copyOf(known.engines(1)));
        }
        return rule;
    }

    private SignatureRule read(SignatureRule rule, Dossier known) {
        if (rule instanceof PassAtLead(int round, int lead) && memory.contains(MemoryKey.MAX_BURST)
                && known.maxBurst().isPresent()) {
            return new PassAtLead(round, Math.max(lead, known.maxBurst().getAsInt()));
        }
        if (rule instanceof BleedToPassPoint && memory.contains(MemoryKey.PASS_POINT)
                && known.passPoint(2).isPresent()) {
            return new BleedToPassPoint((int) Math.round(known.passPoint(2).getAsDouble()));
        }
        if (rule instanceof PassAtMargin(int margin) && memory.contains(MemoryKey.MAX_BURST)
                && known.maxBurst().isPresent()) {
            return new PassAtMargin(Math.max(margin, known.maxBurst().getAsInt() + 2));
        }
        return rule;
    }
}
