package io.github.digitalsmile.tavern.app.match.screen;

import dev.goldberry.gpu.view.Canvas3d;
import dev.goldberry.image.Image;
import dev.goldberry.input.event.KeyEvent;
import dev.goldberry.input.event.PointerEvent;
import dev.goldberry.widget.BuildContext;
import dev.goldberry.widget.State;
import dev.goldberry.widget.Widget;
import dev.goldberry.widget.attr.Attributes;
import dev.goldberry.widgets.core.Stack;
import dev.goldberry.widgets.core.canvas.Canvas;
import io.github.digitalsmile.tavern.app.board.SceneInput;
import io.github.digitalsmile.tavern.app.board.ScenePoint;
import io.github.digitalsmile.tavern.app.board.ScenePointer;
import io.github.digitalsmile.tavern.app.card.face.CardFaces;
import io.github.digitalsmile.tavern.app.card.face.CardStyle;
import io.github.digitalsmile.tavern.app.character.banter.Banter;
import io.github.digitalsmile.tavern.app.character.banter.BanterBook;
import io.github.digitalsmile.tavern.app.character.banter.Situation;
import io.github.digitalsmile.tavern.app.character.banter.Spoken;
import io.github.digitalsmile.tavern.app.i18n.CardNames;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Lexicon;
import io.github.digitalsmile.tavern.app.i18n.MatchMsg;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.keys.KeyBindings;
import io.github.digitalsmile.tavern.app.match.MatchController;
import io.github.digitalsmile.tavern.app.match.MatchSession;
import io.github.digitalsmile.tavern.app.match.browse.CardFilter;
import io.github.digitalsmile.tavern.app.match.hud.Command;
import io.github.digitalsmile.tavern.app.match.hud.MatchStatus;
import io.github.digitalsmile.tavern.app.match.hud.TurnCoin;
import io.github.digitalsmile.tavern.app.match.menu.MatchMenu;
import io.github.digitalsmile.tavern.app.match.overlay.Announcements;
import io.github.digitalsmile.tavern.app.match.overlay.OverlayInks;
import io.github.digitalsmile.tavern.app.match.overlay.SignModel;
import io.github.digitalsmile.tavern.app.match.overlay.SignPainter;
import io.github.digitalsmile.tavern.app.match.pick.PickCard;
import io.github.digitalsmile.tavern.app.match.present.Cue;
import io.github.digitalsmile.tavern.app.match.present.Keyframe;
import io.github.digitalsmile.tavern.app.match.present.Presenter;
import io.github.digitalsmile.tavern.app.match.speech.SpeechCue;
import io.github.digitalsmile.tavern.app.match.view.CardView;
import io.github.digitalsmile.tavern.app.match.view.Marking;
import io.github.digitalsmile.tavern.app.match.view.PileView;
import io.github.digitalsmile.tavern.app.match.view.Scoreboard;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import io.github.digitalsmile.tavern.app.match.view.Tally;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.premium.PremiumPolicy;
import io.github.digitalsmile.tavern.app.settings.Settings;
import io.github.digitalsmile.tavern.app.settings.SettingsStore;
import io.github.digitalsmile.tavern.render.board.art.BoardArtProvider;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.gpu.BoardRenderer;
import io.github.digitalsmile.tavern.render.motion.MotionTokens;
import io.github.digitalsmile.tavern.render.quality.Quality;
import io.github.digitalsmile.tavern.render.scene.BoardScene;
import io.github.digitalsmile.tavern.render.scene.Motion;
import io.github.digitalsmile.tavern.render.scene.PileStack;
import io.github.digitalsmile.tavern.render.video.VideoProvider;
import io.github.digitalsmile.tavern.rules.action.Action;
import io.github.digitalsmile.tavern.rules.replay.Replay;
import io.github.digitalsmile.tavern.rules.state.Phase;

import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/// The match on the board (ADR 0043 to ADR 0046): the [BoardScene] of the
/// [MatchController]'s table in a continuous `canvas3d`, the card numbers ([CardLabels]), the board's
/// signs ([SignPainter]: scores, crowns, the coin, counts, plaques, banners) and the HUD
/// ([MatchHud]) over it, and a [SceneInput] around all of them that turns the pointer the widgets
/// leave alone into clicks on cards and rows ([BoardPointer]).
///
/// There is no command panel (ADR 0125): a row question is answered by clicking a row, the ones it
/// accepts outlined ([RowMarks]); the coin is the turn button ([TurnCoin], its caption
/// [CoinCaption]): a click submits Done, End turn or Skip, as Enter does, and a press held on it
/// passes, as Space held does ([MatchKeys]).
///
/// Every action is played as its [Presenter] timeline ([TimelinePlayer]): each keyframe at its time (the
/// host's timers, on the UI thread), the input locked until the timeline's blocking time, the HUD and the
/// marks of the new state shown when it ends. The AI may think during the human's animation; its
/// answer waits for the animation to end. A match begins with its opening played the same way: the
/// coin, the deal (ADR 0046). Each keyframe sets the piles and the scoreboard and fires its cues; the
/// result screen waits for the last action to be shown.
///
/// A playable hand card can also be dragged (ADR 0045) and a unit picked up by a click is played into the
/// gap it opens (ADR 0122); a right click or Esc puts a card held either way back in the hand before it
/// reaches the table ([BoardPointer]).
///
/// A right click on a visible card, or a click on one that would do nothing, shows it whole (the
/// inspect view, ADR 0050): its artwork face at twice the board's size, made off the UI thread, and
/// its texts and effects; the view follows the card until it leaves the table or is closed. The faces
/// the screen asks for are [FaceRequests]'.
///
/// While the picker, the browser or the inspect view covers the board, the board goes out of focus
/// behind it: blurred and dimmed by the post chain, its card labels left out (ADR 0067).
///
/// The menu (ADR 0048) switches the language at once: the HUD, the log, the banners and the cards'
/// names follow; the choice is kept by the [SettingsStore]. It also switches the card style (ADR 0049):
/// the cards' composed faces come from [CardFaces], made ahead for the whole match when it starts.
///
/// @param newMatch  makes a fresh controller with the settings: at start, from the result panel and
///                  from the menu
/// @param ai        works out the opponent's moves
/// @param inks      the colours of the card numbers
/// @param signs     the colours of the board's signs
/// @param motion    the motion tokens, at the speed setting
/// @param settings  where the menu's choices are kept
/// @param cardNames the cards' names and abilities in a language
/// @param faces     the cards' composed faces
/// @param quality   the board's render features (ADR 0060): samples per pixel (ADR 0051), the
///                  shadow map, the bloom
/// @param premium   the premium cards' videos (ADR 0072), played by the menu's policy
/// @param boards    the boards' pictures (ADR 0117): each side's faction's half-board, the blockout
///                  until they are decoded or when there are none
/// @param plates    the UI kit's plates for the hovered card's name and ability and the coin's caption
///                  (ADR 0164), or none for plates drawn from colours
/// @param leave     goes back to the main menu (ADR 0076); the menu offers it when present
/// @param exit      quits the game (ADR 0082); the menu offers it when present
/// @param save      keeps an unfinished match's replay (ADR 0102); the menu offers Save and exit while
///                  the match goes on, which then leaves it
/// @param again     whether the result offers another match; a Tournament's offers Continue alone, which
///                  leaves for its Series (ADR 0169)
public record MatchScreen(Function<Settings, MatchController> newMatch, AiRunner ai, LabelInks inks, OverlayInks signs,
                          MotionTokens motion, SettingsStore settings, Function<Language, CardNames> cardNames,
                          CardFaces faces, Quality quality, PremiumCards premium, BoardArtProvider boards,
                          BoardPlates plates, Optional<Runnable> leave, Optional<Runnable> exit,
                          Optional<Consumer<Replay>> save, boolean again)
        implements Widget.Stateful {

    public static final String ROOT = "match";
    public static final String STAGE = "match-stage";
    public static final String CANVAS = "match-canvas";
    public static final String LABELS = "match-labels";
    /// The hovered card's name and ability (ADR 0132: apart from the numbers, in the text face).
    public static final String TAGS = "match-tags";
    public static final String SIGNS = "match-signs";
    /// The outlines of the rows a row question accepts, and the coin's caption (ADR 0125).
    public static final String ROWS = "match-rows";
    public static final String COIN = "match-coin";

    public MatchScreen {
        Objects.requireNonNull(newMatch, "newMatch");
        Objects.requireNonNull(ai, "ai");
        Objects.requireNonNull(inks, "inks");
        Objects.requireNonNull(signs, "signs");
        Objects.requireNonNull(motion, "motion");
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(cardNames, "cardNames");
        Objects.requireNonNull(faces, "faces");
        Objects.requireNonNull(quality, "quality");
        Objects.requireNonNull(premium, "premium");
        Objects.requireNonNull(boards, "boards");
        Objects.requireNonNull(plates, "plates");
        Objects.requireNonNull(leave, "leave");
        Objects.requireNonNull(exit, "exit");
        Objects.requireNonNull(save, "save");
    }

    @Override
    public State<?> createState() {
        return new ScreenState();
    }

    /// The match, its table as shown and its panels; the pointer ([BoardPointer]), the keys ([MatchKeys]), the
    /// timelines ([TimelinePlayer]) and the faces asked for ([FaceRequests]) each in their own part.
    static final class ScreenState extends State<MatchScreen> implements ScenePointer, StateChanges {

        private MatchController controller;
        private BoardScene scene;
        private BoardRenderer renderer;
        /// This screen's answer to the keys while it is mounted (ADR 0087).
        private Optional<KeyBindings.Binding> keys = Optional.empty();
        private final TimelinePlayer timelines = new TimelinePlayer(this);
        private final MatchKeys keyboard = new MatchKeys(this, timelines);
        private BoardPointer pointer;
        private FaceRequests faces;
        private Map<Integer, CardView> views = Map.of();
        private Scoreboard board = Scoreboard.EMPTY;
        private Announcements announcements;
        private MatchStatus status;
        private Optional<Answer> answer = Optional.empty();
        private Settings settings;
        private boolean menuOpen;
        private boolean conceding;
        /// The card picker (ADR 0057): whether it is up (it waits for the animation playing when it
        /// comes) and whether the player hid it to look at the board.
        private boolean pickUp;
        private boolean pickHidden;
        /// The picker's card its pane reads out (ADR 0151): the last one the pointer was on.
        private int pickReading;
        /// Whether a panel covers the board (the picker, the browser, the inspect view): the board is
        /// out of focus behind it and its card labels are left out (ADR 0067).
        private boolean covered;
        /// The graveyard being browsed and its filter (ADR 0058).
        private Optional<TableSide> browsing = Optional.empty();
        /// What the Character across the table says (ADR 0158), and its latest line while shown.
        private Optional<Banter> banter = Optional.empty();
        private Optional<Spoken> spoken = Optional.empty();
        /// The position of the match whose idle prod is due, so it is asked for once.
        private long idleRevision = -1;
        private CardFilter browseFilter = CardFilter.ALL;

        /// The AI's move, kept until the animation playing ends.
        private record Answer(MatchController controller, long revision, Action action) {
        }

        @Override
        protected void initState() {
            scene = BoardScene.board(this::seconds);
            scene.tokens(widget().motion());
            pointer = new BoardPointer(this, scene);
            faces = new FaceRequests(this, widget().faces(), widget().inks(), widget().premium());
            announcements = new Announcements(widget().motion());
            renderer = new BoardRenderer(scene, widget().faces(), widget().quality());
            renderer.signs(() -> Optional.of(SignModel.of(board, Tally.of(views, MatchSession.HUMAN),
                    announcements.at(seconds()))));
            settings = widget().settings().load();
            widget().premium().policy(settings.premium());
            renderer.videos(widget().premium());
            renderer.boards(widget().boards(), () -> Optional.ofNullable(controller).map(MatchController::boards));
            // The host's timers play the opening; a state reaches them from initState on.
            timelines.attach(context().host());
            keys = context().host().map(found -> KeyBindings.of(found).push(keyboard::key));
            focusSoon();
            start(widget().newMatch().apply(settings));
        }

        @Override
        public Widget build(BuildContext context) {
            var pick = controller.pick();
            if (pick.isEmpty()) {
                pickUp = false;
                pickHidden = false;
                pickReading = 0;
            } else if (!busy()) {
                pickUp = true;
            }
            covered = pickUp && !pickHidden || browsing.isPresent() || controller.inspection().isPresent();
            scene.focus(covered);
            // Behind a panel the board is out of focus: its videos rest (ADR 0073).
            renderer.videos(covered ? VideoProvider.NONE : widget().premium());
            if (covered) {
                widget().premium().stop();
            }
            var layers = new ArrayList<Widget>();
            layers.add(new Canvas3d(renderer)
                    .continuous(true)
                    .depth(renderer.canvasDepth())
                    .withAttributes(Attributes.NONE.id(CANVAS)));
            var labels = new CardLabels(() -> scene, () -> covered ? Map.of() : views, widget().inks(), this::numbers);
            var rows = new RowMarks(() -> scene.camera(), () -> covered || busy() ? Set.of() : controller.rows(),
                    pointer::rowHovered, widget().inks().target());
            layers.add(new Canvas(rows, null, Attributes.NONE.id(ROWS), _ -> true));
            layers.add(new Canvas(labels, null, Attributes.NONE.id(LABELS), _ -> true));
            layers.add(new Canvas(new CardTags(labels, id -> controller.lexicon().cards().strings().apply(id).abilityHtml(),
                    widget().plates()), null, Attributes.NONE.id(TAGS), _ -> true));
            var signs = new SignPainter(() -> board, () -> announcements.at(seconds()), widget().signs(), this::texts);
            layers.add(new Canvas(signs, null, Attributes.NONE.id(SIGNS), _ -> true));
            var caption = new CoinCaption(() -> scene.camera(),
                    () -> covered || menuOpen || busy() ? List.of() : TurnCoin.caption(status.commands(), texts()),
                    pointer::coinHovered, CoinCaption.Inks.DEFAULT, widget().plates().caption(), pointer::locateCaption);
            layers.add(new Canvas(caption, null, Attributes.NONE.id(COIN), _ -> true));
            layers.addAll(MatchHud.of(status, texts(), this::restart, busy(), pickUp && !pickHidden,
                    controller.opponent(), widget().leave(), widget().again()));
            // Its line beside its avatar, unless a panel covers the board (ADR 0158).
            if (!covered && controller.opponent().isPresent()) {
                spoken.filter(line -> line.shownAt(seconds())).ifPresent(line -> layers.add(MatchHud.speech(line.text())));
            }
            var shown = new ArrayList<PickCard>();
            var history = controller.history();
            history.forEach(entry -> shown.add(entry.card()));
            HistoryView.of(history, this::cardFace, texts(), widget().inks(), this::inspect).ifPresent(layers::add);
            // The special being placed, at the left while it is aimed (ADR 0154).
            if (!covered) {
                controller.focusCard().ifPresent(details -> {
                    var card = new PickCard(details.instanceId(), details, Optional.empty());
                    shown.add(card);
                    layers.add(FocusView.of(details, cardFace(card), widget().inks()));
                });
            }
            if (pickUp && pick.isPresent()) {
                shown.addAll(pick.get().cards());
                layers.add(pickHidden ? PickView.hidden(texts(), () -> setState(() -> pickHidden = false))
                        : PickView.of(pick.get(), this::cardFace, texts(), widget().inks(), busy(), this::command,
                        () -> setState(() -> pickHidden = true), pickReading, this::readPick));
            }
            browsing.ifPresent(seat -> {
                var browse = controller.graveyard(seat, browseFilter);
                shown.addAll(browse.cards());
                layers.add(BrowseView.of(browse, this::cardFace, texts(), widget().inks(),
                        filter -> setState(() -> browseFilter = filter), this::inspect,
                        () -> setState(() -> browsing = Optional.empty())));
            });
            faces.ask(shown);
            var concession = controller.session().isOver() ? Optional.<MatchMenu.Concession>empty()
                    : Optional.of(new MatchMenu.Concession(() -> setState(() -> conceding = true), this::concede,
                    () -> setState(() -> conceding = false), conceding));
            var save = controller.session().isOver() ? Optional.<Runnable>empty()
                    : widget().save().<Runnable>map(keep -> () -> saveAndLeave(keep));
            var autoplay = controller.session().canAutoplay() ? Optional.<Runnable>of(this::autoplay)
                    : Optional.<Runnable>empty();
            var menu = new MatchMenu.Actions(this::toggleMenu, this::language, this::cards, this::premium,
                    this::restart, widget().leave(), widget().exit(), concession, save, autoplay);
            layers.add(MatchMenu.button(texts(), menu));
            controller.inspection().ifPresent(details -> layers.add(
                    InspectView.of(details, faces.portrait(), faces.video(), texts(), widget().inks(),
                            this::closeInspection)));
            var hold = keyboard.hold();
            if (hold.holding()) {
                layers.add(PassRing.of(() -> hold.progress(seconds()), texts().get(MatchMsg.COMMAND_PASS)));
            }
            if (menuOpen) {
                layers.add(MatchMenu.panel(settings, texts(), menu, widget().faces().hasArtwork(),
                        widget().premium().baked()));
            }
            return new SceneInput(new Stack(layers, Attributes.NONE.id(STAGE).classes(cursor().className())), this,
                    Attributes.NONE.id(ROOT));
        }

        /// The pointer's shape over the board (ADR 0135): what a press would do where it is.
        BoardCursor cursor() {
            return pointer.cursor();
        }

        @Override
        protected void dispose() {
            keys.ifPresent(KeyBindings.Binding::close);
            keyboard.dispose();
            timelines.cancel();
            widget().premium().stop();
            widget().premium().endInspect();
        }

        /// Whether the inspected card's stream plays (for the tests).
        boolean inspectPlaying() {
            return faces.videoPlaying();
        }

        MatchController controller() {
            return controller;
        }

        BoardScene scene() {
            return scene;
        }

        Scoreboard board() {
            return board;
        }

        Announcements announcements() {
            return announcements;
        }

        Settings settings() {
            return settings;
        }

        boolean menuOpen() {
            return menuOpen;
        }

        /// The screen, for what it was given.
        MatchScreen screen() {
            return widget();
        }

        /// The commands offered and the result, as the HUD shows them.
        MatchStatus status() {
            return status;
        }

        /// The HUD's status of the match as it stands now.
        void showStatus() {
            status = controller.status();
        }

        BoardPointer pointer() {
            return pointer;
        }

        MatchKeys keyboard() {
            return keyboard;
        }

        /// The graveyard being browsed, if one is.
        Optional<TableSide> browsing() {
            return browsing;
        }

        /// Opens `seat`'s graveyard with every card shown.
        void browse(TableSide seat) {
            browsing = Optional.of(seat);
            browseFilter = CardFilter.ALL;
        }

        /// Closes the graveyard browser.
        void stopBrowsing() {
            browsing = Optional.empty();
        }

        @Override
        public void change(Runnable change) {
            setState(change);
        }

        /// Whether the faces draw the power and armor (ADR 0053): the artwork style with a number
        /// sheet.
        private boolean numbers() {
            return settings.cards() == CardStyle.ARTWORK && widget().faces().numbers().isPresent();
        }

        /// The current language's texts.
        private Texts texts() {
            return controller.lexicon().texts();
        }

        void toggleMenu() {
            setState(() -> {
                menuOpen = !menuOpen;
                conceding = false;
            });
        }

        /// Returns to the board after handing the player's Seat to AI.
        private void autoplay() {
            setState(() -> {
                if (!controller.enableAutoplay()) {
                    return;
                }
                menuOpen = false;
                conceding = false;
                keyboard.letGoOfPass();
                pointer.reset();
                showStatus();
                settle();
            });
        }

        /// The human gives the match up (ADR 0095): the menu closes and the result follows.
        private void concede() {
            setState(() -> {
                menuOpen = false;
                conceding = false;
                keyboard.letGoOfPass();
                controller.concede();
                advance();
            });
        }

        /// The keyboard goes to the scene's input as soon as it is mounted, and back to it whenever it
        /// leaves the screen (a focused button that went away takes it nowhere): it hears Space held
        /// (ADR 0091).
        private void focusSoon() {
            timelines.host().ifPresent(host -> host.after(Duration.ofMillis(1), () -> {
                if (isMounted()) {
                    host.focus(ROOT, false);
                }
            }));
        }

        @Override
        public void focusWithin(boolean within) {
            if (!within) {
                focusSoon();
            }
        }

        @Override
        public boolean key(KeyEvent event) {
            return keyboard.key(event);
        }

        @Override
        public void moved(ScenePoint point) {
            pointer.moved(point);
        }

        @Override
        public void left() {
            pointer.left();
        }

        @Override
        public void pressed(PointerEvent.Button button, ScenePoint point) {
            pointer.pressed(button, point);
        }

        @Override
        public void dragged(ScenePoint point, float dx, float dy) {
            pointer.dragged(point, dx, dy);
        }

        @Override
        public void released(PointerEvent.Button button, ScenePoint point) {
            pointer.released(button, point);
        }

        @Override
        public void clicked(PointerEvent.Button button, ScenePoint point) {
            pointer.clicked(button, point);
        }

        /// Submits the first command offered now, the picker's first, whose action `wanted` accepts;
        /// returns whether there was one.
        boolean submitCommand(Predicate<Action> wanted) {
            var offered = new ArrayList<Command>();
            if (pickUp && !pickHidden) {
                controller.pick().ifPresent(pick -> offered.addAll(pick.commands()));
            }
            offered.addAll(status.commands());
            var found = offered.stream().map(Command::action).filter(wanted).findFirst();
            found.ifPresent(this::command);
            return found.isPresent();
        }

        /// The pointer is on the picker's card `index`: the pane reads it out.
        private void readPick(int index) {
            if (index != pickReading) {
                setState(() -> pickReading = index);
            }
        }

        /// H: hides the picker, or brings it back, while it is up.
        boolean togglePicker() {
            if (!pickUp) {
                return false;
            }
            setState(() -> pickHidden = !pickHidden);
            return true;
        }

        /// G and Shift+G: opens `seat`'s graveyard, or closes it when it is the one open.
        boolean toggleBrowsing(TableSide seat) {
            if (busy() || controller.inspection().isPresent()) {
                return false;
            }
            setState(() -> {
                browsing = browsing.equals(Optional.of(seat)) ? Optional.empty() : Optional.of(seat);
                browseFilter = CardFilter.ALL;
            });
            return true;
        }

        /// Speaks `language` from now on, and keeps the choice.
        private void language(Language language) {
            setState(() -> {
                settings = settings.withLanguage(language);
                widget().settings().save(settings);
                controller.lexicon(lexicon(language));
                restyle();
                portray();
            });
        }

        /// Draws the cards in `style` from now on, and keeps the choice.
        private void cards(CardStyle style) {
            setState(() -> {
                settings = settings.withCards(style);
                widget().settings().save(settings);
                restyle();
            });
        }

        /// Plays the premium cards by `policy` from now on, and keeps the choice (ADR 0072).
        private void premium(PremiumPolicy policy) {
            setState(() -> {
                settings = settings.withPremium(policy);
                widget().settings().save(settings);
                widget().premium().policy(policy);
            });
        }

        /// The cards' looks of the settings, their faces made ahead, and the board shown with them.
        private void restyle() {
            controller.looks(controller.looks().faces(settings.cards()));
            widget().faces().prefetch(controller.faceKeys());
            status = controller.status();
            if (!busy()) {
                settle();
            }
        }

        private Lexicon lexicon(Language language) {
            return new Lexicon(Texts.of(language), widget().cardNames().apply(language));
        }

        /// Whether an action is being played: input waits for it.
        boolean busy() {
            return timelines.busy();
        }

        /// Asks for the portrait of the card shown whole, with its numbers now, unless it is the one
        /// asked for already.
        void portray() {
            faces.portray(controller.inspection());
        }

        /// The face of a card the picker, the browser or the history strip shows, once composed.
        private Optional<Image> cardFace(PickCard card) {
            return faces.face(card);
        }

        /// Shows card instance `key` whole, if the player may see it (ADR 0058: the browser and the
        /// history strip).
        private void inspect(int key) {
            setState(() -> {
                controller.inspect(key);
                portray();
            });
        }

        void closeInspection() {
            setState(() -> {
                controller.closeInspection();
                faces.forget();
            });
        }

        private void command(Action action) {
            if (busy()) {
                return;
            }
            setState(() -> {
                controller.command(action);
                advance();
            });
        }

        /// Keeps the match as it stands and goes back to the menus (ADR 0102).
        private void saveAndLeave(Consumer<Replay> keep) {
            setState(() -> {
                menuOpen = false;
                keep.accept(controller.session().replay());
            });
            widget().leave().ifPresent(Runnable::run);
        }

        void restart() {
            setState(() -> {
                menuOpen = false;
                start(widget().newMatch().apply(settings));
            });
        }

        private void start(MatchController next) {
            timelines.stop();
            keyboard.letGoOfPass();
            controller = next;
            widget().faces().prefetch(controller.faceKeys());
            widget().boards().prefetch(controller.boards());
            answer = Optional.empty();
            pointer.reset();
            announcements.clear();
            scene.cards(List.of());
            scene.piles(Map.of());
            views = Map.of();
            board = Scoreboard.EMPTY;
            status = controller.status();
            spoken = Optional.empty();
            idleRevision = -1;
            banter = controller.opponent().map(seated -> new Banter(BanterBook.standard(), seated.character().id(),
                    new SplittableRandom(controller.session().hash())));
            play(controller.opening());
        }

        /// When the player thinks over a turn for [Banter#IDLE_AFTER] seconds, the Character prods them
        /// (ADR 0162): once per position of the match.
        private void prodWhenIdle() {
            var session = controller.session();
            if (banter.isEmpty() || !session.humanToAct() || session.snapshot().phase() != Phase.PLAYING
                    || session.revision() == idleRevision) {
                return;
            }
            long revision = session.revision();
            idleRevision = revision;
            var current = controller;
            later(Banter.IDLE_AFTER, () -> {
                if (controller == current && current.session().revision() == revision && current.session().humanToAct()
                        && !busy()) {
                    speak(Situation.IDLE);
                }
            });
        }

        /// The Character across the table speaks about `situation`, if it has something to say: the
        /// line shows for [Banter#SHOWN] seconds.
        private void speak(Situation situation) {
            banter.flatMap(found -> found.say(situation, texts().language(), seconds())).ifPresent(line -> {
                setState(() -> spoken = Optional.of(line));
                var current = controller;
                later(Banter.SHOWN, () -> {
                    if (controller == current && spoken.equals(Optional.of(line))) {
                        setState(() -> spoken = Optional.empty());
                    }
                });
            });
        }

        /// After the controller acted: plays its change, or shows what it says now.
        void advance() {
            var change = controller.takeChange();
            if (change.isEmpty()) {
                settle();
                return;
            }
            SpeechCue.of(change.get(), MatchSession.HUMAN).ifPresent(this::speak);
            play(change.get());
        }

        /// Plays `change` as its timeline.
        private void play(MatchController.Change change) {
            var timeline = Presenter.present(change.before(), change.after(), change.events(),
                    controller.session().snapshot(), MatchSession.HUMAN, widget().motion());
            var current = controller;
            timelines.play(timeline, () -> {
                scene.marked(Set.of());
                scene.markedPiles(Set.of());
                scene.clearSelection();
                status = controller.status();
                portray();
            }, this::show, this::settle, () -> controller == current);
            driveAi();
        }

        /// The keyframe's table in the scene, its cards on their way, its piles and scoreboard; its
        /// effects played on its cards (ADR 0063), its rows' weather and strikes (ADR 0069), and its
        /// cues fired.
        private void show(Keyframe keyframe) {
            board = keyframe.board();
            scene.piles(piles(board));
            scene.cards(Marking.of(keyframe.cards(), keyframe.views(), numbers()),
                    new Motion(widget().motion(), keyframe.entrances(), keyframe.exits(), Map.of()));
            views = keyframe.views();
            keyframe.effects().forEach(scene::play);
            scene.weather(board.weather());
            for (var cue : keyframe.cues()) {
                if (cue instanceof Cue.Strike(var lane, var weather)) {
                    scene.strike(lane, weather);
                }
            }
            announcements.fire(keyframe.cues(), seconds(), texts());
        }

        /// The graveyards a click opens: the ones with cards in them (ADR 0163).
        static Set<Pile> graveyards(Scoreboard board) {
            var out = EnumSet.noneOf(Pile.class);
            if (board.player().graveyard().count() > 0) {
                out.add(Pile.PLAYER_GRAVEYARD);
            }
            if (board.opponent().graveyard().count() > 0) {
                out.add(Pile.OPPONENT_GRAVEYARD);
            }
            return out;
        }

        /// The scene's piles of `board`.
        static Map<Pile, PileStack> piles(Scoreboard board) {
            var out = new EnumMap<Pile, PileStack>(Pile.class);
            out.put(Pile.PLAYER_DECK, stack(board.player().deck()));
            out.put(Pile.PLAYER_GRAVEYARD, stack(board.player().graveyard()));
            out.put(Pile.OPPONENT_DECK, stack(board.opponent().deck()));
            out.put(Pile.OPPONENT_GRAVEYARD, stack(board.opponent().graveyard()));
            return out;
        }

        private static PileStack stack(PileView pile) {
            return new PileStack(pile.count(), pile.top());
        }

        /// No animation playing: the state's table, marks, selection and HUD; the AI's waiting answer,
        /// or its next turn.
        void settle() {
            if (busy()) {
                return;
            }
            // The greeting once the mulligan is over: the picker would cover it before (ADR 0158).
            if (banter.isPresent() && !banter.get().greeted()
                    && controller.session().snapshot().phase() == Phase.PLAYING) {
                speak(Situation.GREETING);
            }
            prodWhenIdle();
            var table = controller.table();
            var cards = Marking.of(table.cards(), table.views(), numbers());
            if (!cards.equals(scene.cards())) {
                scene.cards(cards, Motion.of(widget().motion()));
            }
            views = table.views();
            board = table.board();
            scene.piles(piles(board));
            scene.weather(board.weather());
            scene.marked(controller.marks());
            scene.markedPiles(graveyards(board));
            if (!scene.selected().equals(controller.selected())) {
                scene.clearSelection();
                controller.selected().ifPresent(scene::toggleSelected);
            }
            status = controller.status();
            if (answer.isPresent() && answer.get().controller() == controller) {
                var waiting = answer.get();
                answer = Optional.empty();
                controller.aiAnswered(waiting.revision(), waiting.action());
                advance();
                return;
            }
            driveAi();
        }

        private void driveAi() {
            var current = controller;
            current.aiTurnIfDue().ifPresent(turn -> widget().ai().run(turn, action -> {
                if (isMounted() && controller == current) {
                    setState(() -> {
                        answer = Optional.of(new Answer(current, turn.revision(), action));
                        settle();
                    });
                }
            }));
        }

        /// Runs `action` `delay` seconds from now on the UI thread, as a state change; at once
        /// without a host.
        private void later(double delay, Runnable action) {
            timelines.later(delay, action);
        }

        /// The scene's time: the host's clock once there is a host.
        private double seconds() {
            return timelines.seconds();
        }
    }
}
