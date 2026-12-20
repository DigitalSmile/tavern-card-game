package io.github.digitalsmile.tavern.app.premium;

import io.github.digitalsmile.tavern.render.quality.Tier;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PremiumPolicyTest {

    @Test
    void policiesParseTheirWords() {
        for (var policy : PremiumPolicy.values()) {
            assertEquals(policy, PremiumPolicy.parse(policy.word()));
        }
        assertEquals(PremiumPolicy.FOCUSED, PremiumPolicy.parse(" Hover "));
        assertEquals(PremiumPolicy.ALL, PremiumPolicy.parse("visible"));
        assertThrows(IllegalArgumentException.class, () -> PremiumPolicy.parse("sometimes"));
    }

    @Test
    void lowPlaysTheFocusedCardsAtMost() {
        assertEquals(PremiumPolicy.FOCUSED, PremiumPolicy.ALL.under(Tier.LOW));
        assertEquals(PremiumPolicy.OFF, PremiumPolicy.OFF.under(Tier.LOW));
        assertEquals(PremiumPolicy.ALL, PremiumPolicy.ALL.under(Tier.MEDIUM));
        assertEquals(PremiumPolicy.ALL, PremiumPolicy.ALL.under(Tier.HIGH));
    }
}
