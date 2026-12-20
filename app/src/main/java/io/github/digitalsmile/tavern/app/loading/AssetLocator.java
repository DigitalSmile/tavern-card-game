package io.github.digitalsmile.tavern.app.loading;

import dev.goldberry.input.cursor.CursorImage;
import dev.goldberry.text.font.FontSource;
import io.github.digitalsmile.tavern.app.card.face.FaceAssets;
import io.github.digitalsmile.tavern.app.character.AvatarSet;
import io.github.digitalsmile.tavern.app.cursor.CursorSet;
import io.github.digitalsmile.tavern.app.premium.PremiumAssets;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.premium.PremiumVideos;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.theme.font.GameFace;
import io.github.digitalsmile.tavern.render.board.art.BoardArtLoader;
import io.github.digitalsmile.tavern.render.board.art.BoardArtManifest;
import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.menu.BackdropLoader;
import io.github.digitalsmile.tavern.render.menu.BackdropManifest;
import io.github.digitalsmile.tavern.render.quality.Quality;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;

/// Finds the game's optional files and says in the log what it found: the asset dump and its premium
/// bake (ADR 0049, ADR 0072), the art set's boards (ADR 0117), menu backdrops (ADR 0130) and Characters'
/// avatars (ADR 0136), the cursors (ADR 0135) and the game's faces among the resources (ADR 0132). Each
/// is looked for where its system property, then its environment variable, then a folder beside the game
/// points; a set that is missing is said once with where it was looked for and what the game does without
/// it, and one that cannot be read is warned about, the game going on without it.
///
/// @param log where the lines go: the game's logger, so that they read as they always have
public record AssetLocator(Logger log) {

    /// Where the art set is looked for: boards, backdrops and avatars.
    static final String ART = searched(BoardArtManifest.PROPERTY, BoardArtManifest.ENVIRONMENT, "./assets-local/game");
    /// The asset dump: the cards' art and frames.
    public static final Asset DUMP = new Asset("asset dump",
            searched(FaceAssets.PROPERTY, FaceAssets.ENVIRONMENT, "./dump"), "the cards' artwork shows names only",
            "the asset dump: {}");
    /// The premium bake inside the dump.
    static final Asset PREMIUM = new Asset("premium bake", "<dump>/" + PremiumAssets.DIRECTORY,
            "every card shows its still", "the premium bake: {}");
    static final Asset AVATARS = new Asset("Characters' avatars", ART, "the HUD names them alone",
            "the Characters' avatars: {}");
    static final Asset BACKDROPS = new Asset("menu backdrops", ART, "the menus are on their dark colour",
            "the menu backdrops' manifest: {}");
    static final Asset BOARDS = new Asset("board art", ART, "every match is on the blockout board",
            "the board art's manifest: {}; every match is on the blockout board");
    static final Asset CURSORS = new Asset("cursor pictures",
            searched(CursorSet.PROPERTY, CursorSet.ENVIRONMENT, "./assets-local/cursors"), "", "the cursors: {}");

    public AssetLocator {
        Objects.requireNonNull(log, "log");
    }

    /// One of the game's file sets, as the log names it.
    ///
    /// @param name       what it is: "no {name} ({where})" when it is missing
    /// @param where      where it was looked for
    /// @param without    what the game does without it, after the missing line's colon; empty for nothing
    /// @param unreadable what could not be read, its `{}` the failure's message: "cannot read {unreadable}"
    public record Asset(String name, String where, String without, String unreadable) {
        public Asset {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(where, "where");
            Objects.requireNonNull(without, "without");
            Objects.requireNonNull(unreadable, "unreadable");
        }
    }

    /// Looks for a set: what it found, or nothing when it is not there.
    @FunctionalInterface
    public interface Search<T> {
        Optional<T> find() throws IOException;
    }

    /// Makes what the game uses of the set found, logging it.
    @FunctionalInterface
    public interface Use<T, R> {
        R apply(T found) throws IOException;
    }

    /// The places of a property, an environment variable and a folder, as the missing lines show them:
    /// `-Dtavern.art, TAVERN_ART or ./assets-local/game`.
    static String searched(String property, String environment, String directory) {
        return "-D" + property + ", " + environment + " or " + directory;
    }

    /// Says that `asset` is missing, where it was looked for and what the game does without it.
    public void missing(Asset asset) {
        log.info("no {} ({}){}", asset.name(), asset.where(), asset.without().isEmpty() ? "" : ": " + asset.without());
    }

    /// What `use` makes of the set `search` finds; `fallback` when it is missing (said by [#missing]) or
    /// when finding or using it fails (warned, with the failure's message).
    public <T, R> R locate(Asset asset, Search<T> search, Use<T, R> use, R fallback) {
        try {
            var found = search.find();
            if (found.isEmpty()) {
                missing(asset);
                return fallback;
            }
            return use.apply(found.get());
        } catch (IOException | RuntimeException e) {
            log.warn("cannot read " + asset.unreadable(), e.getMessage());
            return fallback;
        }
    }

    /// The asset dump (ADR 0049), looked for without a word: whoever draws the faces says when it is
    /// missing ([#DUMP]).
    public Optional<FaceAssets> dump() {
        return FaceAssets.locate();
    }

    /// The premium bake in `dump` (ADR 0072); none without a dump.
    public PremiumAssets premium(Optional<FaceAssets> dump) {
        return dump.map(found -> PremiumAssets.in(found.root())).orElse(PremiumAssets.NONE);
    }

    /// The premium cards' videos (ADR 0072): the bake's board streams, as many at once as `quality`
    /// shows; none without a bake, every card showing its still.
    public PremiumCards videos(PremiumAssets premium, Supplier<Quality> quality) {
        return locate(PREMIUM, () -> Optional.of(premium).filter(PremiumAssets::present), found -> {
            log.info("premium bake at {}: {} cards, {} videos at once", found.directory(), found.catalog().size(),
                    quality.get().videos());
            return PremiumVideos.of(found, quality.get(), Settings.DEFAULT.premium());
        }, PremiumCards.NONE);
    }

    /// The Characters' avatars in the art set, when it has them (ADR 0136); none otherwise.
    public AvatarSet avatars() {
        return locate(AVATARS, () -> Optional.of(AvatarSet.locate()).filter(found -> !found.isEmpty()), found -> {
            log.info("{} Characters' avatars", found.avatars().size());
            return found;
        }, AvatarSet.EMPTY);
    }

    /// The menus' backdrops decoded on two daemon threads (ADR 0130), when the art set has its rooms.
    public Optional<BackdropLoader> backdrops() {
        return locate(BACKDROPS, BackdropManifest::locate, manifest -> Optional.of(new BackdropLoader(manifest,
                decoders("backdrop-"), failure -> log.warn("cannot read a menu backdrop: {}", failure.getMessage()))),
                Optional.empty());
    }

    /// The boards' pictures (ADR 0117): the art set's when it is there, decoded on two daemon threads;
    /// else every match is on the blockout.
    public BoardArtProvider boards() {
        return locate(BOARDS, BoardArtManifest::locate, manifest -> {
            log.info("board art at {}: {} boards", manifest.root(), manifest.boards().size());
            return new BoardArtLoader(manifest, decoders("board-art-"),
                    failure -> log.warn("cannot read a board's art: {}", failure.getMessage()));
        }, BoardArtProvider.NONE);
    }

    /// The owner's cursors (ADR 0135, ADR 0164): every shape of `assets-local/cursors` at every size, none when
    /// the set is missing or cannot be read, so the platform's shapes stay.
    public List<CursorImage> cursors() {
        return locate(CURSORS, CursorSet::locate, found -> {
            var images = found.images();
            log.info("cursor pictures: {} shapes, {} pictures, at {}", found.cursors().size(), images.size(),
                    found.root());
            return images;
        }, List.of());
    }

    /// Spectral SC and Spectral (ADR 0132), which the stylesheets name; warns when the resources miss one,
    /// its text then drawn in Inter.
    public List<FontSource> fonts() {
        var missing = GameFace.missing();
        if (!missing.isEmpty()) {
            log.warn("the game's faces are not among the resources ({}): their text is drawn in Inter", missing);
        }
        return GameFace.sources();
    }

    /// Two daemon threads below the normal priority, named `prefix` and a number, that decode pictures.
    private static ExecutorService decoders(String prefix) {
        return Executors.newFixedThreadPool(2,
                Thread.ofPlatform().daemon().priority(Thread.NORM_PRIORITY - 1).name(prefix, 0).factory());
    }
}
