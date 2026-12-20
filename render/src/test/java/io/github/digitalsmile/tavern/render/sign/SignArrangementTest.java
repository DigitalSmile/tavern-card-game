package io.github.digitalsmile.tavern.render.sign;

import io.github.digitalsmile.tavern.render.board.BoardLayout;
import io.github.digitalsmile.tavern.render.board.Lane;
import io.github.digitalsmile.tavern.render.board.Pile;
import io.github.digitalsmile.tavern.render.board.art.TablePicture;
import io.github.digitalsmile.tavern.render.camera.Camera;
import io.github.digitalsmile.tavern.render.card.CardMesh;
import io.github.digitalsmile.tavern.render.face.DigitSheetTest;
import io.github.digitalsmile.tavern.render.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/// Where the signs stand and how they look: the right column at the design system's 1080p places
/// kept to the right edge, the leader gold, crowns lit for rounds won, the coin with the side to act
/// up, a tile per row and a diamond per pile, and every count written on its sign.
class SignArrangementTest {

    private static final Camera CAMERA = BoardLayout.camera();
    private static final double ASPECT = 16 / 9.0;
    private static final SignPalette PALETTE = SignPalette.bundled();
    private static final TableSigns SIGNS = new TableSigns(new SideSigns(20, 1, 1), new SideSigns(13, 0, 1),
            Optional.of(Side.NEAR), 1,
            Map.of(Lane.OPPONENT_RANGED, 4, Lane.OPPONENT_MELEE, 9, Lane.PLAYER_MELEE, 14, Lane.PLAYER_RANGED, 6),
            Map.of(Pile.PLAYER_DECK, 12, Pile.PLAYER_GRAVEYARD, 5, Pile.OPPONENT_DECK, 10));

    private static SignArrangement.Signs arrange(TableSigns signs) {
        return SignArrangement.of(signs, 0, PALETTE, Optional.of(DigitSheetTest.sheet()));
    }

    private static List<SignProp> props(SignArrangement.Signs signs, SignShape shape) {
        return signs.props().stream().filter(prop -> prop.shape() == shape).toList();
    }

    private static Vec3 centre(SignProp prop) {
        return prop.model().transformPoint(Vec3.ZERO);
    }

    private static Vec3 screen(Vec3 point) {
        return CAMERA.screen(point, ASPECT);
    }

    @Test
    void theColumnStandsByTheBoardOutsideItsFrame() {
        var coin = centre(props(arrange(SIGNS), SignShape.COIN).getFirst());
        assertEquals(SignArrangement.coinAt().x(), coin.x(), 1e-5);
        assertEquals(0, coin.z(), 1e-5, "on the centre line");
        assertTrue(coin.x() - SignArrangement.COIN * 1.32f > BoardLayout.HALF_WIDTH + BoardLayout.FRAME_RAIL,
                "clear of the frame's right rail");
        var near = SignArrangement.medallionAt(Side.NEAR);
        assertTrue(near.z() > BoardLayout.MELEE_Z && near.z() < BoardLayout.RANGED_Z, "level between the near rows");
        assertEquals(-near.z(), SignArrangement.medallionAt(Side.FAR).z());
        var crowns = SignArrangement.crownsAt(Side.NEAR);
        assertTrue(crowns.z() > 0 && crowns.z() < near.z(), "the crowns between the coin and the medallion");
        for (double aspect : new double[]{16 / 9.0, 16 / 10.0, 21 / 9.0}) {
            for (var at : List.of(SignArrangement.medallionAt(Side.NEAR), SignArrangement.medallionAt(Side.FAR),
                    SignArrangement.coinAt())) {
                var seen = CAMERA.screen(at.plus(new Vec3(SignArrangement.MEDALLION * SignArrangement.TRIM, 0, 0)), aspect);
                assertTrue(seen.x() < 0.99 && seen.y() > 0 && seen.y() < 1, at + " on screen at " + aspect + ": " + seen);
            }
        }
    }

    @Test
    void theLeadersMedallionIsGoldAndGlowsTheOtherPlain() {
        var plates = props(arrange(SIGNS), SignShape.PLATE);
        assertEquals(4, plates.size(), "a plate over a trim per side");
        var near = plates.stream().filter(prop -> centre(prop).z() > 0).toList();
        var far = plates.stream().filter(prop -> centre(prop).z() < 0).toList();
        assertTrue(near.stream().anyMatch(prop -> prop.a().colour().equals(PALETTE.near())), "the near side's colour");
        assertTrue(far.stream().anyMatch(prop -> prop.a().colour().equals(PALETTE.far())));
        assertTrue(near.stream().anyMatch(prop -> prop.a().colour().equals(PALETTE.leading()) && prop.a().glow() > 0),
                "the leader's trim, glowing gold");
        assertTrue(far.stream().noneMatch(prop -> prop.a().glow() > 0));
        assertTrue(screen(centre(near.getFirst())).y() > screen(centre(far.getFirst())).y(), "the near one lower");
    }

    @Test
    void theRoundsWinnerSwellsAndGlowsAsTheScoresAreCompared() {
        var comparing = new TableSigns(new SideSigns(20, 1, 1, 0.5), new SideSigns(13, 0, 1), Optional.empty(), 1,
                Map.of(), Map.of());
        var plates = props(arrange(comparing), SignShape.PLATE);
        var near = plates.stream().filter(prop -> centre(prop).z() > 0).toList();
        float scale = near.getLast().model().transformDirection(new Vec3(1, 0, 0)).length();
        assertEquals(SignArrangement.MEDALLION * (1 + SignArrangement.COMPARE_SWELL), scale, 1e-5, "at the height");
        assertTrue(near.getLast().a().glow() > 0, "the plate glows");
        var settled = props(arrange(SIGNS), SignShape.PLATE).stream().filter(prop -> centre(prop).z() > 0).toList();
        assertEquals(SignArrangement.MEDALLION, settled.getLast().model().transformDirection(new Vec3(1, 0, 0)).length(),
                1e-5, "and settles");
    }

    @Test
    void crownsAreLitForRoundsWonAndTheNewestGrowsAsItLights() {
        var crowns = props(arrange(SIGNS), SignShape.CROWN);
        assertEquals(4, crowns.size(), "two each");
        assertEquals(1, crowns.stream().filter(prop -> prop.a().colour().equals(PALETTE.crown())).count());
        assertEquals(3, crowns.stream().filter(prop -> prop.a().colour().equals(PALETTE.unlit())).count());
        var igniting = new TableSigns(new SideSigns(20, 1, 0.25), SideSigns.EMPTY, Optional.empty(), 1, Map.of(), Map.of());
        var lit = props(arrange(igniting), SignShape.CROWN).stream()
                .filter(prop -> prop.a().colour().equals(PALETTE.crown())).findFirst().orElseThrow();
        float scale = lit.model().transformDirection(new Vec3(1, 0, 0)).length();
        assertEquals(SignArrangement.CROWN * (1 + SignArrangement.CROWN_POP * 0.75f), scale, 1e-5);
        assertTrue(lit.a().glow() > 0 && lit.c().colour().equals(PALETTE.gem()));
    }

    @Test
    void withPicturesTheSignsWearTheTableObjects() {
        var signs = SignArrangement.of(SIGNS, 0, PALETTE, Optional.of(DigitSheetTest.sheet()), true);
        var coin = props(signs, SignShape.COIN).getFirst();
        assertEquals(TablePicture.COIN_NEAR.layer(), coin.top());
        assertEquals(TablePicture.COIN_FAR.layer(), coin.bottom());
        var plates = props(signs, SignShape.PLATE);
        assertEquals(List.of(TablePicture.MEDALLION_NEAR.layer(), TablePicture.MEDALLION_FAR.layer()),
                plates.stream().map(SignProp::top).filter(layer -> layer != TablePicture.NONE).toList(),
                "each medallion its side's picture, the trims their paint");
        var tiles = props(signs, SignShape.TILE).stream().map(SignProp::top).sorted().toList();
        assertEquals(List.of(TablePicture.MELEE_NEAR.layer(), TablePicture.MELEE_FAR.layer(),
                TablePicture.RANGED_NEAR.layer(), TablePicture.RANGED_FAR.layer(),
                TablePicture.SCORE_NEAR.layer(), TablePicture.SCORE_NEAR.layer(),
                TablePicture.SCORE_FAR.layer(), TablePicture.SCORE_FAR.layer()), tiles,
                "an emblem and a score tile per row (ADR 0150)");
        assertTrue(props(signs, SignShape.DIAMOND).stream().allMatch(prop -> prop.top() == TablePicture.PILE.layer()));
        assertTrue(props(signs, SignShape.CROWN).isEmpty(), "the crowns are the painted ones");
        var crowns = props(signs, SignShape.SPRITE);
        assertEquals(4, crowns.size());
        assertEquals(1, crowns.stream().filter(prop -> prop.top() == TablePicture.CROWN_LIT.layer()).count());
        assertEquals(3, crowns.stream().filter(prop -> prop.top() == TablePicture.CROWN_UNLIT.layer()).count());
        for (var crown : crowns) {
            // Lying on the table like the other pictures, seen in perspective, its top away from the viewer
            // (ADR 0121).
            var facing = crown.model().transformDirection(new Vec3(0, 0, 1)).normalized();
            assertEquals(1, facing.y(), 1e-5, "a crown faces up");
            assertTrue(crown.model().transformDirection(new Vec3(0, 1, 0)).z() < 0, "its top away from the viewer");
            assertTrue(Math.abs(centre(crown).z() - SignArrangement.crownsAt(Side.NEAR).z()) < 0.2f
                    || Math.abs(centre(crown).z() - SignArrangement.crownsAt(Side.FAR).z()) < 0.2f, "by its crowns' place");
        }
    }

    @Test
    void theTurnRingIsAsThinAndBrightAsACardsBand() {
        var ring = props(arrange(SIGNS), SignShape.RING).getFirst();
        assertTrue(ring.a().glow() <= SignArrangement.RING_GLOW + 0.1f + 1e-6f, "no wider halo than a card's band (ADR 0121)");
        assertTrue((SignMesh.RING_OUTER - SignMesh.RING_INNER) * SignArrangement.COIN < 0.025f, "about the band's 0.019");
    }

    @Test
    void aRowsCountIsCentredOnItsScoreTileAndItsEmblemLiesAcrossTheBoard() {
        var signs = SignArrangement.of(SIGNS, 0, PALETTE, Optional.of(DigitSheetTest.sheet()), true);
        for (var tile : props(signs, SignShape.TILE)) {
            var middle = centre(tile);
            var digits = signs.digits().stream()
                    .filter(quad -> Math.abs(quad.model().transformPoint(Vec3.ZERO).x() - middle.x()) < SignArrangement.TILE)
                    .filter(quad -> Math.abs(quad.model().transformPoint(Vec3.ZERO).z() - middle.z()) < SignArrangement.TILE)
                    .toList();
            boolean score = tile.top() == TablePicture.SCORE_NEAR.layer() || tile.top() == TablePicture.SCORE_FAR.layer();
            assertEquals(score, middle.x() > 0, "the score at the right, the emblem at the left");
            if (!score) {
                assertTrue(digits.isEmpty(), "no count on an emblem");
                continue;
            }
            assertFalse(digits.isEmpty(), "the count on its tile");
            float left = Float.MAX_VALUE;
            float right = -Float.MAX_VALUE;
            float near = -Float.MAX_VALUE;
            float far = Float.MAX_VALUE;
            for (var quad : digits) {
                var low = quad.model().transformPoint(Vec3.ZERO);
                var high = quad.model().transformPoint(new Vec3(1, 1, 0));
                left = Math.min(left, Math.min(low.x(), high.x()));
                right = Math.max(right, Math.max(low.x(), high.x()));
                near = Math.max(near, Math.max(low.z(), high.z()));
                far = Math.min(far, Math.min(low.z(), high.z()));
            }
            assertEquals(middle.x(), (left + right) / 2, 1e-4, "centred across");
            assertEquals(middle.z(), (near + far) / 2, 1e-4, "centred along");
        }
    }

    @Test
    void anEmblemTileLiesOnTheLeftRailClearOfTheLeaders() {
        var signs = SignArrangement.of(SIGNS, 0, PALETTE, Optional.of(DigitSheetTest.sheet()), true);
        var emblems = props(signs, SignShape.TILE).stream().filter(tile -> centre(tile).x() < 0).toList();
        assertEquals(4, emblems.size());
        // The octagon's flat sides face the leaders: its half-width across is the radius times cos 22.5°.
        float reach = SignArrangement.TILE * (float) Math.cos(Math.PI / 8);
        for (boolean players : new boolean[]{true, false}) {
            var leader = BoardLayout.leader(players);
            float edge = leader.position().x() + CardMesh.WIDTH / 2 * leader.scale();
            assertTrue(BoardLayout.ROW_EMBLEM_X - reach > edge + 0.05f, "clear of the leader: " + edge);
        }
    }

    @Test
    void withoutPicturesNoSignWearsOne() {
        for (var prop : arrange(SIGNS).props()) {
            assertEquals(TablePicture.NONE, prop.top(), prop.shape().name());
            assertEquals(TablePicture.NONE, prop.bottom(), prop.shape().name());
            assertTrue(prop.shape() != SignShape.SPRITE);
        }
    }

    @Test
    void theCoinShowsTheSideToActUpAndTurnsOverAsATurnBegins() {
        var up = new Vec3(0, 1, 0);
        var mine = props(arrange(SIGNS), SignShape.COIN).getFirst();
        assertTrue(mine.model().transformDirection(up).y() > 0, "the near face up on the near side's turn");
        assertEquals(PALETTE.near(), mine.a().colour());
        assertEquals(PALETTE.far(), mine.b().colour());
        assertEquals(1, props(arrange(SIGNS), SignShape.RING).size(), "the glow ring on the near side's turn");
        var theirs = new TableSigns(SIGNS.near(), SIGNS.far(), Optional.of(Side.FAR), 1, Map.of(), Map.of());
        var coin = props(arrange(theirs), SignShape.COIN).getFirst();
        assertTrue(coin.model().transformDirection(up).y() < 0, "the far face up");
        assertTrue(props(arrange(theirs), SignShape.RING).isEmpty());
        var turning = new TableSigns(SIGNS.near(), SIGNS.far(), Optional.of(Side.FAR), 0.5, Map.of(), Map.of());
        var half = props(arrange(turning), SignShape.COIN).getFirst();
        assertEquals(0, half.model().transformDirection(up).y(), 1e-5, "edge on, half way over");
        assertTrue(centre(half).y() > centre(coin).y() + SignArrangement.COIN_TOSS * 0.9f, "tossed up");
        var none = props(arrange(TableSigns.EMPTY), SignShape.COIN).getFirst();
        assertEquals(PALETTE.neutral(), none.a().colour(), "no side before the toss");
        assertEquals(PALETTE.neutral(), none.b().colour());
    }

    @Test
    void eachRowHasATileAtItsEndAndEachPileADiamondOnTop() {
        var signs = arrange(SIGNS);
        var tiles = props(signs, SignShape.TILE);
        assertEquals(4, tiles.size());
        for (var lane : List.of(Lane.PLAYER_MELEE, Lane.OPPONENT_RANGED)) {
            assertTrue(tiles.stream().anyMatch(tile -> centre(tile).near(BoardLayout.rowTotal(lane), 1e-5f)), lane.toString());
        }
        var pictured = props(SignArrangement.of(SIGNS, 0, PALETTE, Optional.empty(), true), SignShape.TILE);
        assertEquals(8, pictured.size(), "with the pictures, an emblem tile at each row's other end");
        for (var lane : List.of(Lane.PLAYER_RANGED, Lane.OPPONENT_MELEE)) {
            assertTrue(pictured.stream().anyMatch(tile -> centre(tile).near(BoardLayout.rowEmblem(lane), 1e-5f)),
                    lane.toString());
        }
        var diamonds = props(signs, SignShape.DIAMOND);
        assertEquals(Pile.values().length, diamonds.size());
        var deck = BoardLayout.pileTop(Pile.PLAYER_DECK, 12).position();
        assertTrue(diamonds.stream().anyMatch(diamond -> centre(diamond).near(deck, 1e-5f)), "on the deck's top");
    }

    @Test
    void everyCountIsWrittenFlatOnItsSignUprightToTheViewer() {
        var signs = arrange(SIGNS);
        // Totals 20 and 13, rows 4, 9, 14 and 6, piles 12, 5, 10 and 0: 4 + 5 + 6 digits.
        assertEquals(15, signs.digits().size());
        var quad = signs.digits().getFirst();
        var up = quad.model().transformDirection(new Vec3(0, 1, 0));
        assertTrue(up.z() < 0 && Math.abs(up.y()) < 1e-6, "the digit's up runs away from the viewer, on the table");
        var normal = quad.model().transformDirection(new Vec3(0, 0, 1));
        assertTrue(normal.y() > 0, "facing up");
        assertTrue(SignArrangement.of(SIGNS, 0, PALETTE, Optional.empty()).digits().isEmpty(),
                "no digits without a sheet");
    }

    @Test
    void aNumbersDigitsSitSideBySideCentredOnTheirPlace() {
        var out = new ArrayList<DigitQuad>();
        var sheet = DigitSheetTest.sheet();
        SignArrangement.number(out, sheet, 19, new Vec3(1, 0.5f, 2), 0.2f, Paint.of(Vec3.ZERO));
        assertEquals(2, out.size());
        var left = out.getFirst().model().transformPoint(Vec3.ZERO);
        var right = out.getLast().model().transformPoint(new Vec3(1, 0, 0));
        assertEquals(1, (left.x() + right.x()) / 2, 1e-5, "centred across");
        assertEquals(sheet.width(19) * 0.2f, right.x() - left.x(), 1e-5);
        assertEquals(2.1f, left.z(), 1e-5, "the bottom half a digit nearer the viewer");
        assertEquals(sheet.glyph(1).box(), out.getFirst().glyph());
        assertEquals(sheet.glyph(9).box(), out.getLast().glyph());
    }

    @Test
    void theCoinIsClickedOnItsFaceAndItsRimButNotOffIt() {
        var coin = SignArrangement.coinAt();
        assertTrue(SignArrangement.onCoin(coin), "its centre");
        assertTrue(SignArrangement.onCoin(coin.plus(new Vec3(SignArrangement.COIN * 1.2f, 0, 0))), "its rim");
        assertFalse(SignArrangement.onCoin(coin.plus(new Vec3(0, 0, SignArrangement.COIN * 2))), "beside it");
        assertFalse(SignArrangement.onCoin(new Vec3(0, 0, 0)), "the board's middle");
    }
}
