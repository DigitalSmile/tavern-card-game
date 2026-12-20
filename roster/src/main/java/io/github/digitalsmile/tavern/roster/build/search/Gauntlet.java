package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.rules.deck.CardCatalog;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

/// Whom a Character's deck is tested against (game-flow 3.3: "a gauntlet: the current decks of Characters in
/// the same and adjacent Tiers", ADR 0187).
///
/// The Characters are drawn from the roster's Tiers next to the Character's, the grand master left out (it has
/// no deck of its own), as many as the settings ask, by the rebuild's seed. Each plays its Predefined deck: its
/// Bound core, which a Run never takes from it. Their rebuilt decks would make every rebuild hang on every
/// other Character's cards, so a Stake moving between two Characters would send the whole field searching
/// again.
///
/// Everyone plays with their own Profile at the settings' reduced Budget.
public final class Gauntlet {

    private Gauntlet() {
    }

    /// The gauntlet `character` is tested against: `settings.gauntlet()` Characters of `roster` drawn by `seed`.
    public static List<Opponent> of(Roster roster, CharacterProfile character, CardCatalog catalog,
                                    SearchSettings settings, long seed) {
        var eligible = new ArrayList<>(roster.all().stream()
                .filter(other -> !other.id().equals(character.id()) && other.tier() != StrengthTier.T5)
                .filter(other -> Math.abs(other.tier().ordinal() - character.tier().ordinal()) <= 1)
                .sorted(Comparator.comparing(CharacterProfile::id)).toList());
        Collections.shuffle(eligible, new Random(seed));
        return eligible.stream().limit(settings.gauntlet())
                .map(other -> new Opponent(other.id(), other.deck().deck(catalog), (engine, matchSeed) ->
                        other.agent(engine, matchSeed, Dossier.EMPTY, effort(other, settings), null)))
                .toList();
    }

    /// The factor on `character`'s iterations that makes them the settings' reduced Budget.
    static double effort(CharacterProfile character, SearchSettings settings) {
        return settings.iterations() / (double) Math.max(1, character.thinking().iterations());
    }
}
