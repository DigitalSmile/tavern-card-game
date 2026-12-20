package io.github.digitalsmile.tavern.app.match.screen;

import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.match.MatchFixture;
import io.github.digitalsmile.tavern.app.match.overlay.OverlayInks;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.settings.SettingsStore;
import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.quality.Tier;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import io.github.digitalsmile.tavern.rules.replay.Replay;

import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;

/// [MatchScreen]s for the tests: the matches and the opponent's runner given, everything else a default a
/// test may change. The defaults are the bundled colours and motion, the default settings kept in memory,
/// [MatchFixture#names()], no faces, the low quality tier, no premium videos, the blockout board with plates
/// drawn from colours, no main menu, exit or saving to offer, and another match offered on the result.
public final class MatchScreens {

    private final Function<Settings, MatchController> newMatch;
    private final AiRunner ai;
    private LabelInks inks = LabelInks.of(ColorTokens.bundled());
    private OverlayInks signs = OverlayInks.of(ColorTokens.bundled());
    private MotionTokens motion = MotionTokens.bundled();
    private SettingsStore settings = SettingsStore.inMemory(Settings.DEFAULT);
    private Function<Language, CardNames> cardNames = _ -> MatchFixture.names();
    private CardFaces faces = CardFaces.NONE;
    private Quality quality = Quality.of(Tier.LOW);
    private PremiumCards premium = PremiumCards.NONE;
    private BoardArtProvider boards = BoardArtProvider.NONE;
    private BoardPlates plates = BoardPlates.NONE;
    private Optional<Runnable> leave = Optional.empty();
    private Optional<Runnable> exit = Optional.empty();
    private Optional<Consumer<Replay>> save = Optional.empty();
    private boolean again = true;

    private MatchScreens(Function<Settings, MatchController> newMatch, AiRunner ai) {
        this.newMatch = newMatch;
        this.ai = ai;
    }

    /// A match screen on the matches `newMatch` makes, the opponent's moves worked out by `ai`, with the
    /// defaults.
    public static MatchScreens of(Function<Settings, MatchController> newMatch, AiRunner ai) {
        return new MatchScreens(newMatch, ai);
    }

    public MatchScreens inks(LabelInks value) {
        inks = value;
        return this;
    }

    public MatchScreens signs(OverlayInks value) {
        signs = value;
        return this;
    }

    public MatchScreens motion(MotionTokens value) {
        motion = value;
        return this;
    }

    public MatchScreens settings(SettingsStore value) {
        settings = value;
        return this;
    }

    public MatchScreens cardNames(Function<Language, CardNames> value) {
        cardNames = value;
        return this;
    }

    public MatchScreens faces(CardFaces value) {
        faces = value;
        return this;
    }

    public MatchScreens quality(Quality value) {
        quality = value;
        return this;
    }

    public MatchScreens premium(PremiumCards value) {
        premium = value;
        return this;
    }

    public MatchScreens boards(BoardArtProvider value) {
        boards = value;
        return this;
    }

    public MatchScreens plates(BoardPlates value) {
        plates = value;
        return this;
    }

    public MatchScreens leave(Runnable value) {
        leave = Optional.of(value);
        return this;
    }

    public MatchScreens exit(Runnable value) {
        exit = Optional.of(value);
        return this;
    }

    public MatchScreens save(Consumer<Replay> value) {
        save = Optional.of(value);
        return this;
    }

    public MatchScreens again(boolean value) {
        again = value;
        return this;
    }

    /// The screen as set up.
    public MatchScreen build() {
        return new MatchScreen(newMatch, ai, inks, signs, motion, settings, cardNames, faces, quality, premium, boards,
                plates, leave, exit, save, again);
    }
}
