package io.github.digitalsmile.gwent.app;

import dev.goldberry.Application;
import dev.goldberry.Goldberry;
import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.card.CardLooks;
import io.github.digitalsmile.gwent.app.match.MatchConfig;
import io.github.digitalsmile.gwent.app.match.MatchController;
import io.github.digitalsmile.gwent.app.match.MatchSession;
import io.github.digitalsmile.gwent.app.match.hud.CardNames;
import io.github.digitalsmile.gwent.app.match.overlay.OverlayInks;
import io.github.digitalsmile.gwent.app.match.screen.AiRunner;
import io.github.digitalsmile.gwent.app.match.screen.LabelInks;
import io.github.digitalsmile.gwent.app.match.screen.MatchScreen;
import io.github.digitalsmile.gwent.app.spike.PngFile;
import io.github.digitalsmile.gwent.app.spike.SpikeA;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.render.gpu.FrameCapture;
import io.github.digitalsmile.gwent.render.motion.MotionTokens;
import io.github.digitalsmile.gwent.render.token.ColorTokens;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;

/// The game (M3, ADR 0043): a match of the starter decks against a tier 1 opponent on the 3D board.
///
/// `./gradlew run`, or with arguments: `--args='--seed=42 --ai=random'` ([GameOptions]);
/// `--args=--spike` runs M0 Spike A's demo board instead; `--autoplay --capture=<png>` lets a
/// match play itself and photographs it.
public final class GwentApp implements Application {

    private static final Logger LOG = LoggerFactory.getLogger(GwentApp.class);

    private final CardData data;
    private final GameOptions options;
    private final RandomGenerator seeds;
    private int matches;

    public GwentApp(CardData data, GameOptions options, RandomGenerator seeds) {
        this.data = Objects.requireNonNull(data, "data");
        this.options = Objects.requireNonNull(options, "options");
        this.seeds = Objects.requireNonNull(seeds, "seeds");
    }

    public static void main(String[] args) {
        var options = GameOptions.parse(args);
        if (options.spike()) {
            SpikeA.main(args);
            return;
        }
        Goldberry.launch(new GwentApp(CardData.standard(), options, RandomGenerator.getDefault()), args);
    }

    /// A fresh match: the `--seed` one first, then a new seed each time.
    MatchController newMatch() {
        long seed = matches++ == 0 && options.seed().isPresent() ? options.seed().getAsLong() : seeds.nextLong();
        LOG.info("new match, seed {}, opponent tier {}", seed, options.tier().number());
        var session = MatchSession.starter(data, MatchConfig.tier1(seed).withTier(options.tier())
                .withAutoplay(options.autoplay()));
        return new MatchController(session, CardLooks.standard(), CardNames.english(data));
    }

    @Override
    public Widget root() {
        var capture = options.capture().map(file -> new FrameCapture(options.captureFrame(), picture -> {
            PngFile.write(file, picture);
            LOG.info("wrote {} ({}x{})", file.toAbsolutePath(), picture.width(), picture.height());
        }));
        var tokens = ColorTokens.bundled();
        return new MatchScreen(this::newMatch, AiRunner.background(options.aiPace()), LabelInks.of(tokens),
                OverlayInks.of(tokens), MotionTokens.bundled().withSpeed(options.speed()), capture);
    }

    @Override
    public String title() {
        return "Gwent";
    }

    @Override
    public LogicalSize size() {
        return LogicalSize.of(1600, 900);
    }

    @Override
    public List<Stylesheet> stylesheets() {
        var sheets = new ArrayList<>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, MatchScreen.class, "match.css"));
        return sheets;
    }
}
