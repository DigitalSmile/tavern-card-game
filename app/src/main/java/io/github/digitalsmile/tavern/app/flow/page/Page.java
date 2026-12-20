package io.github.digitalsmile.tavern.app.flow.page;

import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import io.github.digitalsmile.tavern.app.flow.Flow;
import io.github.digitalsmile.tavern.app.flow.FlowController;
import io.github.digitalsmile.tavern.app.flow.FlowIds;
import io.github.digitalsmile.tavern.app.flow.FlowScreen;
import io.github.digitalsmile.tavern.app.i18n.DecksMsg;
import io.github.digitalsmile.tavern.app.i18n.HomeMsg;
import io.github.digitalsmile.tavern.app.i18n.Msg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.widget.Ui;
import io.github.digitalsmile.tavern.rules.card.Faction;

import java.util.Objects;
import java.util.Optional;

/// What every page of [FlowScreen] builds with: its [PageHost]'s model, settings and texts, the page
/// changes, and the title, the Back button and the line of a profile that could not be saved.
abstract class Page {

    final PageHost host;

    Page(PageHost host) {
        this.host = Objects.requireNonNull(host, "host");
    }

    FlowController flow() {
        return host.flow();
    }

    FlowScreen screen() {
        return host.screen();
    }

    Settings settings() {
        return host.settings();
    }

    Texts texts() {
        return Texts.of(settings().language());
    }

    String name(int cardId) {
        return screen().cardNames().apply(settings().language()).name().apply(cardId);
    }

    String faction(Faction faction) {
        return texts().get(Texts.faction(faction));
    }

    void setState(Runnable change) {
        host.change(change);
    }

    void go(Flow next) {
        setState(() -> host.show(next));
    }

    Widget backButton() {
        return new Button(texts().get(DecksMsg.DECKS_BACK), host::back).withAttributes(Attributes.NONE.id(FlowIds.BACK));
    }

    Widget title(Msg key) {
        return Ui.title(texts().get(key));
    }

    Optional<Widget> problem() {
        return flow().problem().map(reason -> Ui.warning(texts().get(HomeMsg.PROFILE_NOT_SAVED, reason), FlowIds.NOTE));
    }
}
