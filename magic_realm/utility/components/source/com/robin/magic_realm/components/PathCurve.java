package com.robin.magic_realm.components;

import java.awt.Point;
import java.awt.geom.*;
import java.util.ArrayList;

/**
 * The drawn route between two points: a chain of cubic Bezier segments, so each
 * segment can be a straight line, a C shape or an S shape. Immutable.
 */
public class PathCurve {
	private static final int SAMPLES = 64; // per segment, for arc-length measurement

	private final ArrayList<CubicCurve2D.Double> segments = new ArrayList<>();

	/** Where a runaway character's icon sits, as a fraction of the length from the start. */
	private double iconFraction = 0.5;

	/**
	 * One segment from start to end.
	 * No controls: straight line.  One control: the quadratic C curve, expressed as a cubic.
	 * Two controls: a cubic, with arc shaping the start and arc2 shaping the end.
	 */
	public static PathCurve segment(Point2D start, Point2D arc, Point2D arc2, Point2D end) {
		Point2D c1;
		Point2D c2;
		if (arc != null && arc2 != null) {
			c1 = arc;
			c2 = arc2;
		}
		else {
			Point2D q = arc != null ? arc : arc2;
			if (q == null) {
				c1 = lerp(start, end, 1.0 / 3.0);
				c2 = lerp(start, end, 2.0 / 3.0);
			}
			else {
				c1 = lerp(start, q, 2.0 / 3.0);
				c2 = lerp(end, q, 2.0 / 3.0);
			}
		}
		PathCurve curve = new PathCurve();
		curve.segments.add(new CubicCurve2D.Double(start.getX(), start.getY(), c1.getX(), c1.getY(),
				c2.getX(), c2.getY(), end.getX(), end.getY()));
		return curve;
	}

	public PathCurve transformed(AffineTransform transform) {
		PathCurve curve = new PathCurve();
		curve.iconFraction = iconFraction;
		for (CubicCurve2D.Double s : segments) {
			double[] p = { s.x1, s.y1, s.ctrlx1, s.ctrly1, s.ctrlx2, s.ctrly2, s.x2, s.y2 };
			transform.transform(p, 0, p, 0, 4);
			curve.segments.add(new CubicCurve2D.Double(p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7]));
		}
		return curve;
	}

	/** The same curve with the icon at the given fraction of its length. */
	public PathCurve withIconAt(double fraction) {
		PathCurve curve = new PathCurve();
		curve.segments.addAll(segments);
		curve.iconFraction = fraction;
		return curve;
	}

	/** The fraction of the length at which the curve passes closest to the point. */
	public double nearestFraction(Point2D point) {
		double best = 0.5;
		double bestDistance = Double.MAX_VALUE;
		for (int i = 0; i <= 100; i++) {
			PathCurve part = withIconAt(i / 100.0).toIcon();
			double distance = part.getEnd().distance(point);
			if (distance < bestDistance) {
				bestDistance = distance;
				best = i / 100.0;
			}
		}
		return best;
	}

	/** This curve followed by the other, joined by a straight piece if they don't quite meet. */
	public PathCurve then(PathCurve next) {
		PathCurve curve = new PathCurve();
		curve.segments.addAll(segments);
		Point2D end = segments.get(segments.size() - 1).getP2();
		Point2D start = next.segments.get(0).getP1();
		if (!end.equals(start)) {
			curve.segments.addAll(segment(end, null, null, start).segments);
		}
		curve.segments.addAll(next.segments);
		return curve;
	}

	public PathCurve reversed() {
		PathCurve curve = new PathCurve();
		curve.iconFraction = 1.0 - iconFraction;
		for (int i = segments.size() - 1; i >= 0; i--) {
			CubicCurve2D.Double s = segments.get(i);
			curve.segments.add(new CubicCurve2D.Double(s.x2, s.y2, s.ctrlx2, s.ctrly2, s.ctrlx1, s.ctrly1, s.x1, s.y1));
		}
		return curve;
	}

	/** Where a runaway character's icon goes; halfway unless set otherwise. */
	public Point getIconPoint() {
		Point2D p = toIcon().getEnd();
		return new Point((int) Math.round(p.getX()), (int) Math.round(p.getY()));
	}

	/** From the start to the icon. */
	public PathCurve toIcon() {
		double remaining = length() * iconFraction;
		PathCurve half = new PathCurve();
		for (int i = 0; i < segments.size(); i++) {
			CubicCurve2D.Double s = segments.get(i);
			double length = length(s);
			if (remaining > length && i < segments.size() - 1) {
				half.segments.add(s);
				remaining -= length;
			}
			else {
				half.segments.add(left(s, parameterAt(s, remaining)));
				break;
			}
		}
		return half;
	}

	/** From the icon to the end. */
	public PathCurve fromIcon() {
		return reversed().toIcon().reversed();
	}

	/** A single continuous shape, so dash patterns carry across segment joins. */
	public Path2D toShape() {
		Path2D.Double path = new Path2D.Double();
		for (CubicCurve2D.Double s : segments) {
			path.append(s, true);
		}
		return path;
	}

	public Point2D getEnd() {
		return segments.get(segments.size() - 1).getP2();
	}

	private double length() {
		double total = 0;
		for (CubicCurve2D.Double s : segments) {
			total += length(s);
		}
		return total;
	}

	private static double length(CubicCurve2D.Double s) {
		double total = 0;
		Point2D last = s.getP1();
		for (int i = 1; i <= SAMPLES; i++) {
			Point2D next = pointAt(s, (double) i / SAMPLES);
			total += last.distance(next);
			last = next;
		}
		return total;
	}

	/** The curve parameter t at which the segment has covered the given length. */
	private static double parameterAt(CubicCurve2D.Double s, double distance) {
		double covered = 0;
		Point2D last = s.getP1();
		for (int i = 1; i <= SAMPLES; i++) {
			Point2D next = pointAt(s, (double) i / SAMPLES);
			double step = last.distance(next);
			if (covered + step >= distance && step > 0) {
				return (i - 1 + (distance - covered) / step) / SAMPLES;
			}
			covered += step;
			last = next;
		}
		return 1.0;
	}

	private static Point2D pointAt(CubicCurve2D.Double s, double t) {
		return left(s, t).getP2();
	}

	/** The part of the segment from 0 to t (de Casteljau). */
	private static CubicCurve2D.Double left(CubicCurve2D.Double s, double t) {
		Point2D a = lerp(s.getP1(), s.getCtrlP1(), t);
		Point2D b = lerp(s.getCtrlP1(), s.getCtrlP2(), t);
		Point2D c = lerp(s.getCtrlP2(), s.getP2(), t);
		Point2D d = lerp(a, b, t);
		Point2D e = lerp(b, c, t);
		Point2D f = lerp(d, e, t);
		return new CubicCurve2D.Double(s.x1, s.y1, a.getX(), a.getY(), d.getX(), d.getY(), f.getX(), f.getY());
	}

	private static Point2D lerp(Point2D a, Point2D b, double t) {
		return new Point2D.Double(a.getX() + t * (b.getX() - a.getX()), a.getY() + t * (b.getY() - a.getY()));
	}
}
