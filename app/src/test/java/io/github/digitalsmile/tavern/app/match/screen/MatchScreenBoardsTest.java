package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import io.github.digitalsmile.tavern.app.fixture.UiSession;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.menu.MatchMenu;
import io.github.digitalsmile.tavern.app.match.table.MatchBoards;
import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.board.art.BoardKey;
import io.github.digitalsmile.tavern.render.board.art.BoardPictures;
import io.github.digitalsmile.tavern.render.board.art.TableBoards;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The match screen's boards (ADR 0117): each match's table is decoded ahead as it starts.
@Tag("data")
class MatchScreenBoardsTest {

    private final List<TableBoards> prefetched = new ArrayList<>();
    private Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    @Test
    void eachMatchDecodesItsTableAheadAsItStarts() {
        var seeds = new AtomicLong(40);
        var boards = new BoardArtProvider() {
            @Override
            public Optional<BoardPictures> take(BoardKey key) {
                return Optional.empty();
            }

            @Override
            public void prefetch(TableBoards table) {
                prefetched.add(table);
            }

            @Override
            public boolean has(BoardKey key) {
                return false;
            }
        };
        var screen = MatchScreens.of(_ -> MatchFixture.controller(MatchFixture.starter(seeds.incrementAndGet())),
                AiRunner.immediate()).boards(boards).build();
        session = UiSession.open(1280, 720, screen);
        session.frame();
        var root = session.byId(MatchScreen.ROOT).orElseThrow();
        var state = (MatchScreen.ScreenState) ((Element) root.parent()).state().orElseThrow();
        var first = MatchBoards.of(state.controller().session().snapshot(), 0);
        assertEquals(List.of(first), prefetched);
        session.advance(Duration.ofSeconds(8));
        session.click(session.byId(MatchMenu.BUTTON).orElseThrow());
        session.frame();
        session.click(session.byId(MatchMenu.NEW_MATCH).orElseThrow());
        session.frame();
        assertEquals(2, prefetched.size(), "a new match asks again");
        assertEquals(state.controller().boards(), prefetched.getLast());
    }
}
