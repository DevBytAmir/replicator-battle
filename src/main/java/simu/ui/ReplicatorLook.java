package simu.ui;

import java.util.Arrays;

/** How a replicator is drawn in the Arena: a shape chosen by its species and a size chosen by its strength. */
final class ReplicatorLook {

    /**
     * A shape.
     *
     * @param sides number of corners, or 0 for a circle
     * @param rotationDegrees where the first corner points, in degrees clockwise from the right
     */
    record Shape(int sides, double rotationDegrees) {
    }

    private static final Shape[] SHAPES = {
        new Shape(0, 0), new Shape(3, -90), new Shape(4, 0), new Shape(4, 45), new Shape(5, -90)
    };

    private ReplicatorLook() {
    }

    /** Species are told apart by shape as well as color; a child species gets a different shape from its parent. */
    static Shape shapeFor(int speciesId) {
        return SHAPES[Math.floorMod(speciesId, SHAPES.length)];
    }

    /** The corners of a regular polygon around the origin as x, y pairs. */
    static double[] corners(Shape shape, double radius) {
        double[] points = new double[shape.sides() * 2];
        for (int i = 0; i < shape.sides(); i++) {
            double angle = Math.toRadians(shape.rotationDegrees() + 360.0 * i / shape.sides());
            points[2 * i] = radius * Math.cos(angle);
            points[2 * i + 1] = radius * Math.sin(angle);
        }
        return points;
    }

    /**
     * Each strength as a 0 to 1 fraction by rank (the share of replicators it is at least as strong as), so one enormous stat
     * can't shrink everyone else to a speck. Equal strengths share a fraction, with the
     * strongest always 1; a lone or all-equal population is mid-sized.
     */
    static double[] sizeFractions(double[] strengths) {
        double[] fractions = new double[strengths.length];
        if (strengths.length < 2) {
            Arrays.fill(fractions, 0.5);
            return fractions;
        }
        double[] sorted = strengths.clone();
        Arrays.sort(sorted);
        if (Double.compare(sorted[0], sorted[sorted.length - 1]) == 0) {
            Arrays.fill(fractions, 0.5);
            return fractions;
        }
        for (int i = 0; i < strengths.length; i++) {
            int atMost = upperBound(sorted, strengths[i]);
            fractions[i] = (double) (atMost - 1) / (strengths.length - 1);
        }
        return fractions;
    }

    // Number of entries at or below the value, in the order Double.compare uses (NaN last).
    private static int upperBound(double[] sorted, double value) {
        int lo = 0;
        int hi = sorted.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (Double.compare(sorted[mid], value) <= 0) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }
}
