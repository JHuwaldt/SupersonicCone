/*
*   ConicalShock -- Class that comptues the properties of a semi-infinite cone in supersonic flow.
*   
*   Copyright (C) 2004-2024, by Joseph A. Huwaldt.
*   All rights reserved.
*   
*   This library is free software; you can redistribute it and/or
*   modify it under the terms of the GNU Lesser General Public
*   License as published by the Free Software Foundation; either
*   version 3 of the License, or (at your option) any later version.
*   
*   This library is distributed in the hope that it will be useful,
*   but WITHOUT ANY WARRANTY; without even the implied warranty of
*   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
*   Lesser General Public License for more details.
*
*   You should have received a copy of the GNU Lesser General Public License
*   along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package jahuwaldt.aero;

import jahuwaldt.tools.math.*;
import static java.lang.Math.*;

/**
 * A class that computes the properties of a semi-infinite cone in supersonic flow. Uses
 * the technique of numerically integrating the Taylor-Maccoll equation for supersonic
 * flow past a semi-infinite cone as described in: Anderson, J., "Modern Compressible Flow
 * With Historical Perspective", McGraw-Hill Publishing Co., 1990, pg. 301.
 *
 * <p> Written by: Joseph A. Huwaldt  </p>
 *
 * @author Joseph A. Huwaldt Date: October 24, 2004
 * @version December 23, 2026
 */
public class ConicalShock {

    /**
     * Constant indicating that a strong shock solution should be returned from
     * shockAngle().
     */
    public static final boolean STRONG = true;

    /**
     * Constant indicating that a weak shock solution should be returned from
     * shockAngle();
     */
    public static final boolean WEAK = false;

    /**
     * Error Messages.
     */
    private static final String MACH_SUBSONIC_ERR = "Mach number must be supersonic.";
    private static final String THETA_TOLARGE_ERR
            = "The cone half-angle is too large for that shock angle: there is no solution up to Mach ";

    //  The step size (in radians) used in the ODE integrator.
    private static final double STEP_SIZE = 1e-6;

    //  Conversion from degrees to radians.
    private static final double DEG2RAD = PI / 180.;

    //  PI/2.
    private static final double HALF_PI = PI * 0.5;

    //  One degree in radians.
    private static final double RAD_1DEG = PI / 180.;

    //  Tolerance on solvers.
    private static final double TOL = 1e-9;

    //  Relative tolerance used by the ODE integrator.
    private static final double INTEGRATOR_TOL = 1e-13;

    //  Tolerance on the shock angle (radians) found by shockAngle(). This must be tight because
    //  the cone angle changes very rapidly with shock angle when the shock is close to the Mach wave
    //  (small cone angles).
    private static final double SHOCK_ANGLE_TOL = 1e-13;

    //  Tolerance on the critical shock angle (radians). The cone angle is flat there, so
    //  this gives the largest cone angle to far better than the integrator's accuracy.
    private static final double CRIT_ANGLE_TOL = 1e-7;

    /**
     * The maximum Mach number used in freeStreamMach().
     */
    private static final double MAX_MACH = 100.;

    //  Interface for communicating with ODE Integrator.
    private final IntegratorInterface rkInt = new IntegratorInterface();

    //  The ODE integrator we are using.
    private final RungeKutta45 rk = new RungeKutta45();

    //  Used by shockAngle() root solver.
    private final ThetaSEvaluator thetaSfn = new ThetaSEvaluator(this);

    //  Used by freeStreamMach() root solver.
    private final MachEvaluator machfn = new MachEvaluator(this);

    //  Specific heat ratio for the gas we are analyzing.
    private double gam = 1.4;

    //  Store input state to determine if re-calculations are needed.
    private double oldM1, oldThetaS;

    //  Cone angle corresponding to oldM1 and oldThetaS.
    private double oldThetaC;

    //  The Mach number on the surface of the cone corresponding to oldM1 & oldThetaS.
    private double Mc = 1;

    //  The ratio of the total pressure downstream of the oblique shock to the total pressure
    //  upstream of the oblique shock.
    private double PTc_PT0 = 1;

    //  Storage for initial conditions for the integrator.
    private final double[] y0 = new double[2];

    /**
     * Construct a conical shock solver that assumes the gas properties for air (gamma =
     * 1.4).
     */
    public ConicalShock() {
    }

    /**
     * Construct a conical shock solver object using the specified specific heat ratio for
     * the gas that the shock is in (use 1.4 for air).
     */
    public ConicalShock(double gamma) {
        gam = gamma;
    }

    /**
     * Method that returns the specific heat ratio for the gas used in the calculation of
     * the conical shock properties.
     */
    public double getGamma() {
        return gam;
    }

    /**
     * Method used to set the specific heat ratio for the gas used in the calculation of
     * the conical shock properties. Use 1.4 for air.
     */
    public void setGamma(double gamma) {
        if (Math.abs(gam - gamma) > MathTools.EPS) {
            //	Value changed, so clear stored values to force re-calculation.
            oldM1 = Double.NaN;
        }

        gam = gamma;
    }

    /**
     * Method that computes the ratio of total and static temperature at the surface of
     * the cone given the free-stream Mach number and the conical shock angle.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 &lt; thetaS &lt;= PI/2).
	 * @return The ratio of total and static temperature TT/T at the surface of the cone.
     */
    public double coneTT_T(double M1, double thetaS) {

        //  Compute the cone angle (and everything else).
        coneAngle(M1, thetaS);

        return Isentropic.TT_T(Mc, gam);
    }

    /**
     * Method that computes the ratio of static temperature at the surface of the cone to
     * the static temperature upstream of the oblique shock forward of the cone given the
     * free-stream Mach number and the conical shock angle.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 &lt; thetaS &lt;= PI/2).
	 * @return The ratio of static temperature at the surface of the cone to the free-stream
     * static temperature (Tc/T0).
     */
    public double coneT_T0(double M1, double thetaS) {

        //  Compute the cone angle (and everything else).
        coneAngle(M1, thetaS);

        double TT0_T0 = Isentropic.TT_T(M1, gam);	//	Total temperature ratio upstream of shock.
        double TTc_Tc = Isentropic.TT_T(Mc, gam);	//	Total temperature ratio at the cone surface.

        return (TT0_T0 / TTc_Tc);			//	Total temperature (TT) is constant across shock and cancels.
    }

    /**
     * Method that computes the ratio of total and static pressure at the surface of the
     * cone given the free-stream Mach number and the conical shock angle.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 &lt; thetaS &lt;= PI/2).
	 * @return The ratio of total and static pressure PT/P at the surface of the cone.
     */
    public double conePT_P(double M1, double thetaS) {

        //  Compute the cone angle (and everything else).
        coneAngle(M1, thetaS);

        return Isentropic.PT_P(Mc, gam);
    }

    /**
     * Method that computes the ratio of static pressure at the surface of the cone to the
     * static pressure upstream of the oblique shock forward of the cone given the
     * free-stream Mach number and the conical shock angle.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 &lt; thetaS &lt;= PI/2).
	 * @return The ratio of static pressure at the surface of the cone to the free-stream
     * static pressure (Pc/P0).
     */
    public double coneP_P0(double M1, double thetaS) {

        //  Compute the cone angle (and everything else including PTc_PT0).
        coneAngle(M1, thetaS);

        double PT0_P0 = Isentropic.PT_P(M1, gam);	//	Total pressure ratio upstream of shock.
        double PTc_Pc = Isentropic.PT_P(Mc, gam);	//	Total pressure ratio at cone surface.

        return (PT0_P0 * PTc_PT0 / PTc_Pc);	//	Total pressure (PT) is NOT constant across shock, but calculated by coneAngle().
    }

    /**
     * Method that computes the ratio of total and static density at the surface of the
     * cone given the free-stream Mach number and the conical shock angle.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 &lt; thetaS &lt;= PI/2).
	 * @return The ratio of total and static density rhoT/rhoc at the surface of the cone.
     */
    public double coneRhoT_Rho(double M1, double thetaS) {

        //  Compute the cone angle (and everything else).
        coneAngle(M1, thetaS);

        return Isentropic.rhoT_rho(Mc, gam);	//	rhoT is constant across shock, so this works.
    }

    /**
     * Method that computes the ratio of static density at the surface of the cone to the
     * static density upstream of the oblique shock forward of the cone given the
     * free-stream Mach number and the conical shock angle.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 <&lt; thetaS &lt;= PI/2).
	 * @return The ratio of static density at the surface of the cone to the free-stream
     * static density (rhoc/rho0).
     */
    public double coneRho_Rho0(double M1, double thetaS) {

        //  Compute static pressure ratio on cone.
        double Pc_P0 = coneP_P0(M1, thetaS);

        //  Compute static temperature ratio on cone.
        double Tc_T0 = coneT_T0(M1, thetaS);

        //	Static density ratio is static pressure ratio divided by static temperature ratio.
        double rhoc_rho0 = Pc_P0 / Tc_T0;

        return rhoc_rho0;
    }

    /**
     * Method that computes the Mach number at the surface of a cone in supersonic flow
     * given the Mach number upstream of the oblique shock and the shock angle.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 &lt; thetaS &lt;= PI/2).
	 * @return The Mach number on the surface of the cone.
     */
    public double coneMach(double M1, double thetaS) {

        //  Compute the cone angle (and everything else).
        coneAngle(M1, thetaS);

        return Mc;
    }

    /**
     * Method that computes the cone half-angle (thetaC) given the shock angle and the
     * Mach number upstream of the oblique shock.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaS The shock angle in radians (0 &lt; thetaS &lt;= PI/2).
	 * @return The cone half-angle (thetaC) in radians (the conical incline angle).
     */
    public double coneAngle(double M1, double thetaS) {

        //  If the same values have been passed in twice in a row, don't re-calculate. They
        //  must match exactly: the cone angle is very sensitive to the shock angle near the
        //  Mach wave, and shockAngle() refines the shock angle to 1e-13 radians.
        if (M1 == oldM1 && thetaS == oldThetaS)
            return oldThetaC;

        //  Check for illegal inputs.
        if (M1 < 1.0)
            throw new IllegalArgumentException(MACH_SUBSONIC_ERR);
        if (thetaS - TOL > HALF_PI)
            throw new IllegalArgumentException("Shock angle can not be greater than 90 degrees");

        double mu = ShockMethods.machAngle(M1);
        if (thetaS + TOL < mu)
            throw new IllegalArgumentException("Shock angle can not be less than Mach wave angle ("
                    + (float) toDegrees(mu) + " deg for M1 = " + (float) M1 + ").");

        //  Check for special cases.
        //  Normal Shock = Pi/2
        if (abs(thetaS - HALF_PI) < TOL) {
            oldM1 = M1;
            oldThetaS = thetaS;
            oldThetaC = 0;
            Mc = ShockMethods.ns_M2(M1, gam);
            PTc_PT0 = ShockMethods.ns_PT2PT1(M1, Mc, gam);
            return 0;
        }
        //  Mach wave
        if (abs(thetaS - mu) < TOL) {
            oldM1 = M1;
            oldThetaS = thetaS;
            oldThetaC = 0;
            Mc = M1;
            PTc_PT0 = 1;
            return 0;
        }

        //  Find conical "turning" angle from oblique shock relations.
        double delta = ShockMethods.os_theta(M1, thetaS, gam);

        //  Find the Mach number downstream of the oblique shock.
        double Mn1 = ShockMethods.os_Mn1(M1, thetaS);		//  Component of M1 normal to shock.
        double Mn2 = ShockMethods.ns_M2(Mn1, gam);			//  Cross normal-shock, get component of M2 normal to shock.
        double M2 = ShockMethods.os_M2(Mn2, thetaS, delta); //  Total Mach number after shock.
        PTc_PT0 = ShockMethods.ns_PT2PT1(Mn1, Mn2, gam);		//  Total pressure ratio across normal shock.

        //  Obtain V2', Vr2', Vtheta2' at the shock
        double VpS = 1.0 / sqrt(1 + 2. / (M2 * M2) / (gam - 1));    // V' = V/Vmax = 1.0/sqrt(1 + 2./(M2*M2)/(gam - 1))
        double VrpS = VpS * cos(thetaS - delta);
        double VtpS = -VpS * sin(thetaS - delta);

        //  Set initial (start) values of variables.
        y0[0] = VrpS;
        y0[1] = VtpS;

        //  Integrate the Taylor-Maccoll equations from thetaS to thetaC.  Intermediate
        //  results are not stored; instead the stopping condition remembers the last two
        //  integration points, which bracket the cone surface (Vt' = 0).
        rkInt.start(thetaS, y0);
        try {
            rk.integrate(thetaS, y0, rkInt, INTEGRATOR_TOL, -STEP_SIZE, STEP_SIZE / 1000, rkInt, null, null, STEP_SIZE);
        } catch (IntegratorException e) {
            throw new IllegalStateException("Could not integrate the Taylor-Maccoll equation for M1 = "
                    + (float) M1 + ", shock angle = " + (float) toDegrees(thetaS) + " deg.", e);
        }

        //  Find where Vt' = 0 within the last integration step and the Vr' there.
        double[] cone = rkInt.findCone();
        double thetaC = cone[0];
        double Vp = cone[1];

        //  Compute the Mach number at the cone.
        double Vp2 = Vp * Vp;
        this.Mc = sqrt(2 * Vp2 / (gam - 1) / (1 - Vp2));

        //  Store the current values for next time.
        oldM1 = M1;
        oldThetaS = thetaS;
        oldThetaC = thetaC;

        return thetaC;
    }

    /**
     * Method that computes the oblique shock wave angle given the cone half-angle and the
     * Mach number upstream of the oblique shock. The cone half-angle must be less than
     * that angle where the shock becomes separated and a bow shock is formed.
     *
     * @param M1     The Mach number upstream of the oblique shock.
     * @param thetaC The cone half-angle (conical incline angle) in radians (0 &lt;=
     *               thetaC &lt; thetaMax).
     * @param type Indicates if you want the Strong (true) or weak (false) solution to be
     *             returned.
     * @return The oblique shock angle (thetaS) in radians.
     * @throws RootException if there is a problem finding the shock angle.
     */
    public double shockAngle(double M1, double thetaC, boolean type) throws RootException {

        if (M1 < 1.0)
            throw new IllegalArgumentException(MACH_SUBSONIC_ERR);

        // Is theta == 0?
        if (abs(thetaC) <= TOL / 10) {
            if (type == WEAK) {
                // We have a Mach wave (beta == mu).
                oldM1 = M1;
                Mc = M1;
                PTc_PT0 = 1;
                oldThetaC = thetaC;
                oldThetaS = ShockMethods.machAngle(M1);
                return oldThetaS;
            } else {
                // We have a normal shock.
                oldM1 = M1;
                oldThetaC = thetaC;
                oldThetaS = HALF_PI;
                Mc = ShockMethods.ns_M2(M1, gam);
                PTc_PT0 = ShockMethods.ns_PT2PT1(M1, Mc, gam);
                return HALF_PI;
            }
        }

        if (thetaC < 0)
            throw new IllegalArgumentException("Cone half-angle can not be negative.");

        //  The shock angle giving the largest cone angle divides the weak and strong solutions.
        double thetaSCrit = thetaSCrit(M1);
        double thetaCMax = coneAngle(M1, thetaSCrit);
        if (thetaC > thetaCMax)
            throw new IllegalArgumentException("A " + (float) toDegrees(thetaC)
                    + " deg cone half-angle gives a detached shock at Mach " + (float) M1
                    + ". The largest half-angle with an attached shock is "
                    + (float) toDegrees(thetaCMax) + " deg.");

        // Initialize the evaluatable function for our root solver.
        thetaSfn.M = M1;
        thetaSfn.setInitialValue(thetaC);

        // Use a root solver to find thetaS.
        double thetaS;
        if (type == WEAK)
            // Find weak solution.
            thetaS = Roots.findRoot1D(thetaSfn, ShockMethods.machAngle(M1), thetaSCrit, SHOCK_ANGLE_TOL);

        else
            // Find strong solution.
            thetaS = Roots.findRoot1D(thetaSfn, thetaSCrit, HALF_PI, SHOCK_ANGLE_TOL);

        return thetaS;
    }

    /**
     * Method that computes the largest cone half-angle that can have an attached conical
     * shock at the specified Mach number.
     *
     * @param M1 The Mach number upstream of the shock.
     * @return The largest cone half-angle with an attached shock in radians.
     */
    public double maxConeAngle(double M1) {
        if (M1 < 1.0)
            throw new IllegalArgumentException(MACH_SUBSONIC_ERR);
        return coneAngle(M1, thetaSCrit(M1));
    }

    /**
     * Finds the critical shock angle which divides strong shocks from weak shocks: the one
     * giving the largest cone angle. The cone angle rises from zero at the Mach wave to a
     * single maximum and falls back to zero at a normal shock, so a golden section search
     * finds it.
     *
     * @param M1 The Mach number upstream of the shock.
     * @return The critical shock angle in radians.
     */
    private double thetaSCrit(double M1) {
        final double ratio = (sqrt(5) - 1) / 2;
        double a = ShockMethods.machAngle(M1);
        double b = HALF_PI;
        double x1 = b - ratio * (b - a), x2 = a + ratio * (b - a);
        double f1 = coneAngle(M1, x1), f2 = coneAngle(M1, x2);
        while (b - a > CRIT_ANGLE_TOL) {
            if (f1 < f2) {
                a = x1;
                x1 = x2;
                f1 = f2;
                x2 = a + ratio * (b - a);
                f2 = coneAngle(M1, x2);
            } else {
                b = x2;
                x2 = x1;
                f2 = f1;
                x1 = b - ratio * (b - a);
                f1 = coneAngle(M1, x1);
            }
        }
        return 0.5 * (a + b);
    }

    /**
     * Calculate the Mach number upstream of a conical shock given the cone half-angle and
     * the shock angle.
     *
     * @param thetaC The cone half-angle in radians.
     * @param thetaS The conical shock angle in radians.
     *
     * @return The Mach number upstream of the conical oblique shock (M0).
     * @throws RootException if there is a problem finding Mach number.
     */
    public double freeStreamMach(double thetaC, double thetaS) throws RootException {

        // First, deal with special cases.
        // Is thetaC == 0?
        if (abs(thetaC) <= TOL / 10) {
            // We have a Mach wave (beta == mu).
            oldM1 = 1.0 / sin(thetaS);
            Mc = oldM1;
            oldThetaC = thetaC;
            oldThetaS = thetaS;
            PTc_PT0 = 1;
            return oldM1;
        }

        // Is theta > theta max?
        double thetaMax = coneAngle(MAX_MACH, thetaS);
        if (thetaC > thetaMax)
            throw new IllegalArgumentException(THETA_TOLARGE_ERR + (int) MAX_MACH + ".");

        // Initialize the evaluatable function for our root solver.
        machfn.thetaS = thetaS;
        machfn.setInitialValue(thetaC);

        // Use a root solver to find Mach number.
        double mach = Roots.findRoot1D(machfn, 1.0 / sin(thetaS), MAX_MACH, TOL);

        return mach;
    }

    /**
     * Class that serves as the interface for communicating with the ODE Integrator.
     */
    private class IntegratorInterface implements Derivatives, StoppingCondition {

        /* ************ Required by Derivatives interface ******************* */
        /**
         * Calculates the derivatives of the Taylor-Maccoll equation for supersonic flow
         * around a semi-infintite cone. Reference: Anderson, J., "Modern Compressible
         * Flow With Historical Perspective", McGraw-Hill Publishing Co., 1990, pg. 301.
         *
         * Compute the derivatives, "ydot", at independent variable (theta), with
         * variables "y[Vr', Vt']", of a set of coupled equations modeled by this class.
         *
         * @params ydot Existing array to be filled with derivatives.
         * @params theta The conical half angle between thetaC and thetaS in radians.
         * @params y Array containing the state of the variables (Vr', Vt'). Vr' =
         * Non-dimensional velocity in the ray direction between shock and cone. Vt' = 
         * Non-dimensional velocity in the "theta" direction normal to cone.
         * @return Returns reference to the input array "ydot" containing the derivatives.
         */
        @Override
        public double[] derivs(double[] ydot, double theta, double[] y) {

            /*	y(0) = Vr' = Non-dimensional velocity in the ray-direction between shock and cone.	*/
            double Vrp = y[0];
            
            /*	y(1) = Vt' = Non-dimensional velocity in the theta-direction normal to cone.      */
            double Vtp = y[1];

            ydot[0] = Vtp;
            /*	ydot(0) = dVr'/dtheta = Vtp	*/

            /*	ydot(1) = dVt'/dtheta = f(theta, Vrp, Vtp, gam)		*/
            double gamm1o2 = (gam - 1) * 0.5;
            double Vtp2 = Vtp * Vtp;
            double term = 1 - Vrp * Vrp - Vtp2;
            double g1 = Vrp * Vtp2 - gamm1o2 * (2 * Vrp + Vtp / tan(theta)) * term;
            double g2 = gamm1o2 * term - Vtp2;
            ydot[1] = g1 / g2;

            return ydot;
        }

        //  The last two integration points: [theta, Vr', Vt'].
        private final double[] prev = new double[3];
        private final double[] cur = new double[3];

        /**
         * Initializes the integration point history with the starting point.
         */
        void start(double theta, double[] y) {
            cur[0] = theta;
            cur[1] = y[0];
            cur[2] = y[1];
            System.arraycopy(cur, 0, prev, 0, 3);
        }

        /**
         * Finds the cone surface (where Vt' = 0) in the last integration step by cubic
         * Hermite interpolation of Vt' and Vr' using the derivatives at both ends of the
         * step. If the integrator stopped before reaching the cone, the last step is
         * extrapolated linearly instead.
         *
         * @return An array containing theta at the cone and Vr' at the cone.
         */
        double[] findCone() {
            double h = cur[0] - prev[0];
            double yp = prev[2], yc = cur[2];
            if (yc < 0 || yp >= 0 || h == 0) {
                //  No sign change in the last step: fall back to a linear estimate.
                double d = yc - yp;
                if (d == 0)
                    return new double[]{cur[0], cur[1]};
                double f = -yp / d;
                return new double[]{prev[0] + f * h, prev[1] + f * (cur[1] - prev[1])};
            }

            //  Derivatives at both ends of the step.
            double[] dp = derivs(new double[2], prev[0], new double[]{prev[1], prev[2]});
            double[] dc = derivs(new double[2], cur[0], new double[]{cur[1], cur[2]});

            //  Bisect on the Hermite cubic for Vt' (s = 0 at prev, s = 1 at cur).
            double lo = 0, hi = 1;
            for (int i = 0; i < 100 && hi - lo > 1e-15; ++i) {
                double mid = 0.5 * (lo + hi);
                if (hermite(yp, h * dp[1], yc, h * dc[1], mid) < 0)
                    lo = mid;
                else
                    hi = mid;
            }
            double s = 0.5 * (lo + hi);
            double Vr = hermite(prev[1], h * dp[0], cur[1], h * dc[0], s);
            return new double[]{prev[0] + s * h, Vr};
        }

        /**
         * Cubic Hermite interpolation on [0,1] given end values and end slopes (slopes
         * already scaled by the interval length).
         */
        private double hermite(double y0, double m0, double y1, double m1, double s) {
            double s2 = s * s, s3 = s2 * s;
            return (2 * s3 - 3 * s2 + 1) * y0 + (s3 - 2 * s2 + s) * m0
                    + (-2 * s3 + 3 * s2) * y1 + (s3 - s2) * m1;
        }

        /* ************ Required by StoppingCondition interface ******************* */
        /**
         * This method tells the ODE integrator to stop integrating if theta becomes
         * negative (theta must be > 0), or the theta component of velocity becomes
         * positive (Vt' = 0 at the surface of the cone).
         *
         * @param theta The current independent variable value.
         * @param y     The array of outputs of the ODE at x (y = [Vr', Vt']).
         * @param step  The current step count (step >= 1).
         */
        @Override
        public boolean stop(double theta, double[] y, int step) {
            //  Remember the last two integration points.
            System.arraycopy(cur, 0, prev, 0, 3);
            cur[0] = theta;
            cur[1] = y[0];
            cur[2] = y[1];

            double Vtp = y[1];
            return Vtp >= 0 || theta <= 0;
        }
    }

    /**
     * Used by shockAngle() and a root solver to iteratively determine thetaS. Contains a
     * function that returns the difference between the thetaC corresponding to the
     * current guess at thetaS and the thetaC requested. When thetaS is found, this
     * difference will be zero.
     */
    private static class ThetaSEvaluator extends AbstractEvaluatable1D {

        public double M;
        private final ConicalShock cs;

        public ThetaSEvaluator(ConicalShock cs) {
            this.cs = cs;
        }

        @Override
        public double function(double thetaS) {
            double thetaC = cs.coneAngle(M, thetaS);
            double value = thetaC - getInitialValue();
            return value;
        }

    }

    /**
     * Used by freeStreamMach() and a root solver to iteratively determine Mach number for
     * a conical shock when given the cone half-angle and shock angles. Contains a
     * function that returns the difference between the thetaC corresponding to the
     * current guess at Mach number and the thetaC requested. When Mach number is found,
     * this difference will be zero.
     */
    private static class MachEvaluator extends AbstractEvaluatable1D {

        public double thetaS;
        private final ConicalShock cs;

        public MachEvaluator(ConicalShock cs) {
            this.cs = cs;
        }

        @Override
        public double function(double mach) {
            double thetaC = cs.coneAngle(mach, thetaS);
            double value = thetaC - getInitialValue();
            //System.out.println("thetaS = " + (float)toDegrees(thetaS) + ", mach = " + mach + ", thetaC = " + (float)toDegrees(thetaC));
            return value;
        }

    }

    /**
     * A simple method to test the methods in this class.
     */
    public static void main(String args[]) {

        System.out.println("\nTesting ConicalShock class:");
        System.out.println("Create a table of cone angles vs. shock angles for a range of Mach numbers.");

        double gamma = 1.4;
        //  Create a ConicalShock solver.
        ConicalShock cs = new ConicalShock(gamma);

        //  Run a table of angles for a range of Mach numbers.
        double[] MTable = {1.05, 1.5, 2.0, 5.0};

        //  Loop over the Mach numbers.
        for (int i = 0; i < MTable.length; ++i) {
            //  Get the Mach numbe we are running.
            double M1 = MTable[i];

            //  Use Mach wave as initial value of the shock angle (it can't be less than this).
            double thetaS = ShockMethods.machAngle(M1);

            //  Output data.
            System.out.println("\n\tM1\t\tmu (deg)");
            System.out.println("\t" + M1 + "\t\t" + (float) toDegrees(thetaS));
            System.out.println("\tthetaS\t\tthetaC\t\tMc");

            //  Begin looping through conical shock angles.
            while (thetaS < HALF_PI) {
                //  Compute the required conical angle.
                double thetaC = cs.coneAngle(M1, thetaS);

                //  Output data.
                System.out.println("\t" + (float) toDegrees(thetaS) + "\t" + (float) toDegrees(thetaC)
                        + "\t" + (float) (cs.coneMach(M1, thetaS)));

                //	thetaS is incremented by 1 degree in radians.
                thetaS += RAD_1DEG;
            }
        }

        try {
            System.out.println("\n    Test shock angle given cone half-angle and Mach number.");
            double M1 = 2.0;
            double thetaC = toRadians(20);
            double thetaS = cs.shockAngle(M1, thetaC, false);
            System.out.println("    M1 = " + (float) M1 + ", thetaC = "
                    + (float) toDegrees(thetaC)
                    + ", thetaS = " + (float) toDegrees(thetaS));

            System.out.println("\n    Test free-stream Mach number given cone half-angle and shock angle.");
            thetaC = toRadians(20);
            thetaS = toRadians(30);
            M1 = cs.freeStreamMach(thetaC, thetaS);
            System.out.println("    M1 = " + (float) M1 + ", thetaC = "
                    + (float) toDegrees(thetaC)
                    + ", thetaS = " + (float) toDegrees(thetaS));

        } catch (RootException e) {
            e.printStackTrace();
        }

        System.out.println("Done!");
    }

}
