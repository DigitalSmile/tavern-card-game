package io.github.digitalsmile.tavern.host.view;

import io.github.digitalsmile.tavern.rules.random.Pcg32;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.OptionalInt;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AliasesTest {

    private final Aliases aliases = new Aliases(Pcg32.seeded(5), 50);

    @Test
    void everyInstanceHasItsOwnAliasThatIsNotItsId() {
        // when
        var all = IntStream.range(0, 50).map(aliases::of).boxed().toList();
        // then
        assertEquals(50, new HashSet<>(all).size());
        assertTrue(all.stream().allMatch(alias -> alias >= 0 && alias < Aliases.BOUND));
        assertTrue(IntStream.range(0, 50).filter(id -> all.get(id) == id).count() < 2);
        assertNotEquals(all.stream().sorted().toList(), all, "aliases in list order would tell the list position");
    }

    @Test
    void anAliasLeadsBackToItsInstance() {
        // given
        int alias = aliases.of(17);
        // then
        assertEquals(OptionalInt.of(17), aliases.instance(alias));
        assertEquals(OptionalInt.empty(), aliases.instance(Aliases.BOUND));
    }

    @Test
    void aRenewedAliasNamesNothingAnyMore() {
        // given
        int old = aliases.of(3);
        // when
        int returned = aliases.renew(3);
        // then
        assertEquals(old, returned);
        assertNotEquals(old, aliases.of(3));
        assertEquals(OptionalInt.empty(), aliases.instance(old));
        assertEquals(OptionalInt.of(3), aliases.instance(aliases.of(3)));
    }

    @Test
    void negativeIdsStayAsTheyAreAndNewInstancesGetAnAlias() {
        assertEquals(-1, aliases.of(-1));
        int alias = aliases.of(120);
        assertEquals(OptionalInt.of(120), aliases.instance(alias));
    }

    @Test
    void theSameSeedGivesTheSameAliases() {
        var again = new Aliases(Pcg32.seeded(5), 50);
        assertEquals(aliases.of(9), again.of(9));
        assertNotEquals(aliases.of(9), new Aliases(Pcg32.seeded(6), 50).of(9));
    }
}
