/**
*  SupersonicCone  -- A Java application that calculates flow properties for a cone in supersonic flow.
*  Copyright (C) 2004-2026, Joseph A. Huwaldt
*
*  This program is free software; you can redistribute it and/or
*  modify it under the terms of the GNU General Public License
*  as published by the Free Software Foundation; either version 3
*  of the License, or (at your option) any later version.
*  
*  This program is distributed in the hope that it will be useful,
*  but WITHOUT ANY WARRANTY; without even the implied warranty of
*  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
*  GNU General Public License for more details.
*
*  You should have received a copy of the GNU General Public License
*  along with this program.  If not, see <https://www.gnu.org/licenses/>.
**/
import jahuwaldt.js.ParamTools.AutoParam;
import jahuwaldt.js.ParamTools.ParamDatabase;
import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.Arc2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import static java.lang.Math.*;
import java.text.MessageFormat;
import java.util.Observer;
import java.util.ResourceBundle;
import javax.accessibility.AccessibleContext;
import javax.accessibility.AccessibleRole;
import javax.measure.unit.SI;
import javax.measure.unit.Unit;
import javax.swing.JComponent;


/**
*  Draws the cone and its shock wave with the angles held by the "thetaC" and "thetaS"
*  parameters, or a gray example until both are known. The geometry is in ConeDrawing.
*
*  @author   Joseph A. Huwaldt  Date: December 23, 2026
*  @version  December 23, 2026
**/
@SuppressWarnings("serial")
public class ConeDiagram extends JComponent {
	
	private static final String FONT = Font.SERIF;
	private static final Color EXAMPLE_COLOR = new Color(128, 128, 128);
	
	private final transient AutoParam<?> _thetaC, _thetaS;
	private final transient ResourceBundle _bundle;
	
	/** Keeps a reference to the observer for as long as this component exists. */
	private final transient Observer _observer = (source, arg) -> repaint();
	
	
	/**
	*  Creates a diagram that follows the parameters in a database.
	*
	*  @param db      The database created by ConeParams.build().
	*  @param bundle  The application's string resources.
	**/
	public ConeDiagram(ParamDatabase db, ResourceBundle bundle) {
		_thetaC = (AutoParam<?>)db.get("thetaC");
		_thetaS = (AutoParam<?>)db.get("thetaS");
		_bundle = bundle;
		
		//	Repaint when either angle changes. The angles are read when painting, after
		//	all the parameters have been updated.
		for (String label : ConeParams.INPUTS)
			((AutoParam<?>)db.get(label)).addObserver(_observer);
		
		Dimension size = new Dimension((int)ConeDrawing.WIDTH, (int)ConeDrawing.HEIGHT);
		setPreferredSize(size);
		setMinimumSize(new Dimension(size.width / 2, size.height / 2));
	}
	
	/** The drawing of the current angles. */
	ConeDrawing drawing() {
		return new ConeDrawing(radians(_thetaC), radians(_thetaS));
	}
	
	@SuppressWarnings("unchecked")
	private static double radians(AutoParam<?> param) {
		return param.isDefined() ? param.get().doubleValue((Unit)SI.RADIAN) : Double.NaN;
	}
	
	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = (Graphics2D)g.create();
		try {
			//	Shrink to fit if need be, but never enlarge, and center.
			double scale = min(1, min(getWidth() / ConeDrawing.WIDTH, getHeight() / ConeDrawing.HEIGHT));
			g2.translate((getWidth() - scale * ConeDrawing.WIDTH) / 2,
					(getHeight() - scale * ConeDrawing.HEIGHT) / 2);
			g2.scale(scale, scale);
			paint(g2, drawing(), getForeground(), getBackground(), _bundle);
		} finally {
			g2.dispose();
		}
	}
	
	/**
	*  Paints a drawing in a graphics context scaled to the drawing's units.
	**/
	static void paint(Graphics2D g2, ConeDrawing drawing, Color foreground, Color background,
			ResourceBundle bundle) {
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
		g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
		g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g2.clipRect(0, 0, (int)ConeDrawing.WIDTH, (int)ConeDrawing.HEIGHT);
		
		Color ink = drawing.isExample() ? EXAMPLE_COLOR : foreground;
		//	A white box, or black where the foreground is light.
		boolean darkInk = foreground.getRed() + foreground.getGreen() + foreground.getBlue() < 384;
		Color white = darkInk ? Color.WHITE : Color.BLACK;
		
		g2.setColor(ink);
		for (ConeDrawing.Line line : drawing.hatching())
			draw(g2, line);
		
		//	Clear the hatching from behind the labels inside the cone.
		for (ConeDrawing.Mask mask : drawing.masks()) {
			g2.setColor(mask.fill == ConeDrawing.Fill.WHITE ? white : background);
			g2.fill(polygon(mask.points));
		}
		for (ConeDrawing.Label label : drawing.labels()) {
			if (label.fill == ConeDrawing.Fill.NONE)
				continue;
			g2.setColor(label.fill == ConeDrawing.Fill.WHITE ? white : background);
			g2.fill(polygon(label.corners(0)));
		}
		
		g2.setColor(ink);
		for (ConeDrawing.Line line : drawing.lines())
			draw(g2, line);
		g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
		for (ConeDrawing.Arc arc : drawing.arcs()) {
			double r = arc.radius;
			g2.draw(new Arc2D.Double(ConeDrawing.TIP_X - r, ConeDrawing.TIP_Y - r, 2 * r, 2 * r,
					0, toDegrees(arc.strokeAngle), Arc2D.OPEN));
		}
		for (double[][] head : drawing.arrowheads())
			g2.fill(polygon(head));
		for (ConeDrawing.Label label : drawing.labels())
			draw(g2, label, bundle);
	}
	
	private static void draw(Graphics2D g2, ConeDrawing.Line line) {
		g2.setStroke(new BasicStroke((float)line.width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		g2.draw(new Line2D.Double(line.x1, line.y1, line.x2, line.y2));
	}
	
	private static Path2D polygon(double[][] points) {
		Path2D path = new Path2D.Double();
		path.moveTo(points[0][0], points[0][1]);
		for (int i = 1; i < points.length; ++i)
			path.lineTo(points[i][0], points[i][1]);
		path.closePath();
		return path;
	}
	
	/** A piece of a label in one font, lowered by {@code drop}. */
	private static class Run {
		final String text;
		final Font font;
		final float drop;
		Run(String text, int style, float size, float drop) {
			this.text = text;
			this.font = new Font(FONT, style, 1).deriveFont(size);
			this.drop = drop;
		}
	}
	
	/** The lines of text of a label. */
	private static Run[][] runs(ConeDrawing.Label label, ResourceBundle bundle) {
		switch (label.text) {
			case MACH_INF:
				return new Run[][] { { new Run("M", Font.ITALIC, 15, 0), new Run("\u221E", Font.PLAIN, 11, 3),
						new Run(" > 1", Font.PLAIN, 15, 0) } };
			case THETA_S:
				return new Run[][] { { new Run("\u03B8", Font.ITALIC, 16, 0), new Run("s", Font.ITALIC, 11, 3) } };
			case THETA_C:
				return new Run[][] { { new Run("\u03B8", Font.ITALIC, 16, 0), new Run("c", Font.ITALIC, 11, 3) } };
			case MC:
				return new Run[][] { { new Run("M", Font.ITALIC, 15, 0), new Run("c", Font.ITALIC, 11, 3) } };
			case SHOCK_WAVE:
				return new Run[][] { { new Run(bundle.getString("shockWaveTxt"), Font.BOLD, 14, 0) } };
			default:
				String first = bundle.getString("semiInfiniteTxt");
				String second = bundle.getString("halfConeTxt");
				if (label.oneLine)
					return new Run[][] { { new Run(first + " " + second, Font.BOLD, 14, 0) } };
				return new Run[][] { { new Run(first, Font.BOLD, 14, 0) }, { new Run(second, Font.BOLD, 14, 0) } };
		}
	}
	
	/** Centers a label's text in its box, narrowing it if this font is too wide for it. */
	private static void draw(Graphics2D g2, ConeDrawing.Label label, ResourceBundle bundle) {
		Graphics2D g = (Graphics2D)g2.create();
		try {
			g.translate(label.x, label.y);
			g.rotate(-label.angle);
			Run[][] lines = runs(label, bundle);
			double lineHeight = 16;
			for (int i = 0; i < lines.length; ++i) {
				double width = 0;
				for (Run run : lines[i])
					width += new TextLayout(run.text, run.font, g.getFontRenderContext()).getAdvance();
				Graphics2D line = (Graphics2D)g.create();
				line.translate(0, (i - (lines.length - 1) / 2.0) * lineHeight);
				line.scale(min(1, label.width / width), 1);
				float x = (float)(-width / 2);
				for (Run run : lines[i]) {
					TextLayout layout = new TextLayout(run.text, run.font, line.getFontRenderContext());
					layout.draw(line, x, 4.5f + run.drop);		//	Baseline below the center.
					x += layout.getAdvance();
				}
				line.dispose();
			}
		} finally {
			g.dispose();
		}
	}
	
	/** What a screen reader says about the diagram. */
	String description() {
		ConeDrawing drawing = drawing();
		if (drawing.isExample())
			return _bundle.getString("diagramExampleTxt");
		return MessageFormat.format(_bundle.getString("diagramAnglesTxt"),
				toDegrees(drawing.thetaC()), toDegrees(drawing.thetaS()));
	}
	
	@Override
	public AccessibleContext getAccessibleContext() {
		if (accessibleContext == null) {
			accessibleContext = new AccessibleJComponent() {
				@Override
				public AccessibleRole getAccessibleRole() {
					return AccessibleRole.ICON;
				}
				@Override
				public String getAccessibleDescription() {
					return description();
				}
			};
		}
		return accessibleContext;
	}
	
}
