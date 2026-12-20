package io.github.digitalsmile.tavern.app.premium;

import dev.goldberry.Goldberry;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.picture.Picture;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.quality.Tier;
import io.github.digitalsmile.tavern.render.video.VideoWish;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.LongFunction;

/// The game's [PremiumCards] (ADR 0072): the playback policy over the decoder pool. Each frame it
/// picks the table's videos to play, at most the renderer's slots and the pool's cap:
///
/// - [PremiumPolicy#OFF]: none;
/// - [PremiumPolicy#FOCUSED]: the hovered cards while they are hovered (a card the pointer leaves
///   stops at once and fades back to its still, ADR 0079), and those an effect plays on for
///   [#LINGER] seconds after it last did, so a card just played keeps moving a while;
/// - [PremiumPolicy#ALL]: every face-up card.
///
/// Focused ones go first, then those already playing (a card that moves a little does not swap
/// places with its neighbour), then the nearest. A card shown whole always plays its inspect stream
/// with its sound, whatever the policy (ADR 0073, ADR 0074). Confined to the UI thread.
public final class PremiumVideos implements PremiumCards, AutoCloseable {

    /// Seconds a card keeps playing after an effect last played on it.
    public static final double LINGER = 4.0;

    private final LongFunction<Optional<Path>> streams;
    private final StreamPool pool;
    private final InspectVideo inspect;
    private final InspectVideo preview;
    private final Tier tier;
    private final boolean anyBaked;
    /// Each video's stream, looked up once.
    private final Map<Long, Optional<Path>> found = new HashMap<>();
    /// When an effect last played on each video's card.
    private final Map<Long, Double> effectAt = new HashMap<>();
    /// The videos asked of the pool in the last frame.
    private Map<Long, Path> last = Map.of();
    private PremiumPolicy policy;

    /// @param streams  each video key's stream, empty for one not baked
    /// @param anyBaked whether any card is baked
    /// @param pool     the decoders
    /// @param inspect  the inspect view's player
    /// @param tier    the quality tier, which may hold the policy back ([PremiumPolicy#under])
    /// @param policy  which cards play
    public PremiumVideos(LongFunction<Optional<Path>> streams, boolean anyBaked, StreamPool pool, InspectVideo inspect,
                         Tier tier, PremiumPolicy policy) {
        this(streams, anyBaked, pool, inspect, new InspectVideo(_ -> Optional.empty(), () -> {
            throw new IllegalStateException("no preview player");
        }, Runnable::run, 0), tier, policy);
    }

    /// @param preview the deck builder's silent player of the board streams (ADR 0191)
    public PremiumVideos(LongFunction<Optional<Path>> streams, boolean anyBaked, StreamPool pool, InspectVideo inspect,
                         InspectVideo preview, Tier tier, PremiumPolicy policy) {
        this.streams = Objects.requireNonNull(streams, "streams");
        this.anyBaked = anyBaked;
        this.pool = Objects.requireNonNull(pool, "pool");
        this.inspect = Objects.requireNonNull(inspect, "inspect");
        this.preview = Objects.requireNonNull(preview, "preview");
        this.tier = Objects.requireNonNull(tier, "tier");
        policy(policy);
    }

    /// The board streams of `assets` on Goldberry's players, as many at once as `quality` shows, the
    /// inspect streams on a player with sound, and the deck builder's previews of the board streams on a
    /// silent one (ADR 0191).
    public static PremiumVideos of(PremiumAssets assets, Quality quality, PremiumPolicy policy) {
        return new PremiumVideos(key -> assets.board(VideoKey.cardId(key)), assets.present(),
                StreamPool.players(quality.videos()),
                new InspectVideo(assets::inspect, () -> MediaPlayer.builder().build(), Goldberry.ui()),
                new InspectVideo(assets::board, () -> MediaPlayer.builder().build(), Goldberry.ui(), 0),
                quality.tier(), policy);
    }

    /// The policy in force: the one set, as the tier allows it.
    public PremiumPolicy policy() {
        return policy;
    }

    @Override
    public void policy(PremiumPolicy value) {
        policy = Objects.requireNonNull(value, "value").under(tier);
    }

    @Override
    public Optional<MediaPlayer> inspect(int cardId, Runnable onPlaying) {
        return inspect.play(cardId, onPlaying);
    }

    @Override
    public void endInspect() {
        inspect.stop();
    }

    @Override
    public Optional<MediaPlayer> preview(int cardId, Runnable onPlaying) {
        return preview.play(cardId, onPlaying);
    }

    @Override
    public void endPreview() {
        preview.stop();
    }

    @Override
    public boolean baked() {
        return anyBaked;
    }

    @Override
    public boolean has(int cardId) {
        return stream(VideoKey.board(cardId)).isPresent();
    }

    @Override
    public Map<Long, Picture> pictures(List<VideoWish> wishes, int slots, double seconds) {
        for (var wish : wishes) {
            if (wish.effect()) {
                effectAt.put(wish.key(), seconds);
            }
        }
        effectAt.values().removeIf(at -> seconds - at > LINGER);
        var eligible = switch (policy) {
            case OFF -> List.<VideoWish>of();
            case FOCUSED -> wishes.stream().filter(this::focused).toList();
            case ALL -> wishes;
        };
        var wanted = new LinkedHashMap<Long, Path>();
        eligible.stream()
                .filter(wish -> stream(wish.key()).isPresent())
                .sorted(Comparator.comparing((VideoWish wish) -> !focused(wish))
                        .thenComparing(wish -> !playing(wish.key()))
                        .thenComparingDouble(VideoWish::distance))
                .limit(slots)
                .forEach(wish -> wanted.put(wish.key(), stream(wish.key()).orElseThrow()));
        last = Map.copyOf(wanted);
        return pool.play(wanted);
    }

    /// Hovered now, or an effect played on it less than [#LINGER] ago.
    private boolean focused(VideoWish wish) {
        return wish.hovered() || effectAt.containsKey(wish.key());
    }

    private Optional<Path> stream(long key) {
        return found.computeIfAbsent(key, streams::apply);
    }

    private boolean playing(long key) {
        return last.containsKey(key);
    }

    @Override
    public void stop() {
        last = Map.of();
        pool.stop();
    }

    @Override
    public void close() {
        pool.close();
        inspect.close();
        preview.close();
    }
}
