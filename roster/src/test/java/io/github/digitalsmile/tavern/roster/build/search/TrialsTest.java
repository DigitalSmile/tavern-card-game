package io.github.digitalsmile.tavern.roster.build.search;

import io.github.digitalsmile.tavern.ai.agent.AgentFactory;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.roster.dossier.Dossier;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.card.CardType;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Headless Matches that tell decks apart (game-flow 3.3, ADR 0187).
@Tag("data")
class TrialsTest {

    private static final CardData DATA = CardData.standard();
    private static final Engine ENGINE = new Engine(ScriptRegistry.standard(), DATA.pool());
    private static final ExecutorService POOL = Executors.newFixedThreadPool(4);
    private static final CharacterProfile CHARACTER = Roster.standard().all().stream()
            .filter(found -> found.tier() == StrengthTier.T3).findFirst().orElseThrow();
    private static final List<Opponent> GAUNTLET = Gauntlet.of(Roster.standard(), CHARACTER, DATA.pool(),
            new SearchSettings(8, 0.1, 20, 2, 0), 3);
    private static final Function<Deck, AgentFactory> PLAYER = _ -> (engine, seed) -> CHARACTER.agent(engine, seed,
            Dossier.EMPTY, Gauntlet.effort(CHARACTER, SearchSettings.STANDARD), null);

    @AfterAll
    static void close() {
        POOL.shutdownNow();
    }

    @Test
    void theScoresAreTheSameWhicheverThreadsPlayTheMatches() {
        var deck = CHARACTER.deck().deck(DATA.pool());
        var inline = new Trials(ENGINE, Runnable::run).scores(List.of(deck), PLAYER, GAUNTLET, 6, 11);
        var pooled = new Trials(ENGINE, POOL).scores(List.of(deck), PLAYER, GAUNTLET, 6, 11);
        assertEquals(inline, pooled);
        assertTrue(inline.getFirst() >= 0 && inline.getFirst() <= 1, inline.toString());
    }

    @Test
    void everyDeckPlaysTheSameMatchesSoAWeakerDeckScoresLess() {
        // given: the Character's deck, and its leader with 25 copies of its cheapest unit
        var deck = CHARACTER.deck().deck(DATA.pool());
        var cheapest = deck.cards().stream().filter(card -> card.type() == CardType.UNIT)
                .min(Comparator.comparingInt(CardDef::provision)).orElseThrow();
        var weak = new Deck(deck.leader(), deck.stratagem(), Collections.nCopies(25, cheapest));
        // when
        var scores = new Trials(ENGINE, POOL).scores(List.of(deck, weak, deck), PLAYER, GAUNTLET, 8, 5);
        // then: the deck twice scores the same, and the weak deck less
        assertEquals(scores.get(0), scores.get(2));
        assertTrue(scores.get(1) < scores.get(0), scores.toString());
    }
}
