import jahuwaldt.js.ParamTools.AutoParam;
import jahuwaldt.js.ParamTools.ParamDatabase;

import static java.lang.Math.*;
import java.util.ResourceBundle;
import javax.measure.unit.SI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Tests of the linked parameters, driven the way the input fields drive them. */
class ConeNetworkTest {

    private final ParamDatabase db = new ParamDatabase();

    @BeforeEach
    void build() throws Exception {
        ConeParams.build(db, ResourceBundle.getBundle("appStrings"), null);
    }

    private AutoParam<?> param(String label) {
        return (AutoParam<?>) db.get(label);
    }

    private double value(String label) {
        return param(label).getValue();
    }

    /** What AutoParamInput does when the user types a value. */
    private void type(String label, double value) {
        AutoParam<?> p = param(label);
        p.setValue(value);
        p.makeManuallyInput();
        p.updateChildren();
    }

    private void assertAllResultsDefined() {
        for (String label : ConeParams.OUTPUTS)
            assertTrue(param(label).isDefined(), label + " should be defined");
    }

    @Test
    void startsWithOnlyGamma() {
        assertEquals(1.4, value("gamma"));
        for (String label : ConeParams.INPUTS)
            assertEquals(label.equals("gamma"), param(label).isDefined(), label);
        for (String label : ConeParams.OUTPUTS)
            assertFalse(param(label).isDefined(), label);
    }

    @Test
    void anyTwoOfTheThreeGiveTheThird() {
        type("Mach", 2);
        assertFalse(param("thetaS").isDefined());
        type("thetaC", 20);
        double thetaS = value("thetaS");
        assertEquals(37.7959386, thetaS, 1e-4);
        assertAllResultsDefined();
        double pressure = value("Pc/P0");

        ConeParams.clearAll(db);
        type("thetaC", 20);
        type("thetaS", thetaS);
        assertEquals(2, value("Mach"), 1e-6);
        assertEquals(pressure, value("Pc/P0"), 1e-6);

        ConeParams.clearAll(db);
        type("Mach", 2);
        type("thetaS", thetaS);
        assertEquals(20, value("thetaC"), 1e-6);
        assertEquals(pressure, value("Pc/P0"), 1e-6);
    }

    @Test
    void resultsAreConsistent() {
        type("Mach", 3);
        type("thetaC", 15);
        double mc = value("Mc"), gm = 0.2;
        assertEquals(1 + gm * mc * mc, value("TT/T"), 1e-9);
        assertEquals(pow(value("TT/T"), 3.5), value("PT/P"), 1e-9);
        assertEquals(pow(value("TT/T"), 2.5), value("rhoT/rho"), 1e-9);
        assertEquals(value("Pc/P0") / value("Tc/T0"), value("rhoc/rho0"), 1e-9);
        assertEquals((1 + gm * 9) / (1 + gm * mc * mc), value("Tc/T0"), 1e-9);
    }

    @Test
    void anglesMayBeInRadians() {
        param("thetaC").changeUnits(cast(SI.RADIAN));
        type("Mach", 2);
        type("thetaC", toRadians(20));
        assertEquals(37.7959386, value("thetaS"), 1e-4);
    }

    @SuppressWarnings("unchecked")
    private static <T> T cast(Object o) {
        return (T) o;
    }

    @Test
    void changingGammaRecalculates() {
        type("Mach", 2);
        type("thetaC", 20);
        double before = value("thetaS");
        type("gamma", 1.67);
        assertNotEquals(before, value("thetaS"), 0.01);
        assertAllResultsDefined();
    }

    @Test
    void clearAllKeepsTheGammaOfAir() {
        type("gamma", 1.3);
        type("Mach", 2);
        type("thetaC", 20);
        ConeParams.clearAll(db);
        assertEquals(1.4, value("gamma"));
        assertFalse(param("Mach").isDefined());
        assertFalse(param("thetaS").isDefined());
        type("Mach", 2);
        type("thetaC", 20);
        assertEquals(37.7959386, value("thetaS"), 1e-4);
    }

    @Test
    void aDetachedShockIsReported() {
        type("Mach", 2);
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> type("thetaC", 60));
        assertEquals("thetaS", e.getMessage());
        assertTrue(e.getCause().getMessage().contains("detached"), e.getCause().getMessage());
    }
}
