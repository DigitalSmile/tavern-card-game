package io.github.digitalsmile.tavern.app.match.hud;

import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.rules.action.Action.Choose;
import io.github.digitalsmile.tavern.rules.action.Action.EndMulligan;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;
import io.github.digitalsmile.tavern.rules.resolution.PendingChoice;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The coin as the turn button (ADR 0125): a click ends the mulligan, the turn or skips; a held press
/// passes; the caption says what is offered.
class TurnCoinTest {

    private static final Command PASS = new Command("Pass", new Pass());
    private static final Command LEADER = new Command("Leader: Foltest", new UseLeader());
    private static final Command END = new Command("End turn", new EndTurn());
    private static final Command SKIP = new Command("Skip", new Choose(List.of(PendingChoice.DECLINE)));

    @Test
    void aClickEndsTheTurnOrSkipsButNeverPassesOrUsesTheLeader() {
        assertEquals(Optional.of(END), TurnCoin.click(List.of(LEADER, PASS, END)));
        assertEquals(Optional.of(SKIP), TurnCoin.click(List.of(SKIP)));
        assertTrue(TurnCoin.click(List.of(PASS, LEADER)).isEmpty());
        assertTrue(TurnCoin.clicks(new EndMulligan()));
        assertFalse(TurnCoin.clicks(new Choose(List.of(3))), "an answer is not a skip");
    }

    @Test
    void aHeldPressPasses() {
        assertEquals(Optional.of(PASS), TurnCoin.hold(List.of(LEADER, PASS)));
        assertTrue(TurnCoin.hold(List.of(END)).isEmpty());
    }

    @Test
    void theCaptionSaysWhatAClickAndAHoldDo() {
        var texts = Texts.english();
        assertEquals(List.of("End turn"), TurnCoin.caption(List.of(END, LEADER), texts));
        assertEquals(List.of("Hold to pass"), TurnCoin.caption(List.of(PASS, LEADER), texts));
        assertEquals(List.of("Skip", "Hold to pass"), TurnCoin.caption(List.of(SKIP, PASS), texts));
        assertTrue(TurnCoin.caption(List.of(), texts).isEmpty(), "nothing to say on the opponent's move");
    }
}
