import SwiftUI
import ParamTools

/// Draws the cone and its shock wave with the angles held by the "thetaC" and "thetaS"
/// parameters, or a gray example until both are known. The geometry is in `ConeDrawing`.
/// (Java: `ConeDiagram`.)
struct ConeDiagram: View {
    @ObservedObject var thetaC: Param
    @ObservedObject var thetaS: Param
    /// The color behind the diagram.
    let panel: Color

    var body: some View {
        ConeCanvas(drawing: ConeDrawing(thetaC: thetaC.quantity?.value(in: UnitAngle.radians),
                                        thetaS: thetaS.quantity?.value(in: UnitAngle.radians)),
                   panel: panel)
    }
}

/// Paints a `ConeDrawing`, scaled to the width it is given.
struct ConeCanvas: View {
    let drawing: ConeDrawing
    let panel: Color
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        Canvas { context, size in
            var context = context
            let scale = size.width / ConeDrawing.width
            context.scaleBy(x: scale, y: scale)
            paint(context)
        }
        .aspectRatio(ConeDrawing.width / ConeDrawing.height, contentMode: .fit)
        .accessibilityElement()
        .accessibilityLabel(description)
    }

    /// What VoiceOver says about the diagram.
    private var description: String {
        if drawing.isExample {
            return "Example of a semi-infinite cone with its conical shock wave"
        }
        let style = FloatingPointFormatStyle<Double>.number.precision(.fractionLength(0...2))
        let cone = (drawing.thetaC * 180 / .pi).formatted(style)
        let shock = (drawing.thetaS * 180 / .pi).formatted(style)
        return "Cone with a half-angle of \(cone) degrees and a shock angle of \(shock) degrees"
    }

    private func paint(_ context: GraphicsContext) {
        let ink: Color = drawing.isExample ? .gray : .primary
        let white: Color = colorScheme == .dark ? .black : .white
        func color(_ fill: ConeDrawing.Fill) -> Color { fill == .white ? white : panel }

        for line in drawing.hatching {
            stroke(line, ink, in: context)
        }

        // Clear the hatching from behind the labels inside the cone.
        for mask in drawing.masks {
            context.fill(polygon(mask.points), with: .color(color(mask.fill)))
        }
        for label in drawing.labels where label.fill != .none {
            context.fill(polygon(label.corners(0)), with: .color(color(label.fill)))
        }

        for line in drawing.lines {
            stroke(line, ink, in: context)
        }
        for arc in drawing.arcs {
            var path = Path()
            // With y down, a negative angle is above the axis.
            path.addArc(center: CGPoint(x: ConeDrawing.tipX, y: ConeDrawing.tipY), radius: arc.radius,
                        startAngle: .zero, endAngle: .radians(-arc.strokeAngle), clockwise: true)
            context.stroke(path, with: .color(ink), lineWidth: 1.3)
        }
        for head in drawing.arrowheads {
            context.fill(polygon(head), with: .color(ink))
        }
        for label in drawing.labels {
            draw(label, ink, in: context)
        }
    }

    private func stroke(_ line: ConeDrawing.Line, _ ink: Color, in context: GraphicsContext) {
        var path = Path()
        path.move(to: CGPoint(x: line.x1, y: line.y1))
        path.addLine(to: CGPoint(x: line.x2, y: line.y2))
        context.stroke(path, with: .color(ink),
                       style: StrokeStyle(lineWidth: line.width, lineCap: .round, lineJoin: .round))
    }

    private func polygon(_ points: [ConeDrawing.Point]) -> Path {
        var path = Path()
        path.addLines(points.map { CGPoint(x: $0.x, y: $0.y) })
        path.closeSubpath()
        return path
    }

    /// A piece of a label in one font, lowered by `drop`.
    private struct Run {
        let text: Text
        let drop: Double

        init(_ string: String, _ size: Double, italic: Bool = false, bold: Bool = false,
             drop: Double = 0) {
            var text = Text(verbatim: string).font(.custom("Times New Roman", fixedSize: size))
            if italic { text = text.italic() }
            if bold { text = text.bold() }
            self.text = text
            self.drop = drop
        }
    }

    /// The lines of text of a label.
    private func runs(_ label: ConeDrawing.Label) -> [[Run]] {
        switch label.text {
        case .machInf:
            return [[Run("M", 15, italic: true), Run("∞", 11, drop: 3), Run(" > 1", 15)]]
        case .thetaS:
            return [[Run("θ", 16, italic: true), Run("s", 11, italic: true, drop: 3)]]
        case .thetaC:
            return [[Run("θ", 16, italic: true), Run("c", 11, italic: true, drop: 3)]]
        case .mc:
            return [[Run("M", 15, italic: true), Run("c", 11, italic: true, drop: 3)]]
        case .shockWave:
            return [[Run("Shock Wave", 14, bold: true)]]
        case .halfCone:
            if label.oneLine {
                return [[Run("Semi-Infinite Half-Cone", 14, bold: true)]]
            }
            return [[Run("Semi-Infinite", 14, bold: true)], [Run("Half-Cone", 14, bold: true)]]
        }
    }

    /// Centers a label's text in its box, narrowing it if this font is too wide for it.
    private func draw(_ label: ConeDrawing.Label, _ ink: Color, in context: GraphicsContext) {
        var context = context
        context.translateBy(x: label.x, y: label.y)
        context.rotate(by: .radians(-label.angle))
        let lines = runs(label)
        let lineHeight = 16.0
        let room = CGSize(width: 1000, height: 1000)
        for (i, line) in lines.enumerated() {
            let resolved = line.map { context.resolve($0.text.foregroundColor(ink)) }
            let sizes = resolved.map { $0.measure(in: room) }
            let width = sizes.reduce(0) { $0 + $1.width }
            var lineContext = context
            lineContext.translateBy(x: 0, y: (Double(i) - Double(lines.count - 1) / 2) * lineHeight)
            lineContext.scaleBy(x: min(1, label.width / width), y: 1)
            var x = -width / 2
            for (j, text) in resolved.enumerated() {
                // The baseline is below the center of the box.
                let y = 4.5 + line[j].drop - text.firstBaseline(in: sizes[j])
                lineContext.draw(text, at: CGPoint(x: x, y: y), anchor: .topLeading)
                x += sizes[j].width
            }
        }
    }
}
