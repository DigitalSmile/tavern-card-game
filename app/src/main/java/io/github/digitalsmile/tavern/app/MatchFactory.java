package io.github.digitalsmile.tavern.app;

import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.app.character.AvatarSet;
import io.github.digitalsmile.tavern.app.character.SeatedCharacter;
import io.github.digitalsmile.tavern.app.character.StandIn;
import io.github.digitalsmile.tavern.app.flow.MatchDecks;
import io.github.digitalsmile.tavern.app.flow.MatchKind;
import io.github.digitalsmile.tavern.app.flow.MatchStart;
import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.MatchConfig;
import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.Opponent;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.random.RandomGameBooking;
import io.github.digitalsmile.tavern.app.random.RandomGamePlay;
import io.github.digitalsmile.tavern.app.random.RandomGameRun;
import io.github.digitalsmile.tavern.app.random.RandomGameStart;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.tournament.TournamentMatch;
import io.github.digitalsmile.tavern.app.tournament.WatchedMatch;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.cards.pool.PoolEntry;
import io.github.digitalsmile.tavern.cards.script.ScriptRegistry;
import io.github.digitalsmile.tavern.cards.starter.StarterDecks;
import io.github.digitalsmile.tavern.host.replay.ReplayAgent;
import io.github.digitalsmile.tavern.profile.random.Roller;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.save.SavedGame;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.profile.store.ProfileStoreException;
import io.github.digitalsmile.tavern.roster.build.CardRatings;
import io.github.digitalsmile.tavern.roster.build.CharacterDecks;
import io.github.digitalsmile.tavern.roster.build.ModernDecks;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.engine.Engine;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.run.store.RunStoreException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/// Makes the game's matches: the board's [MatchController] over a [MatchSession] for each kind of start
/// ([MatchKind]), and the `--autoplay` runs' starter-deck match. Every match has a Character across the
/// table (ADR 0162), a plain AI's a stand-in, and its card names in the settings' language.
///
/// The first match takes the `--seed` when there is one; every other match a new seed from the game's,
/// unless its start chose one. Its lines go to the game's logger.
final class MatchFactory {

    private static final Logger LOG = LoggerFactory.getLogger(TavernApp.class);

    private final CardData data;
    private final GameOptions options;
    private final RandomGenerator seeds;
    private final Function<Language, CardNames> cardNames;
    private final Supplier<AvatarSet> avatars;
    private final Supplier<FileProfileStore> profiles;
    private final Supplier<PremiumCards> videos;
    /// The decks of a Modern Random game (ADR 0182).
    private final Lazy<ModernDecks> modern;
    private int matches;

    /// @param data      the cards
    /// @param options   the command line's: the first seed, the opponent and its thinking, autoplay
    /// @param seeds     the seeds of the matches that choose none
    /// @param cardNames the cards' names and abilities in a language
    /// @param avatars   the Characters' avatars on the HUD (ADR 0136)
    /// @param profiles  the player's profile file, which a Random game books into (ADR 0101)
    /// @param videos    the premium cards' videos as the game found them: the cards that have one look so
    MatchFactory(CardData data, GameOptions options, RandomGenerator seeds, Function<Language, CardNames> cardNames,
                 Supplier<AvatarSet> avatars, Supplier<FileProfileStore> profiles, Supplier<PremiumCards> videos) {
        this.data = Objects.requireNonNull(data, "data");
        this.options = Objects.requireNonNull(options, "options");
        this.seeds = Objects.requireNonNull(seeds, "seeds");
        this.cardNames = Objects.requireNonNull(cardNames, "cardNames");
        this.avatars = Objects.requireNonNull(avatars, "avatars");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.videos = Objects.requireNonNull(videos, "videos");
        this.modern = Lazy.of(() -> new ModernDecks(new CharacterDecks(data.pool(), RuleSet.STANDARD,
                CardRatings.standard()), data.pool().collectible().map(PoolEntry::def).toList()));
    }

    /// What a start plays on the board.
    ///
    /// @param matches the next match with the settings: the first, then each "again"
    /// @param save    what keeps the match being played when the player leaves it, when anything does
    /// @param again   whether the result offers another match
    record Play(Function<Settings, MatchController> matches, Optional<Consumer<Replay>> save, boolean again) {
        Play {
            Objects.requireNonNull(matches, "matches");
            Objects.requireNonNull(save, "save");
        }
    }

    /// The matches of `start`'s kind: free play's and a Random game's offer "again", a Random game's and a
    /// Tournament Match keep the match on leaving, a Characters' Match watched does neither.
    Play play(MatchStart start) {
        return switch (start.kind()) {
            case MatchKind.Free free -> new Play(freePlay(start.decks(), free), Optional.empty(), true);
            case MatchKind.Random(var random) -> {
                var play = randomGame(random);
                yield new Play(play.matches(), Optional.of(play.save()), true);
            }
            case MatchKind.Tournament(var match) -> new Play(tournamentMatch(match),
                    Optional.of(replay -> match.session().progress(match.plan(), replay)), false);
            case MatchKind.Watch(var watched) -> new Play(watchedMatch(watched), Optional.empty(), false);
        };
    }

    /// A fresh match of the starter decks with `settings`: the `--autoplay` runs. A `--character` plays
    /// its own deck (ADR 0136).
    MatchController newMatch(Settings settings) {
        var pool = data.pool();
        var code = settings.language().code();
        var decks = options.character()
                .map(character -> new MatchDecks(StarterDecks.NORTHERN_REALMS.deck(pool),
                        StarterDecks.NORTHERN_REALMS.name(), character.deck().deck(pool), character.deck().name(code)))
                .orElseGet(() -> new MatchDecks(StarterDecks.NORTHERN_REALMS.deck(pool),
                        StarterDecks.NORTHERN_REALMS.name(), StarterDecks.NILFGAARD.deck(pool),
                        StarterDecks.NILFGAARD.name()));
        return newMatch(settings, decks, OptionalLong.empty(), options.opponent(), List.of(), Mode.CLASSIC);
    }

    /// A fresh match of `decks` against `opponent` with `settings`, playing `resume`, a saved match's
    /// actions, first (ADR 0102): the `given` seed, else the `--seed` one for the game's first match, else a
    /// new seed. A Modern match shows every card's back Neutral (ADR 0182).
    private MatchController newMatch(Settings settings, MatchDecks decks, OptionalLong given, Opponent opponent,
                                     List<Action> resume, Mode mode) {
        long seed = given.isPresent() ? given.getAsLong()
                : matches++ == 0 && options.seed().isPresent() ? options.seed().getAsLong() : seeds.nextLong();
        LOG.info("new match, seed {}, {} against {}, opponent {}", seed, decks.humanName(), decks.opponentName(),
                opponent.describe());
        var session = MatchSession.of(data, decks.human(), decks.opponent(), MatchConfig.tier1(seed)
                .withOpponent(opponent.thinking(options.think() * settings.difficulty().iterations()))
                .withAutoplay(options.autoplay()), resume);
        var language = settings.language();
        var looks = CardLooks.standard().faces(settings.cards()).premium(videos.get()::has);
        var controller = new MatchController(session, mode == Mode.MODERN ? looks.neutralBacks() : looks,
                new Lexicon(Texts.of(language), cardNames.apply(language)));
        var seated = switch (opponent) {
            case Opponent.OfCharacter(var character, var _, var _) -> Optional.of(character);
            case Opponent.OfTier _ -> StandIn.of(Roster.standard(), decks.opponent().leader().faction(), seed);
        };
        seated.ifPresent(character -> controller.seated(SeatedCharacter.of(character, avatars.get())));
        return controller;
    }

    /// The decks of a Modern Random game (ADR 0182), made once.
    ModernDecks modernDecks() {
        return modern.get();
    }

    /// Free play's matches of `decks` (ADR 0078): its seed for the first one, its opponent for all.
    Function<Settings, MatchController> freePlay(MatchDecks decks, MatchKind.Free free) {
        var first = new AtomicBoolean(true);
        return settings -> newMatch(settings, decks, first.getAndSet(false) ? free.seed() : OptionalLong.empty(),
                free.opponent(), List.of(), Mode.CLASSIC);
    }

    /// The matches of a Random game: the Character knows its Dossier, the end books the match into the
    /// Record and says what it booked under the result, and a saved game's first match goes on from its
    /// replay (ADR 0101, ADR 0102). Save and exit keeps the match being played in the profile.
    RandomGamePlay randomGame(RandomGameStart start) {
        var pool = data.pool();
        var profiles = this.profiles.get();
        var booking = new RandomGameBooking(profiles, new MatchReader(new Engine(ScriptRegistry.standard(), pool), pool));
        var run = new RandomGameRun(start, new Roller(Roster.standard(), DeckPool.standard()), booking, seeds);
        var resume = new AtomicReference<>(start.resume());
        Function<Settings, MatchController> matches = settings -> {
            var roll = run.get();
            var code = settings.language().code();
            var opponent = roll.opponent();
            var known = Opponent.of(opponent, booking.record().dossier(opponent.id()));
            var saved = resume.getAndSet(Optional.empty());
            var decks = saved.map(replay -> new MatchDecks(replay.deck0().resolve(pool), roll.deck().name(code),
                            replay.deck1().resolve(pool), opponent.deck().name(code)))
                    .orElseGet(() -> start.mode() == Mode.MODERN
                            ? new MatchDecks(modernDecks().player(roll.deck()), roll.deck().name(code),
                            modernDecks().character(opponent), opponent.deck().name(code))
                            : new MatchDecks(roll.deck().deck(pool), roll.deck().name(code),
                            opponent.deck().deck(pool), opponent.deck().name(code)));
            var seed = saved.map(replay -> OptionalLong.of(replay.seed())).orElse(OptionalLong.empty());
            var actions = saved.map(Replay::actions).orElse(List.of());
            return newMatch(settings, decks, seed, known, actions, start.mode())
                    .onEnd(replay -> booking.book(replay, opponent, roll.deck().faction(), settings.difficulty(),
                            start.mode()).lines(Texts.of(settings.language()), opponent));
        };
        Consumer<Replay> save = replay -> {
            var roll = run.current();
            var kept = new SavedGame(roll.opponent().id(), roll.deck().id(), run.filters(), run.mode(), replay,
                    Instant.now());
            try {
                profiles.update(profile -> profile.withSave(Optional.of(kept)));
                LOG.info("kept the Random game against {} after {} actions", roll.opponent().id(),
                        replay.actions().size());
            } catch (ProfileStoreException e) {
                LOG.warn("cannot keep the Random game: {}", e.getMessage());
            }
        };
        return new RandomGamePlay(matches, save);
    }

    /// The player's Tournament Match (ADR 0169): the plan's seed and decks, from where a saved Run left it,
    /// against the Character knowing its Dossier; its end books it into the Run and says what it booked.
    Function<Settings, MatchController> tournamentMatch(TournamentMatch match) {
        var pool = data.pool();
        var plan = match.plan();
        var session = match.session();
        return settings -> {
            var code = settings.language().code();
            var decks = new MatchDecks(plan.playerDeck().deck(pool), plan.playerDeck().name(code),
                    plan.opponentDeck().deck(pool), plan.opponentDeck().name(code));
            var known = Opponent.of(plan.opponent(), session.record().dossier(plan.opponent().id()));
            var actions = plan.resume().map(saved -> saved.replay().actions()).orElse(List.of());
            return newMatch(settings, decks, OptionalLong.of(plan.seed()), known, actions, Mode.CLASSIC).onEnd(replay -> {
                var texts = Texts.of(settings.language());
                try {
                    return TournamentMatch.lines(session.played(plan, replay, settings.difficulty()), plan.opponent(),
                            session.run().mode(), texts);
                } catch (ProfileStoreException | RunStoreException e) {
                    LOG.warn("cannot book the Tournament's match: {}", e.getMessage());
                    return List.of(texts.get(MatchMsg.RESULT_NOT_KEPT));
                }
            });
        };
    }

    /// A Characters' Match played back (ADR 0179): both Seats answer from its replay, the table seen from the
    /// first, the Character across on the HUD; nothing is booked.
    Function<Settings, MatchController> watchedMatch(WatchedMatch watched) {
        var pool = data.pool();
        return settings -> {
            var engine = new Engine(ScriptRegistry.standard(), pool);
            var replay = watched.replay();
            var session = new MatchSession(engine, replay.setup(pool), ReplayAgent.of(replay),
                    Optional.of(ReplayAgent.of(replay)), seeds.nextLong());
            var language = settings.language();
            var controller = new MatchController(session, CardLooks.standard().faces(settings.cards())
                    .premium(videos.get()::has), new Lexicon(Texts.of(language), cardNames.apply(language)));
            controller.seated(SeatedCharacter.of(watched.second(), avatars.get()));
            return controller;
        };
    }
}
