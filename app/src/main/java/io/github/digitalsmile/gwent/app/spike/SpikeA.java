package io.github.digitalsmile.gwent.app.spike;

import dev.goldberry.Application;
import dev.goldberry.Goldberry;
import dev.goldberry.Host;
import dev.goldberry.bind.Property;
import dev.goldberry.css.Stylesheet;
import dev.goldberry.css.Theme;
import dev.goldberry.css.cascade.CascadeLayer;
import dev.goldberry.render.model.LogicalSize;
import dev.goldberry.render.window.Presentation;
import dev.goldberry.stats.FrameSummary;
import dev.goldberry.widget.Widget;
import dev.goldberry.widgets.Controls;
import io.github.digitalsmile.gwent.app.board.BoardView;
import io.github.digitalsmile.gwent.app.demo.DemoBoard;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.render.gpu.FrameCapture;
import io.github.digitalsmile.gwent.render.gpu.RenderSample;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/// M0 Spike A (plan section 11; ADR 0038): the board as an SDL_GPU scene inside a Goldberry window,
/// with instanced cards, a widget overlay, and the pointer falling through the overlay to the scene.
///
/// `./gradlew :app:run`, or with arguments: `--args='--frames=600 --stress=2000 --capture=board.png'`
/// ([SpikeOptions]). At the end it prints how the window presented and what the frames cost.
public final class SpikeA implements Application {

    private static final Logger LOG = LoggerFactory.getLogger(SpikeA.class);

    private final DemoBoard board;
    private final SpikeOptions options;
    private final Property<String> presentation = Property.of("Presentation not known yet");
    private final SpikeReport report = new SpikeReport();
    private Host host;

    public SpikeA(DemoBoard board, SpikeOptions options) {
        this.board = Objects.requireNonNull(board, "board");
        this.options = Objects.requireNonNull(options, "options");
    }

    public static void main(String[] args) {
        var options = SpikeOptions.parse(args);
        var board = DemoBoard.starter(CardData.standard()).withStress(options.stress());
        Goldberry.launch(new SpikeA(board, options), args);
    }

    @Override
    public Widget root() {
        var capture = options.capture().map(file -> new FrameCapture(options.captureFrame(), picture -> {
            PngFile.write(file, picture);
            LOG.info("wrote {} ({}x{})", file.toAbsolutePath(), picture.width(), picture.height());
        }));
        return new BoardView(board, presentation, this::rendered, capture);
    }

    @Override
    public String title() {
        return "Gwent: Spike A";
    }

    @Override
    public LogicalSize size() {
        return LogicalSize.of(1600, 900);
    }

    @Override
    public List<Stylesheet> stylesheets() {
        var sheets = new ArrayList<>(Controls.stylesheets(Theme.NORD_DARK));
        sheets.add(Stylesheet.resource(CascadeLayer.APPLICATION, BoardView.class, "board.css"));
        return sheets;
    }

    @Override
    public void start(Host host) {
        this.host = host;
        var window = host.window();
        presentation.set(describe(window.presentation()));
        window.onPresentationChange(change -> presentation.set(describe(change)));
    }

    @Override
    public void stop() {
        var summary = host == null ? FrameSummary.NONE : host.frames().summary();
        LOG.info("{}", report.describe(presentation.get(), summary));
    }

    private void rendered(RenderSample sample) {
        report.add(sample);
    }

    static String describe(Presentation value) {
        return switch (value) {
            case Presentation.Gpu(var driver) -> "Presents through the GPU (" + driver + ")";
            case Presentation.Cpu(var reason) -> "Presents on the CPU: " + reason;
        };
    }
}
