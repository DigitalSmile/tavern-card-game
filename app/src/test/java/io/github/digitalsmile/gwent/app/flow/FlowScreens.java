package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.widget.Widget;
import io.github.digitalsmile.gwent.app.art.MenuArt;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.flow.FlowScreen.MatchStart;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.settings.DisplayMode;
import io.github.digitalsmile.gwent.app.settings.Settings;
import io.github.digitalsmile.gwent.app.settings.SettingsStore;
import io.github.digitalsmile.gwent.render.token.ColorTokens;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/// [FlowScreen]s for the tests: the flow's model, the cards' names and the match screen given, everything else
/// a default a test may change. The defaults are the default settings kept in memory, no portraits, the
/// bundled colours, an exit and a display mode that do nothing, and no backdrop, avatars, art or premium
/// videos.
public final class FlowScreens {

    private final Supplier<FlowController> controller;
    private final Function<Language, CardNames> cardNames;
    private final Function<MatchStart, Widget> match;
    private SettingsStore settings = SettingsStore.inMemory(Settings.DEFAULT);
    private CardFaces faces = CardFaces.NONE;
    private LabelInks inks = LabelInks.of(ColorTokens.bundled());
    private Runnable exit = () -> {
    };
    private Consumer<DisplayMode> display = _ -> {
    };
    private Optional<Canvas3dRenderer> backdrop = Optional.empty();
    private AvatarSet avatars = AvatarSet.EMPTY;
    private MenuArt art = MenuArt.NONE;
    private PremiumCards premium = PremiumCards.NONE;

    private FlowScreens(Supplier<FlowController> controller, Function<Language, CardNames> cardNames,
                        Function<MatchStart, Widget> match) {
        this.controller = controller;
        this.cardNames = cardNames;
        this.match = match;
    }

    /// A flow screen on `controller`'s model, `cardNames` and `match`, with the defaults.
    public static FlowScreens of(Supplier<FlowController> controller, Function<Language, CardNames> cardNames,
                                 Function<MatchStart, Widget> match) {
        return new FlowScreens(controller, cardNames, match);
    }

    public FlowScreens settings(SettingsStore value) {
        settings = value;
        return this;
    }

    public FlowScreens faces(CardFaces value) {
        faces = value;
        return this;
    }

    public FlowScreens inks(LabelInks value) {
        inks = value;
        return this;
    }

    public FlowScreens exit(Runnable value) {
        exit = value;
        return this;
    }

    public FlowScreens display(Consumer<DisplayMode> value) {
        display = value;
        return this;
    }

    public FlowScreens backdrop(Canvas3dRenderer value) {
        backdrop = Optional.of(value);
        return this;
    }

    public FlowScreens avatars(AvatarSet value) {
        avatars = value;
        return this;
    }

    public FlowScreens art(MenuArt value) {
        art = value;
        return this;
    }

    public FlowScreens premium(PremiumCards value) {
        premium = value;
        return this;
    }

    /// The screen as set up.
    public FlowScreen build() {
        return new FlowScreen(controller, settings, cardNames, match, faces, inks, exit, display, backdrop, avatars,
                art, premium);
    }
}
