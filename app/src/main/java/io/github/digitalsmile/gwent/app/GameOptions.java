package io.github.digitalsmile.gwent.app;

import io.github.digitalsmile.gwent.ai.agent.Tier;
import io.github.digitalsmile.gwent.app.card.face.CardStyle;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.Opponent;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.render.quality.Quality;
import io.github.digitalsmile.gwent.roster.character.CharacterProfile;
import io.github.digitalsmile.gwent.roster.character.Roster;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.OptionalLong;

/// The game's own arguments. Everything else goes to Goldberry's launcher (`--frames=N`,
/// `--size=WxH`, and `--capture=<png>`, the composited last frame of a `--frames` run; ADR 0047) or,
/// with `--spike`, to the demo board of `SpikeA`.
///
/// @param spike  run the demo board of `SpikeA` instead of a match (`--spike`)
/// @param seed   the first match's seed (`--seed=N`); a fresh one per run without it
/// @param tier   the opponent (`--ai=random|0`, `lookahead|1` or `search|2`), [Tier#LOOKAHEAD] by default
/// @param aiPace how long an opponent's search takes at least (`--ai-pace=MS`); none by default, the
///               timeline shows the move (ADR 0044)
/// @param speed  the animation speed of this run (`--speed=1|1.5|2`, design system 1.3), over the
///               stored setting (ADR 0097)
/// @param autoplay an agent plays the human's seat too (`--autoplay`): a match that plays itself
/// @param language the language of this run (`--lang=en|ru`), over the stored setting (ADR 0048)
/// @param cards    the card style of this run (`--cards=simple|artwork`), over the stored setting
///                 (ADR 0049)
/// @param premium  which premium cards play in this run (`--premium=off|focused|all`), over the
///                 stored setting (ADR 0072)
/// @param quality  the board's render tier of this run (`--quality=low|medium|high`, ADR 0060), over
///                 the stored setting (ADR 0097)
/// @param samples  the samples per pixel of this run (`--msaa=1|2|4|8`, ADR 0051), over the tier's
/// @param lab      run the VFX lab instead of a match (`--lab`, ADR 0071), on a card
///                 (`--lab-card=ID`) and with the entries of a directory (`--lab-entries=DIR`); either
///                 of those implies `--lab`
/// @param windowed open in a window of the game's size (`--windowed`), not fullscreen nor maximized
///                 (ADR 0081), whatever the stored display mode; also when Goldberry's launcher is asked
///                 for frames, a capture or a size, so captures keep their size
/// @param think    the factor on every Character's iterations (`--think=0.05`, ADR 0103): tests and
///                 captures that play whole matches against Characters think less; 1 by default
/// @param character the Character of the roster that plays the game's own opponent instead of `tier`
///                  (`--character=ID`, ADR 0136): the autoplay's, and free play's when it chose none
public record GameOptions(boolean spike, OptionalLong seed, Tier tier, Duration aiPace, OptionalDouble speed,
                          boolean autoplay, Optional<Language> language, Optional<CardStyle> cards,
                          Optional<PremiumPolicy> premium, Optional<Quality> quality, OptionalInt samples,
                          Optional<Lab> lab, boolean windowed, double think, Optional<CharacterProfile> character) {

    /// The VFX lab's options (ADR 0071).
    ///
    /// @param card    the card to open on
    /// @param entries the entries' directory to play and watch; the repository's sources otherwise
    public record Lab(OptionalInt card, Optional<Path> entries) {

        public Lab {
            Objects.requireNonNull(card, "card");
            Objects.requireNonNull(entries, "entries");
        }
    }

    static final String SPIKE = "--spike";
    static final String SEED = "--seed=";
    static final String AI = "--ai=";
    static final String AI_PACE = "--ai-pace=";
    static final Duration DEFAULT_AI_PACE = Duration.ZERO;
    static final String SPEED = "--speed=";
    static final String AUTOPLAY = "--autoplay";
    static final String LANGUAGE = "--lang=";
    static final String CARDS = "--cards=";
    static final String PREMIUM = "--premium=";
    static final String MSAA = "--msaa=";
    static final String QUALITY = "--quality=";
    static final String LAB = "--lab";
    static final String LAB_CARD = "--lab-card=";
    static final String LAB_ENTRIES = "--lab-entries=";
    static final String WINDOWED = "--windowed";
    static final String THINK = "--think=";
    static final String CHARACTER = "--character=";
    /// Goldberry's launcher options that ask for a window of a known size.
    static final List<String> LAUNCHER_SIZED = List.of("--frames=", "--capture=", "--size=");

    public GameOptions {
        Objects.requireNonNull(seed, "seed");
        Objects.requireNonNull(tier, "tier");
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(cards, "cards");
        Objects.requireNonNull(premium, "premium");
        Objects.requireNonNull(quality, "quality");
        Objects.requireNonNull(samples, "samples");
        Objects.requireNonNull(lab, "lab");
        Objects.requireNonNull(character, "character");
        if (speed.isPresent() && !(speed.getAsDouble() >= 1 && speed.getAsDouble() <= 2)) {
            throw new IllegalArgumentException("--speed is between 1 and 2, not " + speed.getAsDouble());
        }
        if (samples.isPresent()) {
            try {
                Quality.standard().withSamples(samples.getAsInt());
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("--msaa takes 1, 2, 4 or 8, not " + samples.getAsInt(), e);
            }
        }
        if (!(think > 0 && think <= 16)) {
            throw new IllegalArgumentException("--think takes a factor above 0 and at most 16, not " + think);
        }
        if (aiPace.isNegative()) {
            throw new IllegalArgumentException("--ai-pace takes milliseconds, not " + aiPace.toMillis());
        }
    }

    /// The game's own opponent: `--character`'s Character, else `--ai`'s tier.
    public Opponent opponent() {
        return character.map(Opponent::of).orElseGet(() -> Opponent.of(tier));
    }

    /// The animation speed of this run: `--speed`, or the stored setting.
    public double speed(Settings settings) {
        return speed.orElse(settings.speed().factor());
    }

    /// The board's render features of this run: `--quality`'s tier or the stored one, with
    /// `--msaa`'s samples when given.
    public Quality quality(Settings settings) {
        var chosen = quality.orElseGet(() -> Quality.of(settings.quality()));
        return samples.isPresent() ? chosen.withSamples(samples.getAsInt()) : chosen;
    }

    /// The options in `args`; for each, the last one wins.
    ///
    /// @throws IllegalArgumentException when a value does not parse
    public static GameOptions parse(String... args) {
        var spike = false;
        var seed = OptionalLong.empty();
        var tier = Tier.LOOKAHEAD;
        var pace = DEFAULT_AI_PACE;
        var autoplay = false;
        var speed = OptionalDouble.empty();
        var language = Optional.<Language>empty();
        var cards = Optional.<CardStyle>empty();
        var premium = Optional.<PremiumPolicy>empty();
        var quality = Optional.<Quality>empty();
        var samples = OptionalInt.empty();
        var lab = false;
        var labCard = OptionalInt.empty();
        var labEntries = Optional.<Path>empty();
        var windowed = false;
        var think = 1.0;
        var character = Optional.<CharacterProfile>empty();
        for (var arg : args) {
            if (arg.equals(WINDOWED) || LAUNCHER_SIZED.stream().anyMatch(arg::startsWith)) {
                windowed = true;
            } else if (arg.equals(SPIKE)) {
                spike = true;
            } else if (arg.equals(LAB)) {
                lab = true;
            } else if (arg.startsWith(LAB_CARD)) {
                labCard = OptionalInt.of(Math.toIntExact(number(arg, LAB_CARD)));
            } else if (arg.startsWith(LAB_ENTRIES)) {
                labEntries = Optional.of(Path.of(arg.substring(LAB_ENTRIES.length())));
            } else if (arg.startsWith(THINK)) {
                try {
                    think = Double.parseDouble(arg.substring(THINK.length()));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(THINK + " takes a number: " + arg, e);
                }
            } else if (arg.startsWith(CHARACTER)) {
                var id = arg.substring(CHARACTER.length());
                character = Optional.of(Roster.standard().find(id)
                        .orElseThrow(() -> new IllegalArgumentException("no Character " + id + " in the roster")));
            } else if (arg.startsWith(SPEED)) {
                try {
                    speed = OptionalDouble.of(Double.parseDouble(arg.substring(SPEED.length())));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(SPEED + " takes a number: " + arg, e);
                }
            } else if (arg.equals(AUTOPLAY)) {
                autoplay = true;
            } else if (arg.startsWith(SEED)) {
                seed = OptionalLong.of(number(arg, SEED));
            } else if (arg.startsWith(AI_PACE)) {
                pace = Duration.ofMillis(number(arg, AI_PACE));
            } else if (arg.startsWith(AI)) {
                tier = Tier.parse(arg.substring(AI.length()));
            } else if (arg.startsWith(LANGUAGE)) {
                language = Optional.of(Language.parse(arg.substring(LANGUAGE.length())));
            } else if (arg.startsWith(CARDS)) {
                cards = Optional.of(CardStyle.parse(arg.substring(CARDS.length())));
            } else if (arg.startsWith(PREMIUM)) {
                premium = Optional.of(PremiumPolicy.parse(arg.substring(PREMIUM.length())));
            } else if (arg.startsWith(MSAA)) {
                samples = OptionalInt.of(Math.toIntExact(number(arg, MSAA)));
            } else if (arg.startsWith(QUALITY)) {
                quality = Optional.of(Quality.parse(arg.substring(QUALITY.length())));
            }
        }
        var labOptions = lab || labCard.isPresent() || labEntries.isPresent()
                ? Optional.of(new Lab(labCard, labEntries)) : Optional.<Lab>empty();
        return new GameOptions(spike, seed, tier, pace, speed, autoplay, language, cards, premium, quality, samples,
                labOptions, windowed, think, character);
    }

    private static long number(String arg, String prefix) {
        try {
            return Long.parseLong(arg.substring(prefix.length()));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(prefix + " takes a number: " + arg, e);
        }
    }
}
