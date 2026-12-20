package io.github.digitalsmile.tavern.rules.state;

import io.github.digitalsmile.tavern.rules.fixture.Given;
import io.github.digitalsmile.tavern.rules.random.Pcg32;
import io.github.digitalsmile.tavern.rules.resolution.ResolutionQueue;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static io.github.digitalsmile.tavern.rules.fixture.TestCards.unit;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameViewTest {

    /// Return types a script could change the match through.
    private static final Set<Class<?>> MUTABLE = Set.of(GameState.class, Pcg32.class, ResolutionQueue.class,
            IntList.class);

    @Test
    void noMethodChangesTheStateOrHandsOutWhatCould() {
        for (Method method : GameView.class.getMethods()) {
            var name = method.getName();
            assertNotEquals(void.class, method.getReturnType(), name + " is a mutator");
            assertTrue(!name.startsWith("set") && !name.equals("addInstance"), name);
            assertTrue(!MUTABLE.contains(method.getReturnType()), name + " returns " + method.getReturnType());
        }
    }

    @Test
    void theArraysAndListsItHandsOutAreCopies() {
        // given
        GameState state = Given.state().hand(0, unit(1, 1), unit(2, 1)).hand(1, unit(3, 1)).build();
        state.remember(0, 1);
        state.recordPlay(0, 1);
        GameView view = state;
        long before = state.hash();
        // when
        view.cards(0, Zone.HAND)[0] = 2;
        view.plays(0)[0] = 9;
        view.remembered(0).clear();
        // then
        assertEquals(before, state.hash());
        assertEquals(List.of(0, 1), Arrays.stream(view.cards(0, Zone.HAND)).boxed().toList());
    }
}
