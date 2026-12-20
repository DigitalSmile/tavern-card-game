package io.github.digitalsmile.tavern.app.loading;

import dev.goldberry.Host;
import dev.goldberry.gpu.view.Canvas3dRenderer;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.progressbar.Progress;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.backdrop.Backdrops;
import io.github.digitalsmile.tavern.app.i18n.HomeMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.widget.Css;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/// What the game shows while it reads everything ahead (ADR 0092, ADR 0134): the title, the toolkit's
/// progress bar (dressed by the UI kit, ADR 0128) and the count; then `next`, the main menu, over the
/// menus' animated backdrop when there is one (ADR 0130). A preload that takes longer than `limit` is
/// left to go on behind the menu. While it runs the screen is built again every [#TICK], so the bar
/// and the count follow it.
///
/// @param start starts the preload, once, when the screen is mounted
/// @param next  the screen after it, made once the preload is done
/// @param texts the language's texts
/// @param limit the longest it waits
/// @param ui       where the end of the preload is told (Goldberry's UI thread)
/// @param backdrop the menus' animated backdrop under it (ADR 0130), when the art set has one
public record LoadingScreen(Supplier<Preload> start, Supplier<Widget> next, Texts texts, Duration limit, Executor ui,
                            Optional<Canvas3dRenderer> backdrop)
        implements Widget.Stateful {

    public static final String ROOT = "loading";
    public static final String BAR = "loading-bar";
    public static final String COUNT = "loading-count";
    /// How often the bar and the count are brought up to date.
    static final Duration TICK = Duration.ofMillis(100);

    public LoadingScreen {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(next, "next");
        Objects.requireNonNull(texts, "texts");
        Objects.requireNonNull(limit, "limit");
        Objects.requireNonNull(ui, "ui");
        Objects.requireNonNull(backdrop, "backdrop");
    }

    /// A loading screen on its own dark colour.
    public LoadingScreen(Supplier<Preload> start, Supplier<Widget> next, Texts texts, Duration limit, Executor ui) {
        this(start, next, texts, limit, ui, Optional.empty());
    }

    @Override
    public State<?> createState() {
        return new LoadingState();
    }

    static final class LoadingState extends State<LoadingScreen> {

        private Preload preload;
        private Optional<Host> host = Optional.empty();
        private boolean ready;
        private Widget shown;

        @Override
        protected void initState() {
            host = context().host();
            preload = widget().start().get();
            ready = preload.finished().isDone();
            preload.finished().thenRunAsync(this::over, widget().ui());
            // the limit on the host's timers, which a test moves (ADR 0209); the JDK's without a host
            host.ifPresentOrElse(found -> found.after(widget().limit(), this::over),
                    () -> preload.finished().copy()
                            .completeOnTimeout(null, widget().limit().toMillis(), TimeUnit.MILLISECONDS)
                            .thenRunAsync(this::over, widget().ui()));
            tick();
        }

        /// The preload is done, or past its limit: the next screen.
        private void over() {
            if (isMounted() && !ready) {
                setState(() -> ready = true);
            }
        }

        /// Builds the screen again while the preload runs: the bar and the count move.
        private void tick() {
            host.ifPresent(found -> found.after(TICK, () -> {
                if (isMounted() && !ready) {
                    setState(() -> {
                    });
                    tick();
                }
            }));
        }

        @Override
        public Widget build(BuildContext context) {
            if (ready) {
                if (shown == null) {
                    shown = widget().next().get();
                }
                return shown;
            }
            var texts = widget().texts();
            var backdrop = widget().backdrop();
            return Backdrops.under(backdrop, new Column(List.of(
                    new Text(texts.get(HomeMsg.HOME_TITLE), Attributes.NONE.classes(Css.HOME_TITLE, "loading-title")),
                    new Progress(preload.fraction()).withAttributes(Attributes.NONE.id(BAR)),
                    new Text(texts.get(HomeMsg.LOADING, preload.done(), preload.total()), Attributes.NONE.id(COUNT))),
                    Attributes.NONE.id(ROOT).classes(Backdrops.classes(backdrop))));
        }

        boolean ready() {
            return ready;
        }

        Preload preload() {
            return preload;
        }
    }
}
