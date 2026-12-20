package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.Goldberry;
import io.github.digitalsmile.tavern.app.match.AiTurn;
import io.github.digitalsmile.tavern.rules.action.Action;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.function.Consumer;

/// Works out the AI's move and hands it back (ADR 0043).
public interface AiRunner {

    /// Runs `turn`'s search and calls `answer` with its action on the UI thread.
    void run(AiTurn turn, Consumer<Action> answer);

    /// The search on a virtual thread, taking at least `pace` (an artificial thinking time; the
    /// timeline shows the move itself, ADR 0044); the answer comes back on the UI thread.
    static AiRunner background(Duration pace) {
        Logger log = LoggerFactory.getLogger(AiRunner.class);
        return (turn, answer) -> Goldberry.async(() -> {
            long start = System.nanoTime();
            var action = turn.search().get();
            long left = pace.toNanos() - (System.nanoTime() - start);
            if (left > 0) {
                try {
                    Thread.sleep(Duration.ofNanos(left));
                } catch (InterruptedException _) {
                    Thread.currentThread().interrupt();
                }
            }
            return action;
        }).thenAccept(answer).exceptionally(failure -> {
            log.error("the AI failed to choose a move", failure);
            return null;
        });
    }

    /// The search right away, on the caller's thread: for tests.
    static AiRunner immediate() {
        return (turn, answer) -> answer.accept(turn.search().get());
    }
}
