package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.css.StyleElement;
import dev.goldberry.offscreen.Session;
import dev.goldberry.widget.Element;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.image.ImageView;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.character.AvatarView;
import io.github.digitalsmile.gwent.app.deck.DeckLibraryView;
import io.github.digitalsmile.gwent.app.fixture.UiSession;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.settings.DisplayMode;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.rules.card.Faction;
import io.github.digitalsmile.gwent.rules.ruleset.RuleSet;
import org.junit.jupiter.api.AfterEach;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/// The flow outside a match offscreen, on the real dump (ADR 0096).
abstract class FlowScreenTestBase {

    static final String MATCH = "stub-match";
    /// The deck library's tile that starts a new deck (ADR 0190).
    static final String FREE_NEW_DECK = DeckLibraryView.NEW;

    final SettingsStore settings = SettingsStore.inMemory(Settings.DEFAULT);
    final List<FlowScreen.MatchStart> started = new ArrayList<>();
    final AtomicInteger exits = new AtomicInteger();
    final List<DisplayMode> displays = new ArrayList<>();
    Session session;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
    }

    void open(ProfileStore profiles) {
        open(profiles, AvatarSet.EMPTY);
    }

    void open(ProfileStore profiles, AvatarSet avatars) {
        open(profiles, avatars, 1280, 720, CardFaces.NONE, PremiumCards.NONE);
    }

    void open(ProfileStore profiles, AvatarSet avatars, int width, int height, CardFaces faces,
                      PremiumCards premium) {
        var data = CardData.standard();
        session = UiSession.open(width, height, FlowScreens.of(
                () -> new FlowController(profiles, data.pool(), RuleSet.STANDARD),
                language -> CardNames.of(data, language), start -> {
                    started.add(start);
                    return new Button("Leave", start.leave()).withAttributes(Attributes.NONE.id(MATCH));
                }).settings(settings).faces(faces).exit(exits::incrementAndGet).display(displays::add).avatars(avatars)
                .premium(premium).build());
        session.frame();
    }

    /// The id of `action`'s control on the deck library's tile of the free-play deck at `index`.
    static String freeDeckId(int index, String action) {
        return DeckLibraryView.tileId(index, action);
    }

    /// Opens the builder on a new Northern Realms deck.
    void newDeck() {
        click(FlowScreen.DECKS);
        click(FREE_NEW_DECK);
        var flow = new FlowController(ProfileStore.inMemory(), CardData.standard().pool(), RuleSet.STANDARD);
        flow.open();
        click(FlowScreen.leaderId(flow.builder().leaders(Faction.NORTHERN_REALMS).getFirst().id()));
    }

    /// Whether the avatar `id` shows `file`: the id is its figure's, inside the view (ADR 0136).
    boolean shows(String id, Path file) {
        assertTrue(element(id).classes().contains(AvatarView.CLASS), id);
        return element(id).findAncestor(ImageView.class).filter(view -> AvatarView.shows(view, file)).isPresent();
    }

    /// Whether the element `id` stands inside the element `ancestor` (ADR 0137: on its side).
    boolean inside(String id, String ancestor) {
        for (StyleElement at = element(id).parent(); at != null; at = at.parent()) {
            if (ancestor.equals(at.id())) {
                return true;
            }
        }
        return false;
    }

    /// The repository's avatars (ADR 0136); the test is skipped without the art set.
    static AvatarSet avatars() {
        var avatars = AvatarSet.locate();
        assumeFalse(avatars.isEmpty(), "no art set");
        return avatars;
    }

    Element element(String id) {
        return session.byId(id).orElseThrow(() -> new AssertionError("no " + id));
    }

    String text(String id) {
        return ((Text) element(id).widget()).content();
    }

    String label(String id) {
        return ((Button) element(id).widget()).label();
    }

    /// Whether the control `id` cannot be pressed: a button, a bar's segment (ADR 0189).
    boolean disabled(String id) {
        return UiSession.unavailable(session, id);
    }

    /// Whether the control `id` stands chosen: a segment, a crest, a switch (ADR 0189).
    boolean chosen(String id) {
        return UiSession.chosen(session, id);
    }

    /// Whether the element `id` is built: a carousel builds the slide it shows alone (ADR 0189).
    boolean present(String id) {
        return session.byId(id).isPresent();
    }

    void click(String id) {
        session.click(element(id));
        session.frame();
    }
}
