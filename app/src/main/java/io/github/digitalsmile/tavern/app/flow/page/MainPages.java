package io.github.digitalsmile.tavern.app.flow.page;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.flow.Flow;
import io.github.digitalsmile.tavern.app.flow.FlowIds;
import io.github.digitalsmile.tavern.app.i18n.DecksMsg;
import io.github.digitalsmile.tavern.app.i18n.HomeMsg;
import io.github.digitalsmile.tavern.app.i18n.MenuMsg;
import io.github.digitalsmile.tavern.app.i18n.Msg;
import io.github.digitalsmile.tavern.app.settings.SettingsView;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.profile.store.ProfileStoreException;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/// The menus' own pages: the main menu with New game, Decks, Load, Settings and Quit as words rather than
/// buttons (ADR 0133), New game's kinds of game, Settings, and the page of an unreadable profile, which is set
/// aside, never overwritten, before a new one begins.
public final class MainPages extends Page {

    public MainPages(PageHost host) {
        super(host);
    }

    /// The unreadable profile's page: why, and a new profile.
    public List<Widget> unreadable(String reason) {
        var lines = new ArrayList<Widget>();
        lines.add(title(HomeMsg.HOME_TITLE));
        lines.add(Ui.note(texts().get(HomeMsg.PROFILE_UNREADABLE, reason), FlowIds.NOTE));
        lines.add(new Button(texts().get(HomeMsg.PROFILE_NEW), () -> setState(this::newProfile))
                .withAttributes(Attributes.NONE.id(FlowIds.NEW_PROFILE)));
        return lines;
    }

    private void newProfile() {
        try {
            var aside = flow().setAside();
            host.note(aside.isEmpty() ? Optional.empty() : Optional.of(texts().get(HomeMsg.PROFILE_SET_ASIDE, aside)));
            host.show(new Flow.Main());
        } catch (ProfileStoreException e) {
            host.note(Optional.of(texts().get(HomeMsg.PROFILE_NOT_SAVED, e.getMessage())));
        }
    }

    /// The main menu.
    public List<Widget> main() {
        var lines = new ArrayList<Widget>();
        lines.add(new Text(texts().get(HomeMsg.HOME_TITLE),
                Attributes.NONE.id(FlowIds.TITLE).classes(Css.HOME_TITLE, "home-brand")));
        lines.add(new Column(List.of(
                item(HomeMsg.HOME_NEW_GAME, FlowIds.NEW_GAME, () -> go(new Flow.NewGame())),
                item(HomeMsg.HOME_DECKS, FlowIds.DECKS, () -> go(new Flow.Decks())),
                item(HomeMsg.HOME_LOAD, FlowIds.LOAD, () -> go(new Flow.Load())),
                item(MenuMsg.MENU_SETTINGS, FlowIds.SETTINGS, () -> go(new Flow.Settings()))),
                Attributes.NONE.classes("home-choices")));
        lines.add(new Button(texts().get(MenuMsg.MENU_EXIT), screen().exit())
                .withAttributes(Attributes.NONE.id(FlowIds.EXIT).classes(FlowIds.ITEM, Css.HOME_EXIT)));
        noteLine().ifPresent(lines::add);
        problem().ifPresent(lines::add);
        return lines;
    }

    /// The kinds of game: the ones still to come say so and cannot be pressed.
    public List<Widget> newGame() {
        var lines = new ArrayList<Widget>();
        lines.add(title(HomeMsg.HOME_NEW_GAME));
        lines.add(kind(HomeMsg.NEW_GAME_RANDOM, HomeMsg.NEW_GAME_RANDOM_TEXT, FlowIds.RANDOM_GAME,
                Optional.of(() -> go(new Flow.RandomGame()))));
        lines.add(kind(HomeMsg.NEW_GAME_TOURNAMENT, HomeMsg.NEW_GAME_TOURNAMENT_TEXT, FlowIds.TOURNAMENT,
                Optional.of(() -> go(new Flow.Tournament()))));
        lines.add(kind(HomeMsg.NEW_GAME_MULTIPLAYER, HomeMsg.NEW_GAME_MULTIPLAYER_TEXT, FlowIds.MULTIPLAYER,
                Optional.empty()));
        lines.add(kind(HomeMsg.HOME_FREE_PLAY, HomeMsg.NEW_GAME_FREE_PLAY_TEXT, FlowIds.FREE_PLAY,
                Optional.of(() -> go(new Flow.FreePlay()))));
        lines.add(new Button(texts().get(DecksMsg.DECKS_BACK), host::back)
                .withAttributes(Attributes.NONE.id(FlowIds.BACK).classes(FlowIds.ITEM, Css.HOME_EXIT)));
        return lines;
    }

    /// A kind of game: its name as a menu item, what it is under it; a kind still to come says so
    /// and cannot be chosen.
    private Widget kind(Msg name, Msg text, String id, Optional<Runnable> start) {
        var label = start.isPresent() ? texts().get(name) : texts().get(HomeMsg.NEW_GAME_LOCKED, texts().get(name));
        return new Column(List.of(
                new Button(label, start.orElse(() -> {
                })).disabled(start.isEmpty()).withAttributes(Attributes.NONE.id(id).classes(FlowIds.ITEM)),
                new Text(texts().get(text), Attributes.NONE.classes("home-kind-text"))),
                Attributes.NONE.classes("home-kind"));
    }

    /// Game-flow's three groups ([SettingsView]); a change is kept at once, and a display mode
    /// is applied at once.
    public List<Widget> settingsPage() {
        var lines = new ArrayList<Widget>();
        lines.add(title(MenuMsg.MENU_SETTINGS));
        lines.add(new Column(List.of(SettingsView.of(settings(), texts(), host::changeSettings)),
                Attributes.NONE.id(FlowIds.SETTINGS_GROUPS)));
        lines.add(backButton());
        return lines;
    }

    /// A menu item: a word that is pressed, not a button (ADR 0133).
    private Widget item(Msg label, String id, Runnable action) {
        return new Button(texts().get(label), action).withAttributes(Attributes.NONE.id(id).classes(FlowIds.ITEM));
    }

    private Optional<Widget> noteLine() {
        return host.note().map(text -> Ui.note(text, FlowIds.NOTE));
    }
}
