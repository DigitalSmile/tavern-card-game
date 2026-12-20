package io.github.digitalsmile.tavern.host.match;

import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.host.fixture.PassivePlayer;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Fact.Happened;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.deck.Deck;
import io.github.digitalsmile.tavern.rules.effect.Trigger;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event.CardPlayed;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The leak test (ADR 0093): no View leaks the other Seat's hand or deck order. A Seat's Views,
/// and a spectator's, facts and snapshots (ADR 0094), must come out the same whatever the cards the
/// other Seat keeps hidden: the other deck in another order, or other cards altogether. The other Seat passes every round, so
/// none of its cards becomes public.
@Tag("data")
class ViewLeakTest {

    private static final int SEEDS = 12;

    private final CardData data = CardData.standard();
    private final ScriptRegistry scripts = ScriptRegistry.standard();
    private final Engine engine = new Engine(scripts, data.pool());
    private final Deck northern = StarterDecks.NORTHERN_REALMS.deck(data.pool());
    private final Deck nilfgaard = StarterDecks.NILFGAARD.deck(data.pool());

    /// `deck` in reverse list order.
    private static Deck reversed(Deck deck) {
        return new Deck(deck.leader(), deck.stratagem(), deck.cards().reversed());
    }

    /// `deck` with every card replaced by one of `other`'s, except the cards that act at the start of
    /// the game: those show from the deck (their creations change the deck's size, which is public).
    private Deck swapped(Deck deck, Deck other) {
        var replacements = other.cards().stream().filter(card -> !actsAtTheStart(card)).iterator();
        var cards = new ArrayList<CardDef>();
        for (var card : deck.cards()) {
            cards.add(actsAtTheStart(card) || !replacements.hasNext() ? card : replacements.next());
        }
        return new Deck(deck.leader(), deck.stratagem(), cards);
    }

    private boolean actsAtTheStart(CardDef card) {
        var script = scripts.byCardId().get(card.id());
        return script != null && (script.has(Trigger.GAME_START) || script.has(Trigger.START_PLACEMENT));
    }

    @Test
    void aSeatsViewsDoNotDependOnTheOtherHandOrDeckOrder() {
        assertEquals(nilfgaard.cards().size(), northern.cards().size());
        for (long seed = 1; seed <= SEEDS; seed++) {
            // when
            var plain = play(seed, nilfgaard);
            var reordered = play(seed, reversed(nilfgaard));
            var replaced = play(seed, swapped(nilfgaard, northern));
            // then
            assertSame(plain.first(), reordered.first(), "seed " + seed + ": the deck order leaks");
            assertSame(plain.first(), replaced.first(), "seed " + seed + ": the other cards leak");
            assertSame(plain.spectator(), reordered.spectator(), "seed " + seed);
            assertSame(plain.spectator(), replaced.spectator(), "seed " + seed);
            assertNotEquals(plain.second(), replaced.second(), "the passing Seat sees its own cards");
            assertTrue(plain.first().stream().flatMap(view -> view.facts().stream())
                    .anyMatch(fact -> fact instanceof Happened(CardPlayed _)), "seed " + seed + " played nothing");
        }
    }

    @Test
    void aSpectatorSeesNeitherHand() {
        for (long seed = 1; seed <= SEEDS; seed++) {
            // when
            var plain = pass(seed, northern, nilfgaard);
            var other = pass(seed, reversed(swapped(northern, nilfgaard)), swapped(nilfgaard, northern));
            // then
            assertSame(plain, other, "seed " + seed);
        }
    }

    /// Equal Views, or a failure naming the first fact that differs.
    private static void assertSame(List<View> expected, List<View> actual, String message) {
        for (int i = 0; i < Math.min(expected.size(), actual.size()); i++) {
            var one = expected.get(i).facts();
            var two = actual.get(i).facts();
            for (int f = 0; f < Math.min(one.size(), two.size()); f++) {
                assertEquals(one.get(f), two.get(f), message + ", view " + i + ", fact " + f);
            }
            assertEquals(one.size(), two.size(), message + ", facts of view " + i);
            assertEquals(expected.get(i).snapshot(), actual.get(i).snapshot(), message + ", snapshot of view " + i);
        }
        assertEquals(expected.size(), actual.size(), message + ", views");
    }

    private Views play(long seed, Deck theirs) {
        var first = new RandomPlayer(seed);
        var second = new Recording(new PassivePlayer());
        var spectator = new ArrayList<View>();
        var host = MatchHost.builder(engine, new MatchSetup(RuleSet.STANDARD, seed, northern, theirs))
                .seat(Seat.FIRST, first).seat(Seat.SECOND, second).watch(Viewer.SPECTATOR, spectator::add)
                .viewSeed(seed * 31).verifyViews(true).start();
        host.run(10_000);
        assertTrue(host.over());
        return new Views(first.views(), second.views, spectator);
    }

    private List<View> pass(long seed, Deck mine, Deck theirs) {
        var spectator = new ArrayList<View>();
        var host = MatchHost.builder(engine, new MatchSetup(RuleSet.STANDARD, seed, mine, theirs))
                .seat(Seat.FIRST, new PassivePlayer()).seat(Seat.SECOND, new PassivePlayer())
                .watch(Viewer.SPECTATOR, spectator::add).viewSeed(seed).start();
        host.run(10_000);
        assertTrue(host.over());
        return spectator;
    }

    private record Views(List<View> first, List<View> second, List<View> spectator) {
    }

    /// Keeps the Views of a player that answers like `inner`.
    private static final class Recording implements PlayerOccupant {

        private final PlayerOccupant inner;
        private final List<View> views = new ArrayList<>();

        Recording(PlayerOccupant inner) {
            this.inner = inner;
        }

        @Override
        public void see(View view) {
            views.add(view);
        }

        @Override
        public Optional<Action> act(Prompt prompt) {
            return inner.act(prompt);
        }
    }
}
