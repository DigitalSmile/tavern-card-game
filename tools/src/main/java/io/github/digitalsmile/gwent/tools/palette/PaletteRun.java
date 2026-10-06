package io.github.digitalsmile.gwent.tools.palette;

import io.github.digitalsmile.gwent.render.token.ColorToken;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import io.github.digitalsmile.gwent.tools.cli.UsageException;
import io.github.digitalsmile.gwent.tools.palette.color.DeltaE;
import io.github.digitalsmile.gwent.tools.palette.measure.Measurement;
import io.github.digitalsmile.gwent.tools.palette.measure.RegionSampler;
import io.github.digitalsmile.gwent.tools.palette.sample.SampleSet;
import io.github.digitalsmile.gwent.tools.palette.sample.SampleSpec;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/// `gwent-tools palette` (ADR 0042): measures colour tokens on reference pictures.
public final class PaletteRun {

    /// A region whose pixels lie further than this from their median on average mixes colours.
    public static final double UNEVEN_SPREAD = 4.0;
    /// How many tokens a probe lists as the closest.
    static final int CLOSEST = 3;

    private final PaletteConfig config;
    private final PrintStream log;
    private final Map<String, BufferedImage> images = new HashMap<>();

    public PaletteRun(PaletteConfig config, PrintStream log) {
        this.config = config;
        this.log = log;
    }

    /// A token's measurement against its current value.
    public record Result(ColorToken token, Measurement measured, double deltaE, List<SampleSpec> samples) {

        /// Where it was sampled, for the token file.
        public String sample() {
            return String.join(" | ", samples.stream().map(SampleSpec::describe).toList());
        }
    }

    public int run() throws IOException {
        var tokens = tokens();
        if (config.probe().isPresent()) {
            probe(tokens);
            return 0;
        }
        var results = measure(tokens, SampleSet.read(config.samples().orElseThrow()));
        report(results);
        if (config.write()) {
            var updated = tokens;
            for (var result : results) {
                updated = updated.with(result.token().measured(result.measured().median(), result.sample()));
            }
            updated.write(config.tokens());
            log.printf("Wrote %d measured tokens into %s%n", results.size(), config.tokens());
        }
        return 0;
    }

    /// Measures every token of `samples`, pooling the pixels of all its regions.
    public List<Result> measure(ColorTokens tokens, SampleSet samples) throws IOException {
        var results = new ArrayList<Result>();
        for (var entry : samples.byToken().entrySet()) {
            var token = tokens.find(entry.getKey())
                    .orElseThrow(() -> new UsageException("no colour token '" + entry.getKey() + "'"));
            var pixels = new ArrayList<int[]>();
            for (var sample : entry.getValue()) {
                try {
                    pixels.add(RegionSampler.pixels(image(config.imageRoot().resolve(sample.image())), sample.regions()));
                } catch (IllegalArgumentException e) {
                    throw new UsageException(sample.token() + " in " + sample.image() + ": " + e.getMessage());
                }
            }
            var measured = Measurement.of(concat(pixels));
            results.add(new Result(token, measured, DeltaE.ciede2000(token.rgb(), measured.median()), entry.getValue()));
        }
        return List.copyOf(results);
    }

    private void report(List<Result> results) {
        log.printf("%-22s %-3s %-8s %-8s %6s %7s %6s%n", "token", "src", "current", "measured", "dE00", "pixels", "spread");
        int off = 0;
        int uneven = 0;
        for (var r : results) {
            var flags = new ArrayList<String>();
            if (r.deltaE() > config.threshold()) {
                flags.add("off");
                off++;
            }
            if (r.measured().spread() > UNEVEN_SPREAD) {
                flags.add("uneven");
                uneven++;
            }
            log.printf(Locale.ROOT, "%-22s %-3s %-8s %-8s %6.2f %7d %6.2f %s%n", r.token().name(), r.token().source().code(),
                    r.token().value(), ColorToken.hex(r.measured().median()), r.deltaE(), r.measured().pixels(),
                    r.measured().spread(), String.join(" ", flags));
        }
        log.printf(Locale.ROOT, "%d tokens measured, %d off by more than %.1f, %d from uneven regions%n",
                results.size(), off, config.threshold(), uneven);
    }

    private void probe(ColorTokens tokens) throws IOException {
        var picture = config.probe().orElseThrow();
        var region = config.region().orElseThrow();
        int[] pixels;
        try {
            pixels = RegionSampler.pixels(image(picture), List.of(region));
        } catch (IllegalArgumentException e) {
            throw new UsageException(e.getMessage());
        }
        var measured = Measurement.of(pixels);
        log.printf(Locale.ROOT, "%s %d,%d,%d,%d: median %s, mean %s, %d pixels, spread %.2f%n", picture, region.x(),
                region.y(), region.width(), region.height(), ColorToken.hex(measured.median()),
                ColorToken.hex(measured.mean()), measured.pixels(), measured.spread());
        tokens.tokens().stream()
                .sorted(Comparator.comparingDouble(t -> DeltaE.ciede2000(t.rgb(), measured.median())))
                .limit(CLOSEST)
                .forEach(t -> log.printf(Locale.ROOT, "  %-22s %s %s dE00 %.2f%n", t.name(), t.value(), t.source().code(),
                        DeltaE.ciede2000(t.rgb(), measured.median())));
    }

    private ColorTokens tokens() throws IOException {
        if (Files.isRegularFile(config.tokens())) {
            return ColorTokens.read(config.tokens());
        }
        if (config.write()) {
            throw new NoSuchFileException(config.tokens().toString(), null, "no token file to write; run from the repository root or pass --tokens");
        }
        return ColorTokens.bundled();
    }

    private BufferedImage image(Path file) throws IOException {
        var key = file.toAbsolutePath().normalize().toString();
        var cached = images.get(key);
        if (cached != null) {
            return cached;
        }
        if (!Files.isRegularFile(file)) {
            throw new NoSuchFileException(file.toString(), null, "reference picture not found");
        }
        var image = ImageIO.read(file.toFile());
        if (image == null) {
            throw new IOException("not a picture: " + file);
        }
        images.put(key, image);
        return image;
    }

    private static int[] concat(List<int[]> parts) {
        int total = parts.stream().mapToInt(p -> p.length).sum();
        var all = new int[total];
        int at = 0;
        for (var part : parts) {
            System.arraycopy(part, 0, all, at, part.length);
            at += part.length;
        }
        return all;
    }
}
