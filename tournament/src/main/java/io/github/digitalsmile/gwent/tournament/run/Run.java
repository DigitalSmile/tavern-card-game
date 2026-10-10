package io.github.digitalsmile.gwent.tournament.run;

import io.github.digitalsmile.gwent.profile.record.FinishedRun;
import io.github.digitalsmile.gwent.profile.record.Mode;
import io.github.digitalsmile.gwent.profile.record.RunCup;
import io.github.digitalsmile.gwent.profile.record.RunMatch;
import io.github.digitalsmile.gwent.tournament.cup.CupPreset;
import io.github.digitalsmile.gwent.tournament.cup.Entrant;
import io.github.digitalsmile.gwent.tournament.play.MatchSeeds;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Tournament Run (game-flow glossary, 7.3; ADR 0168): its seed and Mode, the Cups it has played, the one
/// it is in, and the player's Matches, whose Score the Run adds to its Mode's ladder when it ends. A
/// value: each step returns the next one. Each Cup's seed comes from the Run's, so the seed lineage
/// carries over from Cup to Cup.
///
/// @param seed     the Run's seed
/// @param mode     Classic; Modern comes with M12
/// @param finished the Cups played, the first first
/// @param current  the Cup the Run is in, if it is in one
/// @param matches  the player's Matches, the first first
public record Run(long seed, Mode mode, List<FinishedCup> finished, Optional<CurrentCup> current,
                  List<RunMatch> matches) {

    public Run {
        Objects.requireNonNull(mode, "mode");
        finished = List.copyOf(finished);
        Objects.requireNonNull(current, "current");
        matches = List.copyOf(matches);
        if (mode != Mode.CLASSIC) {
            throw new IllegalArgumentException("a Modern Run comes with M12");
        }
    }

    /// A Classic Run about to enter its first Cup.
    public static Run classic(long seed) {
        return new Run(seed, Mode.CLASSIC, List.of(), Optional.empty(), List.of());
    }

    /// The seed of the next Cup.
    public long nextCupSeed() {
        return MatchSeeds.of(seed, finished.size());
    }

    /// The Run in the Cup `cup`.
    ///
    /// @throws IllegalStateException when it is in one already
    public Run enter(CurrentCup cup) {
        if (current.isPresent()) {
            throw new IllegalStateException("the Run is in a Cup already");
        }
        return new Run(seed, mode, finished, Optional.of(cup), matches);
    }

    /// The Run with its current Cup now `cup`.
    public Run withCurrent(CurrentCup cup) {
        if (current.isEmpty()) {
            throw new IllegalStateException("the Run is in no Cup");
        }
        return new Run(seed, mode, finished, Optional.of(cup), matches);
    }

    /// The Run with the player's Match `match` played.
    public Run played(RunMatch match) {
        var next = new ArrayList<>(matches);
        next.add(match);
        return new Run(seed, mode, finished, current, next);
    }

    /// The Run with its current Cup, which is over, among the finished ones.
    ///
    /// @throws IllegalStateException when it is in no Cup, or the Cup is not over
    public Run finishCup() {
        var cup = current.orElseThrow(() -> new IllegalStateException("the Run is in no Cup")).cup();
        if (!cup.over()) {
            throw new IllegalStateException("the Cup is not over");
        }
        var standings = cup.bracket().standings().stream().map(Entrant::id).toList();
        var done = new ArrayList<>(finished);
        done.add(new FinishedCup(cup.rules(), cup.seed(), standings, cup.bracket().placing(Entrant.PLAYER),
                cup.bonus(Entrant.PLAYER)));
        return new Run(seed, mode, done, Optional.empty(), matches);
    }

    /// The Cup bonuses so far.
    public int bonus() {
        return finished.stream().mapToInt(FinishedCup::bonus).sum();
    }

    /// The Run's Score so far: its Matches' and its Cup bonuses.
    public int score() {
        return matches.stream().mapToInt(RunMatch::points).sum() + bonus();
    }

    /// The Run as the Record keeps it once the player ends it at `at` (ADR 0173): its Cups with their
    /// standings, the player's place and bonus, a preset Cup by its word, and its Matches.
    ///
    /// @throws IllegalStateException when it is in a Cup
    public FinishedRun ended(Instant at) {
        if (current.isPresent()) {
            throw new IllegalStateException("the Run is in a Cup");
        }
        var cups = finished.stream().map(cup -> new RunCup(CupPreset.of(cup.rules()).map(CupPreset::word),
                cup.standings(), cup.standings().indexOf(Entrant.PLAYER.id()) + 1, cup.bonus())).toList();
        return new FinishedRun(mode, at, cups, matches);
    }
}
