package io.github.digitalsmile.tavern.app;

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
import io.github.digitalsmile.tavern.app.art.MenuArt;
import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.card.face.FaceAssets;
import io.github.digitalsmile.tavern.app.card.face.FaceCache;
import io.github.digitalsmile.tavern.app.card.face.FaceComposer;
import io.github.digitalsmile.tavern.app.character.AvatarSet;
import io.github.digitalsmile.tavern.app.character.AvatarView;
import io.github.digitalsmile.tavern.app.debug.PerformanceHud;
import io.github.digitalsmile.tavern.app.flow.FlowController;
import io.github.digitalsmile.tavern.app.flow.FlowScreen;
import io.github.digitalsmile.tavern.app.flow.MatchStart;
import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.lab.LabEntries;
import io.github.digitalsmile.tavern.app.lab.LabScreen;
import io.github.digitalsmile.tavern.app.loading.AssetLocator;
import io.github.digitalsmile.tavern.app.loading.GameAssets;
import io.github.digitalsmile.tavern.app.loading.LoadingScreen;
import io.github.digitalsmile.tavern.app.loading.Preload;
import io.github.digitalsmile.tavern.app.loading.PreloadPlan;
import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.match.inspect.Inspector;
import io.github.digitalsmile.tavern.app.match.overlay.OverlayInks;
import io.github.digitalsmile.tavern.app.match.screen.AiRunner;
import io.github.digitalsmile.tavern.app.match.screen.BoardPlates;
import io.github.digitalsmile.tavern.app.match.screen.InspectView;
import io.github.digitalsmile.tavern.app.match.screen.LabelInks;
import io.github.digitalsmile.tavern.app.match.screen.MatchScreen;
import io.github.digitalsmile.tavern.app.premium.PremiumAssets;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.settings.DisplayMode;
import io.github.digitalsmile.tavern.app.settings.PreferencesStore;
import io.github.digitalsmile.tavern.app.settings.RecordSettingsStore;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.settings.SettingsStore;
import io.github.digitalsmile.tavern.app.theme.TavernStyle;
import io.github.digitalsmile.tavern.app.theme.kit.UiKit;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.profile.store.FileProfileStore;
import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.menu.BackdropLoader;
import io.github.digitalsmile.tavern.render.menu.MenuBackdrop;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import io.github.digitalsmile.tavern.roster.character.Roster;
import io.github.digitalsmile.tavern.roster.deck.DeckPool;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import io.github.digitalsmile.tavern.tournament.run.store.FileRunStore;
import io.github.digitalsmile.tavern.tournament.run.store.RunCodec;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.file.Path;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;

/// The game (ADR 0043): matches on the 3D board against a Character or a plain AI. It opens on the
/// loading screen (ADR 0092), then the main menu (ADR 0096): New game (Random game, Tournament and
/// Free play; Multiplayer is shown but cannot be pressed yet), Decks, Load, Settings and Quit.
///
/// `./gradlew run`, or with arguments: `--args='--seed=42 --ai=random'` ([GameOptions]);
/// `--args=--lab` runs the VFX lab instead (ADR 0071).
/// The game opens fullscreen over a maximized window, F11 toggling it; `--windowed` opens a
/// 1600 × 900 window (ADR 0081). `--autoplay --frames=N --capture=<png>`
/// lets a match play itself and photographs its last frame, widgets and all (Goldberry's launcher,
/// ADR 0047).
///
/// This class puts the game together: its files come from an [AssetLocator], its matches from a
/// [MatchFactory], and what is looked for or read once is kept [Lazy].
public final class TavernApp implements Application {

    private static final Logger LOG = LoggerFactory.getLogger(TavernApp.class);
    /// The key that goes in and out of fullscreen.
    static final String FULLSCREEN_KEY = "F11";
    /// The longest the loading screen waits before the main menu shows anyway (ADR 0092).
    static final Duration PRELOAD_LIMIT = Duration.ofSeconds(20);

    private final CardData data;
    private final GameOptions options;
    private final Map<Language, CardNames> names = new EnumMap<>(Language.class);
    /// Finds the game's files and says what it found, in this class's log.
    private final AssetLocator locator = new AssetLocator(LOG);
    /// The dump, looked for once.
    private final Optional<FaceAssets> assets = locator.dump();
    /// The premium bake in it (ADR 0072).
    private final PremiumAssets premium = locator.premium(assets);
    /// The premium cards' videos, from [#root] on.
    private PremiumCards videos = PremiumCards.NONE;
    /// The window's host, from [#start] on: what Exit closes.
    private Optional<Host> host = Optional.empty();
    /// Logs the window going in and out of fullscreen.
    private Subscription fullscreen = () -> {
    };
    /// The Characters' avatars (ADR 0136).
    private final Lazy<AvatarSet> avatars = Lazy.of(locator::avatars);
    /// The player's profile file, which holds the Record (ADR 0100).
    private final Lazy<FileProfileStore> profiles = Lazy.of(FileProfileStore::user);
    /// The settings in the Record, imported once from the Java preferences (ADR 0100); a run that plays
    /// itself reads them and keeps nothing.
    private final Lazy<SettingsStore> stored;
    /// The UI kit's plates painted over the board (ADR 0164): their pictures load once.
    private final Lazy<BoardPlates> plates = Lazy.of(() -> BoardPlates.of(TavernStyle.kit()));
    /// The boards' pictures (ADR 0117), found at the preload or the first match.
    private final Lazy<BoardArtProvider> boards = Lazy.of(locator::boards);
    private final MatchFactory matches;

    public TavernApp(CardData data, GameOptions options, RandomGenerator seeds) {
        this.data = Objects.requireNonNull(data, "data");
        this.options = Objects.requireNonNull(options, "options");
        this.stored = Lazy.of(() -> new RecordSettingsStore(profiles.get(), PreferencesStore.user(),
                !options.autoplay()));
        this.matches = new MatchFactory(data, options, Objects.requireNonNull(seeds, "seeds"), this::cardNames,
                avatars, profiles, () -> videos);
    }

    public static void main(String[] args) {
        var options = GameOptions.parse(args);
        Goldberry.launch(new TavernApp(CardData.standard(), options, RandomGenerator.getDefault()), args);
    }

    /// The game's matches, as the menus and the `--autoplay` runs start them.
    MatchFactory matches() {
        return matches;
    }

    /// The Characters' avatars in the art set, when it has them (ADR 0136), looked for once.
    AvatarSet avatars() {
        return avatars.get();
    }

    /// The cards' names and abilities in `language`, made once.
    CardNames cardNames(Language language) {
        return names.computeIfAbsent(language, value -> CardNames.of(data, value));
    }

    /// The player's stored settings, with this run's options over them.
    SettingsStore settings() {
        return stored.get().overriding(stored -> {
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
            locator.missing(AssetLocator.DUMP);
        }
        return FaceCache.of(new FaceComposer(assets, premium::placeholderStill), id -> data.pool().find(id));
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

    @Override
    public Widget root() {
        if (options.lab().isPresent()) {
            var lab = options.lab().get();
            var entries = LabEntries.locate(lab.entries(), Path.of(""));
            LOG.info("VFX lab, entries {}", entries.directory().map(Object::toString).orElse("bundled"));
            return new LabScreen(entries, id -> data.pool().find(id), data::name, faces(), quality(), lab.card());
        }
        videos = locator.videos(premium, this::quality);
        var faces = faces();
        if (options.autoplay()) {
            // A match that plays itself (captures, ADR 0047) starts at once and never touches the profile.
            return matchScreen(matches::newMatch, faces, Optional.empty(), Optional.empty(), true);
        }
        var profiles = this.profiles.get();
        LOG.info("profile {}", profiles.file());
        var inks = LabelInks.of(ColorTokens.bundled());
        var loader = locator.backdrops();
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
        var assets = new GameAssets(faces, plan, loader, boards.get(), TavernStyle.kit().map(UiKit::pictures)
                .orElse(List.of()), UiKit::preload, avatars().of(Roster.standard()), AvatarView::preload);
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

    /// The board for a match the menus start ([MatchFactory#play]); leaving it goes back to the menus.
    private MatchScreen matchScreen(MatchStart start, CardFaces faces) {
        var play = matches.play(start);
        return matchScreen(play.matches(), faces, Optional.of(start.leave()), play.save(), play.again());
    }

    /// The board with a match from `newMatch`: `leave`, when present, goes back to the main menu, `save`
    /// keeps the match being played on leaving, and `again` offers another at the result.
    private MatchScreen matchScreen(Function<Settings, MatchController> newMatch, CardFaces faces,
                                    Optional<Runnable> leave, Optional<Consumer<Replay>> save, boolean again) {
        var tokens = ColorTokens.bundled();
        return new MatchScreen(newMatch, AiRunner.background(options.aiPace()), LabelInks.of(tokens),
                OverlayInks.of(tokens), MotionTokens.bundled().withSpeed(options.speed(settings().load())), settings(),
                this::cardNames, faces, quality(), videos, boards.get(), plates.get(), leave, Optional.of(this::exit),
                save, again);
    }

    @Override
    public String title() {
        return "Tavern Card Game";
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
        PerformanceHud.show(host);
        host.shortcut(FULLSCREEN_KEY, () -> host.setFullscreen(!host.isFullscreen()));
        fullscreen = host.onFullscreenChanged(on -> {
            LOG.info("{}", on ? "fullscreen (" + FULLSCREEN_KEY + " for a window)"
                    : "windowed (" + FULLSCREEN_KEY + " for fullscreen)");
            if (!options.windowed()) {
                var kept = stored.get();
                kept.save(kept.load().withDisplay(on ? DisplayMode.FULLSCREEN : DisplayMode.WINDOW));
            }
        });
        if (!options.windowed()) {
            display(settings().load().display());
        }
    }

    /// The owner's cursors (ADR 0135, ADR 0164), for Goldberry to show in place of the platform's
    /// ([AssetLocator#cursors]).
    @Override
    public List<CursorImage> cursors() {
        return locator.cursors();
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
        return TavernStyle.stylesheets();
    }

    /// Spectral SC and Spectral (ADR 0132): the stylesheets name them for the display and the text
    /// ([AssetLocator#fonts]).
    @Override
    public List<FontSource> fonts() {
        return locator.fonts();
    }
}
