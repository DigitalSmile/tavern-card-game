package io.github.digitalsmile.tavern.app.loading;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.github.digitalsmile.tavern.app.premium.PremiumAssets;
import io.github.digitalsmile.tavern.app.premium.PremiumCards;
import io.github.digitalsmile.tavern.app.theme.font.GameFace;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.fail;

/// [AssetLocator]: a set found is used without a word of the locator's, a missing one says where it was
/// looked for and what the game does without it, and one that cannot be read is warned about; each falls
/// back on what the game does without it. The lines are the game's of before the locator.
class AssetLocatorTest {

    private final Logger logger = (Logger) LoggerFactory.getLogger(AssetLocatorTest.class.getName() + ".lines");
    private final ListAppender<ILoggingEvent> lines = new ListAppender<>();
    private AssetLocator locator;

    @BeforeEach
    void listen() {
        lines.start();
        logger.addAppender(lines);
        logger.setLevel(Level.INFO);
        logger.setAdditive(false);
        locator = new AssetLocator(logger);
    }

    @AfterEach
    void stop() {
        logger.detachAppender(lines);
    }

    private List<String> said() {
        return lines.list.stream().map(event -> event.getLevel() + " " + event.getFormattedMessage()).toList();
    }

    @Test
    void aMissingSetSaysWhereItWasLookedForAndWhatTheGameDoesWithoutIt() {
        for (var asset : List.of(AssetLocator.DUMP, AssetLocator.PREMIUM, AssetLocator.AVATARS, AssetLocator.BACKDROPS,
                AssetLocator.BOARDS, AssetLocator.CURSORS)) {
            assertEquals("none", locator.locate(asset, Optional::empty, found -> "used", "none"));
        }
        assertEquals(List.of(
                "INFO no asset dump (-Dtavern.assets, TAVERN_ASSETS or ./dump): the cards' artwork shows names only",
                "INFO no premium bake (<dump>/" + PremiumAssets.DIRECTORY + "): every card shows its still",
                "INFO no Characters' avatars (-Dtavern.art, TAVERN_ART or ./assets-local/game): the HUD names them alone",
                "INFO no menu backdrops (-Dtavern.art, TAVERN_ART or ./assets-local/game): the menus are on their dark colour",
                "INFO no board art (-Dtavern.art, TAVERN_ART or ./assets-local/game): every match is on the blockout board",
                "INFO no cursor pictures (-Dtavern.cursors, TAVERN_CURSORS or ./assets-local/cursors)"), said());
    }

    @Test
    void aSetFoundIsUsed() {
        assertEquals("used 3", locator.locate(AssetLocator.BOARDS, () -> Optional.of(3), found -> "used " + found,
                "none"));
        assertEquals(List.of(), said(), "what was found is the use's to say");
    }

    @Test
    void aSetThatCannotBeReadIsWarnedAboutAndLeftOut() {
        assertEquals("none", locator.locate(AssetLocator.BOARDS, () -> {
            throw new IOException("no manifest");
        }, found -> "used", "none"));
        assertEquals("none", locator.locate(AssetLocator.CURSORS, () -> Optional.of(1), found -> {
            throw new IllegalArgumentException("schema 2");
        }, "none"));
        assertEquals(List.of(
                "WARN cannot read the board art's manifest: no manifest; every match is on the blockout board",
                "WARN cannot read the cursors: schema 2"), said());
    }

    @Test
    void noBakeMeansNoVideosWithoutAskingTheQuality() {
        assertSame(PremiumCards.NONE, locator.videos(PremiumAssets.NONE, () -> fail("the quality is not needed")));
        assertEquals(List.of("INFO no premium bake (<dump>/" + PremiumAssets.DIRECTORY
                + "): every card shows its still"), said());
    }

    @Test
    void theGamesFacesAreAmongTheResources() {
        assertEquals(GameFace.ALL.size(), locator.fonts().size());
        assertEquals(List.of(), said());
    }
}
