import Foundation

/// Fifth order Cash-Karp Runge-Kutta integration with step size control (Java: `RungeKutta45`,
/// the version that stops on a condition). Written for exactly two equations, which is all the
/// Taylor-Maccoll equation needs.
struct RungeKutta45 {

    typealias State = (Double, Double)
    typealias Derivatives = (_ x: Double, _ y: State) -> State

    /// Integrates from `x` until `stop` returns true or the solution stops being a number.
    /// `firstStep` carries the direction of the integration.
    static func integrate(from x: Double, _ y: State, tolerance eps: Double,
                          firstStep: Double, minimumStep: Double,
                          derivatives: Derivatives,
                          stop: (_ x: Double, _ y: State) -> Bool) throws {
        let tiny = 1.0e-30
        var x = x
        var state = y
        var hnext = firstStep

        while true {
            if abs(hnext) <= minimumStep { hnext = minimumStep }
            let h = hnext
            let dydx = derivatives(x, state)

            // Scaling used to monitor accuracy.
            let yscal = (abs(state.0) + abs(dydx.0 * h) + tiny,
                         abs(state.1) + abs(dydx.1 * h) + tiny)

            x = try step(x, &state, dydx, h, eps, yscal, &hnext, derivatives)

            if stop(x, state) || !state.0.isFinite { return }
        }
    }

    private static func step(_ x: Double, _ y: inout State, _ dydx: State, _ htry: Double,
                             _ eps: Double, _ yscal: State, _ hnext: inout Double,
                             _ derivatives: Derivatives) throws -> Double {
        let safety = 0.9, pshrink = -0.25, pgrow = -0.2
        let errcon = 1.89e-4        // pow(5/safety, 1/pgrow)
        var h = htry

        while true {
            let (yout, yerr) = cashKarp(x, y, dydx, derivatives, h)

            let e0 = abs(yerr.0 / yscal.0), e1 = abs(yerr.1 / yscal.1)
            // A NaN must carry through, as it does with Java's Math.max.
            var errmax = (e0.isNaN || e1.isNaN) ? Double.nan : max(0, e0, e1)
            errmax /= eps

            if errmax > 1.0 {       // Truncation error too large: reduce the step size.
                let htemp = safety * h * pow(errmax, pshrink)
                h = h >= 0.0 ? max(htemp, 0.1 * h) : min(htemp, 0.1 * h)   // No more than 10 times.
                if x + h == x { throw ConeError.stepSizeUnderflow }
                continue
            }

            // Succeeded: compute the size of the next step (no more than 5 times bigger).
            hnext = errmax > errcon ? safety * h * pow(errmax, pgrow) : 5.0 * h
            y = yout
            return x + h
        }
    }

    private static func cashKarp(_ x: Double, _ y: State, _ k1: State,
                                 _ f: Derivatives, _ h: Double) -> (State, State) {
        let a2 = 0.2, a3 = 0.3, a4 = 0.6, a5 = 1.0, a6 = 0.875, b21 = 0.2
        let b31 = 3.0 / 40.0, b32 = 9.0 / 40.0, b41 = 0.3, b42 = -0.9, b43 = 1.2
        let b51 = -11.0 / 54.0, b52 = 2.5, b53 = -70.0 / 27.0, b54 = 35.0 / 27.0
        let b61 = 1631.0 / 55296.0, b62 = 175.0 / 512.0, b63 = 575.0 / 13824.0
        let b64 = 44275.0 / 110592.0, b65 = 253.0 / 4096.0, c1 = 37.0 / 378.0
        let c3 = 250.0 / 621.0, c4 = 125.0 / 594.0, c6 = 512.0 / 1771.0
        let dc5 = -277.0 / 14336.0
        let dc1 = c1 - 2825.0 / 27648.0, dc3 = c3 - 18575.0 / 48384.0
        let dc4 = c4 - 13525.0 / 55296.0, dc6 = c6 - 0.25

        let k2 = f(x + a2 * h, (y.0 + b21 * h * k1.0,
                                y.1 + b21 * h * k1.1))
        let k3 = f(x + a3 * h, (y.0 + h * (b31 * k1.0 + b32 * k2.0),
                                y.1 + h * (b31 * k1.1 + b32 * k2.1)))
        let k4 = f(x + a4 * h, (y.0 + h * (b41 * k1.0 + b42 * k2.0 + b43 * k3.0),
                                y.1 + h * (b41 * k1.1 + b42 * k2.1 + b43 * k3.1)))
        let k5 = f(x + a5 * h, (y.0 + h * (b51 * k1.0 + b52 * k2.0 + b53 * k3.0 + b54 * k4.0),
                                y.1 + h * (b51 * k1.1 + b52 * k2.1 + b53 * k3.1 + b54 * k4.1)))
        let k6 = f(x + a6 * h,
                   (y.0 + h * (b61 * k1.0 + b62 * k2.0 + b63 * k3.0 + b64 * k4.0 + b65 * k5.0),
                    y.1 + h * (b61 * k1.1 + b62 * k2.1 + b63 * k3.1 + b64 * k4.1 + b65 * k5.1)))

        let yout = (y.0 + h * (c1 * k1.0 + c3 * k3.0 + c4 * k4.0 + c6 * k6.0),
                    y.1 + h * (c1 * k1.1 + c3 * k3.1 + c4 * k4.1 + c6 * k6.1))
        // Error: the difference between the fourth and fifth order methods.
        let yerr = (h * (dc1 * k1.0 + dc3 * k3.0 + dc4 * k4.0 + dc5 * k5.0 + dc6 * k6.0),
                    h * (dc1 * k1.1 + dc3 * k3.1 + dc4 * k4.1 + dc5 * k5.1 + dc6 * k6.1))
        return (yout, yerr)
    }
}
