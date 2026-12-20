package io.github.digitalsmile.tavern.app.widget;

import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/// The pointer coming onto the box or moving over it is told; nothing else is, and nothing is
/// consumed, so the content's own presses go on (ADR 0151).
class HoverWatchTest {

    @Test
    void theEntryAndEveryMoveAreToldAndNothingIsConsumed() {
        var told = new AtomicInteger();
        var content = new Text("card");
        var watch = new HoverWatch(content, told::incrementAndGet, Attributes.NONE.classes("pick-slot"));
        assertEquals(List.of(content), watch.children());
        assertEquals(Set.of("pick-slot"), watch.classes());
        for (var kind : PointerEvent.Kind.values()) {
            var event = new PointerEvent(kind, 4, 5, PointerEvent.Button.PRIMARY, 1, null);
            watch.onPointer(event);
            assertFalse(event.isConsumed(), kind.toString());
        }
        assertEquals(2, told.get(), "ENTERED and MOVED");
    }
}
