package io.github.digitalsmile.tavern.app.random;

import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.profile.record.Booking.Booked;
import io.github.digitalsmile.tavern.profile.record.Booking;
import io.github.digitalsmile.tavern.profile.record.Difficulty;
import io.github.digitalsmile.tavern.profile.record.MatchReport;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.Record;
import io.github.digitalsmile.tavern.profile.store.Loaded.Found;
import io.github.digitalsmile.tavern.profile.store.ProfileStore;
import io.github.digitalsmile.tavern.profile.store.ProfileStoreException;
import io.github.digitalsmile.tavern.roster.character.CharacterProfile;
import io.github.digitalsmile.tavern.roster.dossier.MatchReader;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/// Books a finished Random game's match into the player's Record (game-flow 7.4 step 5, ADR 0101), on the
/// ladder and Rating of its Mode (ADR 0182; called `ClassicBooking` before Modern): the match read from the
/// player's Seat, [Booking]'s Score, Rating and Dossier, and the opponent among the recent ones, kept in one
/// change of the profile. A profile that cannot be written books
/// nothing: the player still sees the Score, against an empty Record, and why.
public final class RandomGameBooking {

    private static final Logger LOG = LoggerFactory.getLogger(RandomGameBooking.class);

    /// The player's Seat.
    static final int PLAYER = 0;

    private final ProfileStore profiles;
    private final MatchReader reader;

    public RandomGameBooking(ProfileStore profiles, MatchReader reader) {
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.reader = Objects.requireNonNull(reader, "reader");
    }

    /// The player's Record now; an empty one when there is none to read.
    public Record record() {
        return profiles.load() instanceof Found(var profile) ? profile.record() : Record.EMPTY;
    }

    /// Books the match of `replay`, played with a deck of `faction` against `opponent` at Normal.
    ///
    /// @return what was booked, and whether it was kept
    public Outcome book(Replay replay, CharacterProfile opponent, Faction faction) {
        return book(replay, opponent, faction, Difficulty.NORMAL);
    }

    /// Books the match of `replay`, played at `difficulty` (ADR 0106: Score's `D`).
    ///
    /// @return what was booked, and whether it was kept
    public Outcome book(Replay replay, CharacterProfile opponent, Faction faction, Difficulty difficulty) {
        return book(replay, opponent, faction, difficulty, Mode.CLASSIC);
    }

    /// Books the match of `replay`, played at `difficulty` in `mode` (ADR 0182): a Modern match on the Modern
    /// ladder and Rating, `faction` its deck's Home faction.
    ///
    /// @return what was booked, and whether it was kept
    public Outcome book(Replay replay, CharacterProfile opponent, Faction faction, Difficulty difficulty, Mode mode) {
        var report = new MatchReport(mode, opponent, faction, reader.read(replay, PLAYER), difficulty, false);
        var booked = new AtomicReference<Booked>();
        try {
            profiles.update(profile -> {
                var done = Booking.book(profile.record(), report);
                booked.set(done);
                return profile.withRecord(done.record().withRecent(opponent.id()));
            });
            LOG.info("booked {} points against {}, {} rating {} -> {}", booked.get().score().points(),
                    opponent.id(), mode.word(), booked.get().before().elo(), booked.get().after().elo());
            return new Outcome(booked.get(), true, mode);
        } catch (ProfileStoreException e) {
            LOG.warn("cannot book the match: {}", e.getMessage());
            return new Outcome(Booking.book(Record.EMPTY, report), false, mode);
        }
    }

    /// What one booking did.
    ///
    /// @param booked the Score and the Rating's move
    /// @param kept   whether the Record kept it
    /// @param mode   the Mode it was booked in, whose Rating moved
    public record Outcome(Booked booked, boolean kept, Mode mode) {

        public Outcome {
            Objects.requireNonNull(booked, "booked");
            Objects.requireNonNull(mode, "mode");
        }

        /// The result banner's lines: the Score against whom, the Rating's move, and a profile that
        /// could not keep them.
        public List<String> lines(Texts texts, CharacterProfile opponent) {
            var code = texts.language().code();
            var score = texts.get(MatchMsg.RESULT_SCORE, booked.score().points(), opponent.name().in(code),
                    opponent.tier().number());
            var rating = RandomGameBooking.rating(booked, mode, texts);
            return kept ? List.of(score, rating) : List.of(score, rating, texts.get(MatchMsg.RESULT_NOT_KEPT));
        }
    }

    /// The Rating's move in words, the Rating of `mode` (ADR 0184: a Modern match moves the Modern Rating).
    public static String rating(Booked booked, Mode mode, Texts texts) {
        return texts.get(mode == Mode.MODERN ? MatchMsg.RESULT_RATING_MODERN : MatchMsg.RESULT_RATING, booked.before().elo(),
                booked.after().elo(), booked.after().band().number());
    }
}
