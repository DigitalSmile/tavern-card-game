package io.github.digitalsmile.tavern.tools.premium;

import io.github.digitalsmile.tavern.json.JsonNull;
import io.github.digitalsmile.tavern.json.io.JsonReader;
import io.github.digitalsmile.tavern.tools.premium.align.ArtAligner;
import io.github.digitalsmile.tavern.tools.premium.art.PlaceholderArt;
import io.github.digitalsmile.tavern.tools.premium.check.StreamCheck;
import io.github.digitalsmile.tavern.tools.premium.encode.Encoder;
import io.github.digitalsmile.tavern.tools.premium.encode.StreamProfile;
import io.github.digitalsmile.tavern.tools.premium.frames.FrameSource;
import io.github.digitalsmile.tavern.tools.probe.model.AudioFacts;
import io.github.digitalsmile.tavern.tools.probe.model.FrameRate;
import io.github.digitalsmile.tavern.tools.probe.model.MediaFacts;
import io.github.digitalsmile.tavern.tools.probe.model.ProbeOutcome.Probed;
import io.github.digitalsmile.tavern.tools.probe.model.VideoFacts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The bake loop with stand-ins for FFmpeg, the probe and the decoder.
@Tag("slow")
class PremiumBakeTest {

    @TempDir
    Path dump;

    private final List<String> encoded = Collections.synchronizedList(new ArrayList<>());
    private final List<Duration> decoded = Collections.synchronizedList(new ArrayList<>());
    private final ByteArrayOutputStream log = new ByteArrayOutputStream();
    private BufferedImage art;

    @BeforeEach
    void grabbedDump() throws IOException {
        Files.writeString(dump.resolve("index.json"), """
                {"cards": {
                  "100": {"artId": 10, "art": {"max": {"jpg": "art/max/10.jpg"}},
                          "premium": {"available": true, "files": {"mp4": "premium/100.mp4"}}},
                  "200": {"artId": 20, "premium": {"available": true, "files": {"mp4": "premium/200.mp4"}}},
                  "300": {"artId": 30, "premium": {"available": true, "files": {"mp4": "premium/300.mp4"}}}
                }}
                """);
        art = pattern(496, 712);
        Files.createDirectories(dump.resolve("art/max"));
        ImageIO.write(art, "jpg", dump.resolve("art/max/10.jpg").toFile());
        var border = dump.resolve(PremiumBake.BORDER);
        Files.createDirectories(border.getParent());
        ImageIO.write(new BufferedImage(50, 72, BufferedImage.TYPE_INT_ARGB), "png", border.toFile());
    }

    @Test
    void bakesChecksAlignsAndWritesTheManifest() throws Exception {
        int status = bake(config(Set.of(100, 200), false, true));
        assertEquals(0, status, log.toString(StandardCharsets.UTF_8));
        assertEquals(4, encoded.size(), "two streams for each of two cards");
        var cards = JsonReader.read(dump.resolve("baked/manifest.json")).asObject().object("cards");
        var aligned = cards.object("100");
        assertEquals("100-board.webm", aligned.object("streams").object("board").string("file"));
        assertEquals(558, aligned.object("streams").object("inspect").integer("width"));
        assertTrue(aligned.object("alignment").bool("trusted", false));
        assertEquals(20, aligned.object("alignment").integer("x"), 6);
        assertEquals(JsonNull.INSTANCE, cards.object("200").get("alignment"), "no art, no alignment");
        assertTrue(Files.isRegularFile(dump.resolve("baked/faces/100.png")));
        assertFalse(Files.exists(dump.resolve("baked/faces/200.png")), "no art, no face");
        assertFalse(Files.exists(dump.resolve("baked/faces/100.png.part")), "written through a part file");
        for (int id : new int[]{100, 200}) {
            for (var profile : StreamProfile.values()) {
                var poster = "posters/" + id + "-" + profile.cliName() + ".jpg";
                assertEquals(poster, cards.object(Integer.toString(id)).object("streams").object(profile.cliName())
                        .string("poster"));
                var image = ImageIO.read(dump.resolve("baked").resolve(poster).toFile());
                assertEquals(270, image.getWidth(), "the decoded first frame");
            }
        }
    }

    @Test
    void aBakedCardWithoutPostersGetsThemWithoutEncodingOrAligning() throws Exception {
        bake(config(Set.of(100), false, false));
        try (var posters = Files.list(dump.resolve("baked/posters"))) {
            for (var poster : posters.toList()) {
                Files.delete(poster);
            }
        }
        encoded.clear();
        decoded.clear();
        assertEquals(0, bake(config(Set.of(100), false, false)));
        assertEquals(List.of(), encoded, "the streams exist");
        assertEquals(List.of(Duration.ZERO, Duration.ZERO), decoded, "two first frames, no alignment frames");
        assertTrue(Files.isRegularFile(dump.resolve("baked/posters/100-board.jpg")));
        assertTrue(Files.isRegularFile(dump.resolve("baked/posters/100-inspect.jpg")));
        var card = JsonReader.read(dump.resolve("baked/manifest.json")).asObject().object("cards").object("100");
        assertTrue(card.object("alignment").bool("trusted", false), "the recorded alignment is kept");
        decoded.clear();
        assertEquals(0, bake(config(Set.of(100), false, false)));
        assertEquals(List.of(), decoded, "nothing left to do");
    }

    @Test
    void aSecondRunSkipsBakedCardsUnlessForced() throws Exception {
        bake(config(Set.of(100), false, false));
        encoded.clear();
        assertEquals(0, bake(config(Set.of(100), false, false)));
        assertEquals(List.of(), encoded);
        assertEquals(0, bake(config(Set.of(100), true, false)));
        assertEquals(2, encoded.size());
    }

    @Test
    void facesForBakedCardsNeedNoNewEncode() throws Exception {
        bake(config(Set.of(100, 200), false, false));
        encoded.clear();
        assertEquals(0, bake(config(Set.of(100, 200), false, true)));
        assertEquals(List.of(), encoded, "the streams exist");
        assertTrue(Files.isRegularFile(dump.resolve("baked/faces/100.png")));
        assertTrue(log.toString(StandardCharsets.UTF_8).contains("1 to bake"), "card 200 has no art, so no face");
        var aligned = JsonReader.read(dump.resolve("baked/manifest.json")).asObject().object("cards").object("100");
        assertTrue(aligned.object("alignment").bool("trusted", false));
    }

    @Test
    void realignAlignsBakedCardsAgainWithoutEncoding() throws Exception {
        bake(new PremiumConfig(dump, dump.resolve("baked"), Set.of(100), 0, 1, "ffmpeg", false, false, false, false));
        var manifest = dump.resolve("baked/manifest.json");
        assertEquals(JsonNull.INSTANCE, JsonReader.read(manifest).asObject().object("cards").object("100").get("alignment"));
        encoded.clear();
        assertEquals(0, bake(new PremiumConfig(dump, dump.resolve("baked"), Set.of(100), 0, 1, "ffmpeg", false, true, false, true)));
        assertEquals(List.of(), encoded);
        assertTrue(JsonReader.read(manifest).asObject().object("cards").object("100").object("alignment").bool("trusted", false));
    }

    @Test
    void aCardBackAsArtIsMarkedAndNotAligned() throws Exception {
        Files.createDirectories(dump.resolve("cardbacks"));
        ImageIO.write(art, "png", dump.resolve("cardbacks/nilfgaard.png").toFile());
        assertEquals(0, bake(config(Set.of(100), false, true)));
        var card = JsonReader.read(dump.resolve("baked/manifest.json")).asObject().object("cards").object("100");
        assertTrue(card.bool("placeholderArt", false));
        assertEquals(JsonNull.INSTANCE, card.get("alignment"));
        assertTrue(Files.isRegularFile(dump.resolve("baked/faces/100.png")), "the face sheet shows it");
        assertTrue(log.toString(StandardCharsets.UTF_8).contains("Art is a card back, the poster is the still: 100"));
    }

    @Test
    void aFailedCardIsRecordedAndSetsTheExitStatus() throws Exception {
        assertEquals(PremiumBake.FAILED_EXIT, bake(config(Set.of(), false, false)));
        var cards = JsonReader.read(dump.resolve("baked/manifest.json")).asObject().object("cards");
        assertEquals(3, cards.members().size());
        assertTrue(cards.object("300").string("error").contains("no encoder for card 300"));
        assertTrue(log.toString(StandardCharsets.UTF_8).contains("FAILED 300"));
    }

    @Test
    void selectsCardsAndLimits() {
        var sources = List.of(
                new PremiumSource(1, 1, Path.of("1.mp4"), Optional.empty()),
                new PremiumSource(2, 2, Path.of("2.mp4"), Optional.empty()),
                new PremiumSource(3, 3, Path.of("3.mp4"), Optional.empty()));
        var limited = new PremiumBake(new PremiumConfig(dump, dump, Set.of(), 2, 1, "ffmpeg", false, true, false, false),
                null, null, null, null, null, System.out);
        assertEquals(List.of(1, 2), limited.select(sources).stream().map(PremiumSource::cardId).toList());
        var chosen = new PremiumBake(new PremiumConfig(dump, dump, Set.of(3), 0, 1, "ffmpeg", false, true, false, false),
                null, null, null, null, null, System.out);
        assertEquals(List.of(3), chosen.select(sources).stream().map(PremiumSource::cardId).toList());
    }

    private PremiumConfig config(Set<Integer> cards, boolean force, boolean faces) {
        return new PremiumConfig(dump, dump.resolve("baked"), cards, 0, 2, "ffmpeg", force, true, faces, false);
    }

    private int bake(PremiumConfig config) throws Exception {
        Encoder encoder = (source, profile, target) -> {
            if (source.getFileName().toString().startsWith("300")) {
                throw new IOException("no encoder for card 300");
            }
            encoded.add(target.getFileName().toString());
            Files.writeString(target, profile.name());
        };
        var check = new StreamCheck(file -> new Probed(facts(file)));
        // the "video" shows the art's rectangle (20, 30, 450 wide)
        FrameSource frames = (_, times) -> {
            decoded.addAll(times);
            return times.stream().map(_ -> crop(art, 20, 30, 450, 646)).toList();
        };
        return new PremiumBake(config, encoder, check, frames, new ArtAligner(), PlaceholderArt.load(dump.resolve("cardbacks")),
                new PrintStream(log, true, StandardCharsets.UTF_8)).run();
    }

    private static MediaFacts facts(Path file) {
        var name = file.getFileName().toString();
        var duration = Optional.of(Duration.ofMillis(20_000));
        if (name.endsWith(".mp4")) {
            return media(file, "h264", false, 568, 820, duration, true);
        }
        var profile = name.contains("board") ? StreamProfile.BOARD : StreamProfile.INSPECT;
        return media(file, profile.codec(), true, profile.width(), profile.height(), duration, profile.audio());
    }

    private static MediaFacts media(Path file, String codec, boolean decodable, int width, int height,
                                    Optional<Duration> duration, boolean audio) {
        var video = new VideoFacts(codec, decodable, width, height, Optional.empty(), OptionalLong.empty(), duration,
                Optional.of(new FrameRate(60, 1)), OptionalLong.empty());
        var sound = audio ? Optional.of(new AudioFacts(decodable ? "opus" : "aac", decodable, 48_000, 2,
                OptionalLong.empty())) : Optional.<AudioFacts>empty();
        return new MediaFacts(file, 100, duration, Optional.of(video), sound);
    }

    private static BufferedImage pattern(int width, int height) {
        var random = new Random(7);
        var image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        var g = image.createGraphics();
        for (int i = 0; i < 80; i++) {
            g.setColor(new Color(random.nextInt(0x1000000)));
            int w = 10 + random.nextInt(width / 3);
            int h = 10 + random.nextInt(height / 3);
            g.fillOval(random.nextInt(width) - w / 2, random.nextInt(height) - h / 2, w, h);
        }
        g.dispose();
        return image;
    }

    private static BufferedImage crop(BufferedImage source, int x, int y, int width, int height) {
        var out = new BufferedImage(270, 388, BufferedImage.TYPE_INT_RGB);
        var g = out.createGraphics();
        g.drawImage(source, 0, 0, 270, 388, x, y, x + width, y + height, null);
        g.dispose();
        return out;
    }
}
