import jahuwaldt.aero.ConicalShock;
import jahuwaldt.tools.math.RootException;

import static java.lang.Math.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import static org.junit.jupiter.api.Assertions.*;

/** Tests of the Taylor-Maccoll conical shock solver. */
class ConicalShockTest {

    /** The largest cone half-angle (radians) found by brute force over the shock angle. */
    private static double bruteMaxCone(double gamma, double mach) {
        ConicalShock cs = new ConicalShock(gamma);
        double best = 0;
        for (double ts = asin(1 / mach) + 0.002; ts < PI / 2 - 0.001; ts += 0.005)
            best = max(best, cs.coneAngle(mach, ts));
        return best;
    }

    /** Every cone that keeps its shock attached must solve, and solve back again. */
    @ParameterizedTest
    @CsvSource({
        "1.4,1.05", "1.4,1.2", "1.4,1.5", "1.4,2", "1.4,3", "1.4,5", "1.4,7", "1.4,8",
        "1.4,10", "1.4,15", "1.4,20", "1.4,50",
        "1.1,2", "1.1,10", "1.2,5", "1.2,10", "1.67,1.2", "1.67,5", "1.67,10"
    })
    void attachedShocksSolve(double gamma, double mach) throws RootException {
        double max = bruteMaxCone(gamma, mach);
        for (double fraction : new double[]{0.05, 0.3, 0.6, 0.9, 0.99, 0.999}) {
            double thetaC = fraction * max;
            double thetaS = new ConicalShock(gamma).shockAngle(mach, thetaC, ConicalShock.WEAK);
            assertEquals(thetaC, new ConicalShock(gamma).coneAngle(mach, thetaS), 1e-8,
                    "cone angle at " + fraction + " of maximum");
            assertTrue(thetaS > asin(1 / mach), "shock is steeper than the Mach wave");
        }
    }

    @ParameterizedTest
    @CsvSource({"2,20", "5,30", "10,40", "1.2,10"})
    void freeStreamMachSolvesBack(double mach, double coneDeg) throws RootException {
        ConicalShock cs = new ConicalShock();
        double thetaS = cs.shockAngle(mach, toRadians(coneDeg), ConicalShock.WEAK);
        assertEquals(mach, new ConicalShock().freeStreamMach(toRadians(coneDeg), thetaS), 1e-6);
    }

    @ParameterizedTest
    @CsvSource({"2,45", "1.05,30", "10,60", "50,70"})
    void tooBluntAConeSaysTheShockIsDetached(double mach, double coneDeg) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> new ConicalShock().shockAngle(mach, toRadians(coneDeg), ConicalShock.WEAK));
        assertTrue(e.getMessage().contains("detached"), e.getMessage());
    }

    /** A zero-angle cone leaves the flow undisturbed, whatever was calculated before. */
    @Test
    void zeroConeAngleLeavesTheFlowUndisturbed() throws RootException {
        ConicalShock cs = new ConicalShock();
        cs.coneP_P0(2, toRadians(45));      //  Leaves a total pressure loss behind.
        double ts = toRadians(30);
        double mach = cs.freeStreamMach(0, ts);
        assertEquals(2, mach, 1e-9);
        assertEquals(1, cs.coneP_P0(mach, ts), 1e-9);
        assertEquals(1, cs.coneRho_Rho0(mach, ts), 1e-9);
        assertEquals(1, cs.coneT_T0(mach, ts), 1e-9);
        assertEquals(mach, cs.coneMach(mach, ts), 1e-9);
    }

    /** A 90 degree shock on a zero-angle cone is a normal shock (NACA 1135 values). */
    @Test
    void normalShock() {
        ConicalShock cs = new ConicalShock();
        double ts = PI / 2;
        assertEquals(0, cs.coneAngle(2, ts), 1e-12);
        assertEquals(4.5, cs.coneP_P0(2, ts), 1e-9);
        assertEquals(0.5773502691896258, cs.coneMach(2, ts), 1e-9);
    }
}
