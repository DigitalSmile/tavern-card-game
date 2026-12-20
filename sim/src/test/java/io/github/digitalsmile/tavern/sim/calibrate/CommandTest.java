package io.github.digitalsmile.tavern.sim.calibrate;

import io.github.digitalsmile.tavern.sim.calibrate.Command.All;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Apply;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Bench;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Check;
import io.github.digitalsmile.tavern.sim.calibrate.Command.CheckDecks;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Climb;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Decks;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Measure;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Mirror;
import io.github.digitalsmile.tavern.sim.calibrate.Command.Tune;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/// The calibration's command line read into commands (ADR 0107): the arguments the runners give
/// (`scripts/calibration`) and the defaults of those left out.
class CommandTest {

    private static Command parse(String... args) {
        return Command.parse(args);
    }

    @Test
    void argumentsLeftOutTakeTheirDefaults() {
        assertEquals(new Measure(20, 1, Path.of("/tmp/measure.json"), Optional.empty()), parse());
        assertEquals(new Tune(20, 1, 10, Path.of("/tmp/tune.json"), new Tune.Tiers()), parse("tune"));
        assertEquals(new Apply(Path.of("/tmp/tune.json")), parse("apply"));
        assertEquals(new Climb(8, 1, 0, Ladder.RUNGS.size() - 1), parse("ladder"));
        assertEquals(new Mirror(BudgetSpec.parse("i40"), BudgetSpec.parse("i80"), 8, 1, Optional.empty()),
                parse("probe", "i40", "i80"));
        assertEquals(new Decks(20, 1, Path.of("/tmp/decks.json")), parse("decks"));
        assertEquals(new CheckDecks(Path.of("/tmp/decks.json")), parse("check-decks"));
        assertEquals(new All(20, 20, 1, Path.of("/tmp/calibration.json"), Optional.empty(), Optional.empty()),
                parse("all"));
        assertEquals(new All(30, 30, 1, Path.of("/tmp/calibration.json"), Optional.empty(), Optional.empty()),
                parse("all", "30"), "the decks' games per pair are the Characters'");
        assertEquals(new Check(), parse("check"));
    }

    @Test
    void theRunnersCommandLinesAreRead() {
        // the steps of scripts/calibration/calibrate.sh and calibrate.ps1
        assertEquals(new CheckDecks(Path.of("run/decks.json")), parse("check-decks", "run/decks.json"));
        assertEquals(new Decks(16, 7, Path.of("run/decks.json.partial")),
                parse("decks", "16", "7", "run/decks.json.partial"));
        assertEquals(new Tune(12, 7, 6, Path.of("run/tune.json"), new Tune.Resume("more")),
                parse("tune", "12", "7", "6", "run/tune.json", "more"));
        assertEquals(new Tune(12, 7, 6, Path.of("run/tune.json"), new Tune.Resume("resume")),
                parse("tune", "12", "7", "6", "run/tune.json", "resume"));
        assertEquals(new Tune(12, 7, 6, Path.of("run/tune.json"), new Tune.FromDecks(Path.of("run/decks.json"))),
                parse("tune", "12", "7", "6", "run/tune.json", "run/decks.json"));
        assertEquals(new All(100, 16, 8, Path.of("run/calibration.json.partial"), Optional.of(Path.of("run/tune.json")),
                        Optional.of(Path.of("run/decks.json"))),
                parse("all", "100", "16", "8", "run/calibration.json.partial", "run/tune.json", "run/decks.json"));
        assertEquals(new Apply(Path.of("run/tune.json")), parse("apply", "run/tune.json"));
        assertEquals(new Bench(16, 7, Path.of("run/decks.json"),
                        List.of(Path.of("roster/deck/nr-control.json"), Path.of("b.json"))),
                parse("bench", "16", "7", "run/decks.json", "roster/deck/nr-control.json", "b.json"));
    }

    @Test
    void everyArgumentCanBeGiven() {
        assertEquals(new Tune(4, 2, 3, Path.of("t.json"), new Tune.Rungs(List.of(1, 5, 2))),
                parse("tune", "4", "2", "3", "t.json", "1,5,2"));
        assertEquals(new Climb(3, 9, 2, 4), parse("ladder", "3", "9", "2", "4"));
        assertEquals(new Mirror(BudgetSpec.parse("i40"), BudgetSpec.parse("i80,d2"), 1, 3,
                        Optional.of(List.of("nr-starter", "ng-starter"))),
                parse("probe", "i40", "i80,d2", "1", "3", "nr-starter,ng-starter"));
        assertEquals(new Measure(5, 6, Path.of("m.json"), Optional.of(Path.of("t.json"))),
                parse("measure", "5", "6", "m.json", "t.json"));
        assertEquals(new All(5, 6, 7, Path.of("c.json"), Optional.empty(), Optional.of(Path.of("d.json"))),
                parse("all", "5", "6", "7", "c.json", "-", "d.json"), "`-` for no tune output");
        assertEquals("check-decks", parse("check-decks").word());
        assertEquals("ladder", parse("ladder").word());
        assertEquals("probe", parse("probe", "i40", "i80").word());
    }

    @Test
    void aBrokenCommandLineIsRefused() {
        assertEquals("no calibration command nosuch",
                assertThrows(IllegalArgumentException.class, () -> parse("nosuch")).getMessage());
        assertEquals("probe a b [games per deck] [seed] [decks]",
                assertThrows(IllegalArgumentException.class, () -> parse("probe", "i40")).getMessage());
        assertEquals("bench games seed ratings.json deck.json…",
                assertThrows(IllegalArgumentException.class, () -> parse("bench", "1", "2")).getMessage());
        assertThrows(NumberFormatException.class, () -> parse("tune", "x"));
        assertThrows(NumberFormatException.class, () -> parse("bench", "x"), "the games are read first");
        assertThrows(NumberFormatException.class, () -> parse("tune", "4", "2", "3", "t.json", "1,a"));
        assertThrows(IllegalArgumentException.class, () -> parse("probe", "q1", "i80"), "a broken Budget");
    }
}
