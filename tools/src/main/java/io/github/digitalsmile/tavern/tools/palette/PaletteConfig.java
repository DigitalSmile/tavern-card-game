package io.github.digitalsmile.tavern.tools.palette;

import io.github.digitalsmile.tavern.faces.geom.Rect;
import io.github.digitalsmile.tavern.tools.common.Args;
import io.github.digitalsmile.tavern.tools.common.UsageException;
import io.github.digitalsmile.tavern.tools.palette.sample.SampleSet;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/// Settings of a palette-sampler run: either a samples file against the colour tokens, or one probe.
///
/// @param samples   samples file (token → picture regions)
/// @param images    directory the samples' pictures are relative to (default: the samples file's)
/// @param tokens    colour token file to compare with and, with `write`, to update
/// @param write     whether to write the measured values into `tokens`
/// @param threshold CIEDE2000 above which a token is reported as off
/// @param probe     a picture to sample one region of, instead of a samples file
/// @param region    the probe's region
public record PaletteConfig(Optional<Path> samples, Optional<Path> images, Path tokens, boolean write,
                            double threshold, Optional<Path> probe, Optional<Rect> region) {

    /// The repository's token file, relative to the repository root.
    public static final Path TOKENS = Path.of("render/src/main/resources/io/github/digitalsmile/tavern/render/token/colors.json");
    public static final double DEFAULT_THRESHOLD = 2.0;

    private static final Set<String> OPTIONS = Set.of("samples", "images", "tokens", "threshold", "probe", "region");
    private static final Set<String> FLAGS = Set.of("write");

    public PaletteConfig {
        if (samples.isPresent() == probe.isPresent()) {
            throw new UsageException("give either --samples <file> or --probe <picture> --region x,y,w,h");
        }
        if (probe.isPresent() && region.isEmpty()) {
            throw new UsageException("--probe needs --region x,y,w,h");
        }
        if (probe.isPresent() && write) {
            throw new UsageException("--write takes a samples file, not a probe");
        }
        if (!(threshold > 0)) {
            throw new UsageException("--threshold must be above 0, got " + threshold);
        }
    }

    public static PaletteConfig fromArgs(List<String> argv) {
        var args = Args.parse(argv, OPTIONS, FLAGS);
        Optional<Rect> region;
        double threshold;
        try {
            region = args.find("region").map(SampleSet::rect);
            threshold = args.find("threshold").map(Double::parseDouble).orElse(DEFAULT_THRESHOLD);
        } catch (IllegalArgumentException e) {
            throw new UsageException(e.getMessage());
        }
        return new PaletteConfig(args.path("samples"), args.path("images"), args.path("tokens").orElse(TOKENS),
                args.flag("write"), threshold, args.path("probe"), region);
    }

    /// The directory the samples' pictures are relative to.
    public Path imageRoot() {
        return images.or(() -> samples.map(s -> s.toAbsolutePath().getParent())).orElse(Path.of("."));
    }

    public static String usage() {
        return """
                Usage: tavern-tools palette --samples <file> [options]
                       tavern-tools palette --probe <picture> --region x,y,w,h [--tokens <file>]

                The palette sampler (ADR 0042): measures colour tokens on reference pictures. Each
                sample names a token and regions of flat colour in a picture; the token's value is
                the per-channel median of their pixels. Prints, per token, the current and measured
                value, their CIEDE2000 difference and how uneven the regions are. --write puts the
                measured values into the token file and marks them measured (M). A probe prints the
                colour of one region and the closest tokens.

                  --samples <file>     samples file (token, picture, regions, note)
                  --images <dir>       directory of the pictures (default: the samples file's)
                  --tokens <file>      colour tokens (default: the game's colors.json in render/)
                  --write              write the measured values into the token file
                  --threshold <dE>     report tokens off by more than this CIEDE2000 (default: 2.0)
                  --probe <picture>    sample one region of a picture
                  --region x,y,w,h     the probe's region
                """;
    }
}
