package io.github.digitalsmile.tavern.tournament.run;

import io.github.digitalsmile.tavern.profile.record.FinishedRun;
import io.github.digitalsmile.tavern.profile.record.Mode;
import io.github.digitalsmile.tavern.profile.record.RunCup;
import io.github.digitalsmile.tavern.profile.record.RunMatch;
import io.github.digitalsmile.tavern.tournament.collection.Holdings;
import io.github.digitalsmile.tavern.tournament.cup.CupPreset;
import io.github.digitalsmile.tavern.tournament.cup.Entrant;
import io.github.digitalsmile.tavern.tournament.play.MatchSeeds;
import io.github.digitalsmile.tavern.tournament.stake.Transfer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/// A Tournament Run (game-flow glossary, 7.3; ADR 0168): its seed and Mode, the Cups it has played, the one
/// it is in, and the player's Matches, whose Score the Run adds to its Mode's ladder when it ends. A
/// value: each step returns the next one. Each Cup's seed comes from the Run's, so the seed lineage
/// carries over from Cup to Cup. A Modern Run holds its world besides (ADR 0183): every entrant's Collection
/// and allowance, carried from Cup to Cup.
///
/// @param seed     the Run's seed
/// @param mode     Classic or Modern
/// @param finished the Cups played, the first first
/// @param current  the Cup the Run is in, if it is in one
/// @param matches  the player's Matches, the first first
/// @param holdings what every entrant holds, in a Modern Run only
public record Run(long seed, Mode mode, List<FinishedCup> finished, Optional<CurrentCup> current,
                  List<RunMatch> matches, Optional<Holdings> holdings) {

    public Run {
        Objects.requireNonNull(mode, "mode");
        finished = List.copyOf(finished);
        Objects.requireNonNull(current, "current");
        matches = List.copyOf(matches);
        Objects.requireNonNull(holdings, "holdings");
        if (holdings.isPresent() != (mode == Mode.MODERN)) {
            throw new IllegalArgumentException("a Modern Run holds its entrants' Collections, a Classic Run none");
        }
        if (holdings.isPresent() && !holdings.get().entrants().containsKey(Entrant.PLAYER.id())) {
            throw new IllegalArgumentException("the player holds nothing");
        }
    }

    /// A Classic Run.
    public Run(long seed, Mode mode, List<FinishedCup> finished, Optional<CurrentCup> current, List<RunMatch> matches) {
        this(seed, mode, finished, current, matches, Optional.empty());
    }

    /// A Classic Run about to enter its first Cup.
    public static Run classic(long seed) {
        return new Run(seed, Mode.CLASSIC, List.of(), Optional.empty(), List.of());
    }

    /// A Modern Run about to enter its first Cup, the player holding their starting Collection in `holdings`.
    public static Run modern(long seed, Holdings holdings) {
        return new Run(seed, Mode.MODERN, List.of(), Optional.empty(), List.of(), Optional.of(holdings));
    }

    /// The Run with its entrants now holding `value`.
    ///
    /// @throws IllegalArgumentException when it is a Classic Run
    public Run withHoldings(Holdings value) {
        return new Run(seed, mode, finished, current, matches, Optional.of(value));
    }

    /// `entrant`'s Provision allowance now (game-flow 4.4): each Series won counts as it ends; empty in a Classic
    /// Run.
    public Optional<Integer> allowance(Entrant entrant) {
        return holdings.map(found -> found.of(entrant).allowance());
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
        return new Run(seed, mode, finished, Optional.of(cup), matches, holdings);
    }

    /// The Run with its current Cup now `cup`.
    public Run withCurrent(CurrentCup cup) {
        if (current.isEmpty()) {
            throw new IllegalStateException("the Run is in no Cup");
        }
        return new Run(seed, mode, finished, Optional.of(cup), matches, holdings);
    }

    /// The Run with the player's Match `match` played.
    public Run played(RunMatch match) {
        var next = new ArrayList<>(matches);
        next.add(match);
        return new Run(seed, mode, finished, current, next, holdings);
    }

    /// The Run with its current Cup, which is over, among the finished ones; in Modern its winner's allowance
    /// grows by the Cup.
    ///
    /// @throws IllegalStateException when it is in no Cup, or the Cup is not over
    public Run finishCup() {
        return finishCup(List.of());
    }

    /// Like [#finishCup()], the Cup's Pot having been paid out as `pot`, which the Holdings show already.
    public Run finishCup(List<Transfer> pot) {
        var cup = current.orElseThrow(() -> new IllegalStateException("the Run is in no Cup")).cup();
        if (!cup.over()) {
            throw new IllegalStateException("the Cup is not over");
        }
        var standings = cup.bracket().standings().stream().map(Entrant::id).toList();
        var done = new ArrayList<>(finished);
        done.add(new FinishedCup(cup.rules(), cup.seed(), standings, cup.bracket().placing(Entrant.PLAYER),
                cup.bonus(Entrant.PLAYER), pot));
        return new Run(seed, mode, done, Optional.empty(), matches,
                holdings.map(found -> found.afterCup(cup.bracket())));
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
