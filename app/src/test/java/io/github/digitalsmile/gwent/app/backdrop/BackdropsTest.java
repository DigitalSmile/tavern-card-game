package io.github.digitalsmile.gwent.app.backdrop;

import dev.goldberry.gpu.GpuDevice;
import dev.goldberry.gpu.GpuFrame;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.gpu.view.Canvas3dTarget;
import dev.goldberry.offscreen.Offscreen;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.theme.GwentStyle;
import io.github.digitalsmile.gwent.app.theme.font.GameFace;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// A page over the menus' animated backdrop (ADR 0130), and on its own without one.
public class BackdropsTest {

    /// A renderer that draws nothing: the structure is what is tested here.
    public static final Canvas3dRenderer NOTHING = new Canvas3dRenderer() {
        @Override
        public void init(GpuDevice device) {
        }

        @Override
        public void render(GpuFrame frame, Canvas3dTarget target) {
        }

        @Override
        public void dispose() {
        }
    };

    @Test
    void aPageStandsOverTheCanvasAndDropsItsColour() {
        var backdrop = Optional.of(NOTHING);
        var page = new Text("page", Attributes.NONE.id("page").classes(Backdrops.classes(backdrop, "home-building")));
        try (var session = Offscreen.of(800, 450).stylesheets(GwentStyle.stylesheets()).fonts(GameFace.sources())
                .session(Backdrops.under(backdrop, page))) {
            session.frame();
            assertTrue(session.byId(Backdrops.STAGE).isPresent());
            assertTrue(session.byId(Backdrops.CANVAS).isPresent(), "the canvas under it");
            assertEquals(Set.of("home-building", Backdrops.OVER), session.byId("page").orElseThrow().classes());
        }
    }

    @Test
    void withoutABackdropThePageIsAlone() {
        var page = new Text("page", Attributes.NONE.id("page"));
        assertEquals(page, Backdrops.under(Optional.empty(), page));
        assertArrayEquals(new String[]{"home-building"}, Backdrops.classes(Optional.empty(), "home-building"));
    }
}
