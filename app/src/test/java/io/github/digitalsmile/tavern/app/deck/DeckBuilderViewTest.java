package io.github.digitalsmile.tavern.app.deck;

import dev.goldberry.css.StyleElement;
import dev.goldberry.image.Image;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.offscreen.Session;
import io.github.digitalsmile.tavern.app.art.MenuArt;
import io.github.digitalsmile.tavern.app.fixture.UiSession;
import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.screen.LabelInks;
import io.github.digitalsmile.tavern.app.premium.VideoReveal;
import io.github.digitalsmile.tavern.cards.data.CardData;
import io.github.digitalsmile.tavern.profile.collection.CardCollection;
import io.github.digitalsmile.tavern.profile.deck.DeckBuilder;
import io.github.digitalsmile.tavern.render.token.ColorTokens;
import io.github.digitalsmile.tavern.rules.card.Faction;
import io.github.digitalsmile.tavern.rules.ruleset.RuleSet;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.function.IntFunction;

import static org.junit.jupiter.api.Assertions.assertEquals;

/// The builder's grid card under the pointer plays its premium video under its frame (ADR 0191).
@Tag("data")
class DeckBuilderViewTest {

    private final CardData data = CardData.standard();
    private final IntFunction<String> names = data::name;
    private Session session;
    private MediaPlayer player;

    @AfterEach
    void close() {
        if (session != null) {
            session.close();
        }
        if (player != null) {
            player.close();
        }
    }

    @Test
    void theCardPreviewedShowsItsVideoAndTheOthersTheirPortraits() {
        var builder = new DeckBuilder(RuleSet.STANDARD, data.pool(), CardCollection.EVERYTHING);
        var editor = new DeckEditor(builder, builder.start("Free", builder.leaders(Faction.NILFGAARD).getFirst()),
                OptionalInt.empty());
        var shown = editor.pageCards(names).getFirst().card();
        player = MediaPlayer.builder().build();
        var preview = new DeckBuilderView.Preview(shown.id(),
                new VideoReveal.Moving(player, Image.ofArgb(2, 3, new int[6])));
        var actions = new DeckBuilderView.Actions(_ -> {
        }, _ -> {
        }, _ -> {
        }, _ -> {
        }, _ -> {
        }, _ -> {
        }, _ -> {
        }, _ -> {
        }, () -> {
        }, () -> {
        });
        session = UiSession.open(1600, 900, DeckBuilderView.of(editor, Texts.of(Language.ENGLISH), names,
                _ -> Optional.empty(), LabelInks.of(ColorTokens.bundled()), MenuArt.NONE, Optional.of(preview), actions,
                false));
        session.frame();
        var holders = new ArrayList<String>();
        for (StyleElement at = session.byId(DeckBuilderView.PREVIEW).orElseThrow().parent(); at != null; at = at.parent()) {
            if (at.id() != null && at.id().startsWith("builder-card-") && !at.id().endsWith("-spot")) {
                holders.add(at.id());
            }
        }
        assertEquals(List.of(DeckBuilderView.cardId(0)), holders, "the video plays on the card previewed alone");
        assertEquals(List.of(), session.overruns());
    }
}
