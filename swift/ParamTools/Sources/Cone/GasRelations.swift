import Foundation

/// The oblique shock, normal shock and isentropic relations used by the conical shock solver
/// (Java: the parts of `ShockMethods` and `Isentropic` that `ConicalShock` calls).
enum GasRelations {

    static func machAngle(_ M: Double) -> Double { asin(1.0 / M) }

    /// Flow turning angle behind an oblique shock of angle `beta`.
    static func obliqueTheta(_ M1: Double, _ beta: Double, _ gam: Double) -> Double {
        let sinB = sin(beta)
        let Msq = M1 * M1
        let numerator = Msq * sinB * sinB - 1
        let denominator = Msq * (gam + cos(2 * beta)) + 2
        return atan(2 / tan(beta) * numerator / denominator)
    }

    static func normalShockM2(_ M1: Double, _ gam: Double) throws -> Double {
        if M1 < 1.0 { throw ConeError.subsonic }
        let M12 = M1 * M1
        let gm1o2 = (gam - 1) * 0.5
        return sqrt((1 + gm1o2 * M12) / (gam * M12 - gm1o2))
    }

    /// Total pressure ratio across a normal shock from Mach `M1` to Mach `M2`.
    static func normalShockPT2PT1(_ M1: Double, _ M2: Double, _ gam: Double) throws -> Double {
        if M1 < 1.0 { throw ConeError.subsonic }
        let gamM1 = gam - 1
        let TT_T1 = 1 + 0.5 * gamM1 * M1 * M1
        let TT_T2 = 1 + 0.5 * gamM1 * M2 * M2
        let P2P1 = 1 + 2 * gam / (gam + 1) * (M1 * M1 - 1)
        return P2P1 * pow(TT_T2 / TT_T1, gam / gamM1)
    }

    static func TT_T(_ M: Double, _ gam: Double) -> Double { 1 + 0.5 * (gam - 1) * M * M }
    static func PT_P(_ M: Double, _ gam: Double) -> Double { pow(TT_T(M, gam), gam / (gam - 1)) }
    static func rhoT_rho(_ M: Double, _ gam: Double) -> Double { pow(TT_T(M, gam), 1 / (gam - 1)) }
}
