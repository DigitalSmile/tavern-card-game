package io.github.digitalsmile.tavern.app.lab;

import dev.goldberry.Host;
import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.motion.Clock;
import dev.goldberry.render.event.EventLoop;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.controls.button.Button;
import dev.goldberry.widgets.controls.option.Option;
import dev.goldberry.widgets.controls.segmented.Segmented;
import dev.goldberry.widgets.controls.slider.Slider;
import dev.goldberry.widgets.controls.toggle.Toggle;
import dev.goldberry.widgets.core.Column;
import dev.goldberry.widgets.core.Row;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.text.Text;
import io.github.digitalsmile.tavern.app.card.CardLooks;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.widget.Css;
import io.github.digitalsmile.tavern.render.gpu.BoardRenderer;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.scene.BoardScene;
import io.github.digitalsmile.tavern.render.vfx.Effect;
import io.github.digitalsmile.tavern.render.vfx.VfxCue;
import io.github.digitalsmile.tavern.render.vfx.card.Budget;
import io.github.digitalsmile.tavern.render.vfx.card.CardMoment;
import io.github.digitalsmile.tavern.render.vfx.card.Coverage;
import io.github.digitalsmile.tavern.render.vfx.card.MomentEntry;
import io.github.digitalsmile.tavern.rules.card.CardDef;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntFunction;

/// The VFX lab (ADR 0071; design system 6.5: "a dev screen that plays one entry on a test board with
/// timeline scrub, loop, slow motion, hot reload and the reference video side by side").
///
/// It walks the cards that have an effect entry, and plays one moment of one card on the
/// [LabBoard], through the game's renderer at `quality`. The panel below shows the card and its
/// moment's coverage, a timeline to scrub, play and pause, restart, loop, the rate (×0.25, ×0.5, ×1),
/// the effect's time against its budget (design system 6.5), where the reference capture is, and
/// where the entries come from. Watching a directory ([LabEntries]), it plays an entry again as soon
/// as its file is saved.
///
/// @param entries   the entries it plays
/// @param defs      the cards, by id
/// @param names     the cards' names, by id
/// @param faces     the cards' composed faces
/// @param quality   the board's render features
/// @param firstCard the card to open on; the first entry's otherwise
public record LabScreen(LabEntries entries, IntFunction<Optional<CardDef>> defs, IntFunction<String> names,
                        CardFaces faces, Quality quality, OptionalInt firstCard) implements Widget.Stateful {

    public static final String ROOT = "lab";
    public static final String CANVAS = "lab-canvas";
    public static final String PANEL = "lab-panel";
    public static final String TITLE = "lab-title";
    public static final String PREVIOUS = "lab-previous";
    public static final String NEXT = "lab-next";
    public static final String PLAY = "lab-play";
    public static final String RESTART = "lab-restart";
    public static final String TIME = "lab-time";
    public static final String BUDGET = "lab-budget";
    public static final String REFERENCE = "lab-reference";
    public static final String SOURCE = "lab-source";
    /// How often the panel follows the playback, and how many of those ticks between two looks at
    /// the entries' files.
    static final Duration TICK = Duration.ofMillis(50);
    static final int POLL_TICKS = 10;

    public LabScreen {
        Objects.requireNonNull(entries, "entries");
        Objects.requireNonNull(defs, "defs");
        Objects.requireNonNull(names, "names");
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(quality, "quality");
        Objects.requireNonNull(firstCard, "firstCard");
    }

    @Override
    public State<?> createState() {
        return new LabState();
    }

    /// A card the lab can play: its definition, name and the moments its entry has.
    record LabCard(CardDef def, String name, List<CardMoment> moments) {
    }

    static final class LabState extends State<LabScreen> {

        private Host host;
        private LabPlayer player;
        private BoardScene scene;
        private BoardRenderer renderer;
        private List<LabCard> cards = List.of();
        private int index;
        private CardMoment moment = CardMoment.DEPLOY;
        private Effect effect;
        private EventLoop.Timer timer;
        private int ticks;

        @Override
        protected void initState() {
            host = context().host().orElse(null);
            player = new LabPlayer(real());
            scene = BoardScene.board(() -> player.now(real()));
            renderer = new BoardRenderer(scene, widget().faces(), widget().quality());
            cards = cards();
            widget().firstCard().ifPresent(id -> {
                for (int i = 0; i < cards.size(); i++) {
                    if (cards.get(i).def().id() == id) {
                        index = i;
                    }
                }
            });
            choose(index, Optional.empty());
            schedule();
        }

        @Override
        protected void dispose() {
            if (timer != null) {
                timer.cancel();
            }
        }

        @Override
        public Widget build(BuildContext context) {
            var layers = new ArrayList<Widget>();
            layers.add(new Canvas3d(renderer).continuous(true).depth(renderer.canvasDepth())
                    .withAttributes(Attributes.NONE.id(CANVAS)));
            layers.add(panel());
            return new Stack(layers, Attributes.NONE.id(ROOT));
        }

        private Widget panel() {
            var lines = new ArrayList<Widget>();
            if (cards.isEmpty()) {
                lines.add(new Text("No effect entries" + source(), Attributes.NONE.id(TITLE)));
                return new Column(lines, Attributes.NONE.id(PANEL));
            }
            var card = cards.get(index);
            lines.add(new Row(List.of(
                    new Button("◀", () -> setState(() -> choose(index - 1, Optional.empty())))
                            .withAttributes(Attributes.NONE.id(PREVIOUS)),
                    new Text("%s (%d) · %d / %d · %s".formatted(card.name(), card.def().id(), index + 1, cards.size(),
                            coverage().key()), Attributes.NONE.id(TITLE).classes("lab-title")),
                    new Button("▶", () -> setState(() -> choose(index + 1, Optional.empty())))
                            .withAttributes(Attributes.NONE.id(NEXT))), Attributes.NONE.classes(Css.LAB_ROW)));
            var moments = card.moments().stream().map(m -> new Option(m.key(), m.key())).toArray(Option[]::new);
            lines.set(0, new Row(List.of(lines.getFirst(), new Segmented(moment.key(),
                    key -> setState(() -> choose(index, Optional.of(CardMoment.parse(key)))), moments)
                    .withAttributes(Attributes.NONE.classes("lab-moments"))), Attributes.NONE.classes(Css.LAB_ROW)));
            double now = real();
            lines.add(new Slider(0, player.length(), player.position(now), 0.01, t -> setState(() -> scrub(t)))
                    .withAttributes(Attributes.NONE.classes("lab-timeline")));
            var rates = new Option[LabPlayer.RATES.length];
            for (int i = 0; i < rates.length; i++) {
                rates[i] = new Option(rateKey(LabPlayer.RATES[i]), "×" + rateKey(LabPlayer.RATES[i]));
            }
            lines.add(new Row(List.of(
                    new Button(player.playing() ? "Pause" : "Play", () -> setState(this::togglePlay))
                            .withAttributes(Attributes.NONE.id(PLAY)),
                    new Button("Restart", () -> setState(this::replay)).withAttributes(Attributes.NONE.id(RESTART)),
                    new Toggle("Loop", player.loop(), on -> setState(() -> player.loop(on))),
                    new Segmented(rateKey(player.rate()), key -> setState(() -> player.rate(real(), Double.parseDouble(key))),
                            rates).withAttributes(Attributes.NONE.classes("lab-rates")),
                    new Text("%.2f / %.2f s".formatted(player.position(now), player.length()), Attributes.NONE.id(TIME)),
                    new Text(budget(), Attributes.NONE.id(BUDGET))),
                    Attributes.NONE.classes(Css.LAB_ROW)));
            lines.add(new Text(reference(), Attributes.NONE.id(REFERENCE)));
            lines.add(new Text("Entries" + source() + widget().entries().error().map(e -> " · error: " + e).orElse(""),
                    Attributes.NONE.id(SOURCE)));
            return new Column(lines, Attributes.NONE.id(PANEL));
        }

        LabPlayer player() {
            return player;
        }

        BoardScene scene() {
            return scene;
        }

        /// The card shown and its moment.
        Optional<LabSubject> subject() {
            if (cards.isEmpty()) {
                return Optional.empty();
            }
            var card = cards.get(index);
            return Optional.of(new LabSubject(card.def(), card.name(), moment));
        }

        /// The cards with an entry the lab knows, by id, with their entries' moments.
        private List<LabCard> cards() {
            var out = new ArrayList<LabCard>();
            for (var entry : widget().entries().effects().entries()) {
                widget().defs().apply(entry.card()).ifPresent(def -> out.add(new LabCard(def,
                        widget().names().apply(entry.card()),
                        entry.moments().keySet().stream().sorted().toList())));
            }
            return out;
        }

        /// Shows card `at` (wrapping around) at `wanted`, or its first moment, and plays it.
        private void choose(int at, Optional<CardMoment> wanted) {
            if (cards.isEmpty()) {
                return;
            }
            index = Math.floorMod(at, cards.size());
            var moments = cards.get(index).moments();
            moment = wanted.filter(moments::contains).orElse(moments.getFirst());
            replay();
        }

        /// Places the board again and plays the subject from the start.
        private void replay() {
            replay(Optional.empty());
        }

        private void scrub(double position) {
            replay(Optional.of(position));
        }

        /// Places the board again and plays the subject: from the start, or from `position`, paused.
        private void replay(Optional<Double> position) {
            var subject = subject();
            if (subject.isEmpty()) {
                return;
            }
            var looks = CardLooks.standard().faces(widget().faces().hasArtwork() ? CardStyle.ARTWORK : CardStyle.SIMPLE);
            var look = looks.look(subject.get().def(), subject.get().def().id());
            effect = subject.get().effect(widget().entries().effects(), LabBoard.SUBJECT);
            double now = real();
            if (position.isPresent()) {
                player.scrub(now, position.get());
            } else {
                player.restart(now, Budget.time(effect));
                player.play(now);
            }
            scene.cards(LabBoard.cards(look, subject.get().def().id(), subject.get().moment()));
            scene.play(effect, LabBoard.SUBJECT, VfxCue.NO_SOURCE, player.start(), 1);
        }

        private void togglePlay() {
            double now = real();
            if (player.playing()) {
                player.pause(now);
            } else if (player.now(now) - player.start() >= player.length()) {
                replay();
            } else {
                player.play(now);
            }
        }

        /// Every [#TICK]: the panel follows the playback, a loop starts again, the entries are read
        /// again when their files changed.
        void tick() {
            boolean again = player.tick(real());
            if (++ticks % POLL_TICKS == 0 && widget().entries().poll()) {
                var shown = subject();
                cards = cards();
                int found = shown.map(s -> indexOf(s.def().id())).orElse(0);
                choose(found, shown.map(LabSubject::moment));
            } else if (again) {
                replay();
            }
        }

        private int indexOf(int card) {
            for (int i = 0; i < cards.size(); i++) {
                if (cards.get(i).def().id() == card) {
                    return i;
                }
            }
            return 0;
        }

        private void schedule() {
            if (host == null) {
                return;
            }
            timer = host.after(TICK, () -> {
                if (isMounted()) {
                    setState(this::tick);
                    schedule();
                }
            });
        }

        private Coverage coverage() {
            return subject().flatMap(s -> widget().entries().effects().entry(s.def().id()).flatMap(e -> e.moment(s.moment())))
                    .map(MomentEntry::coverage).orElse(Coverage.TODO);
        }

        /// The effect's time against its budget, and what it spends over it.
        String budget() {
            var subject = subject();
            if (subject.isEmpty() || effect == null) {
                return "";
            }
            var budget = subject.get().budget();
            var over = budget.check(effect);
            var head = "%s %s: %.2f s of %.1f s".formatted(subject.get().kind().name().toLowerCase(Locale.ROOT),
                    budget.name().toLowerCase(Locale.ROOT), Budget.time(effect), budget.seconds());
            return over.isEmpty() ? head + ", within budget" : head + " · over: " + String.join("; ", over);
        }

        /// Where the reference capture of the moment is (design system 6.5: "the reference video side
        /// by side").
        String reference() {
            var capture = subject().flatMap(s -> widget().entries().effects().entry(s.def().id())
                    .flatMap(e -> e.moment(s.moment())).flatMap(MomentEntry::capture));
            return capture.map(id -> "Reference: capture " + id + " (dump/reference/" + id + ")")
                    .orElse("Reference: no capture yet (waits on the M0 reference set)");
        }

        private String source() {
            return widget().entries().directory().map(dir -> ": " + dir + " (reloads on save)").orElse(": bundled");
        }

        private static String rateKey(double rate) {
            return rate == Math.rint(rate) ? Long.toString((long) rate) : Double.toString(rate);
        }

        private double real() {
            return (host != null ? host.clock() : Clock.system()).nowMillis() / 1000.0;
        }
    }
}
