package io.github.digitalsmile.gwent.app.flow;

import dev.goldberry.input.key.Key;
import dev.goldberry.media.MediaPlayer;
import dev.goldberry.media.picture.Picture;
import dev.goldberry.widgets.controls.pressable.Pressable;
import io.github.digitalsmile.gwent.app.card.face.CardFaces;
import io.github.digitalsmile.gwent.app.character.AvatarSet;
import io.github.digitalsmile.gwent.app.deck.CardGrid;
import io.github.digitalsmile.gwent.app.deck.CardTip;
import io.github.digitalsmile.gwent.app.deck.DeckBuilderView;
import io.github.digitalsmile.gwent.app.fixture.UiSession;
import io.github.digitalsmile.gwent.app.i18n.CardNames;
import io.github.digitalsmile.gwent.app.i18n.Language;
import io.github.digitalsmile.gwent.app.match.screen.InspectView;
import io.github.digitalsmile.gwent.app.premium.PremiumCards;
import io.github.digitalsmile.gwent.app.premium.PremiumPolicy;
import io.github.digitalsmile.gwent.cards.data.CardData;
import io.github.digitalsmile.gwent.cards.starter.StarterDecks;
import io.github.digitalsmile.gwent.profile.Profile;
import io.github.digitalsmile.gwent.profile.deck.SavedDeck;
import io.github.digitalsmile.gwent.profile.store.ProfileStore;
import io.github.digitalsmile.gwent.render.video.VideoWish;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// The deck builder: its filters, its pages of cards, and a card under the pointer or shown
/// whole.
@Tag("data")
class FlowScreenBuilderTest extends FlowScreenTestBase {

    @Test
    void pressingACardThatCannotBeAddedSaysWhy() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay().add(new SavedDeck("Siege", StarterDecks.NORTHERN_REALMS.list()))));
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.freeDeckId(0, "edit"));
        assertTrue(session.byId(DeckBuilderView.REFUSAL).isEmpty());
        click(DeckBuilderView.cardId(0));
        click(DeckBuilderView.cardId(0));
        click(DeckBuilderView.cardId(0));
        assertTrue(session.byId(DeckBuilderView.REFUSAL).isPresent(), "a third copy, or a full deck, is refused");
    }

    @Test
    void theBuildersBarsFilterTheCollection() {
        var profiles = ProfileStore.inMemory();
        var empty = Profile.empty();
        profiles.save(empty.withFreePlay(empty.freePlay().add(new SavedDeck("Siege", StarterDecks.NORTHERN_REALMS.list()))));
        open(profiles);
        click(FlowScreen.DECKS);
        click(FlowScreen.freeDeckId(0, "edit"));
        assertTrue(chosen(DeckBuilderView.filterId("type", 0)) && chosen(DeckBuilderView.filterId("color", 0))
                && chosen(DeckBuilderView.filterId("cost", 0)), "everything at first");
        var all = text(DeckBuilderView.PAGE);
        click(DeckBuilderView.filterId("cost", 3));
        assertTrue(chosen(DeckBuilderView.filterId("cost", 3)));
        click(DeckBuilderView.filterId("color", 1));
        click(DeckBuilderView.filterId("type", 1));
        assertTrue(chosen(DeckBuilderView.filterId("type", 1)) && chosen(DeckBuilderView.filterId("color", 1)));
        var dear = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(dear.substring(dear.lastIndexOf(' ') + 1))
                < Integer.parseInt(all.substring(all.lastIndexOf(' ') + 1)), dear + " of " + all);
        click(DeckBuilderView.filterId("cost", 0));
        assertTrue(chosen(DeckBuilderView.filterId("cost", 0)), "All lets every cost through again");
        // the power has a bar of its own (ADR 0193): strong units only
        click(DeckBuilderView.filterId("power", 3));
        assertTrue(chosen(DeckBuilderView.filterId("power", 3)));
        var strong = text(DeckBuilderView.PAGE);
        assertTrue(Integer.parseInt(strong.substring(strong.lastIndexOf(' ') + 1))
                < Integer.parseInt(all.substring(all.lastIndexOf(' ') + 1)), strong + " of " + all);
        click(DeckBuilderView.filterId("power", 0));
        assertTrue(text(DeckBuilderView.PROVISIONS).matches("\\d+ / \\d+"), text(DeckBuilderView.PROVISIONS));
        assertTrue(present(DeckBuilderView.LEADER_BANNER) && present(DeckBuilderView.PROVISIONS_BAR));
        assertTrue(present(DeckBuilderView.cardId(0) + "-pips"), "a card's copies as pips");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void aLargerWindowShowsMoreCardsAPage() {
        open(ProfileStore.inMemory());
        newDeck();
        assertTrue(present(DeckBuilderView.cardId(CardGrid.PAGE - 1)));
        assertFalse(present(DeckBuilderView.cardId(CardGrid.PAGE)), "six by three at 1280 x 720");
        session.close();
        open(ProfileStore.inMemory(), AvatarSet.EMPTY, 2560, 1440, CardFaces.NONE, PremiumCards.NONE);
        newDeck();
        assertTrue(present(DeckBuilderView.cardId(39)), "ten by four at 2560 x 1440");
        assertFalse(present(DeckBuilderView.cardId(40)));
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void theCardUnderThePointerPlaysItsPremiumVideoUnlessTheSettingsPlayNone() {
        var played = new ArrayList<Integer>();
        var ended = new AtomicInteger();
        var premium = new PremiumCards() {
            @Override
            public Map<Long, Picture> pictures(List<VideoWish> wishes, int slots, double seconds) {
                return Map.of();
            }

            @Override
            public boolean baked() {
                return true;
            }

            @Override
            public boolean has(int cardId) {
                return true;
            }

            @Override
            public void policy(PremiumPolicy value) {
            }

            @Override
            public void stop() {
            }

            @Override
            public Optional<MediaPlayer> preview(int cardId, Runnable onPlaying) {
                played.add(cardId);
                return Optional.empty();
            }

            @Override
            public void endPreview() {
                ended.incrementAndGet();
            }
        };
        open(ProfileStore.inMemory(), AvatarSet.EMPTY, 1280, 720, CardFaces.NONE, premium);
        newDeck();
        int before = played.size();
        session.hover(element(DeckBuilderView.cardId(0)));
        session.frame();
        assertTrue(played.size() > before, "the card under the pointer asks for its video");
        int first = played.getLast();
        session.hover(element(DeckBuilderView.cardId(1)));
        session.frame();
        assertNotEquals(first, played.getLast(), "and the next one its own");
        assertTrue(session.byId(DeckBuilderView.PREVIEW).isEmpty(), "nothing shows until a video plays");
        click(DeckBuilderView.DISCARD);
        session.close();
        settings.save(settings.load().withPremium(PremiumPolicy.OFF));
        open(ProfileStore.inMemory(), AvatarSet.EMPTY, 1280, 720, CardFaces.NONE, premium);
        newDeck();
        int asked = played.size();
        session.hover(element(DeckBuilderView.cardId(0)));
        session.hover(element(DeckBuilderView.cardId(1)));
        session.frame();
        assertEquals(asked, played.size(), "no premium card plays under Off");
    }

    @Test
    void theCardUnderThePointerShowsItsDescriptionBesideItAndLetsThePointerThrough() {
        open(ProfileStore.inMemory());
        newDeck();
        session.hover(element(DeckBuilderView.cardId(0)));
        session.frame();
        assertEquals(((Pressable) element(DeckBuilderView.cardId(0)).widget()).name(), text(CardTip.NAME));
        // the next card lies under the description: the pointer reaches it all the same
        session.hover(element(DeckBuilderView.cardId(1)));
        session.frame();
        assertEquals(((Pressable) element(DeckBuilderView.cardId(1)).widget()).name(), text(CardTip.NAME));
        session.hover(element(DeckBuilderView.SAVE));
        session.frame();
        assertFalse(present(CardTip.ID), "gone when the pointer leaves the cards");
        assertEquals(List.of(), session.overruns());
    }

    @Test
    void aRightClickShowsTheCardWholeAndEscOrTheCrossClosesIt() {
        open(ProfileStore.inMemory());
        newDeck();
        var name = ((Pressable) element(DeckBuilderView.cardId(2)).widget()).name();
        UiSession.rightClick(session, DeckBuilderView.cardId(2));
        assertTrue(present(InspectView.SCRIM));
        assertTrue(present(InspectView.ABILITY), "its ability, keywords and flavour");
        assertFalse(present(CardTip.ID), "no description over the details");
        assertEquals("0 of at least 25 cards", text(DeckBuilderView.VALIDATION), "a right click adds nothing");
        session.key(Key.ESCAPE).frame();
        assertFalse(present(InspectView.SCRIM), "Esc closes the details");
        assertTrue(present(DeckBuilderView.VALIDATION), "and only them");
        UiSession.rightClick(session, DeckBuilderView.cardId(2));
        click(InspectView.CLOSE);
        assertFalse(present(InspectView.SCRIM));
        assertFalse(name.isEmpty());
    }

    @Test
    void theLeaderTheStratagemAndADeckCardShowWhole() {
        open(ProfileStore.inMemory());
        newDeck();
        click(DeckBuilderView.LEADER_BANNER);
        assertTrue(present(InspectView.SCRIM), "the leader ability pressed");
        assertEquals(text(DeckBuilderView.LEADER), text(InspectView.NAME));
        click(InspectView.CLOSE);
        click(DeckBuilderView.STRATAGEM + "-press");
        assertTrue(present(InspectView.SCRIM), "the stratagem pressed");
        session.key(Key.ESCAPE).frame();
        click(DeckBuilderView.cardId(0));
        var added = ((Pressable) element(DeckBuilderView.cardId(0)).widget()).name();
        var card = CardData.standard().pool().collectible()
                .filter(found -> CardNames.of(CardData.standard(), Language.ENGLISH).name().apply(found.def().id())
                        .equals(added)).findFirst().orElseThrow().def();
        UiSession.rightClick(session, DeckBuilderView.entryId(card.id()));
        assertTrue(present(InspectView.SCRIM), "a deck card right-clicked");
        assertEquals(added, text(InspectView.NAME));
        click(InspectView.CLOSE);
        assertTrue(present(DeckBuilderView.entryId(card.id())), "and not taken out");
    }
}
