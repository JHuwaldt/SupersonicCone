import Foundation

/// Why a conical shock could not be calculated. The messages match the Java's.
public enum ConeError: Error, LocalizedError {
    case subsonic
    case shockAngleTooLarge
    case belowMachAngle(mu: Double, mach: Double)
    case negativeConeAngle
    case detached(thetaC: Double, mach: Double, thetaCMax: Double)
    case coneTooLargeForShock(maxMach: Double)
    case stepSizeUnderflow

    public var errorDescription: String? {
        func text(_ x: Double) -> String { "\(Float(x))" }
        func deg(_ radians: Double) -> String { text(radians * 180 / .pi) }
        switch self {
        case .subsonic:
            return "Mach number must be supersonic."
        case .shockAngleTooLarge:
            return "Shock angle can not be greater than 90 degrees"
        case let .belowMachAngle(mu, mach):
            return "Shock angle can not be less than Mach wave angle (\(deg(mu)) deg for M1 = \(text(mach)))."
        case .negativeConeAngle:
            return "Cone half-angle can not be negative."
        case let .detached(thetaC, mach, thetaCMax):
            return "A \(deg(thetaC)) deg cone half-angle gives a detached shock at Mach \(text(mach))."
                + " The largest half-angle with an attached shock is \(deg(thetaCMax)) deg."
        case let .coneTooLargeForShock(maxMach):
            return "The cone half-angle is too large for that shock angle: there is no solution up to Mach \(Int(maxMach))."
        case .stepSizeUnderflow:
            return "Could not integrate the Taylor-Maccoll equation."
        }
    }
}

/// The properties of a semi-infinite cone in supersonic flow, found by numerically integrating
/// the Taylor-Maccoll equation (Anderson, "Modern Compressible Flow", pg. 301). A line by line
/// port of the Java `jahuwaldt.aero.ConicalShock`. All angles are in radians.
public final class ConicalShock {

    private static let stepSize = 1e-6              // First integration step (radians).
    private static let halfPi = Double.pi * 0.5
    private static let tol = 1e-9                   // Tolerance on solvers.
    private static let integratorTol = 1e-13
    // The cone angle changes very rapidly with shock angle near the Mach wave.
    private static let shockAngleTol = 1e-13
    // The cone angle is flat at its maximum, so this is far better than the integrator.
    private static let critAngleTol = 1e-7
    private static let maxMach = 100.0              // Used by freeStreamMach().

    /// Ratio of specific heats of the gas (1.4 for air).
    public var gamma: Double {
        didSet { if abs(oldValue - gamma) > Double.ulpOfOne { oldM1 = .nan } }
    }

    // The last calculation, so that it isn't repeated.
    private var oldM1 = 0.0
    private var oldThetaS = 0.0
    private var oldThetaC = 0.0
    private var Mc = 1.0            // Mach number on the surface of the cone.
    private var PTc_PT0 = 1.0       // Total pressure ratio across the shock.

    public init(gamma: Double = 1.4) {
        self.gamma = gamma
    }

    // MARK: Properties at the cone surface, given free-stream Mach number and shock angle

    /// TT/T at the surface.
    public func coneTT_T(_ M1: Double, _ thetaS: Double) throws -> Double {
        _ = try coneAngle(M1, thetaS)
        return GasRelations.TT_T(Mc, gamma)
    }

    /// Surface to free-stream static temperature (Tc/T0).
    public func coneT_T0(_ M1: Double, _ thetaS: Double) throws -> Double {
        _ = try coneAngle(M1, thetaS)
        // Total temperature is constant across the shock and cancels.
        return GasRelations.TT_T(M1, gamma) / GasRelations.TT_T(Mc, gamma)
    }

    /// PT/P at the surface.
    public func conePT_P(_ M1: Double, _ thetaS: Double) throws -> Double {
        _ = try coneAngle(M1, thetaS)
        return GasRelations.PT_P(Mc, gamma)
    }

    /// Surface to free-stream static pressure (Pc/P0).
    public func coneP_P0(_ M1: Double, _ thetaS: Double) throws -> Double {
        _ = try coneAngle(M1, thetaS)
        // Total pressure is NOT constant across the shock.
        return GasRelations.PT_P(M1, gamma) * PTc_PT0 / GasRelations.PT_P(Mc, gamma)
    }

    /// rhoT/rho at the surface.
    public func coneRhoT_Rho(_ M1: Double, _ thetaS: Double) throws -> Double {
        _ = try coneAngle(M1, thetaS)
        return GasRelations.rhoT_rho(Mc, gamma)
    }

    /// Surface to free-stream static density (rhoc/rho0).
    public func coneRho_Rho0(_ M1: Double, _ thetaS: Double) throws -> Double {
        let Pc_P0 = try coneP_P0(M1, thetaS)
        let Tc_T0 = try coneT_T0(M1, thetaS)
        return Pc_P0 / Tc_T0
    }

    /// Mach number at the surface.
    public func coneMach(_ M1: Double, _ thetaS: Double) throws -> Double {
        _ = try coneAngle(M1, thetaS)
        return Mc
    }

    // MARK: The three angles and Mach number

    /// The cone half-angle that produces a shock of angle `thetaS` at Mach `M1`.
    public func coneAngle(_ M1: Double, _ thetaS: Double) throws -> Double {

        // The same values twice in a row. They must match exactly: the cone angle is very
        // sensitive to the shock angle near the Mach wave.
        if M1 == oldM1 && thetaS == oldThetaS { return oldThetaC }

        if M1 < 1.0 { throw ConeError.subsonic }
        if thetaS - Self.tol > Self.halfPi { throw ConeError.shockAngleTooLarge }

        let mu = GasRelations.machAngle(M1)
        if thetaS + Self.tol < mu { throw ConeError.belowMachAngle(mu: mu, mach: M1) }

        // Normal shock.
        if abs(thetaS - Self.halfPi) < Self.tol {
            let M2 = try GasRelations.normalShockM2(M1, gamma)
            PTc_PT0 = try GasRelations.normalShockPT2PT1(M1, M2, gamma)
            Mc = M2
            remember(M1, thetaS, 0)
            return 0
        }
        // Mach wave.
        if abs(thetaS - mu) < Self.tol {
            Mc = M1
            PTc_PT0 = 1
            remember(M1, thetaS, 0)
            return 0
        }

        // Flow turning angle and conditions just behind the shock.
        let gam = gamma
        let delta = GasRelations.obliqueTheta(M1, thetaS, gam)
        let Mn1 = M1 * sin(thetaS)                          // M1 normal to the shock.
        let Mn2 = try GasRelations.normalShockM2(Mn1, gam)  // M2 normal to the shock.
        let M2 = Mn2 / sin(thetaS - delta)
        let ptRatio = try GasRelations.normalShockPT2PT1(Mn1, Mn2, gam)

        // Velocity components (over the maximum velocity) just behind the shock.
        let Vps = 1.0 / sqrt(1 + 2.0 / (M2 * M2) / (gam - 1))
        let y0 = (Vps * cos(thetaS - delta), -Vps * sin(thetaS - delta))

        // Integrate the Taylor-Maccoll equation from thetaS towards the cone, where Vt' = 0.
        let gm1o2 = (gam - 1) * 0.5
        func derivatives(_ theta: Double, _ y: (Double, Double)) -> (Double, Double) {
            let (Vr, Vt) = y
            let Vt2 = Vt * Vt
            let term = 1 - Vr * Vr - Vt2
            let g1 = Vr * Vt2 - gm1o2 * (2 * Vr + Vt / tan(theta)) * term
            let g2 = gm1o2 * term - Vt2
            return (Vt, g1 / g2)
        }

        // Only the last two integration points are kept: they bracket the cone surface.
        var prev = (theta: thetaS, y: y0)
        var cur = prev
        try RungeKutta45.integrate(from: thetaS, y0, tolerance: Self.integratorTol,
                                   firstStep: -Self.stepSize, minimumStep: Self.stepSize / 1000,
                                   derivatives: derivatives) { theta, y in
            prev = cur
            cur = (theta, y)
            return y.1 >= 0 || theta <= 0
        }

        let (thetaC, Vp) = Self.findCone(prev, cur, derivatives)

        let Vp2 = Vp * Vp
        Mc = sqrt(2 * Vp2 / (gam - 1) / (1 - Vp2))
        PTc_PT0 = ptRatio
        remember(M1, thetaS, thetaC)
        return thetaC
    }

    /// The shock angle for a cone of half-angle `thetaC` at Mach `M1`.
    public func shockAngle(_ M1: Double, _ thetaC: Double, strong: Bool = false) throws -> Double {
        if M1 < 1.0 { throw ConeError.subsonic }

        if abs(thetaC) <= Self.tol / 10 {
            if !strong {            // A Mach wave.
                Mc = M1
                PTc_PT0 = 1
                remember(M1, GasRelations.machAngle(M1), thetaC)
            } else {                // A normal shock.
                Mc = try GasRelations.normalShockM2(M1, gamma)
                PTc_PT0 = try GasRelations.normalShockPT2PT1(M1, Mc, gamma)
                remember(M1, Self.halfPi, thetaC)
            }
            return oldThetaS
        }

        if thetaC < 0 { throw ConeError.negativeConeAngle }

        // The shock angle giving the largest cone angle divides the weak and strong solutions.
        let crit = try criticalShockAngle(M1)
        let thetaCMax = try coneAngle(M1, crit)
        if thetaC > thetaCMax {
            throw ConeError.detached(thetaC: thetaC, mach: M1, thetaCMax: thetaCMax)
        }

        return try Roots.findRoot(x1: strong ? crit : GasRelations.machAngle(M1),
                                  x2: strong ? Self.halfPi : crit,
                                  tolerance: Self.shockAngleTol) { thetaS in
            try coneAngle(M1, thetaS) - thetaC
        }
    }

    /// The largest cone half-angle that can have an attached shock at Mach `M1`.
    public func maxConeAngle(_ M1: Double) throws -> Double {
        if M1 < 1.0 { throw ConeError.subsonic }
        return try coneAngle(M1, criticalShockAngle(M1))
    }

    /// The free-stream Mach number for the given cone half-angle and shock angle.
    public func freeStreamMach(_ thetaC: Double, _ thetaS: Double) throws -> Double {
        if abs(thetaC) <= Self.tol / 10 {       // A Mach wave.
            let M1 = 1.0 / sin(thetaS)
            Mc = M1
            PTc_PT0 = 1
            remember(M1, thetaS, thetaC)
            return M1
        }

        if thetaC > (try coneAngle(Self.maxMach, thetaS)) {
            throw ConeError.coneTooLargeForShock(maxMach: Self.maxMach)
        }

        return try Roots.findRoot(x1: 1.0 / sin(thetaS), x2: Self.maxMach, tolerance: Self.tol) { mach in
            try coneAngle(mach, thetaS) - thetaC
        }
    }

    // MARK: Helpers

    private func remember(_ M1: Double, _ thetaS: Double, _ thetaC: Double) {
        oldM1 = M1
        oldThetaS = thetaS
        oldThetaC = thetaC
    }

    /// Golden section search for the shock angle giving the largest cone angle. The cone angle
    /// rises from zero at the Mach wave to a single maximum and falls to zero at a normal shock.
    private func criticalShockAngle(_ M1: Double) throws -> Double {
        let ratio = (sqrt(5.0) - 1) / 2
        var a = GasRelations.machAngle(M1)
        var b = Self.halfPi
        var x1 = b - ratio * (b - a), x2 = a + ratio * (b - a)
        var f1 = try coneAngle(M1, x1), f2 = try coneAngle(M1, x2)
        while b - a > Self.critAngleTol {
            if f1 < f2 {
                a = x1
                x1 = x2
                f1 = f2
                x2 = a + ratio * (b - a)
                f2 = try coneAngle(M1, x2)
            } else {
                b = x2
                x2 = x1
                f2 = f1
                x1 = b - ratio * (b - a)
                f1 = try coneAngle(M1, x1)
            }
        }
        return 0.5 * (a + b)
    }

    /// Finds where Vt' = 0 in the last integration step, and Vr' there, by cubic Hermite
    /// interpolation. If the integrator stopped short of the cone, extrapolates linearly.
    private static func findCone(_ prev: (theta: Double, y: (Double, Double)),
                                 _ cur: (theta: Double, y: (Double, Double)),
                                 _ derivatives: RungeKutta45.Derivatives) -> (Double, Double) {
        let h = cur.theta - prev.theta
        let yp = prev.y.1, yc = cur.y.1
        if yc < 0 || yp >= 0 || h == 0 {
            let d = yc - yp
            if d == 0 { return (cur.theta, cur.y.0) }
            let f = -yp / d
            return (prev.theta + f * h, prev.y.0 + f * (cur.y.0 - prev.y.0))
        }

        func hermite(_ y0: Double, _ m0: Double, _ y1: Double, _ m1: Double, _ s: Double) -> Double {
            let s2 = s * s, s3 = s2 * s
            return (2 * s3 - 3 * s2 + 1) * y0 + (s3 - 2 * s2 + s) * m0
                + (-2 * s3 + 3 * s2) * y1 + (s3 - s2) * m1
        }

        let dp = derivatives(prev.theta, prev.y)
        let dc = derivatives(cur.theta, cur.y)

        var lo = 0.0, hi = 1.0
        var i = 0
        while i < 100 && hi - lo > 1e-15 {
            let mid = 0.5 * (lo + hi)
            if hermite(yp, h * dp.1, yc, h * dc.1, mid) < 0 { lo = mid } else { hi = mid }
            i += 1
        }
        let s = 0.5 * (lo + hi)
        return (prev.theta + s * h, hermite(prev.y.0, h * dp.0, cur.y.0, h * dc.0, s))
    }
}
