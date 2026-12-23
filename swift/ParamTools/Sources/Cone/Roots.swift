import Foundation

/// Why a root could not be found (Java: `RootException`).
public enum RootError: Error, LocalizedError {
    case notBracketed
    case tooManyIterations

    public var errorDescription: String? {
        switch self {
        case .notBracketed: return "Root must be bracketed."
        case .tooManyIterations: return "Maximum number of iterations exceeded."
        }
    }
}

/// Finds where a function is zero (Java: `Roots.findRoot1D` for a function with no derivative,
/// which uses Brent's method, `zeroin`).
public enum Roots {

    private static let maxIterations = 1000

    /// A root of `f` between `x1` and `x2`, which must have function values of opposite sign
    /// (or one of them zero). `tol` is the absolute accuracy wanted in x.
    public static func findRoot(x1: Double, x2: Double, tolerance: Double,
                                _ f: (Double) throws -> Double) throws -> Double {
        let eps = Double.ulpOfOne
        let tol = max(tolerance, eps)

        var a = x1, b = x2, c = x1          // Abscissae.
        var fa = try f(a)
        var fb = try f(b)
        var fc = fa

        if (fa > 0 && fb > 0) || (fa < 0 && fb < 0) { throw RootError.notBracketed }

        for _ in 0..<maxIterations {
            let prevStep = b - a            // Distance from the last but one to the last approximation.

            if abs(fc) < abs(fb) {          // Swap data so b is the best approximation.
                a = b
                b = c
                c = a
                fa = fb
                fb = fc
                fc = fa
            }
            let tolAct = 2 * eps * abs(b) + tol * 0.5
            var newStep = 0.5 * (c - b)

            if abs(newStep) <= tolAct || fb == 0 { return b }   // An acceptable approximation.

            // Is interpolation possible?
            if abs(prevStep) >= tolAct && abs(fa) > abs(fb) {
                var p: Double
                var q: Double
                let s = fb / fa
                let cb = c - b
                if a == c {                 // Only two distinct points: linear interpolation.
                    p = cb * s
                    q = 1.0 - s
                } else {                    // Inverse quadratic interpolation.
                    let t = fa / fc
                    let r = fb / fc
                    p = s * (cb * t * (t - r) - (b - a) * (r - 1.0))
                    q = (t - 1.0) * (r - 1.0) * (s - 1.0)
                }
                if p > 0 { q = -q } else { p = -p }

                let min1 = 0.75 * cb * q - abs(tolAct * q * 0.5)
                let min2 = abs(prevStep * q * 0.5)
                if p < min1 && p < min2 {
                    newStep = p / q         // Otherwise bisection, which shrinks [b, c] more.
                }
            }

            if abs(newStep) < tolAct {      // Never step less than the tolerance.
                newStep = newStep > 0 ? tolAct : -tolAct
            }
            a = b                           // Save the previous approximation.
            fa = fb
            b += newStep
            fb = try f(b)
            if (fb > 0 && fc > 0) || (fb < 0 && fc < 0) {
                c = a                       // Keep c on the other side of the root from b.
                fc = fa
            }
        }
        throw RootError.tooManyIterations
    }
}
