package io.github.digitalsmile.gwent.app;

import dev.goldberry.Application;
import dev.goldberry.Goldberry;
import dev.goldberry.Host;
import dev.goldberry.bind.Subscription;
import dev.goldberry.css.Stylesheet;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.input.cursor.CursorImage;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.text.font.FontSource;
import dev.goldberry.widget.Widget;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.card.CardLooks;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.card.face.FaceAssets;
import io.github.digitalsmile.gwent.app.card.face.FaceCache;
import io.github.digitalsmile.gwent.app.card.face.FaceComposer;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.character.SeatedCharacter;
import io.github.digitalsmile.gwent.app.character.StandIn;
import io.github.digitalsmile.gwent.app.cursor.CursorSet;
import io.github.digitalsmile.gwent.app.flow.FlowController;
import io.github.digitalsmile.gwent.app.flow.FlowScreen;
import io.github.digitalsmile.gwent.app.flow.MatchDecks;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.i18n.Lexicon;
import io.github.digitalsmile.gwent.app.i18n.Msg;
import io.github.digitalsmile.gwent.app.i18n.Texts;
import io.github.digitalsmile.gwent.app.lab.LabEntries;
import io.github.digitalsmile.gwent.app.lab.LabScreen;
import io.github.digitalsmile.gwent.app.loading.GameAssets;
import io.github.digitalsmile.gwent.app.loading.LoadingScreen;
import io.github.digitalsmile.gwent.app.loading.Preload;
import io.github.digitalsmile.gwent.app.loading.PreloadPlan;
import io.github.digitalsmile.gwent.app.match.MatchConfig;
import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.match.inspect.Inspector;
import io.github.digitalsmile.gwent.app.match.overlay.OverlayInks;
import io.github.digitalsmile.gwent.app.match.screen.AiRunner;
import io.github.digitalsmile.gwent.app.match.screen.BoardPlates;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.match.screen.MatchScreen;
import io.github.digitalsmile.gwent.app.premium.PremiumAssets;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.premium.PremiumVideos;
import io.github.digitalsmile.gwent.app.random.RandomGameBooking;
import io.github.digitalsmile.gwent.app.random.RandomGamePlay;
import io.github.digitalsmile.gwent.app.random.RandomGameRun;
import io.github.digitalsmile.gwent.app.random.RandomGameStart;
import io.github.digitalsmile.gwent.app.tournament.TournamentMatch;
import io.github.digitalsmile.gwent.app.settings.DisplayMode;
import io.github.digitalsmile.gwent.app.settings.PreferencesStore;
import io.github.digitalsmile.gwent.app.settings.RecordSettingsStore;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.app.spike.SpikeA;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import io.github.digitalsmile.gwent.app.theme.kit.UiKit;
import io.github.digitalsmile.gwent.app.tournament.WatchedMatch;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.pool.PoolEntry;
import io.github.digitalsmile.gwent.cards.script.ScriptRegistry;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.host.replay.ReplayAgent;
import io.github.digitalsmile.gwent.profile.random.Roller;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.save.SavedGame;
import io.github.digitalsmile.gwent.profile.store.FileProfileStore;
import io.github.digitalsmile.gwent.profile.store.ProfileStoreException;
import io.github.digitalsmile.gwent.render.board.art.BoardArtLoader;
import io.github.digitalsmile.gwent.render.menu.BackdropLoader;
import io.github.digitalsmile.gwent.render.menu.BackdropManifest;
import io.github.digitalsmile.gwent.render.menu.MenuBackdrop;
import io.github.digitalsmile.gwent.render.board.art.BoardArtManifest;
import io.github.digitalsmile.gwent.render.board.art.BoardArtProvider;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.roster.build.CardRatings;
import io.github.digitalsmile.gwent.roster.build.CharacterDecks;
import io.github.digitalsmile.gwent.roster.build.ModernDecks;
import io.github.digitalsmile.gwent.roster.character.Roster;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import io.github.digitalsmile.gwent.roster.dossier.MatchReader;
import io.github.digitalsmile.gwent.tournament.run.store.FileRunStore;
import io.github.digitalsmile.gwent.tournament.run.store.RunCodec;
import io.github.digitalsmile.gwent.tournament.run.store.RunStoreException;
import io.github.digitalsmile.gwent.rules.action.Action;
import io.github.digitalsmile.gwent.rules.engine.Engine;
import io.github.digitalsmile.gwent.rules.replay.Replay;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/// The game (ADR 0043): matches on the 3D board against a Character or a plain AI. It opens on the
/// loading screen (ADR 0092), then the main menu (ADR 0096): New game (Random game, Tournament and
/// Free play; Multiplayer is shown but cannot be pressed yet), Decks, Load, Settings and Quit.
///
/// `./gradlew run`, or with arguments: `--args='--seed=42 --ai=random'` ([GameOptions]);
/// `--args=--spike` runs the demo board of [SpikeA] instead, `--args=--lab` the VFX lab (ADR 0071);
/// The game opens fullscreen over a maximized window, F11 toggling it; `--windowed` opens a
/// 1600 × 900 window (ADR 0081). `--autoplay --frames=N --capture=<png>`
/// lets a match play itself and photographs its last frame, widgets and all (Goldberry's launcher,
/// ADR 0047).
public final class GwentApp implements Application {

    private static final Logger LOG = LoggerFactory.getLogger(GwentApp.class);
    /// The key that goes in and out of fullscreen.
    static final String FULLSCREEN_KEY = "F11";

    private final CardData data;
    private final GameOptions options;
    private final RandomGenerator seeds;
    private final Map<Language, CardNames> names = new EnumMap<>(Language.class);
    /// The dump, looked for once.
    private final Optional<FaceAssets> assets = FaceAssets.locate();
    /// The premium bake in it (ADR 0072).
    private final PremiumAssets premium = assets.map(found -> PremiumAssets.in(found.root())).orElse(PremiumAssets.NONE);
    private PremiumCards videos = PremiumCards.NONE;
    /// The boards' pictures (ADR 0117), made at the first match.
    private BoardArtProvider boardArt;
    /// The window's host, from [#start] on: what Exit closes.
    private Optional<Host> host = Optional.empty();
    /// Logs the window going in and out of fullscreen.
    private Subscription fullscreen = () -> {
    };
    private int matches;
    /// The Characters' avatars (ADR 0136), looked for once.
    private final AtomicReference<AvatarSet> avatars = new AtomicReference<>();
    private final AtomicReference<FileProfileStore> profiles = new AtomicReference<>();
    private final AtomicReference<SettingsStore> settingsStore = new AtomicReference<>();
    private final AtomicReference<BoardPlates> plates = new AtomicReference<>();
    private final AtomicReference<ModernDecks> modern = new AtomicReference<>();
    /// The longest the loading screen waits before the main menu shows anyway (ADR 0092).
    static final Duration PRELOAD_LIMIT = Duration.ofSeconds(20);

    public GwentApp(CardData data, GameOptions options, RandomGenerator seeds) {
        this.data = Objects.requireNonNull(data, "data");
        this.options = Objects.requireNonNull(options, "options");
        this.seeds = Objects.requireNonNull(seeds, "seeds");
    }

    public static void main(String[] args) {
        var options = GameOptions.parse(args);
        if (options.spike()) {
            SpikeA.main(args);
            return;
        }
        Goldberry.launch(new GwentApp(CardData.standard(), options, RandomGenerator.getDefault()), args);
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
        return newMatch(settings, decks, OptionalLong.empty(), options.opponent());
    }

    /// A fresh match of `decks` against `opponent` with `settings`: the `seed` given, else the
    /// `--seed` one first, else a new seed each time.
    MatchController newMatch(Settings settings, MatchDecks decks, OptionalLong given, Opponent opponent) {
        return newMatch(settings, decks, given, opponent, List.of());
    }

    /// Like [#newMatch(Settings, MatchDecks, OptionalLong, Opponent)], playing `resume`, a saved match's
    /// actions, first (ADR 0102).
    MatchController newMatch(Settings settings, MatchDecks decks, OptionalLong given, Opponent opponent,
                             List<Action> resume) {
        return newMatch(settings, decks, given, opponent, resume, Mode.CLASSIC);
    }

    /// Like [#newMatch(Settings, MatchDecks, OptionalLong, Opponent, List)], in `mode`: a Modern match shows
    /// every card's back Neutral (ADR 0182).
    MatchController newMatch(Settings settings, MatchDecks decks, OptionalLong given, Opponent opponent,
                             List<Action> resume, Mode mode) {
        long seed = given.isPresent() ? given.getAsLong()
                : matches++ == 0 && options.seed().isPresent() ? options.seed().getAsLong() : seeds.nextLong();
        LOG.info("new match, seed {}, {} against {}, opponent {}", seed, decks.humanName(), decks.opponentName(),
                opponent.describe());
        var session = MatchSession.of(data, decks.human(), decks.opponent(), MatchConfig.tier1(seed)
                .withOpponent(opponent.thinking(options.think() * settings.difficulty().iterations()))
                .withAutoplay(options.autoplay()), resume);
        var language = settings.language();
        var looks = CardLooks.standard().faces(settings.cards()).premium(videos::has);
        var controller = new MatchController(session, mode == Mode.MODERN ? looks.neutralBacks() : looks,
                new Lexicon(Texts.of(language), cardNames(language)));
        // Every match has a Character across the table (ADR 0162): a plain AI's is a stand-in.
        var seated = switch (opponent) {
            case Opponent.OfCharacter(var character, var _, var _) -> Optional.of(character);
            case Opponent.OfTier _ -> StandIn.of(Roster.standard(), decks.opponent().leader().faction(), seed);
        };
        seated.ifPresent(character -> controller.seated(SeatedCharacter.of(character, avatars())));
        return controller;
    }

    /// The decks of a Modern Random game (ADR 0182), made once.
    ModernDecks modernDecks() {
        return modern.updateAndGet(found -> found != null ? found : new ModernDecks(new CharacterDecks(data.pool(),
                RuleSet.STANDARD, CardRatings.standard()), data.pool().collectible().map(PoolEntry::def).toList()));
    }

    /// The Characters' avatars in the art set, when it has them (ADR 0136).
    AvatarSet avatars() {
        return avatars.updateAndGet(found -> found != null ? found : locateAvatars());
    }

    private static AvatarSet locateAvatars() {
        try {
            var found = AvatarSet.locate();
            if (found.isEmpty()) {
                LOG.info("no Characters' avatars (-D{}, {} or ./assets-local/game): the HUD names them alone",
                        BoardArtManifest.PROPERTY, BoardArtManifest.ENVIRONMENT);
            } else {
                LOG.info("{} Characters' avatars", found.avatars().size());
            }
            return found;
        } catch (RuntimeException e) {
            LOG.warn("cannot read the Characters' avatars: {}", e.getMessage());
            return AvatarSet.EMPTY;
        }
    }

    /// The cards' names and abilities in `language`, made once.
    CardNames cardNames(Language language) {
        return names.computeIfAbsent(language, value -> CardNames.of(data, value));
    }

    /// The player's profile file, which holds the Record (ADR 0100).
    private FileProfileStore profiles() {
        return profiles.updateAndGet(found -> found != null ? found : FileProfileStore.user());
    }

    /// The settings in the Record, imported once from the Java preferences (ADR 0100); a run that plays
    /// itself reads them and keeps nothing.
    private SettingsStore stored() {
        return settingsStore.updateAndGet(found -> found != null ? found
                : new RecordSettingsStore(profiles(), PreferencesStore.user(), !options.autoplay()));
    }

    /// The player's stored settings, with this run's options over them.
    SettingsStore settings() {
        return stored().overriding(stored -> {
            var settings = options.language().map(stored::withLanguage).orElse(stored);
            settings = options.cards().map(settings::withCards).orElse(settings);
            return options.premium().map(settings::withPremium).orElse(settings);
        });
    }

    /// The board's render features: the command line's, or the stored tier (ADR 0097).
    Quality quality() {
        return options.quality(settings().load());
    }

    /// The cards' faces: art and frame from the asset dump when it is there (ADR 0049); a card whose
    /// art is a placeholder takes its still from its premium video (ADR 0072).
    CardFaces faces() {
        if (assets.isEmpty()) {
            LOG.info("no asset dump (-D{}, {} or ./dump): the cards' artwork shows names only",
                    FaceAssets.PROPERTY, FaceAssets.ENVIRONMENT);
        }
        return FaceCache.of(new FaceComposer(assets, premium::placeholderStill), id -> data.pool().find(id));
    }

    /// The UI kit's plates painted over the board (ADR 0164), made once: their pictures load once.
    BoardPlates plates() {
        return plates.updateAndGet(found -> found != null ? found : BoardPlates.of(GwentStyle.kit()));
    }

    /// The boards' pictures (ADR 0117): the art set's when it is there, decoded on two daemon threads;
    /// else every match is on the blockout.
    BoardArtProvider boards() {
        if (boardArt == null) {
            boardArt = locateBoards();
        }
        return boardArt;
    }

    /// The menus' animated backdrop (ADR 0130), when the art set has its rooms: one for the loading
    /// screen and the menus, motes drifting where the quality has bloom; a still when the desktop asks
    /// for less movement (ADR 0131).
    private Optional<Canvas3dRenderer> backdrop(Optional<BackdropLoader> loader) {
        boolean still = host.flatMap(Host::reducedMotion).orElse(false);
        loader.ifPresent(found -> LOG.info("menu backdrops: {}{}", found.count(),
                still ? ", a still (reduced motion)" : ""));
        return loader.map(found -> new MenuBackdrop(found, quality().bloom(), still));
    }

    /// The menus' backdrops decoded on two daemon threads, when the art set has its rooms.
    private static Optional<BackdropLoader> backdrops() {
        try {
            var manifest = BackdropManifest.locate();
            if (manifest.isEmpty()) {
                LOG.info("no menu backdrops (-D{}, {} or ./assets-local/game): the menus are on their dark colour",
                        BoardArtManifest.PROPERTY, BoardArtManifest.ENVIRONMENT);
                return Optional.empty();
            }
            return Optional.of(new BackdropLoader(manifest.get(), Executors.newFixedThreadPool(2,
                    Thread.ofPlatform().daemon().priority(Thread.NORM_PRIORITY - 1).name("backdrop-", 0).factory()),
                    failure -> LOG.warn("cannot read a menu backdrop: {}", failure.getMessage())));
        } catch (IOException | RuntimeException e) {
            LOG.warn("cannot read the menu backdrops' manifest: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private static BoardArtProvider locateBoards() {
        try {
            var manifest = BoardArtManifest.locate();
            if (manifest.isEmpty()) {
                LOG.info("no board art (-D{}, {} or ./assets-local/game): every match is on the blockout board",
                        BoardArtManifest.PROPERTY, BoardArtManifest.ENVIRONMENT);
                return BoardArtProvider.NONE;
            }
            LOG.info("board art at {}: {} boards", manifest.get().root(), manifest.get().boards().size());
            return new BoardArtLoader(manifest.get(), Executors.newFixedThreadPool(2,
                    Thread.ofPlatform().daemon().priority(Thread.NORM_PRIORITY - 1).name("board-art-", 0).factory()),
                    failure -> LOG.warn("cannot read a board's art: {}", failure.getMessage()));
        } catch (IOException | RuntimeException e) {
            LOG.warn("cannot read the board art's manifest: {}; every match is on the blockout board", e.getMessage());
            return BoardArtProvider.NONE;
        }
    }

    /// The premium cards' videos (ADR 0072): the bake's board streams, as many at once as the quality
    /// shows.
    PremiumCards videos() {
        if (!premium.present()) {
            LOG.info("no premium bake ({}/{}): every card shows its still", "<dump>", PremiumAssets.DIRECTORY);
            return PremiumCards.NONE;
        }
        LOG.info("premium bake at {}: {} cards, {} videos at once", premium.directory(), premium.catalog().size(),
                quality().videos());
        return PremiumVideos.of(premium, quality(), Settings.DEFAULT.premium());
    }

    @Override
    public Widget root() {
        if (options.lab().isPresent()) {
            var lab = options.lab().get();
            var entries = LabEntries.locate(lab.entries(), Path.of(""));
            LOG.info("VFX lab, entries {}", entries.directory().map(Object::toString).orElse("bundled"));
            return new LabScreen(entries, id -> data.pool().find(id), data::name, faces(), quality(), lab.card());
        }
        videos = videos();
        var faces = faces();
        if (options.autoplay()) {
            // A match that plays itself (captures, ADR 0047) starts at once and never touches the profile.
            return matchScreen(this::newMatch, faces, Optional.empty());
        }
        var profiles = profiles();
        LOG.info("profile {}", profiles.file());
        var inks = LabelInks.of(ColorTokens.bundled());
        var loader = backdrops();
        var backdrop = backdrop(loader);
        // The Tournament's Run in its own file beside the profile (ADR 0168, ADR 0169).
        var runs = FileRunStore.beside(profiles.file(), new RunCodec(Roster.standard(), DeckPool.standard()));
        // The factions' crests and the leaders' art of the pages before a game (ADR 0189).
        var art = MenuArt.of(assets, id -> data.pool().find(id));
        Supplier<Widget> home = () -> new FlowScreen(() -> new FlowController(profiles, data.pool(), RuleSet.STANDARD)
                .withRuns(runs, 1), settings(), this::cardNames, start -> matchScreen(start, faces), faces,
                inks, this::exit, this::display, backdrop, avatars(), art, videos);
        var stored = settings().load();
        // Everything the menu and its first match show, read before the menu (ADR 0092, ADR 0134): the
        // cards' faces when they are drawn with art, the backdrops, the boards, the UI kit and the
        // Characters' avatars (ADR 0136).
        var looks = CardLooks.standard().faces(CardStyle.ARTWORK).premium(videos::has);
        var plan = PreloadPlan.forMenu(new FlowController(profiles, data.pool(), RuleSet.STANDARD),
                id -> data.pool().find(id), looks, def -> InspectView.marks(Inspector.printed(def), inks));
        if (!faces.hasArtwork() || stored.cards() != CardStyle.ARTWORK) {
            plan = plan.withoutFaces();
        }
        var assets = new GameAssets(faces, plan, loader, boards(), GwentStyle.kit().map(UiKit::pictures).orElse(List.of()),
                UiKit::preload, avatars().of(Roster.standard()), AvatarView::preload);
        var parts = assets.parts();
        if (parts.isEmpty()) {
            return home.get();
        }
        LOG.info("preloading {}", Preload.kinds(parts));
        Supplier<Preload> preload = () -> {
            long began = System.nanoTime();
            var started = Preload.start(parts);
            started.finished().thenRun(() -> LOG.info("preloaded {} things in {} ms", parts.size(),
                    (System.nanoTime() - began) / 1_000_000));
            return started;
        };
        return new LoadingScreen(preload, home, Texts.of(stored.language()), PRELOAD_LIMIT, Goldberry.ui(), backdrop);
    }

    /// The matches of free play's `start`: its seed for the first one (ADR 0078), its opponent or the
    /// game's.
    private Function<Settings, MatchController> match(FlowScreen.MatchStart start) {
        var first = new AtomicBoolean(true);
        var opponent = start.opponent().orElseGet(options::opponent);
        return settings -> newMatch(settings, start.decks(), first.getAndSet(false) ? start.seed() : OptionalLong.empty(),
                opponent);
    }

    /// The matches of a Classic Random game: the Character knows its Dossier, the end books the match into
    /// the Record and says what it booked under the result, and a saved game's first match goes on from
    /// its replay (ADR 0101, ADR 0102). Save and exit keeps the match being played in the profile.
    RandomGamePlay randomGame(RandomGameStart start) {
        var pool = data.pool();
        var profiles = profiles();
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

    /// The board with a match from `newMatch`; `leave`, when present, goes back to the main menu.
    private MatchScreen matchScreen(Function<Settings, MatchController> newMatch, CardFaces faces,
                                    Optional<Runnable> leave) {
        return matchScreen(newMatch, faces, leave, Optional.empty());
    }

    /// The board for a match the menus start: a Random game's, which books and can be kept, or free
    /// play's.
    private MatchScreen matchScreen(FlowScreen.MatchStart start, CardFaces faces) {
        var leave = Optional.of(start.leave());
        if (start.tournament().isPresent()) {
            var match = start.tournament().get();
            return matchScreen(tournamentMatch(match), faces, leave, Optional.of(replay -> match.session()
                    .progress(match.plan(), replay)), false);
        }
        if (start.watch().isPresent()) {
            return matchScreen(watchedMatch(start.watch().get()), faces, leave, Optional.empty(), false);
        }
        if (start.random().isPresent()) {
            var play = randomGame(start.random().get());
            return matchScreen(play.matches(), faces, leave, Optional.of(play.save()));
        }
        return matchScreen(match(start), faces, leave);
    }

    private MatchScreen matchScreen(Function<Settings, MatchController> newMatch, CardFaces faces,
                                    Optional<Runnable> leave, Optional<Consumer<Replay>> save) {
        return matchScreen(newMatch, faces, leave, save, true);
    }

    private MatchScreen matchScreen(Function<Settings, MatchController> newMatch, CardFaces faces,
                                    Optional<Runnable> leave, Optional<Consumer<Replay>> save, boolean again) {
        var tokens = ColorTokens.bundled();
        return new MatchScreen(newMatch, AiRunner.background(options.aiPace()), LabelInks.of(tokens),
                OverlayInks.of(tokens), MotionTokens.bundled().withSpeed(options.speed(settings().load())), settings(),
                this::cardNames, faces, quality(), videos, boards(), plates(), leave, Optional.of(this::exit), save, again);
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
            return newMatch(settings, decks, OptionalLong.of(plan.seed()), known, actions).onEnd(replay -> {
                var texts = Texts.of(settings.language());
                try {
                    return TournamentMatch.lines(session.played(plan, replay, settings.difficulty()), plan.opponent(),
                            session.run().mode(), texts);
                } catch (ProfileStoreException | RunStoreException e) {
                    LOG.warn("cannot book the Tournament's match: {}", e.getMessage());
                    return List.of(texts.get(Msg.RESULT_NOT_KEPT));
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
                    .premium(videos::has), new Lexicon(Texts.of(language), cardNames(language)));
            controller.seated(SeatedCharacter.of(watched.second(), avatars()));
            return controller;
        };
    }

    @Override
    public String title() {
        return "Gwent";
    }

    @Override
    public LogicalSize size() {
        return LogicalSize.of(1600, 900);
    }

    /// A maximized window under the fullscreen, so leaving fullscreen leaves the whole work area
    /// (ADR 0081); `--windowed` and the launcher's captures keep [#size()].
    @Override
    public boolean maximized() {
        return !options.windowed();
    }

    /// Opens fullscreen unless windowed (ADR 0081) or the stored display mode is a window (ADR 0097);
    /// F11 goes in and out of it, and the display mode follows it.
    @Override
    public void start(Host host) {
        this.host = Optional.of(host);
        host.shortcut(FULLSCREEN_KEY, () -> host.setFullscreen(!host.isFullscreen()));
        fullscreen = host.onFullscreenChanged(on -> {
            LOG.info("{}", on ? "fullscreen (" + FULLSCREEN_KEY + " for a window)"
                    : "windowed (" + FULLSCREEN_KEY + " for fullscreen)");
            if (!options.windowed()) {
                var kept = stored();
                kept.save(kept.load().withDisplay(on ? DisplayMode.FULLSCREEN : DisplayMode.WINDOW));
            }
        });
        if (!options.windowed()) {
            display(settings().load().display());
        }
    }

    /// The owner's cursors (ADR 0135, ADR 0164): every shape of `assets-local/cursors` at every size, for
    /// Goldberry to show in place of the platform's; none when the set is missing or cannot be read, so
    /// the platform's shapes stay.
    @Override
    public List<CursorImage> cursors() {
        try {
            var found = CursorSet.locate();
            if (found.isEmpty()) {
                LOG.info("no cursor pictures (-D{}, {} or ./assets-local/cursors)", CursorSet.PROPERTY,
                        CursorSet.ENVIRONMENT);
                return List.of();
            }
            var images = found.get().images();
            LOG.info("cursor pictures: {} shapes, {} pictures, at {}", found.get().cursors().size(), images.size(),
                    found.get().root());
            return images;
        } catch (IOException | RuntimeException e) {
            LOG.warn("cannot read the cursors: {}", e.getMessage());
            return List.of();
        }
    }

    /// Puts the window in `mode`: fullscreen where the platform can, the maximized window otherwise.
    void display(DisplayMode mode) {
        host.ifPresent(found -> {
            if (mode == DisplayMode.FULLSCREEN && !found.canFullscreen()) {
                LOG.info("this platform's window cannot go fullscreen: maximized");
            } else if (found.isFullscreen() != (mode == DisplayMode.FULLSCREEN)) {
                found.setFullscreen(mode == DisplayMode.FULLSCREEN);
            }
        });
    }

    /// Quits the game (ADR 0082): closes the window, which ends Goldberry's event loop.
    void exit() {
        host.ifPresent(found -> found.window().close());
    }

    @Override
    public void stop() {
        fullscreen.close();
    }

    @Override
    public List<Stylesheet> stylesheets() {
        return GwentStyle.stylesheets();
    }

    /// Spectral SC and Spectral (ADR 0132): the stylesheets name them for the display and the text.
    @Override
    public List<FontSource> fonts() {
        var missing = GameFace.missing();
        if (!missing.isEmpty()) {
            LOG.warn("the game's faces are not among the resources ({}): their text is drawn in Inter", missing);
        }
        return GameFace.sources();
    }
}
