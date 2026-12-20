package io.github.digitalsmile.tavern.app.flow.page;

import dev.goldberry.image.Image;
import dev.goldberry.render.model.LogicalRect;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;
import io.github.digitalsmile.tavern.app.card.face.Lru;
import io.github.digitalsmile.tavern.app.deck.CardGrid;
import io.github.digitalsmile.tavern.app.deck.CardTip;
import io.github.digitalsmile.tavern.app.deck.DeckBuilderView;
import io.github.digitalsmile.tavern.app.deck.DeckEditor;
import io.github.digitalsmile.tavern.app.flow.Flow;
import io.github.digitalsmile.tavern.app.flow.FlowIds;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.match.inspect.CardDetails;
import io.github.digitalsmile.tavern.app.match.inspect.Inspector;
import io.github.digitalsmile.tavern.app.match.screen.InspectView;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.app.premium.VideoReveal;
import io.github.digitalsmile.tavern.app.widget.Spot;
import io.github.digitalsmile.tavern.rules.card.CardDef;
import io.github.digitalsmile.tavern.rules.replay.DeckList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/// The deck builder ([DeckBuilderView], ADR 0077) on a deck of the library, a new one, or a Modern deck of the
/// Tournament's (ADR 0184, ADR 0186): its grid's portraits, the premium video of the grid card under the
/// pointer (ADR 0191), the description floating beside it and the card shown whole with its video (ADR 0192).
public final class BuilderPage extends Page {

    /// Portraits kept for the builder's grid: a few of the largest pages' worth (ADR 0191).
    static final int PORTRAITS = 3 * CardGrid.MAX_COLUMNS * CardGrid.MAX_ROWS;
    /// The custom properties `flow.css` sets by the window's size: the builder's columns and rows (ADR 0191).
    static final String COLUMNS = "--builder-columns";
    static final String ROWS = "--builder-rows";

    /// A Modern deck the builder holds (ADR 0184, ADR 0186): where Save puts it (a place of the Tournament's
    /// setup, or the deck of the player's Lineup it repairs), and the page closing the builder goes back to.
    ///
    /// @param keep takes the deck kept
    /// @param back the page the builder closes to
    record RunDeck(Consumer<DeckList> keep, Flow back) {
        RunDeck {
            Objects.requireNonNull(keep, "keep");
            Objects.requireNonNull(back, "back");
        }
    }

    /// The deck in the builder, and whether its last save was refused for the name.
    private Optional<DeckEditor> editor = Optional.empty();
    /// The premium video of the builder's grid card under the pointer (ADR 0191).
    private final VideoReveal preview = new VideoReveal();
    /// The grid card whose description floats beside it, where each grid card and the builder were painted,
    /// and the card shown whole with its video (ADR 0192).
    private Optional<CardDef> tipped = Optional.empty();
    private final Map<Integer, LogicalRect> spots = new HashMap<>();
    private LogicalRect stage;
    private Optional<CardDef> inspected = Optional.empty();
    private final VideoReveal inspectVideo = new VideoReveal();
    private boolean nameProblem;
    /// The Modern deck the builder holds, if it holds one.
    private Optional<RunDeck> runDeck = Optional.empty();
    /// The grid's portraits, the least recently shown dropped first, and those asked for.
    private final Lru<Integer, Image> portraits = new Lru<>(PORTRAITS);
    private final Set<Integer> asked = new HashSet<>();

    public BuilderPage(PageHost host) {
        super(host);
    }

    /// The deck in the builder, if one is open.
    public Optional<DeckEditor> opened() {
        return editor;
    }

    /// Whether a card is shown whole over the builder.
    public boolean inspecting() {
        return inspected.isPresent();
    }

    /// Opens `found` in the builder.
    void open(Optional<DeckEditor> found) {
        found.ifPresent(opened -> {
            editor = Optional.of(opened);
            nameProblem = false;
            host.show(new Flow.Building());
        });
    }

    /// Opens the Modern deck `opened` in the builder; Save gives it to `target`.
    void open(DeckEditor opened, RunDeck target) {
        editor = Optional.of(opened);
        runDeck = Optional.of(target);
        nameProblem = false;
        host.show(new Flow.Building());
    }

    /// The builder on `opened`, the floating description and the card shown whole over it.
    public Widget page(DeckEditor opened) {
        IntFunction<String> names = this::name;
        // as many cards as the window has room for (ADR 0191): the stylesheet says how many by its size
        opened.layout((int) Math.round(host.buildContext().token(COLUMNS, CardGrid.PER_ROW)),
                (int) Math.round(host.buildContext().token(ROWS, CardGrid.ROWS)));
        var actions = new DeckBuilderView.Actions(
                card -> setState(() -> opened.add(card)),
                id -> setState(() -> opened.remove(id)),
                index -> setState(() -> opened.page(index, names)),
                query -> setState(() -> opened.query(query)),
                typed -> setState(() -> opened.search(typed)),
                step -> setState(() -> opened.cycleLeader(step)),
                step -> setState(() -> opened.cycleStratagem(step)),
                typed -> setState(() -> opened.rename(typed)),
                () -> setState(() -> {
                    if (runDeck.isPresent()) {
                        runDeck.get().keep().accept(DeckList.of(opened.draft().deck()));
                        closeBuilder();
                    } else if (flow().keep(opened)) {
                        closeBuilder();
                    } else {
                        nameProblem = true;
                    }
                }),
                () -> setState(this::closeBuilder),
                card -> {
                    setState(() -> tipped = Optional.of(card));
                    preview(card);
                },
                cardId -> setState(() -> {
                    if (tipped.filter(card -> card.id() == cardId).isPresent()) {
                        tipped = Optional.empty();
                    }
                    if (preview.shows(cardId)) {
                        endPreview();
                    }
                }),
                card -> setState(() -> inspect(card)),
                spots::put);
        var layers = new ArrayList<Widget>();
        layers.add(DeckBuilderView.of(opened, texts(), names, this::portrait, screen().inks(), screen().art(),
                preview.moving().map(found -> new DeckBuilderView.Preview(preview.card().getAsInt(), found)),
                actions, nameProblem));
        // the description of the card under the pointer beside it, and the card's details over all (ADR 0192)
        if (inspected.isEmpty()) {
            tipped.ifPresent(card -> Optional.ofNullable(spots.get(card.id())).filter(_ -> stage != null)
                    .ifPresent(rect -> layers.add(CardTip.of(details(card), rect, stage, texts()))));
        }
        inspected.ifPresent(card -> layers.add(InspectView.of(details(card), portrait(card), inspectVideo.moving(),
                texts(), screen().inks(), () -> setState(this::closeInspection))));
        return new Spot(new Stack(layers, Attributes.NONE.id(FlowIds.BUILDER_STAGE)), rect -> stage = rect, () -> {
        }, Attributes.NONE.classes("builder-stage-spot"));
    }

    /// What is printed on `card`, in the player's language.
    private CardDetails details(CardDef card) {
        return Inspector.printed(0, card, new Lexicon(texts(), screen().cardNames().apply(settings().language())));
    }

    /// Shows `card` whole over the builder (ADR 0192): the inspect view of the match, its premium video with its
    /// sound once it plays and its frame is made, whatever the premium policy, as a card shown whole does.
    private void inspect(CardDef card) {
        closeInspection();
        endPreview();
        tipped = Optional.empty();
        inspected = Optional.of(card);
        int cardId = card.id();
        if (inspectVideo.start(cardId, onPlaying -> screen().premium().inspect(cardId, onPlaying), this::update)) {
            overlay(inspectVideo, card);
        }
    }

    /// Closes the card's details and stops their video.
    public void closeInspection() {
        inspected = Optional.empty();
        inspectVideo.end(screen().premium()::endInspect);
    }

    /// Stops the preview and the card shown whole: the screen goes.
    public void dispose() {
        endPreview();
        closeInspection();
    }

    /// Plays the premium video of the grid card `card` under the pointer, silent, its frame over it
    /// (ADR 0191), unless the settings play no premium card; the video shows once it plays and its
    /// frame has been made.
    private void preview(CardDef card) {
        int cardId = card.id();
        if (preview.shows(cardId) || settings().premium() == PremiumPolicy.OFF || !screen().premium().has(cardId)) {
            return;
        }
        setState(() -> {
            endPreview();
            if (preview.start(cardId, onPlaying -> screen().premium().preview(cardId, onPlaying), this::update)) {
                overlay(preview, card);
            } else {
                // a card without a video is asked for again the next time it is under the pointer
                endPreview();
            }
        });
    }

    /// Asks for the frame laid over `card`'s video in `reveal`, its printed numbers on it.
    private void overlay(VideoReveal reveal, CardDef card) {
        int cardId = card.id();
        screen().faces().portraitOverlay(cardId, InspectView.marks(Inspector.printed(card), screen().inks()),
                overlay -> {
                    if (host.isMounted() && overlay.isPresent()) {
                        setState(() -> reveal.overlay(cardId, overlay));
                    }
                });
    }

    /// Applies `change` to the state while the screen is mounted.
    private void update(Runnable change) {
        if (host.isMounted()) {
            setState(change::run);
        }
    }

    /// Stops the preview, if one plays.
    private void endPreview() {
        preview.end(screen().premium()::endPreview);
    }

    private void closeBuilder() {
        endPreview();
        closeInspection();
        tipped = Optional.empty();
        spots.clear();
        host.show(runDeck.map(RunDeck::back).orElse(new Flow.Decks()));
        runDeck = Optional.empty();
        editor = Optional.empty();
        nameProblem = false;
    }

    /// The portrait of `card` with its printed numbers, asked for the first time it is shown.
    private Optional<Image> portrait(CardDef card) {
        int id = card.id();
        var found = portraits.get(id);
        if (found.isPresent()) {
            return found;
        }
        if (asked.add(id)) {
            screen().faces().portrait(id, InspectView.marks(Inspector.printed(card), screen().inks()), image -> {
                asked.remove(id);
                if (host.isMounted() && image.isPresent()) {
                    setState(() -> portraits.put(id, image.get()));
                }
            });
        }
        return Optional.empty();
    }
}
