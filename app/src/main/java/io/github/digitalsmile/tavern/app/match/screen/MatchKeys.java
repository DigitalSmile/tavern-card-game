package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.input.event.KeyEvent;
import dev.goldberry.input.key.Key;
import dev.goldberry.render.event.EventLoop;
import io.github.digitalsmile.tavern.app.keys.Control;
import io.github.digitalsmile.tavern.app.match.hold.PassHold;
import io.github.digitalsmile.tavern.app.match.hud.TurnCoin;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.rules.action.Action.EndTurn;
import io.github.digitalsmile.tavern.rules.action.Action.Pass;
import io.github.digitalsmile.tavern.rules.action.Action.UseLeader;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;

/// The match screen's keys (ADR 0087): Esc, Enter, L, H, G and Shift+G; and Space, held for
/// [PassHold#SECONDS] to pass while its ring fills (ADR 0091), or pressed to end the turn once a card is
/// played (ADR 0149). A press held on the coin passes as Space held does (ADR 0125).
final class MatchKeys {

    private final MatchScreen.ScreenState screen;
    private final TimelinePlayer timelines;
    /// Space held to pass (ADR 0091), and the timer that passes when it has been held long enough.
    private final PassHold hold = new PassHold();
    private Optional<EventLoop.Timer> holdTimer = Optional.empty();

    /// The keys of `screen`, its hold timed on `timelines`' host.
    MatchKeys(MatchScreen.ScreenState screen, TimelinePlayer timelines) {
        this.screen = Objects.requireNonNull(screen, "screen");
        this.timelines = Objects.requireNonNull(timelines, "timelines");
    }

    /// The hold to pass, for its ring.
    PassHold hold() {
        return hold;
    }

    /// Stops the hold's timer: the screen goes.
    void dispose() {
        holdTimer.ifPresent(EventLoop.Timer::cancel);
    }

    /// What a key does in the match (ADR 0087). With the menu open only Esc does anything; behind
    /// the inspect view or the graveyard browser, nothing is played.
    boolean key(Control control) {
        if (screen.menuOpen() && control != Control.BACK) {
            return false;
        }
        boolean panel = screen.controller().inspection().isPresent() || screen.browsing().isPresent();
        return switch (control) {
            case BACK -> back();
            case CONFIRM -> !panel && confirm();
            case LEADER -> !panel && screen.submitCommand(UseLeader.class::isInstance);
            case HIDE_PICKER -> !panel && screen.togglePicker();
            case YOUR_GRAVEYARD -> screen.toggleBrowsing(TableSide.PLAYER);
            case ENEMY_GRAVEYARD -> screen.toggleBrowsing(TableSide.OPPONENT);
        };
    }

    /// Space, down and up, before any widget hears it (ADR 0091): held for [PassHold#SECONDS] it
    /// passes, and the ring fills meanwhile; once a card is played it ends the turn as it goes
    /// down (ADR 0149). Taken whether or not either is offered, so a focused button never takes it
    /// for a press.
    boolean key(KeyEvent event) {
        if (event.key() != Key.SPACE || !event.modifiers().none()) {
            return false;
        }
        if (event.kind() == KeyEvent.Kind.PRESSED && !event.isRepeat()) {
            if (!endTurn()) {
                holdPass();
            }
        } else if (event.kind() == KeyEvent.Kind.RELEASED) {
            letGoOfPass();
        }
        return true;
    }

    /// Ends the turn when End turn is offered (a card is played: no pass then) and nothing covers
    /// the board; returns whether it did. No hold: ending a turn gives nothing away.
    private boolean endTurn() {
        if (screen.menuOpen() || screen.busy() || screen.controller().inspection().isPresent()
                || screen.browsing().isPresent()) {
            return false;
        }
        return screen.submitCommand(EndTurn.class::isInstance);
    }

    /// Starts the hold, when a pass is offered and nothing covers the board.
    void holdPass() {
        var host = timelines.host();
        boolean offered = screen.status().commands().stream().anyMatch(command -> command.action() instanceof Pass);
        if (host.isEmpty() || hold.holding() || screen.menuOpen() || screen.busy() || !offered
                || screen.controller().inspection().isPresent() || screen.browsing().isPresent()) {
            return;
        }
        screen.change(() -> hold.press(timelines.seconds()));
        holdTimer = Optional.of(host.get().after(Duration.ofMillis(Math.round(PassHold.SECONDS * 1000)),
                this::passWhenHeld));
    }

    /// The hold has lasted: the pass, unless the key went up meanwhile.
    private void passWhenHeld() {
        if (!screen.isMounted() || !hold.holding()) {
            return;
        }
        if (!hold.due(timelines.seconds())) {
            holdTimer = Optional.of(timelines.host().orElseThrow().after(Duration.ofMillis(5), this::passWhenHeld));
            return;
        }
        holdTimer = Optional.empty();
        screen.change(hold::release);
        screen.submitCommand(Pass.class::isInstance);
    }

    /// Space came up: no pass, the ring goes.
    void letGoOfPass() {
        holdTimer.ifPresent(EventLoop.Timer::cancel);
        holdTimer = Optional.empty();
        if (hold.holding()) {
            screen.change(hold::release);
        }
    }

    /// Esc: closes the topmost of the menu, the inspect view and the browser; else puts back the
    /// card picked up; else opens the menu.
    private boolean back() {
        if (screen.menuOpen()) {
            screen.toggleMenu();
        } else if (screen.controller().inspection().isPresent()) {
            screen.closeInspection();
        } else if (screen.browsing().isPresent()) {
            screen.change(screen::stopBrowsing);
        } else if (screen.pointer().putBackHeld()) {
            return true;
        } else {
            screen.toggleMenu();
        }
        return true;
    }

    /// Enter: a new match on the result screen; else what a click on the coin does: Done, End turn
    /// or Skip, whichever is offered (ADR 0125).
    private boolean confirm() {
        if (!screen.busy() && screen.status().result().isPresent()) {
            if (screen.screen().again() || screen.screen().leave().isEmpty()) {
                screen.restart();
            } else {
                screen.screen().leave().get().run();
            }
            return true;
        }
        return screen.submitCommand(TurnCoin::clicks);
    }
}
