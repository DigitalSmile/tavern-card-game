package io.github.digitalsmile.tavern.app.match.overlay;

import io.github.digitalsmile.tavern.app.i18n.Language;
import io.github.digitalsmile.tavern.app.i18n.Texts;
import io.github.digitalsmile.tavern.app.match.present.Cue;
import io.github.digitalsmile.tavern.app.match.view.TableSide;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BannerTest {

    @Test
    void aTurnBannerFadesInHoldsAndFadesOutAsTheDesignSays() {
        var banner = Banner.of(new Cue.Turn(TableSide.PLAYER), Texts.english()).orElseThrow();
        assertEquals("Your turn", banner.title());
        assertEquals(Banner.Cloth.PLAYER, banner.cloth());
        assertEquals(0.9, banner.duration(), 1e-9, "in 200, hold 500, out 200");
        assertEquals(0, banner.alpha(-0.01));
        assertEquals(0.5, banner.alpha(0.1), 1e-9);
        assertEquals(1, banner.alpha(0.5));
        assertEquals(0.5, banner.alpha(0.8), 1e-9);
        assertEquals(0, banner.alpha(0.9));
    }

    @Test
    void eachCueSaysItsOwnThing() {
        assertEquals("Opponent goes first", Banner.of(new Cue.Coin(TableSide.OPPONENT), Texts.english()).orElseThrow().title());
        assertEquals("Opponent's turn", Banner.of(new Cue.Turn(TableSide.OPPONENT), Texts.english()).orElseThrow().title());
        assertEquals("Round 3", Banner.of(new Cue.RoundStart(3), Texts.english()).orElseThrow().title());
        assertEquals(Optional.empty(), Banner.of(new Cue.Pass(TableSide.PLAYER), Texts.english()), "a pass stamps its plaque instead");
    }

    @Test
    void aRoundResultSaysWhoWonWithTheScoresOnItsCloth() {
        var won = Banner.of(new Cue.RoundOver(1, 34, 28, Optional.of(TableSide.PLAYER), 1, 0), Texts.english()).orElseThrow();
        assertEquals("Round won", won.title());
        assertEquals("Round 1 · 34 – 28", won.subtitle());
        assertEquals(Banner.Cloth.WON, won.cloth());
        assertTrue(won.hold() >= 1.5, "the round banner holds 1500 ms");
        var lost = Banner.of(new Cue.RoundOver(2, 20, 30, Optional.of(TableSide.OPPONENT), 1, 1), Texts.english()).orElseThrow();
        assertEquals("Round lost", lost.title());
        assertEquals(Banner.Cloth.OPPONENT, lost.cloth());
        var drawn = Banner.of(new Cue.RoundOver(3, 7, 7, Optional.empty(), 2, 2), Texts.english()).orElseThrow();
        assertEquals("Round drawn", drawn.title());
        assertEquals(Banner.Cloth.PLAIN, drawn.cloth());
    }

    @Test
    void bannersSpeakTheCurrentLanguage() {
        var russian = Texts.of(Language.RUSSIAN);
        assertEquals("Ваш ход", Banner.of(new Cue.Turn(TableSide.PLAYER), russian).orElseThrow().title());
        var won = Banner.of(new Cue.RoundOver(1, 34, 28, Optional.of(TableSide.PLAYER), 1, 0), russian).orElseThrow();
        assertEquals("Раунд выигран", won.title());
        assertEquals("Раунд 1 · 34 – 28", won.subtitle());
    }
}
