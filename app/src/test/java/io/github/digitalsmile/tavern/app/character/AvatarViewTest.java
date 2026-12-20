package io.github.digitalsmile.tavern.app.character;

import dev.goldberry.widgets.core.image.Fit;
import dev.goldberry.widgets.text.Text;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A Character's avatar as a widget (ADR 0136).
class AvatarViewTest {

    @Test
    void anAvatarIsItsPictureWholeNamedByTheCharacter() {
        var file = Path.of("avatars/zyvik.png");
        var view = AvatarView.of(file, "Zyvik", "the-id", "home-avatar");
        assertEquals("Zyvik", view.alt());
        assertFalse(view.decorative());
        assertEquals(Fit.CONTAIN, view.fit());
        assertEquals("the-id", view.attributes().id());
        assertEquals(Set.of(AvatarView.CLASS, "home-avatar"), view.attributes().classes());
        assertTrue(AvatarView.shows(view, file));
        assertTrue(AvatarView.shows(view, file.toAbsolutePath()), "the same file however it is named");
        assertFalse(AvatarView.shows(view, Path.of("avatars/jorulf.png")));
        assertFalse(AvatarView.shows(new Text("Zyvik"), file));
    }
}
