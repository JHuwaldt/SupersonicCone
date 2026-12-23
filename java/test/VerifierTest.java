import jahuwaldt.js.param.Parameter;

import javax.measure.quantity.Angle;
import javax.measure.quantity.Dimensionless;
import javax.measure.unit.NonSI;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests of the limits on typed values. */
class VerifierTest {

    private static Parameter<Dimensionless> number(double value) {
        return Parameter.valueOf(value, Dimensionless.UNIT);
    }

    private static Parameter<Angle> degrees(double value) {
        return Parameter.valueOf(value, NonSI.DEGREE_ANGLE);
    }

    @Test
    void gammaMustExceedOne() {
        RangeVerifier v = new GammaVerifier();
        assertNull(v.problem(number(1.4)));
        assertEquals("gammaRangeMsg", v.problem(number(1)));
        assertTrue(v.corrected(number(1)).isNaN());
    }

    @Test
    void machMustBeSupersonic() {
        RangeVerifier v = new MachMethod("thetaC", "thetaS", "gamma");
        assertNull(v.problem(number(1.001)));
        assertEquals("machRangeMsg", v.problem(number(1)));
        assertEquals("machRangeMsg", v.problem(number(-2)));
    }

    @Test
    void shockAngle() {
        RangeVerifier v = new ThetaSMethod("Mach", "thetaC", "gamma");
        assertNull(v.problem(degrees(45)));
        assertNull(v.problem(degrees(90)));
        assertNull(v.problem(Parameter.valueOf(Math.PI / 2, Angle.UNIT)));
        assertEquals("thetaSMaxMsg", v.problem(degrees(91)));
        assertEquals(90, v.corrected(degrees(91)).doubleValue((javax.measure.unit.Unit) Angle.UNIT) * 180 / Math.PI, 1e-9);
        assertEquals("thetaSMinMsg", v.problem(degrees(0)));
        assertEquals("thetaSMinMsg", v.problem(degrees(-5)));
        assertTrue(v.corrected(degrees(-5)).isNaN());
    }

    @Test
    void coneAngle() {
        RangeVerifier v = new ThetaCMethod("Mach", "thetaS", "gamma");
        assertNull(v.problem(degrees(0)));
        assertNull(v.problem(degrees(89)));
        assertEquals("thetaCMinMsg", v.problem(degrees(-1)));
        assertEquals(0, v.corrected(degrees(-1)).getValue(), 0);
        assertEquals("thetaCMaxMsg", v.problem(degrees(90)));
        assertTrue(v.corrected(degrees(95)).isNaN());
    }
}
