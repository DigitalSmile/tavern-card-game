package io.github.digitalsmile.gwent.app.character.banter;

import io.github.digitalsmile.gwent.app.i18n.Language;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.random.RandomGenerator;

/// What one Character says in one match (ADR 0158): a line from its voice for each [Situation] the
/// match comes to, its own greeting first. The round's and the match's ends and the greeting are
/// always spoken about. The rest only now and then ([#CHANCES]), and never within [#QUIET] seconds of
/// the last line's end, so it comments without chattering. A line is never the one it said last for
/// the same situation.
public final class Banter {

    /// How long a line stays by the avatar, in seconds.
    public static final double SHOWN = 5;
    /// The quiet after a line before an occasional one, in seconds.
    public static final double QUIET = 6;
    /// How likely an occasional situation is spoken about.
    static final Map<Situation, Double> CHANCES = Map.of(
            Situation.PLAYER_PASSED, 0.9,
            Situation.PASSED, 0.7,
            Situation.STRONG_PLAY, 0.5,
            Situation.PLAYER_STRONG_PLAY, 0.6,
            Situation.FALLING_BEHIND, 0.7);

    private final BanterBook book;
    private final String character;
    private final String voice;
    private final RandomGenerator random;
    private final Map<Situation, Integer> last = new EnumMap<>(Situation.class);
    private boolean greeted;
    private double quietUntil = Double.NEGATIVE_INFINITY;

    /// `character` (a roster id) speaking from `book`, its choices drawn from `random`.
    public Banter(BanterBook book, String character, RandomGenerator random) {
        this.book = Objects.requireNonNull(book, "book");
        this.character = Objects.requireNonNull(character, "character");
        this.random = Objects.requireNonNull(random, "random");
        this.voice = book.voice(character);
    }

    /// Whether it has greeted the player.
    public boolean greeted() {
        return greeted;
    }

    /// The voice it speaks in.
    public String voice() {
        return voice;
    }

    /// What it says about `situation` at `now` in `language`, if anything.
    public Optional<Spoken> say(Situation situation, Language language, double now) {
        Objects.requireNonNull(situation, "situation");
        Objects.requireNonNull(language, "language");
        if (!situation.always() && (now < quietUntil || random.nextDouble() >= CHANCES.getOrDefault(situation, 0.0))) {
            return Optional.empty();
        }
        var text = situation == Situation.GREETING && !greeted
                ? book.greeting(character, language).or(() -> line(situation, language))
                : line(situation, language);
        if (situation == Situation.GREETING) {
            greeted = true;
        }
        return text.map(found -> {
            quietUntil = now + SHOWN + QUIET;
            return new Spoken(found, now + SHOWN);
        });
    }

    /// A line of its voice for `situation`, not the one it said last for it.
    private Optional<String> line(Situation situation, Language language) {
        var lines = book.lines(voice, situation, language);
        if (lines.isEmpty()) {
            return Optional.empty();
        }
        int previous = last.getOrDefault(situation, -1);
        int index = random.nextInt(lines.size());
        if (index == previous && lines.size() > 1) {
            index = (index + 1 + random.nextInt(lines.size() - 1)) % lines.size();
        }
        last.put(situation, index);
        return Optional.of(lines.get(index));
    }
}
