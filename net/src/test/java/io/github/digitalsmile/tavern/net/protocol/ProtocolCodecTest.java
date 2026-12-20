package io.github.digitalsmile.tavern.net.protocol;

import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.host.match.MatchHost;
import io.github.digitalsmile.tavern.host.seat.PlayerOccupant;
import io.github.digitalsmile.tavern.host.seat.Prompt;
import io.github.digitalsmile.tavern.host.seat.RandomPlayer;
import io.github.digitalsmile.tavern.host.seat.Seat;
import io.github.digitalsmile.tavern.host.view.Fact.Happened;
import io.github.digitalsmile.tavern.host.view.View;
import io.github.digitalsmile.tavern.host.view.Viewer;
import io.github.digitalsmile.tavern.json.codec.WireCodec;
import io.github.digitalsmile.tavern.json.codec.WireException;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.json.io.JsonWriter;
import io.github.digitalsmile.tavern.net.fixture.Tables;
import io.github.digitalsmile.tavern.net.lobby.CharacterPick;
import io.github.digitalsmile.tavern.net.lobby.EntrantView;
import io.github.digitalsmile.tavern.net.lobby.GameSetup;
import io.github.digitalsmile.tavern.net.lobby.LobbyPhase;
import io.github.digitalsmile.tavern.net.lobby.LobbyView;
import io.github.digitalsmile.tavern.net.lobby.cup.CupEntrant;
import io.github.digitalsmile.tavern.net.lobby.cup.CupPot;
import io.github.digitalsmile.tavern.net.lobby.cup.CupRow;
import io.github.digitalsmile.tavern.net.lobby.cup.CupSeries;
import io.github.digitalsmile.tavern.net.lobby.cup.CupSeriesStatus;
import io.github.digitalsmile.tavern.net.lobby.cup.CupView;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Built;
import io.github.digitalsmile.tavern.net.lobby.deck.DeckChoice.Predefined;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.Invalid;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.NotPredefined;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.SameFaction;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.UnknownCard;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.UnknownDeck;
import io.github.digitalsmile.tavern.net.lobby.deck.LineupProblem.WrongCount;
import io.github.digitalsmile.tavern.net.lobby.run.HoldingView;
import io.github.digitalsmile.tavern.net.lobby.run.RunDeck;
import io.github.digitalsmile.tavern.net.lobby.run.StakeView;
import io.github.digitalsmile.tavern.net.lobby.series.DeckLabel;
import io.github.digitalsmile.tavern.net.lobby.series.PlayedMatch;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesStep;
import io.github.digitalsmile.tavern.net.lobby.series.SeriesView;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.PutStake;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.RepairDeck;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.SubmitLineup;
import io.github.digitalsmile.tavern.net.protocol.ClientMessage.Watch;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Asked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.CupState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.HoldingState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.LineupChecked;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Lobby;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.SeriesState;
import io.github.digitalsmile.tavern.net.protocol.ServerMessage.Shown;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.roster.build.CardStock;
import io.github.digitalsmile.tavern.roster.character.StrengthTier;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.deck.DeckViolation.ProvisionsExceeded;
import io.github.digitalsmile.tavern.rules.engine.MatchSetup;
import io.github.digitalsmile.tavern.rules.event.Event;
import io.github.digitalsmile.tavern.rules.replay.DeckList;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.bracket.Placing;
import io.github.digitalsmile.tavern.tournament.bracket.SeriesOutcome;
import io.github.digitalsmile.tavern.tournament.collection.CardCollection;
import io.github.digitalsmile.tavern.tournament.cup.BracketKind;
import io.github.digitalsmile.tavern.tournament.series.Pair;
import io.github.digitalsmile.tavern.tournament.series.SeriesFormat;
import io.github.digitalsmile.tavern.tournament.series.Side;
import io.github.digitalsmile.tavern.tournament.stake.Band;
import io.github.digitalsmile.tavern.tournament.stake.Escrow;
import io.github.digitalsmile.tavern.tournament.stake.Stake;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The protocol's codec (ADR 0197, ADR 0229): every message of real matches, the lobby, the Series and the
/// Cups goes there and back.
@Tag("data")
class ProtocolCodecTest {

    private final WireCodec codec = Protocol.codec(Tables.DATA.pool());
    private static <T> T roundTrip(WireCodec with, Class<T> type, T value) {
        var text = JsonWriter.compact(with.write(type, value));
        return with.read(type, JsonReader.parse(text));
    }

    @Test
    void theProtocolsTypesCanAllBeCarried() {
        codec.check(ServerMessage.class);
        codec.check(Event.class);
        codec.check(Action.class);
        assertTrue(Event.class.getPermittedSubclasses().length > 50);
    }

    @Test
    void everyViewAndPromptOfRealMatchesGoesThereAndBack() {
        var engine = Tables.engine();
        var events = new HashSet<Class<?>>();
        int messages = 0;
        var decks = StarterDecks.all();
        for (int i = 0; i < decks.size(); i++) {
            var mine = decks.get(i).deck(Tables.DATA.pool());
            var theirs = decks.get((i + 1) % decks.size()).deck(Tables.DATA.pool());
            for (long seed = 1; seed <= 3; seed++) {
                var sent = new ArrayList<ServerMessage>();
                var host = MatchHost.builder(engine, new MatchSetup(RuleSet.STANDARD, seed * 13 + i, mine, theirs))
                        .seat(Seat.FIRST, new Telling(seed, sent)).seat(Seat.SECOND, new Telling(~seed, sent))
                        .watch(Viewer.SPECTATOR, view -> sent.add(new Shown(view))).viewSeed(seed).start();
                host.run(10_000);
                assertTrue(host.over());
                for (var message : sent) {
                    assertEquals(message, roundTrip(codec, ServerMessage.class, message));
                    if (message instanceof Shown(View view)) {
                        view.facts().forEach(fact -> {
                            if (fact instanceof Happened(Event event)) {
                                events.add(event.getClass());
                            }
                        });
                    }
                }
                messages += sent.size();
            }
        }
        assertTrue(messages > 1_000, messages + " messages");
        assertTrue(events.size() > 25, events.size() + " kinds of event");
    }

    @Test
    void theLobbysMessagesGoThereAndBack() {
        var setup = GameSetup.cup(Mode.MODERN, BracketKind.LEAGUE, 6, new SeriesFormat(3, 3, 1))
                .withCharacters(List.of(new CharacterPick.Named("josta"), new CharacterPick.OfTier(StrengthTier.T2)));
        var view = new LobbyView(Optional.of("01234-56789"), setup, LobbyPhase.DECKS,
                List.of(new EntrantView("Ann", true, true, true, false, 900, Optional.empty()),
                        new EntrantView("Josta", false, true, true, true, 1210, Optional.of("josta"))),
                1, Optional.of(Duration.ofSeconds(200)));
        assertEquals(new Lobby(view), roundTrip(codec, ServerMessage.class, new Lobby(view)));
        var problems = new LineupChecked(List.of(new WrongCount(2, 3), new UnknownDeck(0, "x"), new NotPredefined(1),
                new UnknownCard(1, 7), new SameFaction(2, Faction.SKELLIGE),
                new Invalid(0, new ProvisionsExceeded(170, 165))));
        assertEquals(problems, roundTrip(codec, ServerMessage.class, problems));
        var lineup = new SubmitLineup(List.of(new Predefined("nr-siege"),
                new Built("Mine", new DeckList(1, 2, List.of(3, 3, 4)))));
        assertEquals(lineup, roundTrip(codec, ClientMessage.class, lineup));
    }

    @Test
    void theCupsMessagesGoThereAndBack() {
        // ADR 0202: a league of three under way, a Series played, one on a table, a rest
        var entrants = List.of(new CupEntrant("Ann", Optional.empty(), false),
                new CupEntrant("Josta", Optional.of("josta"), false), new CupEntrant("Bob", Optional.empty(), false));
        var series = List.of(new CupSeries(0, 0, 0, -1, CupSeriesStatus.BYE,
                        Optional.of(new SeriesOutcome(Side.A, 0, 0, 0, 0))),
                new CupSeries(0, 1, 1, 2, CupSeriesStatus.PLAYED, Optional.of(new SeriesOutcome(Side.B, 0, 1, 0, 140))),
                new CupSeries(1, 0, 0, 2, CupSeriesStatus.PLAYING, Optional.empty()));
        var table = List.of(new CupRow(2, 1, 1, 140, Optional.of(Placing.WINNER), 500),
                new CupRow(0, 0, 0, 0, Optional.empty(), 0));
        var state = new CupState(new CupView(BracketKind.LEAGUE, SeriesFormat.BO1, entrants, series, table, 0, false,
                Optional.empty()));
        assertEquals(state, roundTrip(codec, ServerMessage.class, state));
        assertEquals(new Watch(2), roundTrip(codec, ClientMessage.class, new Watch(2)));
        var played = JsonWriter.compact(codec.write(ServerMessage.class, state));
        assertTrue(played.contains("\"status\":\"PLAYED\",\"outcome\":{\"winner\":\"B\",\"winsA\":0,\"winsB\":1,"
                + "\"pointsA\":0,\"pointsB\":140}"), played);
    }

    @Test
    void theSeriesMessagesCarryTheirSidesAndPairs() {
        // protocol 7 (ADR 0229): entrants are Sides, their pairs Pairs
        var labels = new Pair<>(List.of(new DeckLabel("nr-siege", "Siege", Faction.NORTHERN_REALMS)),
                List.of(new DeckLabel("mo-swarm", "Swarm", Faction.MONSTERS)));
        var view = new SeriesView(SeriesFormat.BO3, labels, new Pair<>(List.of(), List.of("nr-siege")),
                List.of(new PlayedMatch("nr-siege", "mo-swarm", Optional.of(Side.B), false),
                        new PlayedMatch("nr-siege", "mo-swarm", Optional.empty(), true)),
                SeriesStep.PICKS, Side.B, new Pair<>(true, false), Optional.of("mo-swarm"),
                Optional.of(Duration.ofSeconds(42)), Optional.empty(), new Pair<>(1, 0), Optional.empty());
        var state = new SeriesState(view);
        assertEquals(state, roundTrip(codec, ServerMessage.class, state));
        var text = JsonWriter.compact(codec.write(ServerMessage.class, state));
        for (var part : List.of("\"banned\":{\"a\":[],\"b\":[\"nr-siege\"]}", "\"you\":\"B\"",
                "\"chosen\":{\"a\":true,\"b\":false}", "\"winner\":\"B\",\"forfeit\":false",
                "\"winner\":null,\"forfeit\":true", "\"forfeits\":{\"a\":1,\"b\":0}")) {
            assertTrue(text.contains(part), part + " in " + text);
        }
        assertThrows(WireException.class, () -> codec.read(ServerMessage.class,
                JsonReader.parse(text.replace("\"you\":\"B\"", "\"you\":1"))), "an ordinal is no Side");
    }

    /// A random player that also keeps what a host would send it.
    private static final class Telling implements PlayerOccupant {

        private final RandomPlayer random;
        private final List<ServerMessage> sent;

        Telling(long seed, List<ServerMessage> sent) {
            this.random = new RandomPlayer(seed);
            this.sent = sent;
        }

        @Override
        public void see(View view) {
            sent.add(new Shown(view));
        }

        @Override
        public Optional<Action> act(Prompt prompt) {
            // with and without a timer
            var timeLeft = prompt.sequence() % 2 == 0 ? Optional.<Duration>empty() : Optional.of(Duration.ofMillis(prompt.sequence() * 997L));
            sent.add(new Asked(prompt, timeLeft));
            return random.act(prompt);
        }
    }
    @Test
    void theRunsMessagesGoThereAndBack() {
        // protocol 8 (ADR 0231): a run's setup, Pot payment, Stakes, repairs and holdings
        var setup = GameSetup.run(BracketKind.LEAGUE, 4, SeriesFormat.BO1);
        var view = new LobbyView(Optional.empty(), setup, LobbyPhase.GATHERING, List.of(), -1, Optional.empty());
        assertEquals(new Lobby(view), roundTrip(codec, ServerMessage.class, new Lobby(view)));
        var list = new DeckList(1, 2, List.of(3, 3, 4));
        var lineup = new SubmitLineup(List.of(new Built("Mine", list)), Optional.of(Stake.tradeUp(3, 4)));
        assertEquals(lineup, roundTrip(codec, ClientMessage.class, lineup));
        for (var message : List.<ClientMessage>of(new PutStake(Optional.of(Stake.of(7))), new PutStake(Optional.empty()),
                new RepairDeck("built-northern_realms", list))) {
            assertEquals(message, roundTrip(codec, ClientMessage.class, message));
        }
        var collection = new CardCollection(new CardStock(Map.of(5, 2)), new CardStock(Map.of(3, 1, 4, 2)));
        var holding = new HoldingState(new HoldingView(collection, 135,
                List.of(new RunDeck("built-northern_realms", "Mine", list, true))));
        assertEquals(holding, roundTrip(codec, ServerMessage.class, holding));
        var stakes = new StakeView(Optional.of(Band.II), new CardStock(Map.of(3, 1)), List.of(Stake.of(3)),
                Optional.of(Stake.of(3)), new Pair<>(true, true),
                Optional.of(new Escrow.Held(Band.II, Stake.of(3), Stake.tradeUp(8, 9))));
        var labels = new Pair<>(List.of(new DeckLabel("nr-siege", "Siege", Faction.NORTHERN_REALMS)),
                List.of(new DeckLabel("mo-swarm", "Swarm", Faction.MONSTERS)));
        var series = new SeriesState(new SeriesView(SeriesFormat.BO1, labels, new Pair<>(List.of(), List.of()),
                List.of(), SeriesStep.STAKES, Side.A, new Pair<>(true, true), Optional.empty(), Optional.empty(),
                Optional.empty(), new Pair<>(0, 0), Optional.of(stakes)));
        assertEquals(series, roundTrip(codec, ServerMessage.class, series));
        var declined = new StakeView(Optional.empty(), CardStock.EMPTY, List.of(), Optional.empty(),
                new Pair<>(true, false), Optional.of(new Escrow.Unstaked(Escrow.Why.DECLINED)));
        assertEquals(declined, roundTrip(codec, StakeView.class, declined));
        var cup = new CupState(new CupView(BracketKind.LEAGUE, SeriesFormat.BO1,
                List.of(new CupEntrant("Ann", Optional.empty(), false)), List.of(), List.of(), 0, true,
                Optional.of(new CupPot(List.of(3, 8, 9), List.of(0, 2), Map.of(0, List.of(8, 9), 2, List.of(3))))));
        assertEquals(cup, roundTrip(codec, ServerMessage.class, cup));
    }
}
