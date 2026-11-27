package com.voxivoid.recipelab;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The film stocks' curves and colours (IspProfiles.Film). What they look like is a matter for the camera; this pins
 * down what must hold whatever the numbers are tuned to: the curve meets its own description, the colour leaves grey
 * and white alone, and every stock is a choice of its own on the chips and in a file.
 */
class IspFilmTest {
    private static final double EPS = 1e-9;

    private static IspProfiles.Look look(int i) { return new IspProfiles.Look(IspProfiles.FILM + i, IspProfiles.FILM_COLOR + i); }

    @Test void everyStockHasItsOwnCodeAndLabelAndPairsWithItsOwnColour() {
        Set<String> codes = new HashSet<String>(), labels = new HashSet<String>();
        for (int i = 0; i < IspProfiles.FILMS.length; i++) {
            IspProfiles.Film f = IspProfiles.FILMS[i];
            assertTrue(codes.add(f.code), f.code);
            assertTrue(labels.add(f.label), f.label);
            assertTrue(f.code.matches("[a-z0-9-]+"), "a file spells it in lower case: " + f.code);
            assertEquals(f.code, IspProfiles.CURVE_CODES[IspProfiles.FILM + i]);
            assertEquals(f.code, IspProfiles.GAMUT_CODES[IspProfiles.FILM_COLOR + i]);
            assertEquals(f.label, IspProfiles.curveLabel(IspProfiles.FILM + i));
            assertEquals(f.label, IspProfiles.gamutLabel(IspProfiles.FILM_COLOR + i));
            assertEquals(IspProfiles.FILM_COLOR + i, IspProfiles.defaultGamut(IspProfiles.FILM + i), "GAMMA sets the stock's own colour");
            assertNull(look(i).problem(), f.code);
        }
        assertEquals(IspProfiles.CURVES - IspProfiles.FILM, IspProfiles.GAMUTS - IspProfiles.FILM_COLOR, "one colour per curve");
        for (int c = 0; c < IspProfiles.FILM; c++) assertFalse(codes.contains(IspProfiles.CURVE_CODES[c]), "a stock reuses " + IspProfiles.CURVE_CODES[c]);
    }

    @Test void theCurvePutsGreyWhereItSaysWithTheContrastItSays() {
        for (IspProfiles.Film f : IspProfiles.FILMS) {
            assertEquals(f.grey, IspProfiles.filmCode(f, 0.18), EPS, f.code);
            double h = 1e-4, a = IspProfiles.filmCode(f, 0.18 * Math.pow(2, -h)), b = IspProfiles.filmCode(f, 0.18 * Math.pow(2, h));
            double printStops = Math.log(IspProfiles.displayLight(b) / IspProfiles.displayLight(a)) / Math.log(2) / (2 * h);
            assertEquals(f.contrast, printStops, 1e-4, f.code + ": print stops per scene stop at grey");
            assertTrue(f.black < f.grey && f.grey < f.white, f.code);
            assertTrue(f.black >= 0 && f.white <= 1023, f.code + ": the table holds 10 bits");
        }
    }

    @Test void theCurveRisesAllTheWayAndNeverPassesItsEnds() {
        for (IspProfiles.Film f : IspProfiles.FILMS) {
            double was = -1;
            for (double stops = -12; stops <= 8; stops += 0.05) {
                double c = IspProfiles.filmCode(f, 0.18 * Math.pow(2, stops));
                assertTrue(c > was, f.code + " at " + stops + " stops");
                assertTrue(c > f.black && c < f.white, f.code + " at " + stops + " stops");
                was = c;
            }
            assertEquals(f.black, IspProfiles.filmCode(f, 0), EPS, "no light is the film's black");
        }
    }

    @Test void theTableKeepsShadowAndHighlightDetail() {
        // the reason for a shoulder: the camera's Still curve clips 3.9 stops over grey, a film curve still separates there
        for (int i = 0; i < IspProfiles.FILMS.length; i++) {
            int[] g = IspProfiles.gamma(look(i));
            String code = IspProfiles.FILMS[i].code;
            for (int k = 1; k < 96; k++) assertTrue(g[k] >= g[k - 1], code + " knot " + k);
            assertTrue(g[95] - g[88] > 0, code + ": highlights still rise past +3.9 stops (" + g[88] + " → " + g[95] + ")");
            assertTrue(g[0] < 80, code + ": shadows go dark (" + g[0] + ")");
        }
        int[] still = IspProfiles.gamma(new IspProfiles.Look(IspProfiles.STILL, IspProfiles.CAMERA));
        assertEquals(still[88], still[95], "Still itself has clipped by then");
    }

    @Test void filmColourLeavesWhiteAndGreyAlone() {
        for (int i = 0; i < IspProfiles.FILMS.length; i++) {
            double[][] m = IspProfiles.gamut(IspProfiles.FILM_COLOR + i);
            for (int r = 0; r < 3; r++) assertEquals(1, m[r][0] + m[r][1] + m[r][2], 1e-9, IspProfiles.FILMS[i].code + " row " + r);
            int[] q = IspProfiles.matrixQ14(look(i));
            for (int r = 0; r < 3; r++) assertEquals(16384, q[r * 3] + q[r * 3 + 1] + q[r * 3 + 2], IspProfiles.FILMS[i].code);
            for (int v : q) assertTrue(Math.abs(v) < 2 * 16384, "the helper's Q10 product stays in 16 bits: " + v);
        }
    }

    @Test void aNeutralFilmColourIsTheCamerasColour() {
        IspProfiles.Film plain = new IspProfiles.Film("x", "x", 0, 429, 1000, 1.5, new double[3], new double[] { 1, 1, 1 });
        double[][] m = IspProfiles.filmMatrix(plain);
        for (int i = 0; i < 3; i++) for (int j = 0; j < 3; j++) assertEquals(i == j ? 1 : 0, m[i][j], EPS);
    }

    @Test void hueAndSaturationMoveOnlyTheirOwnPrimary() {
        double[] none = new double[3], one = { 1, 1, 1 };
        // red turned towards yellow: pure red gains green; green and blue stay where they were
        IspProfiles.Film warm = new IspProfiles.Film("x", "x", 0, 429, 1000, 1.5, new double[] { 10, 0, 0 }, one);
        double[][] m = IspProfiles.filmMatrix(warm);
        assertTrue(m[1][0] > 0.01, "red picks up green: " + m[1][0]);
        assertTrue(m[2][0] < 0, "and loses blue: " + m[2][0]);
        // green less saturated: pure green moves towards grey
        IspProfiles.Film muted = new IspProfiles.Film("x", "x", 0, 429, 1000, 1.5, none, new double[] { 1, 0.5, 1 });
        double[][] g = IspProfiles.filmMatrix(muted);
        double[] green = { g[0][1], g[1][1], g[2][1] };
        assertTrue(green[1] - Math.max(green[0], green[2]) < 1 - 1e-3, "green is less pure than it was");
        assertTrue(green[0] > 0 && green[2] > 0);
    }

    @Test void aBlackAndWhiteStockIsItsMixInEveryChannel() {
        for (IspProfiles.Film f : IspProfiles.FILMS) {
            if (f.mono == null) continue;
            assertEquals(1, f.mono[0] + f.mono[1] + f.mono[2], 1e-9, f.code + ": white stays white");
            double[][] m = IspProfiles.filmMatrix(f);
            for (int r = 0; r < 3; r++) assertArrayEquals(f.mono, m[r], EPS, f.code);
        }
    }

    @Test void filmLooksSurviveTheFileAndTheProfileBin() {
        for (int i = 0; i < IspProfiles.FILMS.length; i++) {
            IspProfiles.Look l = new IspProfiles.Look(IspProfiles.FILM + i, IspProfiles.FILM_COLOR + i, 2, -1, IspProfiles.WIDE, 95, 1, -4, 1, 2);
            assertEquals(l, Params.lookFrom(Params.lookText(l)), IspProfiles.FILMS[i].code);
            assertEquals(IspProfiles.FILE_SIZE, IspProfiles.encode(l).length);
        }
    }
}
