package io.github.digitalsmile.gwent.tools.premium;

import io.github.digitalsmile.gwent.tools.premium.align.Alignment;
import io.github.digitalsmile.gwent.tools.premium.align.ArtAligner;
import io.github.digitalsmile.gwent.tools.premium.art.PlaceholderArt;
import io.github.digitalsmile.gwent.tools.premium.check.StreamCheck;
import io.github.digitalsmile.gwent.tools.premium.encode.Encoder;
import io.github.digitalsmile.gwent.tools.premium.encode.FfmpegEncoder;
import io.github.digitalsmile.gwent.tools.premium.encode.StreamProfile;
import io.github.digitalsmile.gwent.tools.premium.face.CardFace;
import io.github.digitalsmile.gwent.tools.premium.frames.FrameSource;
import io.github.digitalsmile.gwent.tools.premium.frames.GoldberryFrames;
import io.github.digitalsmile.gwent.tools.premium.manifest.BakedCard;
import io.github.digitalsmile.gwent.tools.premium.manifest.BakedStream;
import io.github.digitalsmile.gwent.tools.premium.manifest.PremiumManifest;
import io.github.digitalsmile.gwent.tools.premium.poster.Poster;
import io.github.digitalsmile.gwent.tools.probe.goldberry.GoldberryProber;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/// `gwent-tools premium`: bakes, checks and aligns the premium streams, writes each stream's poster
/// (its first frame, ADR 0037), card by card, and keeps `manifest.json` current after every card, so
/// an interrupted run loses at most the cards in flight.
public final class PremiumBake {

    /// Exit status when at least one card failed.
    public static final int FAILED_EXIT = 2;
    /// Board-stream times the aligner compares with the art (the loops are about 20 s; the last
    /// one is 18.858 s long).
    static final List<Duration> ALIGN_TIMES = List.of(1, 5, 9, 13, 17).stream().map(Duration::ofSeconds).toList();
    /// Inspect-stream time of the face sheet's video frame.
    static final Duration FACE_TIME = Duration.ofSeconds(5);
    /// Gold border of gwent.one's card faces, under the dump root.
    static final Path BORDER = Path.of("ui", "image", "card", "high", "assets", "border-gold.png");
    /// The grabber's faction card backs, under the dump root.
    static final Path CARD_BACKS = Path.of("cardbacks");

    private final PremiumConfig config;
    private final Encoder encoder;
    private final StreamCheck check;
    private final FrameSource frames;
    private final ArtAligner aligner;
    private final PlaceholderArt placeholders;
    private final PrintStream log;

    public PremiumBake(PremiumConfig config, Encoder encoder, StreamCheck check, FrameSource frames,
                       ArtAligner aligner, PlaceholderArt placeholders, PrintStream log) {
        this.config = config;
        this.encoder = encoder;
        this.check = check;
        this.frames = frames;
        this.aligner = aligner;
        this.placeholders = placeholders;
        this.log = log;
    }

    /// A run with FFmpeg, Goldberry's probe and Goldberry's decoder; placeholder art is recognised
    /// by the card backs in the dump.
    public static PremiumBake withGoldberry(PremiumConfig config, PrintStream log) throws IOException {
        return new PremiumBake(config, new FfmpegEncoder(config.ffmpeg()), new StreamCheck(new GoldberryProber()),
                new GoldberryFrames(), new ArtAligner(), PlaceholderArt.load(config.dump().resolve(CARD_BACKS)), log);
    }

    public int run() throws IOException, InterruptedException {
        var sources = select(PremiumSources.read(config.dump()));
        Files.createDirectories(config.out());
        var manifestFile = config.out().resolve("manifest.json");
        var manifest = PremiumManifest.load(manifestFile);
        var todo = sources.stream().filter(s -> config.force() || config.realign() || !done(manifest, s) || faceMissing(s)).toList();
        var previous = new HashMap<Integer, Alignment>();
        todo.forEach(s -> manifest.alignment(s.cardId()).ifPresent(a -> previous.put(s.cardId(), a)));
        log.printf("%d premium cards, %d to bake into %s (%d at once)%n",
                sources.size(), todo.size(), config.out(), config.jobs());
        var progress = new AtomicInteger();
        var results = new ArrayList<BakedCard>();
        var tasks = todo.stream().<Callable<BakedCard>>map(source -> () -> {
            var card = bake(source, Optional.ofNullable(previous.get(source.cardId())));
            synchronized (manifest) {
                manifest.putAll(List.of(card));
                manifest.write(manifestFile);
            }
            log.printf("[%d/%d] %d %s%n", progress.incrementAndGet(), todo.size(), card.cardId(), describe(card));
            return card;
        }).toList();
        try (var pool = Executors.newFixedThreadPool(config.jobs())) {
            for (var future : pool.invokeAll(tasks)) {
                try {
                    results.add(future.get());
                } catch (ExecutionException e) {
                    throw new IOException("a bake task failed unexpectedly", e.getCause());
                }
            }
        }
        log.print(summary(results));
        return results.stream().allMatch(BakedCard::ok) ? 0 : FAILED_EXIT;
    }

    List<PremiumSource> select(List<PremiumSource> sources) {
        var chosen = sources.stream().filter(s -> config.cards().isEmpty() || config.cards().contains(s.cardId())).toList();
        return config.limit() > 0 && chosen.size() > config.limit() ? chosen.subList(0, config.limit()) : chosen;
    }

    private boolean done(PremiumManifest manifest, PremiumSource source) {
        if (!manifest.baked(source.cardId())) {
            return false;
        }
        for (var profile : StreamProfile.values()) {
            if (!Files.isRegularFile(config.out().resolve(profile.fileName(source.cardId())))
                    || !Files.isRegularFile(config.out().resolve(Poster.fileName(source.cardId(), profile)))) {
                return false;
            }
        }
        return true;
    }

    /// With `--faces`, a baked card without its face sheet is run again: its streams exist, so
    /// only the alignment and the face are made.
    private boolean faceMissing(PremiumSource source) {
        return config.faces() && source.art().isPresent() && !Files.isRegularFile(faceFile(source));
    }

    private Path faceFile(PremiumSource source) {
        return config.out().resolve("faces").resolve(source.cardId() + ".png");
    }

    /// Bakes one card; failures become the card's error, never an exception. `previous` is the
    /// alignment an earlier run recorded: unless the run forces or realigns, it is kept instead of
    /// aligning again (a run that only adds posters or faces).
    BakedCard bake(PremiumSource source, Optional<Alignment> previous) {
        var streams = new EnumMap<StreamProfile, BakedStream>(StreamProfile.class);
        Optional<Duration> sourceDuration = Optional.empty();
        try {
            var facts = check.source(source.video());
            sourceDuration = facts.duration();
            for (var profile : StreamProfile.values()) {
                var target = config.out().resolve(profile.fileName(source.cardId()));
                boolean encode = config.force() || !Files.isRegularFile(target);
                if (encode) {
                    encoder.encode(source.video(), profile, target);
                }
                var stream = check.verify(target, profile, facts);
                var poster = Poster.fileName(source.cardId(), profile);
                if (encode || !Files.isRegularFile(config.out().resolve(poster))) {
                    Poster.write(frames.frames(target, List.of(Duration.ZERO)).getFirst(), config.out().resolve(poster));
                }
                streams.put(profile, stream.withPoster(poster));
            }
            var art = art(source);
            boolean placeholder = art.isPresent() && placeholders.matches(art.get());
            Optional<Alignment> alignment = Optional.empty();
            if (config.align() && art.isPresent() && !placeholder) {
                if (previous.isPresent() && !config.force() && !config.realign()) {
                    alignment = previous;
                } else {
                    var board = config.out().resolve(StreamProfile.BOARD.fileName(source.cardId()));
                    alignment = Optional.of(aligner.align(art.get(), frames.frames(board, ALIGN_TIMES)));
                }
            }
            if (config.faces() && art.isPresent()) {
                writeFaces(source, art.get());
            }
            return new BakedCard(source.cardId(), source.artId(), sourceDuration, List.copyOf(streams.values()),
                    alignment, placeholder, Optional.empty());
        } catch (IOException | RuntimeException e) {
            return new BakedCard(source.cardId(), source.artId(), sourceDuration, List.copyOf(streams.values()),
                    Optional.empty(), false, Optional.of(String.valueOf(e.getMessage())));
        }
    }

    /// The card's static art, when it was grabbed and the run needs it.
    private Optional<BufferedImage> art(PremiumSource source) throws IOException {
        if ((!config.align() && !config.faces()) || source.art().isEmpty() || !Files.isRegularFile(source.art().get())) {
            return Optional.empty();
        }
        return Optional.of(read(source.art().get()));
    }

    private void writeFaces(PremiumSource source, BufferedImage art) throws IOException {
        var border = read(config.dump().resolve(BORDER));
        var inspect = config.out().resolve(StreamProfile.INSPECT.fileName(source.cardId()));
        var frame = frames.frames(inspect, List.of(FACE_TIME)).getFirst();
        var sheet = CardFace.sideBySide(16, CardFace.compose(art, border), CardFace.compose(frame, border));
        var file = faceFile(source);
        Files.createDirectories(file.getParent());
        ImageIO.write(sheet, "png", file.toFile());
    }

    private static BufferedImage read(Path file) throws IOException {
        var image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("not a picture: " + file);
        }
        return image;
    }

    private static String describe(BakedCard card) {
        if (!card.ok()) {
            return "FAILED: " + card.error().orElseThrow();
        }
        var sizes = String.join(", ", card.streams().stream()
                .map(s -> s.profile().cliName() + " " + s.bytes() / 1024 + " KiB").toList());
        if (card.placeholderArt()) {
            return sizes + ", art is a card back (no alignment; the poster is its still)";
        }
        return sizes + card.alignment().map(a -> String.format(Locale.ROOT, ", on the art at %d,%d %d×%d (score %.2f%s)",
                a.x(), a.y(), a.width(), a.height(), a.score(), a.trusted() ? "" : ", low: check by eye")).orElse("");
    }

    static String summary(List<BakedCard> cards) {
        var out = new StringBuilder();
        long ok = cards.stream().filter(BakedCard::ok).count();
        out.append("Baked %d of %d cards%n".formatted(ok, cards.size()));
        for (var profile : StreamProfile.values()) {
            long bytes = cards.stream().flatMap(c -> c.streams().stream()).filter(s -> s.profile() == profile)
                    .mapToLong(BakedStream::bytes).sum();
            out.append("  %-8s %.1f MiB%n".formatted(profile.cliName(), bytes / (1024.0 * 1024)));
        }
        var untrusted = cards.stream().filter(c -> c.alignment().map(a -> !a.trusted()).orElse(false))
                .map(c -> Integer.toString(c.cardId())).toList();
        if (!untrusted.isEmpty()) {
            out.append("Low alignment score, check with --faces: %s%n".formatted(String.join(", ", untrusted)));
        }
        var placeholders = cards.stream().filter(BakedCard::placeholderArt).map(c -> Integer.toString(c.cardId())).toList();
        if (!placeholders.isEmpty()) {
            out.append("Art is a card back, the poster is the still: %s%n".formatted(String.join(", ", placeholders)));
        }
        cards.stream().filter(c -> !c.ok())
                .forEach(c -> out.append("FAILED %d: %s%n".formatted(c.cardId(), c.error().orElseThrow())));
        return out.toString();
    }
}
