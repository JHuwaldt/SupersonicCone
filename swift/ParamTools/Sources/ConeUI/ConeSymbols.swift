import ParamToolsUI

/// The symbol shown beside each field. Edit this table to change the notation.
public enum ConeSymbols {
    public static let table: ParamSymbolTable = [
        "Mach":      ParamSymbol("M", "∞"),
        "thetaC":    ParamSymbol("θ", "c"),
        "thetaS":    ParamSymbol("θ", "s"),
        "gamma":     ParamSymbol("γ"),
        "TT/T":      ParamSymbol("T", "T", suffix: "/T"),
        "PT/P":      ParamSymbol("P", "T", suffix: "/P"),
        "rhoT/rho":  ParamSymbol("ρ", "T", suffix: "/ρ"),
        "Tc/T0":     ParamSymbol("T", "c", suffix: "/T", suffixSub: "∞"),
        "Pc/P0":     ParamSymbol("P", "c", suffix: "/P", suffixSub: "∞"),
        "rhoc/rho0": ParamSymbol("ρ", "c", suffix: "/ρ", suffixSub: "∞"),
        "Mc":        ParamSymbol("M", "c"),
    ]
}
