import jahuwaldt.aero.ConicalShock;

import static java.lang.Math.*;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests of the geometry of the diagram. */
class ConeDrawingTest {

    private static final double TIP_X = ConeDrawing.TIP_X, TIP_Y = ConeDrawing.TIP_Y;

    private static ConeDrawing degrees(double thetaC, double thetaS) {
        return new ConeDrawing(toRadians(thetaC), toRadians(thetaS));
    }

    /** The angle of a line from the cone tip. */
    private static double angle(ConeDrawing.Line line) {
        return atan2(line.y1 - line.y2, line.x2 - line.x1);
    }

    private static List<ConeDrawing.Line> linesFromTip(ConeDrawing d) {
        List<ConeDrawing.Line> lines = new ArrayList<>();
        for (ConeDrawing.Line line : d.lines())
            if (line.x1 == TIP_X && line.y1 == TIP_Y)
                lines.add(line);
        return lines;
    }

    @Test
    void anglesAreTrueToScale() {
        double[][] cases = { { 5, 12 }, { 20, 37.8 }, { 55, 62 }, { 10, 90 }, { 1, 4 }, { 75, 80 } };
        for (double[] c : cases) {
            ConeDrawing d = degrees(c[0], c[1]);
            assertFalse(d.isExample());
            List<ConeDrawing.Line> lines = linesFromTip(d);
            assertEquals(2, lines.size());
            assertEquals(c[0], toDegrees(angle(lines.get(0))), 1e-9);
            assertEquals(c[1], toDegrees(angle(lines.get(1))), 1e-9);
        }
    }

    @Test
    void arcsEndOnTheirLines() {
        ConeDrawing d = degrees(20, 37.8);
        assertEquals(toRadians(37.8), d.arcs().get(0).angle, 1e-12);
        assertEquals(toRadians(20), d.arcs().get(1).angle, 1e-12);
        for (ConeDrawing.Arc arc : d.arcs())
            assertTrue(arc.strokeAngle > 0 && arc.strokeAngle < arc.angle);
    }

    @Test
    void exampleUntilBothAnglesAreKnownAndPossible() {
        double[][] cases = { { Double.NaN, Double.NaN }, { 20, Double.NaN }, { Double.NaN, 40 },
            { 40, 20 }, { -1, 20 }, { 90, 90 }, { 10, 95 } };
        for (double[] c : cases) {
            ConeDrawing d = degrees(c[0], c[1]);
            assertTrue(d.isExample(), c[0] + ", " + c[1]);
            assertEquals(ConeDrawing.EXAMPLE_THETA_C, d.thetaC());
            assertEquals(ConeDrawing.EXAMPLE_THETA_S, d.thetaS());
        }
    }

    @Test
    void exampleHasEveryLabel() {
        ConeDrawing d = degrees(Double.NaN, Double.NaN);
        for (ConeDrawing.Text text : ConeDrawing.Text.values())
            assertNotNull(d.label(text), text.toString());
    }

    @Test
    void zeroConeAngleIsJustAShock() {
        ConeDrawing d = degrees(0, 19.47);
        assertFalse(d.isExample());
        assertEquals(0, d.cone().length);
        assertTrue(d.hatching().isEmpty());
        assertEquals(1, d.arcs().size());
        assertEquals(1, linesFromTip(d).size());
        assertNull(d.label(ConeDrawing.Text.THETA_C));
        assertNull(d.label(ConeDrawing.Text.HALF_CONE));
        assertNotNull(d.label(ConeDrawing.Text.THETA_S));
    }

    @Test
    void normalShockIsVertical() {
        ConeDrawing d = degrees(10, 90);
        ConeDrawing.Line shock = linesFromTip(d).get(1);
        assertEquals(TIP_X, shock.x2, 1e-9);
        assertNotNull(d.label(ConeDrawing.Text.THETA_S));
        assertNotNull(d.label(ConeDrawing.Text.SHOCK_WAVE));
    }

    /** Checks that everything stays in the drawing and that no label is on top of anything. */
    private static void check(ConeDrawing d, String name) {
        for (ConeDrawing.Line line : d.lines())
            for (double[] p : new double[][] { { line.x1, line.y1 }, { line.x2, line.y2 } })
                assertInside(p, name);
        for (ConeDrawing.Line line : d.hatching())
            for (double[] p : new double[][] { { line.x1, line.y1 }, { line.x2, line.y2 } })
                assertInside(p, name);
        for (double[][] head : d.arrowheads())
            for (double[] p : head)
                assertInside(p, name);
        List<ConeDrawing.Label> labels = d.labels();
        for (int i = 0; i < labels.size(); ++i) {
            ConeDrawing.Label label = labels.get(i);
            for (double[] p : label.corners(0))
                assertInside(p, name);
            //  The arrow of Mc is added after the labels placed before it, so check them all.
            for (double[] segment : d.obstacles())
                assertFalse(ConeDrawing.touches(label.corners(0), segment),
                        name + ": " + label.text + " is on a line");
            for (int j = i + 1; j < labels.size(); ++j)
                assertFalse(ConeDrawing.overlap(label.corners(0), labels.get(j).corners(0)),
                        name + ": " + label.text + " is on " + labels.get(j).text);
        }
        if (d.thetaS() > toRadians(1))
            assertNotNull(d.label(ConeDrawing.Text.THETA_S), name + ": no shock angle label");
        if (d.thetaC() > toRadians(1))
            assertNotNull(d.label(ConeDrawing.Text.THETA_C), name + ": no cone angle label");
    }

    private static void assertInside(double[] p, String name) {
        assertTrue(p[0] > -1e-9 && p[0] < ConeDrawing.WIDTH + 1e-9
                && p[1] > -1e-9 && p[1] < ConeDrawing.HEIGHT + 1e-9, name + ": outside " + p[0] + ", " + p[1]);
    }

    @Test
    void labelsNeverOverlapForRealFlows() throws Exception {
        double[] machs = { 1.05, 1.1, 1.2, 1.35, 1.5, 1.75, 2, 2.5, 3, 4, 5, 6, 8, 10, 15, 20, 30, 50 };
        int count = 0;
        for (double gamma : new double[] { 1.1, 1.4, 1.67 }) {
            ConicalShock shock = new ConicalShock(gamma);
            for (double mach : machs) {
                double max = shock.maxConeAngle(mach);
                for (int i = 0; i <= 40; ++i) {
                    double thetaC = max * min(i / 40.0, 0.999);
                    double thetaS = shock.shockAngle(mach, thetaC, false);
                    check(new ConeDrawing(thetaC, thetaS),
                            "gamma " + gamma + " M " + mach + " cone " + toDegrees(thetaC));
                    ++count;
                }
            }
        }
        assertTrue(count > 2000);
    }

    @Test
    void labelsNeverOverlapForAnyAngles() {
        //  Every pair of angles with the shock at least 2 degrees off the cone.
        for (double thetaC = 0; thetaC <= 86; thetaC += 1)
            for (double thetaS = thetaC + 2; thetaS <= 90; thetaS += 1)
                check(degrees(thetaC, thetaS), "cone " + thetaC + " shock " + thetaS);
        check(degrees(Double.NaN, Double.NaN), "example");
    }
}
