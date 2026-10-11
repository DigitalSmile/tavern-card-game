package io.github.digitalsmile.gwent.net.lobby.server;

import io.github.digitalsmile.gwent.ai.agent.Agent;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.deck.PredefinedDeck;
import io.github.digitalsmile.gwent.roster.dossier.Dossier;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterChoices;
import io.github.digitalsmile.gwent.tournament.lineup.CharacterLineups;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.function.LongSupplier;

/// How a lobby's Characters play a Cup (ADR 0202): their Lineups, Bans and decks as in a single-player Cup, their
/// Values, Signature rules and Flaws at `effort`, thinking on `thinking`. A host keeps no Dossier (game-flow
/// scenario 4: "no Dossier is written"), so a Character knows nothing of the people it meets.
///
/// @param lineups  the Characters' Lineups: in `open`, their Predefined decks
/// @param choices  their Bans and the deck of each Match
/// @param effort   the factor on their iterations: 1 as against the player
/// @param clock    the clock the search keeps its time cap by; null for none (tests)
/// @param thinking the threads they think on
record CharacterPlay(CharacterLineups lineups, CharacterChoices choices, double effort, LongSupplier clock,
                     Executor thinking) {

    CharacterPlay {
        Objects.requireNonNull(lineups, "lineups");
        Objects.requireNonNull(choices, "choices");
        Objects.requireNonNull(thinking, "thinking");
        if (!(effort > 0)) {
            throw new IllegalArgumentException("effort must be positive: " + effort);
        }
    }

    /// `character`'s agent on `deck` for the Match of `seed`.
    Agent agent(Engine engine, CharacterProfile character, PredefinedDeck deck, long seed) {
        return character.withDeck(deck).agent(engine, seed, Dossier.EMPTY, effort, clock);
    }
}
