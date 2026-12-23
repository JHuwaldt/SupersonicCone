import Foundation
import ParamTools

/// Builds the parameter database: a port of the Java `ConeParams`, its `...Method` classes and
/// verifiers. Labels, the order of the parameters and their tooltips match the Java.
public enum ConeDatabase {

    public static let inputs = ["Mach", "thetaC", "thetaS", "gamma"]
    public static let outputs = ["TT/T", "PT/P", "rhoT/rho", "Tc/T0", "Pc/P0", "rhoc/rho0", "Mc"]
    public static let defaultGamma = 1.4

    /// The HTML help page for a parameter.
    public static func helpPage(for label: String) -> String {
        label.replacingOccurrences(of: "/", with: "_") + ".html"
    }

    /// Creates a fresh parameter database (only gamma defined), fully linked.
    public static func make() throws -> ParamDatabase {
        let db = ParamDatabase()
        let shock = ConicalShock()
        let degrees: Dimension = UnitAngle.degrees
        let angles: [Dimension] = [UnitAngle.degrees, UnitAngle.radians]

        func add(_ label: String, _ unit: Dimension = UnitRatio.unity, units: [Dimension]? = nil,
                 tooltip: String, verifier: ParamVerifier? = nil, methods: [any ParamMethod] = []) {
            let p = Param(label: label, unit: unit, availableUnits: units, methods: methods, in: db)
            p.summary = tooltip
            p.helpPage = helpPage(for: label)
            p.verifier = verifier
        }

        add("gamma", tooltip: "Ratio of specific heats of the gas.", verifier: gammaVerifier)

        add("Mach", tooltip: "Free-stream Mach number.", verifier: machVerifier, methods: [
            ClosureParamMethod(inputs: ["thetaC", "thetaS", "gamma"]) { p in
                shock.gamma = try p[2].dimensionless
                return .ratio(try shock.freeStreamMach(p[0].radians, p[1].radians))
            },
        ])

        add("thetaC", degrees, units: angles, tooltip: "Cone half-angle.",
            verifier: coneAngleVerifier, methods: [
                ClosureParamMethod(inputs: ["Mach", "thetaS", "gamma"]) { p in
                    shock.gamma = try p[2].dimensionless
                    return .angle(try shock.coneAngle(p[0].dimensionless, p[1].radians))
                },
            ])

        add("thetaS", degrees, units: angles, tooltip: "Oblique shock wave angle.",
            verifier: shockAngleVerifier, methods: [
                ClosureParamMethod(inputs: ["Mach", "thetaC", "gamma"]) { p in
                    shock.gamma = try p[2].dimensionless
                    return .angle(try shock.shockAngle(p[0].dimensionless, p[1].radians))
                },
            ])

        /// A result: a property at the cone surface, calculated from Mach and shock angle.
        func result(_ label: String, tooltip: String,
                    _ calc: @escaping (Double, Double) throws -> Double) {
            add(label, tooltip: tooltip, methods: [
                ClosureParamMethod(inputs: ["Mach", "thetaS", "gamma"]) { p in
                    shock.gamma = try p[2].dimensionless
                    return .ratio(try calc(p[0].dimensionless, p[1].radians))
                },
            ])
        }

        result("TT/T", tooltip: "Total to static temperature ratio at the cone surface.", shock.coneTT_T)
        result("PT/P", tooltip: "Total to static pressure ratio at the cone surface.", shock.conePT_P)
        result("rhoT/rho", tooltip: "Total to static density ratio at the cone surface.", shock.coneRhoT_Rho)
        result("Tc/T0", tooltip: "Static temperature at the cone surface to free-stream static temperature ratio.",
               shock.coneT_T0)
        result("Pc/P0", tooltip: "Static pressure at the cone surface to free-stream static pressure ratio.",
               shock.coneP_P0)
        result("rhoc/rho0", tooltip: "Static density at the cone surface to free-stream static density ratio.",
               shock.coneRho_Rho0)
        result("Mc", tooltip: "Mach number at the cone surface.", shock.coneMach)

        try db.linkAll()
        try db["gamma"]?.enter(defaultGamma)
        return db
    }

    // MARK: Verifiers

    static let gammaVerifier: ParamVerifier = { q in
        q.value > 1 ? .valid : .rejected(message: "The ratio of specific heats must be greater than 1.")
    }

    static let machVerifier: ParamVerifier = { q in
        q.value > 1 ? .valid
            : .rejected(message: "The free-stream Mach number must be supersonic (greater than 1).")
    }

    static let shockAngleVerifier: ParamVerifier = { q in
        let radians = q.value(in: UnitAngle.radians)
        if radians > .pi / 2 + 1e-12 {
            return .corrected(.angle(.pi / 2), message: "The shock angle can not be greater than 90 degrees.")
        }
        return radians > 0 ? .valid : .rejected(message: "The shock angle must be greater than 0 degrees.")
    }

    static let coneAngleVerifier: ParamVerifier = { q in
        let radians = q.value(in: UnitAngle.radians)
        if radians < 0 {
            return .corrected(.angle(0), message: "The cone half-angle must be 0 or more.")
        }
        return radians < .pi / 2 - 1e-12 ? .valid
            : .rejected(message: "The cone half-angle must be less than 90 degrees.")
    }
}
