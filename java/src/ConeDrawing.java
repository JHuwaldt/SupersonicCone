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
import static java.lang.Math.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;


/**
*  The geometry of the diagram of a cone and its conical shock wave, with both angles
*  drawn at their true size. There is no drawing code here: {@code ConeDiagram} paints it.
*  The Swift version's {@code ConeDrawing.swift} is a port of this file.
*
*  <p>  Coordinates are in a drawing WIDTH by HEIGHT units with x to the right and
*       y down.  Angles are in radians, counterclockwise from the cone axis.  </p>
*
*  @author   Joseph A. Huwaldt  Date: December 23, 2026
*  @version  December 23, 2026
**/
public final class ConeDrawing {

	/** The size of the drawing. */
	public static final double WIDTH = 451, HEIGHT = 160;

	/** The tip of the cone. */
	public static final double TIP_X = 143, TIP_Y = 150;

	/** Where the cone is cut off on the right. */
	public static final double BASE_X = 432;

	/** The radii of the arcs showing the shock angle and the cone angle. */
	public static final double SHOCK_ARC = 82, CONE_ARC = 146;

	/** The angles of the example shown until both angles are known. */
	public static final double EXAMPLE_THETA_C = atan(82./289.), EXAMPLE_THETA_S = atan(142./150.);

	private static final double CONE_TOP = 2;			//	Highest point of the cone surface.
	private static final double SHOCK_TOP = 8;			//	Highest point of the shock.
	private static final double RIGHT = 450;			//	Right end of the axis.
	private static final double SHOCK_RIGHT = 425;		//	Leaves room to label beside the base.
	private static final double CLEARANCE = 1;			//	Space between a label and a line.
	private static final double HATCH_SPACING = 8;

	/** The text labels of the drawing. */
	public enum Text { MACH_INF, THETA_S, THETA_C, SHOCK_WAVE, MC, HALF_CONE }

	/** What is painted behind a label or arrow, to hide the hatching. */
	public enum Fill { NONE, PANEL, WHITE }

	/** A straight line. */
	public static final class Line {
		public final double x1, y1, x2, y2, width;
		Line(double x1, double y1, double x2, double y2, double width) {
			this.x1 = x1;	this.y1 = y1;	this.x2 = x2;	this.y2 = y2;	this.width = width;
		}
	}

	/** An arc around the cone tip from the axis to {@code angle}, ending in an arrowhead. */
	public static final class Arc {
		public final double radius, angle;
		/** The angle where the stroke stops, so that it doesn't blunt the arrowhead. */
		public final double strokeAngle;
		Arc(double radius, double angle, double strokeAngle) {
			this.radius = radius;	this.angle = angle;		this.strokeAngle = strokeAngle;
		}
	}

	/** A piece of text in a box centered at (x, y) and turned by {@code angle}. */
	public static final class Label {
		public final Text text;
		public final double x, y, width, height, angle;
		public final Fill fill;
		/** True if the words are all on one line. */
		public final boolean oneLine;
		Label(Text text, double x, double y, double width, double height, double angle,
				Fill fill, boolean oneLine) {
			this.text = text;	this.x = x;		this.y = y;			this.width = width;
			this.height = height;				this.angle = angle;	this.fill = fill;
			this.oneLine = oneLine;
		}

		/** The four corners of the box, as {x, y} pairs, grown by {@code margin}. */
		public double[][] corners(double margin) {
			return box(x, y, width + 2 * margin, height + 2 * margin, angle);
		}
	}

	/** A filled area behind an arrow inside the cone. */
	public static final class Mask {
		public final double[][] points;
		public final Fill fill;
		Mask(double[][] points, Fill fill) { this.points = points; this.fill = fill; }
	}

	private final double _thetaC, _thetaS;
	private final boolean _example;
	private final List<Line> _lines = new ArrayList<>();
	private final List<Line> _hatching = new ArrayList<>();
	private final List<Arc> _arcs = new ArrayList<>();
	private final List<double[][]> _arrowheads = new ArrayList<>();
	private final List<Mask> _masks = new ArrayList<>();
	private final List<Label> _labels = new ArrayList<>();
	private final List<double[]> _obstacles = new ArrayList<>();	//	{x1, y1, x2, y2}
	private double[][] _cone = new double[0][];		//	Corners of the cone as drawn.
	private double _surfaceLength = 0;				//	Length of the cone surface as drawn.


	/**
	*  Creates the drawing for the given angles. If they aren't both known, or can't be
	*  those of a cone and its shock, the drawing is of an example.
	*
	*  @param thetaC  The cone half-angle in radians, or NaN if unknown.
	*  @param thetaS  The shock angle in radians, or NaN if unknown.
	**/
	public ConeDrawing(double thetaC, double thetaS) {
		//	The comparisons are all false for NaN.
		boolean valid = thetaC >= 0 && thetaC < PI / 2 && thetaS > thetaC && thetaS <= PI / 2 + 1e-9;
		_example = !valid;
		_thetaC = valid ? (thetaC < 1e-6 ? 0 : thetaC) : EXAMPLE_THETA_C;
		_thetaS = valid ? min(thetaS, PI / 2) : EXAMPLE_THETA_S;

		buildLines();
		buildArcs();
		buildHatching();

		placeMachInf();
		placeThetaS();
		placeThetaC();
		placeShockWave();
		placeMc();
		placeHalfCone();
	}

	/** The cone half-angle that is drawn, in radians. */
	public double thetaC() { return _thetaC; }

	/** The shock angle that is drawn, in radians. */
	public double thetaS() { return _thetaS; }

	/** True if this is the example rather than the user's angles. */
	public boolean isExample() { return _example; }

	/** The axis, cone surface, cone base, shock and arrow shafts. */
	public List<Line> lines() { return Collections.unmodifiableList(_lines); }

	/** The hatching of the cone. */
	public List<Line> hatching() { return Collections.unmodifiableList(_hatching); }

	/** The arcs showing the angles. */
	public List<Arc> arcs() { return Collections.unmodifiableList(_arcs); }

	/** Triangles, as arrays of three {x, y} pairs. */
	public List<double[][]> arrowheads() { return Collections.unmodifiableList(_arrowheads); }

	/** Areas to fill before drawing anything over the hatching. */
	public List<Mask> masks() { return Collections.unmodifiableList(_masks); }

	/** The labels that fit. */
	public List<Label> labels() { return Collections.unmodifiableList(_labels); }

	/** The corners of the cone as drawn (empty for a zero cone angle). */
	public double[][] cone() { return _cone.clone(); }

	/** The named label, or null if it didn't fit. */
	public Label label(Text text) {
		for (Label label : _labels)
			if (label.text == text)
				return label;
		return null;
	}

	/** The line segments, as {x1, y1, x2, y2}, that a label may not touch. */
	public List<double[]> obstacles() { return Collections.unmodifiableList(_obstacles); }

	//-----------------------------------------------------------------------------------
	//	Lines, arcs and hatching.

	private void addLine(double x1, double y1, double x2, double y2, double width) {
		_lines.add(new Line(x1, y1, x2, y2, width));
		_obstacles.add(new double[] { x1, y1, x2, y2 });
	}

	private void buildLines() {
		addLine(1, TIP_Y, RIGHT, TIP_Y, 1.2);		//	Axis.

		if (_thetaC > 0) {
			double slope = tan(_thetaC);
			double run = BASE_X - TIP_X;
			if (run * slope <= TIP_Y - CONE_TOP) {
				double y = TIP_Y - run * slope;
				_cone = new double[][] { { TIP_X, TIP_Y }, { BASE_X, y }, { BASE_X, TIP_Y } };
				addLine(TIP_X, TIP_Y, BASE_X, y, 2.6);
				addLine(BASE_X, y, BASE_X, TIP_Y, 2.6);
				_surfaceLength = run / cos(_thetaC);
			} else {
				//	A steep cone runs off the top of the drawing.
				double x = TIP_X + (TIP_Y - CONE_TOP) / slope;
				_cone = new double[][] { { TIP_X, TIP_Y }, { x, CONE_TOP }, { BASE_X, CONE_TOP },
						{ BASE_X, TIP_Y } };
				addLine(TIP_X, TIP_Y, x, CONE_TOP, 2.6);
				addLine(BASE_X, CONE_TOP, BASE_X, TIP_Y, 2.6);
				_surfaceLength = (TIP_Y - CONE_TOP) / sin(_thetaC);
			}
		}

		//	The shock wave.
		double length = (TIP_Y - SHOCK_TOP) / sin(_thetaS);
		if (cos(_thetaS) > 1e-9)
			length = min(length, (SHOCK_RIGHT - TIP_X) / cos(_thetaS));
		addLine(TIP_X, TIP_Y, TIP_X + length * cos(_thetaS), TIP_Y - length * sin(_thetaS), 1.8);

		//	The free-stream arrow.
		addLine(34, 77, 111.6, 77, 1.3);
		_arrowheads.add(new double[][] { { 118, 77 }, { 110.49, 79.74 }, { 110.49, 74.26 } });
	}

	private void buildArcs() {
		addArc(SHOCK_ARC, _thetaS);
		if (_thetaC > 0)
			addArc(CONE_ARC, _thetaC);
	}

	/** Adds an arc from the axis to the line at {@code angle}. */
	private void addArc(double radius, double angle) {
		//	Shorten the arrowhead for very small angles so that it stays above the axis.
		double head = min(9, 0.75 * radius * angle);
		double halfWidth = 0.3 * head;
		double base = angle - head / radius;
		double[] tip = polar(radius, angle);
		double[] outer = polar(radius + halfWidth, base);
		double[] inner = polar(radius - halfWidth, base);
		_arrowheads.add(new double[][] { tip, outer, inner });
		_arcs.add(new Arc(radius, angle, angle - 0.8 * head / radius));

		int pieces = 16;
		double[] last = polar(radius, 0);
		for (int i = 1; i <= pieces; ++i) {
			double[] next = polar(radius, angle * i / pieces);
			_obstacles.add(new double[] { last[0], last[1], next[0], next[1] });
			last = next;
		}
	}

	/** Lines at 45 degrees (down and to the right), clipped to the cone. */
	private void buildHatching() {
		if (_cone.length == 0)
			return;
		//	Each line is x - y = c, or the points (c + t, t).
		for (double c = -7 - 20 * HATCH_SPACING; c < BASE_X; c += HATCH_SPACING) {
			double low = 0, high = HEIGHT;
			boolean inside = true;
			for (int i = 0; i < _cone.length; ++i) {
				double[] a = _cone[i], b = _cone[(i + 1) % _cone.length];
				double ex = b[0] - a[0], ey = b[1] - a[1];
				//	The cone's corners run clockwise on the screen: inside is where
				//	ex*(y - ay) - ey*(x - ax) >= 0.
				double offset = ex * (0 - a[1]) - ey * (c - a[0]);
				double rate = ex - ey;
				if (abs(rate) < 1e-12) {
					if (offset < 0)
						inside = false;
				} else if (rate > 0)
					low = max(low, -offset / rate);
				else
					high = min(high, -offset / rate);
			}
			if (inside && high - low > 1)
				_hatching.add(new Line(c + low, low, c + high, high, 0.8));
		}
	}

	//-----------------------------------------------------------------------------------
	//	Labels. Each takes the first of its positions where it fits.

	/** Where a label must be relative to the cone. */
	private enum Region { INSIDE, OUTSIDE }

	private void placeMachInf() {
		tryLabel(new Label(Text.MACH_INF, 76, 66, 48, 15, 0, Fill.NONE, true), Region.OUTSIDE);
	}

	private void placeThetaS() {
		//	Between the cone and the shock.
		for (double r : new double[] { 100, 125, 65, 150 })
			if (tryPolar(Text.THETA_S, r, (_thetaC + _thetaS) / 2, 15, 18))
				return;
		//	Just outside the shock.
		for (double r : new double[] { 100, 125, 65, 150, 180, 40, 210, 240 })
			if (tryPolar(Text.THETA_S, r, beyondShock(r), 15, 18))
				return;
	}

	private void placeThetaC() {
		if (_thetaC == 0)
			return;
		//	Inside the cone on a white box, to the right of the cone angle's arc.
		for (double r : new double[] { 161, 175, 120 }) {
			double[] p = polar(r, 0.4 * _thetaC);
			if (tryLabel(new Label(Text.THETA_C, p[0], min(p[1], 138), 19, 20, 0, Fill.WHITE, true),
					Region.INSIDE))
				return;
		}
		//	Beside the arc, just above the cone.
		for (double r : new double[] { 146, 170, 125, 195 })
			if (tryPolar(Text.THETA_C, r, _thetaC + asin(11 / r), 15, 18))
				return;
		//	To the right of the base of the cone.
		double middle = min(TIP_Y - (BASE_X - TIP_X) * tan(_thetaC) / 2, 139);
		for (int i = 0; i < 11; ++i)
			if (tryLabel(new Label(Text.THETA_C, 442, middle - 12 * i, 15, 18, 0, Fill.NONE, true),
					Region.OUTSIDE))
				return;
		//	Above the shock.
		for (double r : new double[] { 146, 175, 200, 60, 230, 120, 260 })
			if (tryPolar(Text.THETA_C, r, beyondShock(r), 15, 18))
				return;
	}

	/** The angle at which an angle's label, this far from the tip, just clears the shock. */
	private double beyondShock(double radius) {
		double across = (15 * sin(_thetaS) + 18 * abs(cos(_thetaS))) / 2 + CLEARANCE + 1.5;
		return _thetaS + asin(across / radius);
	}
	
	/** Tries a label outside the cone at a polar position from the cone tip. */
	private boolean tryPolar(Text text, double radius, double angle, double width, double height) {
		double[] p = polar(radius, angle);
		return tryLabel(new Label(text, p[0], p[1], width, height, 0, Fill.NONE, true), Region.OUTSIDE);
	}

	private void placeShockWave() {
		double ux = cos(_thetaS), uy = -sin(_thetaS);
		//	Along the shock, on the upstream side.
		for (double offset : new double[] { 12, 26 })
			for (double d : new double[] { 115, 150, 175, 200, 90, 230, 60 }) {
				double x = TIP_X + d * ux + offset * uy;
				double y = TIP_Y + d * uy - offset * ux;
				if (tryLabel(new Label(Text.SHOCK_WAVE, x, y, 76, 14, _thetaS, Fill.NONE, true),
						Region.OUTSIDE))
					return;
			}
	}

	/** The cone surface Mach number, with an arrow parallel to the surface. */
	private void placeMc() {
		if (_thetaC == 0)
			return;
		double length = min(84, 0.4 * _surfaceLength);
		if (length < 40)
			return;
		double ux = cos(_thetaC), uy = -sin(_thetaC);
		//	Above the surface (side = 1), else inside the cone (side = -1).
		for (int side : new int[] { 1, -1 })
			for (double fraction : new double[] { 0.79, 0.65, 0.88, 0.5 }) {
				double s = fraction * _surfaceLength;
				double start = s - length / 2, end = s + length / 2;
				double[] tail = along(start, 8 * side);
				double[] head = along(end, 8 * side);
				double[] neck = along(end - 6.4, 8 * side);
				double[] middle = along(s, 19 * side);
				Label label = new Label(Text.MC, middle[0], middle[1], 20, 14, _thetaC, Fill.NONE, true);
				
				//	Inside the cone, one white box holds both the arrow and the text.
				double[] center = along(s, side > 0 ? 8 : -15.25);
				double[][] area = box(center[0], center[1], length + 2, side > 0 ? 7 : 21.5, _thetaC);
				Region region = side > 0 ? Region.OUTSIDE : Region.INSIDE;
				if (!fits(label.corners(CLEARANCE), region) || !fits(area, region))
					continue;
				
				_labels.add(label);
				if (side < 0)
					_masks.add(new Mask(area, Fill.WHITE));
				addLine(tail[0], tail[1], neck[0], neck[1], 1.3);
				_arrowheads.add(new double[][] { head,
						{ neck[0] + 2.7 * uy, neck[1] - 2.7 * ux },
						{ neck[0] - 2.7 * uy, neck[1] + 2.7 * ux } });
				return;
			}
	}

	/** The point {@code s} along the cone surface and {@code offset} outward from it. */
	private double[] along(double s, double offset) {
		return new double[] { TIP_X + s * cos(_thetaC) - offset * sin(_thetaC),
				TIP_Y - s * sin(_thetaC) - offset * cos(_thetaC) };
	}

	private void placeHalfCone() {
		if (_thetaC == 0)
			return;
		//	On two lines, as in the original diagram.
		for (double y : new double[] { 127, 122, 134, 100, 75, 50 })
			for (double x : new double[] { 375, 385, 360, 345, 330, 300 })
				if (tryLabel(new Label(Text.HALF_CONE, x, y, 90, 32, 0, Fill.PANEL, false), Region.INSIDE))
					return;
		//	On one line.
		for (double y : new double[] { 138, 134, 125, 110, 90 })
			for (double x : new double[] { 350, 340, 330, 320 })
				if (tryLabel(new Label(Text.HALF_CONE, x, y, 152, 15, 0, Fill.PANEL, true), Region.INSIDE))
					return;
	}

	/** Adds the label if it fits and returns true if it did. */
	private boolean tryLabel(Label label, Region region) {
		if (!fits(label.corners(CLEARANCE), region))
			return false;
		_labels.add(label);
		return true;
	}

	/**
	*  True if a box is within the drawing, on the given side of the cone's outline and
	*  clear of all the lines and labels.
	**/
	private boolean fits(double[][] box, Region region) {
		for (double[] p : box)
			if (p[0] < 0 || p[0] > WIDTH || p[1] < 0 || p[1] > HEIGHT)
				return false;
		if (region == Region.INSIDE) {
			for (double[] p : box)
				if (!contains(_cone, p[0], p[1]))
					return false;
		} else if (_cone.length > 0) {
			double x = (box[0][0] + box[2][0]) / 2, y = (box[0][1] + box[2][1]) / 2;
			if (contains(_cone, x, y))
				return false;
		}
		for (double[] segment : _obstacles)
			if (touches(box, segment))
				return false;
		for (Label other : _labels)
			if (overlap(box, other.corners(0)))
				return false;
		return true;
	}

	//-----------------------------------------------------------------------------------
	//	Plane geometry.

	/** The point at a distance and angle from the cone tip. */
	private static double[] polar(double radius, double angle) {
		return new double[] { TIP_X + radius * cos(angle), TIP_Y - radius * sin(angle) };
	}

	/** The corners of a box centered at (x, y) and turned counterclockwise by angle. */
	private static double[][] box(double x, double y, double width, double height, double angle) {
		double ux = cos(angle) * width / 2, uy = -sin(angle) * width / 2;
		double vx = sin(angle) * height / 2, vy = cos(angle) * height / 2;
		return new double[][] {
			{ x - ux - vx, y - uy - vy }, { x + ux - vx, y + uy - vy },
			{ x + ux + vx, y + uy + vy }, { x - ux + vx, y - uy + vy } };
	}

	/** True if the point is inside the convex polygon (corners clockwise on the screen). */
	static boolean contains(double[][] polygon, double x, double y) {
		for (int i = 0; i < polygon.length; ++i) {
			double[] a = polygon[i], b = polygon[(i + 1) % polygon.length];
			if ((b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0]) < 0)
				return false;
		}
		return polygon.length > 0;
	}

	/** True if the segment {x1, y1, x2, y2} crosses or is inside the box. */
	static boolean touches(double[][] box, double[] segment) {
		double[][] ends = { { segment[0], segment[1] }, { segment[2], segment[3] } };
		return overlap(box, ends);
	}

	/** True if two convex shapes overlap (separating axis test). */
	static boolean overlap(double[][] a, double[][] b) {
		return !separated(a, b, a) && !separated(a, b, b);
	}

	/** True if a normal of one of the sides of {@code sides} separates a from b. */
	private static boolean separated(double[][] a, double[][] b, double[][] sides) {
		for (int i = 0; i < sides.length; ++i) {
			double[] p = sides[i], q = sides[(i + 1) % sides.length];
			double nx = q[1] - p[1], ny = p[0] - q[0];
			double aMin = Double.MAX_VALUE, aMax = -Double.MAX_VALUE;
			double bMin = Double.MAX_VALUE, bMax = -Double.MAX_VALUE;
			for (double[] point : a) {
				double d = nx * point[0] + ny * point[1];
				aMin = min(aMin, d);
				aMax = max(aMax, d);
			}
			for (double[] point : b) {
				double d = nx * point[0] + ny * point[1];
				bMin = min(bMin, d);
				bMax = max(bMax, d);
			}
			if (aMax < bMin || bMax < aMin)
				return true;
		}
		return false;
	}

}
