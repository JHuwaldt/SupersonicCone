import Foundation

/// The geometry of the diagram of a cone and its conical shock wave, with both angles drawn at
/// their true size. There is no drawing code here: `ConeDiagram` paints it. A port of the Java
/// `ConeDrawing`.
///
/// Coordinates are in a drawing `width` by `height` units with x to the right and y down.
/// Angles are in radians, counterclockwise from the cone axis.
public struct ConeDrawing {

    public static let width = 451.0, height = 160.0

    /// The tip of the cone.
    public static let tipX = 143.0, tipY = 150.0

    /// Where the cone is cut off on the right.
    public static let baseX = 432.0

    /// The radii of the arcs showing the shock angle and the cone angle.
    public static let shockArc = 82.0, coneArc = 146.0

    /// The angles of the example shown until both angles are known.
    public static let exampleThetaC = atan(82.0 / 289.0), exampleThetaS = atan(142.0 / 150.0)

    private static let coneTop = 2.0            // Highest point of the cone surface.
    private static let shockTop = 8.0           // Highest point of the shock.
    private static let right = 450.0            // Right end of the axis.
    private static let shockRight = 425.0       // Leaves room to label beside the base.
    private static let clearance = 1.0          // Space between a label and a line.
    private static let hatchSpacing = 8.0

    /// The text labels of the drawing.
    public enum TextItem: CaseIterable { case machInf, thetaS, thetaC, shockWave, mc, halfCone }

    /// What is painted behind a label or arrow, to hide the hatching.
    public enum Fill { case none, panel, white }

    public struct Point: Equatable {
        public let x, y: Double
        public init(_ x: Double, _ y: Double) {
            self.x = x
            self.y = y
        }
    }

    /// A straight line.
    public struct Line {
        public let x1, y1, x2, y2, width: Double
    }

    /// An arc around the cone tip from the axis to `angle`, ending in an arrowhead.
    public struct Arc {
        public let radius, angle: Double
        /// The angle where the stroke stops, so that it doesn't blunt the arrowhead.
        public let strokeAngle: Double
    }

    /// A piece of text in a box centered at (x, y) and turned by `angle`.
    public struct Label {
        public let text: TextItem
        public let x, y, width, height, angle: Double
        public let fill: Fill
        /// True if the words are all on one line.
        public let oneLine: Bool

        /// The four corners of the box, grown by `margin`.
        public func corners(_ margin: Double) -> [Point] {
            ConeDrawing.box(x, y, width + 2 * margin, height + 2 * margin, angle)
        }
    }

    /// A filled area behind an arrow inside the cone.
    public struct Mask {
        public let points: [Point]
        public let fill: Fill
    }

    /// The angles that are drawn, in radians.
    public let thetaC, thetaS: Double
    /// True if this is the example rather than the user's angles.
    public let isExample: Bool
    /// The axis, cone surface, cone base, shock and arrow shafts.
    public private(set) var lines: [Line] = []
    /// The hatching of the cone.
    public private(set) var hatching: [Line] = []
    /// The arcs showing the angles.
    public private(set) var arcs: [Arc] = []
    /// Triangles.
    public private(set) var arrowheads: [[Point]] = []
    /// Areas to fill before drawing anything over the hatching.
    public private(set) var masks: [Mask] = []
    /// The labels that fit.
    public private(set) var labels: [Label] = []
    /// The corners of the cone as drawn (empty for a zero cone angle).
    public private(set) var cone: [Point] = []
    /// The line segments that a label may not touch.
    public private(set) var obstacles: [(Point, Point)] = []

    private var surfaceLength = 0.0             // Length of the cone surface as drawn.

    /// Creates the drawing for the given angles (radians, nil if unknown). If they aren't both
    /// known, or can't be those of a cone and its shock, the drawing is of an example.
    public init(thetaC: Double?, thetaS: Double?) {
        let c = thetaC ?? .nan, s = thetaS ?? .nan
        // The comparisons are all false for NaN.
        let valid = c >= 0 && c < .pi / 2 && s > c && s <= .pi / 2 + 1e-9
        isExample = !valid
        self.thetaC = valid ? (c < 1e-6 ? 0 : c) : Self.exampleThetaC
        self.thetaS = valid ? min(s, .pi / 2) : Self.exampleThetaS

        buildLines()
        buildArcs()
        buildHatching()

        placeMachInf()
        placeThetaS()
        placeThetaC()
        placeShockWave()
        placeMc()
        placeHalfCone()
    }

    /// The named label, or nil if it didn't fit.
    public func label(_ text: TextItem) -> Label? {
        labels.first { $0.text == text }
    }

    // MARK: Lines, arcs and hatching

    private mutating func addLine(_ x1: Double, _ y1: Double, _ x2: Double, _ y2: Double,
                                  _ width: Double) {
        lines.append(Line(x1: x1, y1: y1, x2: x2, y2: y2, width: width))
        obstacles.append((Point(x1, y1), Point(x2, y2)))
    }

    private mutating func buildLines() {
        let (tipX, tipY, baseX) = (Self.tipX, Self.tipY, Self.baseX)
        addLine(1, tipY, Self.right, tipY, 1.2)             // Axis.

        if thetaC > 0 {
            let slope = tan(thetaC)
            let run = baseX - tipX
            if run * slope <= tipY - Self.coneTop {
                let y = tipY - run * slope
                cone = [Point(tipX, tipY), Point(baseX, y), Point(baseX, tipY)]
                addLine(tipX, tipY, baseX, y, 2.6)
                addLine(baseX, y, baseX, tipY, 2.6)
                surfaceLength = run / cos(thetaC)
            } else {
                // A steep cone runs off the top of the drawing.
                let x = tipX + (tipY - Self.coneTop) / slope
                cone = [Point(tipX, tipY), Point(x, Self.coneTop), Point(baseX, Self.coneTop),
                        Point(baseX, tipY)]
                addLine(tipX, tipY, x, Self.coneTop, 2.6)
                addLine(baseX, Self.coneTop, baseX, tipY, 2.6)
                surfaceLength = (tipY - Self.coneTop) / sin(thetaC)
            }
        }

        // The shock wave.
        var length = (tipY - Self.shockTop) / sin(thetaS)
        if cos(thetaS) > 1e-9 {
            length = min(length, (Self.shockRight - tipX) / cos(thetaS))
        }
        addLine(tipX, tipY, tipX + length * cos(thetaS), tipY - length * sin(thetaS), 1.8)

        // The free-stream arrow.
        addLine(34, 77, 111.6, 77, 1.3)
        arrowheads.append([Point(118, 77), Point(110.49, 79.74), Point(110.49, 74.26)])
    }

    private mutating func buildArcs() {
        addArc(Self.shockArc, thetaS)
        if thetaC > 0 {
            addArc(Self.coneArc, thetaC)
        }
    }

    /// Adds an arc from the axis to the line at `angle`.
    private mutating func addArc(_ radius: Double, _ angle: Double) {
        // Shorten the arrowhead for very small angles so that it stays above the axis.
        let head = min(9, 0.75 * radius * angle)
        let halfWidth = 0.3 * head
        let base = angle - head / radius
        arrowheads.append([Self.polar(radius, angle), Self.polar(radius + halfWidth, base),
                           Self.polar(radius - halfWidth, base)])
        arcs.append(Arc(radius: radius, angle: angle, strokeAngle: angle - 0.8 * head / radius))

        let pieces = 16
        var last = Self.polar(radius, 0)
        for i in 1...pieces {
            let next = Self.polar(radius, angle * Double(i) / Double(pieces))
            obstacles.append((last, next))
            last = next
        }
    }

    /// Lines at 45 degrees (down and to the right), clipped to the cone.
    private mutating func buildHatching() {
        if cone.isEmpty { return }
        // Each line is x - y = c, or the points (c + t, t).
        for c in stride(from: -7 - 20 * Self.hatchSpacing, to: Self.baseX, by: Self.hatchSpacing) {
            var low = 0.0, high = Self.height
            var inside = true
            for i in cone.indices {
                let a = cone[i], b = cone[(i + 1) % cone.count]
                let ex = b.x - a.x, ey = b.y - a.y
                // The cone's corners run clockwise on the screen: inside is where
                // ex*(y - ay) - ey*(x - ax) >= 0.
                let offset = ex * (0 - a.y) - ey * (c - a.x)
                let rate = ex - ey
                if abs(rate) < 1e-12 {
                    if offset < 0 { inside = false }
                } else if rate > 0 {
                    low = max(low, -offset / rate)
                } else {
                    high = min(high, -offset / rate)
                }
            }
            if inside && high - low > 1 {
                hatching.append(Line(x1: c + low, y1: low, x2: c + high, y2: high, width: 0.8))
            }
        }
    }

    // MARK: Labels. Each takes the first of its positions where it fits.

    /// Where a label must be relative to the cone.
    private enum Region { case inside, outside }

    private mutating func placeMachInf() {
        _ = tryLabel(Label(text: .machInf, x: 76, y: 66, width: 48, height: 15, angle: 0,
                           fill: .none, oneLine: true), .outside)
    }

    private mutating func placeThetaS() {
        // Between the cone and the shock.
        for r in [100.0, 125, 65, 150] {
            if tryPolar(.thetaS, r, (thetaC + thetaS) / 2, 15, 18) { return }
        }
        // Just outside the shock.
        for r in [100.0, 125, 65, 150, 180, 40, 210, 240] {
            if tryPolar(.thetaS, r, beyondShock(r), 15, 18) { return }
        }
    }

    private mutating func placeThetaC() {
        if thetaC == 0 { return }
        // Inside the cone on a white box, to the right of the cone angle's arc.
        for r in [161.0, 175, 120] {
            let p = Self.polar(r, 0.4 * thetaC)
            if tryLabel(Label(text: .thetaC, x: p.x, y: min(p.y, 138), width: 19, height: 20,
                              angle: 0, fill: .white, oneLine: true), .inside) { return }
        }
        // Beside the arc, just above the cone.
        for r in [146.0, 170, 125, 195] {
            if tryPolar(.thetaC, r, thetaC + asin(11 / r), 15, 18) { return }
        }
        // To the right of the base of the cone.
        let middle = min(Self.tipY - (Self.baseX - Self.tipX) * tan(thetaC) / 2, 139)
        for i in 0..<11 {
            if tryLabel(Label(text: .thetaC, x: 442, y: middle - 12 * Double(i), width: 15, height: 18,
                              angle: 0, fill: .none, oneLine: true), .outside) { return }
        }
        // Above the shock.
        for r in [146.0, 175, 200, 60, 230, 120, 260] {
            if tryPolar(.thetaC, r, beyondShock(r), 15, 18) { return }
        }
    }

    /// The angle at which an angle's label, this far from the tip, just clears the shock.
    private func beyondShock(_ radius: Double) -> Double {
        let across = (15 * sin(thetaS) + 18 * abs(cos(thetaS))) / 2 + Self.clearance + 1.5
        return thetaS + asin(across / radius)
    }

    /// Tries a label outside the cone at a polar position from the cone tip.
    private mutating func tryPolar(_ text: TextItem, _ radius: Double, _ angle: Double,
                                   _ width: Double, _ height: Double) -> Bool {
        let p = Self.polar(radius, angle)
        return tryLabel(Label(text: text, x: p.x, y: p.y, width: width, height: height, angle: 0,
                              fill: .none, oneLine: true), .outside)
    }

    private mutating func placeShockWave() {
        let ux = cos(thetaS), uy = -sin(thetaS)
        // Along the shock, on the upstream side.
        for offset in [12.0, 26] {
            for d in [115.0, 150, 175, 200, 90, 230, 60] {
                let x = Self.tipX + d * ux + offset * uy
                let y = Self.tipY + d * uy - offset * ux
                if tryLabel(Label(text: .shockWave, x: x, y: y, width: 76, height: 14, angle: thetaS,
                                  fill: .none, oneLine: true), .outside) { return }
            }
        }
    }

    /// The cone surface Mach number, with an arrow parallel to the surface.
    private mutating func placeMc() {
        if thetaC == 0 { return }
        let length = min(84, 0.4 * surfaceLength)
        if length < 40 { return }
        let ux = cos(thetaC), uy = -sin(thetaC)
        // Above the surface (side = 1), else inside the cone (side = -1).
        for side in [1.0, -1] {
            for fraction in [0.79, 0.65, 0.88, 0.5] {
                let s = fraction * surfaceLength
                let start = s - length / 2, end = s + length / 2
                let tail = along(start, 8 * side)
                let head = along(end, 8 * side)
                let neck = along(end - 6.4, 8 * side)
                let middle = along(s, 19 * side)
                let label = Label(text: .mc, x: middle.x, y: middle.y, width: 20, height: 14,
                                  angle: thetaC, fill: .none, oneLine: true)

                // Inside the cone, one white box holds both the arrow and the text.
                let center = along(s, side > 0 ? 8 : -15.25)
                let area = Self.box(center.x, center.y, length + 2, side > 0 ? 7 : 21.5, thetaC)
                let region: Region = side > 0 ? .outside : .inside
                if !fits(label.corners(Self.clearance), region) || !fits(area, region) { continue }

                labels.append(label)
                if side < 0 {
                    masks.append(Mask(points: area, fill: .white))
                }
                addLine(tail.x, tail.y, neck.x, neck.y, 1.3)
                arrowheads.append([head, Point(neck.x + 2.7 * uy, neck.y - 2.7 * ux),
                                   Point(neck.x - 2.7 * uy, neck.y + 2.7 * ux)])
                return
            }
        }
    }

    /// The point `s` along the cone surface and `offset` outward from it.
    private func along(_ s: Double, _ offset: Double) -> Point {
        Point(Self.tipX + s * cos(thetaC) - offset * sin(thetaC),
              Self.tipY - s * sin(thetaC) - offset * cos(thetaC))
    }

    private mutating func placeHalfCone() {
        if thetaC == 0 { return }
        // On two lines, as in the original diagram.
        for y in [127.0, 122, 134, 100, 75, 50] {
            for x in [375.0, 385, 360, 345, 330, 300] {
                if tryLabel(Label(text: .halfCone, x: x, y: y, width: 90, height: 32, angle: 0,
                                  fill: .panel, oneLine: false), .inside) { return }
            }
        }
        // On one line.
        for y in [138.0, 134, 125, 110, 90] {
            for x in [350.0, 340, 330, 320] {
                if tryLabel(Label(text: .halfCone, x: x, y: y, width: 152, height: 15, angle: 0,
                                  fill: .panel, oneLine: true), .inside) { return }
            }
        }
    }

    /// Adds the label if it fits and returns true if it did.
    private mutating func tryLabel(_ label: Label, _ region: Region) -> Bool {
        if !fits(label.corners(Self.clearance), region) { return false }
        labels.append(label)
        return true
    }

    /// True if a box is within the drawing, on the given side of the cone's outline and clear of
    /// all the lines and labels.
    private func fits(_ box: [Point], _ region: Region) -> Bool {
        for p in box where p.x < 0 || p.x > Self.width || p.y < 0 || p.y > Self.height {
            return false
        }
        if region == .inside {
            for p in box where !Self.contains(cone, p.x, p.y) {
                return false
            }
        } else if !cone.isEmpty {
            let x = (box[0].x + box[2].x) / 2, y = (box[0].y + box[2].y) / 2
            if Self.contains(cone, x, y) { return false }
        }
        for segment in obstacles where Self.touches(box, segment) {
            return false
        }
        for other in labels where Self.overlap(box, other.corners(0)) {
            return false
        }
        return true
    }

    // MARK: Plane geometry

    /// The point at a distance and angle from the cone tip.
    private static func polar(_ radius: Double, _ angle: Double) -> Point {
        Point(tipX + radius * cos(angle), tipY - radius * sin(angle))
    }

    /// The corners of a box centered at (x, y) and turned counterclockwise by angle.
    private static func box(_ x: Double, _ y: Double, _ width: Double, _ height: Double,
                            _ angle: Double) -> [Point] {
        let ux = cos(angle) * width / 2, uy = -sin(angle) * width / 2
        let vx = sin(angle) * height / 2, vy = cos(angle) * height / 2
        return [Point(x - ux - vx, y - uy - vy), Point(x + ux - vx, y + uy - vy),
                Point(x + ux + vx, y + uy + vy), Point(x - ux + vx, y - uy + vy)]
    }

    /// True if the point is inside the convex polygon (corners clockwise on the screen).
    static func contains(_ polygon: [Point], _ x: Double, _ y: Double) -> Bool {
        for i in polygon.indices {
            let a = polygon[i], b = polygon[(i + 1) % polygon.count]
            if (b.x - a.x) * (y - a.y) - (b.y - a.y) * (x - a.x) < 0 { return false }
        }
        return !polygon.isEmpty
    }

    /// True if the segment crosses or is inside the box.
    static func touches(_ box: [Point], _ segment: (Point, Point)) -> Bool {
        overlap(box, [segment.0, segment.1])
    }

    /// True if two convex shapes overlap (separating axis test).
    static func overlap(_ a: [Point], _ b: [Point]) -> Bool {
        !separated(a, b, a) && !separated(a, b, b)
    }

    /// True if a normal of one of the sides of `sides` separates a from b.
    private static func separated(_ a: [Point], _ b: [Point], _ sides: [Point]) -> Bool {
        for i in sides.indices {
            let p = sides[i], q = sides[(i + 1) % sides.count]
            let nx = q.y - p.y, ny = p.x - q.x
            var aMin = Double.greatestFiniteMagnitude, aMax = -Double.greatestFiniteMagnitude
            var bMin = Double.greatestFiniteMagnitude, bMax = -Double.greatestFiniteMagnitude
            for point in a {
                let d = nx * point.x + ny * point.y
                aMin = min(aMin, d)
                aMax = max(aMax, d)
            }
            for point in b {
                let d = nx * point.x + ny * point.y
                bMin = min(bMin, d)
                bMax = max(bMax, d)
            }
            if aMax < bMin || bMax < aMin { return true }
        }
        return false
    }
}
