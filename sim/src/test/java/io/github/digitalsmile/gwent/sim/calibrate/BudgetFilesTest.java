package io.github.digitalsmile.gwent.sim.calibrate;

import io.github.digitalsmile.gwent.ai.tree.Budget;
import io.github.digitalsmile.gwent.json.io.JsonReader;
import io.github.digitalsmile.gwent.roster.character.CharacterFile;
import io.github.digitalsmile.gwent.roster.character.StrengthTier;
import io.github.digitalsmile.gwent.roster.deck.DeckPool;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BudgetFilesTest {

    @TempDir
    Path dir;

    /// `budget` without its time cap.
    private static Budget uncapped(Budget budget) {
        return new Budget(budget.iterations(), budget.noise(), budget.prior(), budget.depth(), budget.slip(),
                budget.blunder(), Optional.empty());
    }

    @Test
    void aTunedBudgetIsWrittenIntoTheCharactersFileAndNothingElseChanges() throws IOException {
        // given: Velerad's file as the roster has it (the tests run in sim/)
        var original = Path.of("..").resolve(BudgetFiles.ROSTER).resolve("velerad.json");
        var file = dir.resolve("velerad.json");
        Files.copy(original, file);
        var budget = BudgetSpec.parse("i400,n1,p0.6,s0.3,b0.5");
        // when: twice, the second replacing the first
        BudgetFiles.apply(dir, Map.of("velerad", BudgetSpec.parse("i1500,d2")));
        BudgetFiles.apply(dir, Map.of("velerad", budget));
        // then: the Budget reads back, with the Tier's time cap
        var character = CharacterFile.read(JsonReader.read(file), DeckPool.standard());
        assertEquals(budget, uncapped(character.budget()));
        assertEquals(StrengthTier.T4.budget().timeCap(), character.budget().timeCap());
        // and the rest of the file is as it was, the budget at its end (the roster's files have their
        // calibrated Budgets since ADR 0107's first run)
        var before = JsonReader.read(original).asObject().members();
        var after = JsonReader.read(file).asObject().members();
        before.forEach((key, value) -> {
            if (!key.equals("budget")) {
                assertEquals(value, after.get(key), key);
            }
        });
        assertEquals(before.size() + (before.containsKey("budget") ? 0 : 1), after.size());
        assertEquals("budget", after.lastEntry().getKey());
    }
}
