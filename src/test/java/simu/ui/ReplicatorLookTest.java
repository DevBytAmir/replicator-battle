package simu.ui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ReplicatorLookTest {

    @Test
    void neighbouringSpeciesGetDifferentShapesAndTheyRepeatAfterFive() {
        Set<ReplicatorLook.Shape> seen = new HashSet<>();
        for (int species = 0; species < 5; species++) {
            seen.add(ReplicatorLook.shapeFor(species));
        }

        assertEquals(5, seen.size());
        assertEquals(ReplicatorLook.shapeFor(0), ReplicatorLook.shapeFor(5));
        assertEquals(ReplicatorLook.shapeFor(4), ReplicatorLook.shapeFor(-1));
    }

    @Test
    void cornersLieOnACircleAroundTheOrigin() {
        double[] triangle = ReplicatorLook.corners(new ReplicatorLook.Shape(3, -90), 10);

        assertEquals(6, triangle.length);
        for (int i = 0; i < 6; i += 2) {
            assertEquals(10, Math.hypot(triangle[i], triangle[i + 1]), 1e-9);
        }
        assertEquals(0, triangle[0], 1e-9);
        assertEquals(-10, triangle[1], 1e-9, "the first corner points up");
    }

    @Test
    void aCircleHasNoCornersAndADiamondIsASquareTurnedHalfAQuarter() {
        assertEquals(0, ReplicatorLook.corners(new ReplicatorLook.Shape(0, 0), 5).length);

        double[] square = ReplicatorLook.corners(new ReplicatorLook.Shape(4, 0), 10);
        double[] diamond = ReplicatorLook.corners(new ReplicatorLook.Shape(4, 45), 10);
        assertEquals(10, square[0], 1e-9);
        assertNotEquals(square[0], diamond[0], 1e-9);
    }

    @Test
    void sizeIsTheShareOfReplicatorsABeatsSoAHugeOutlierCannotCrushTheRest() {
        assertArrayEquals(new double[] {0, 1.0 / 3, 2.0 / 3, 1}, ReplicatorLook.sizeFractions(new double[] {1, 2, 3, 4}), 1e-9);
        assertArrayEquals(new double[] {0, 0.5, 1}, ReplicatorLook.sizeFractions(new double[] {1, 2, 1e300}), 1e-9);
    }

    @Test
    void tiesShareASizeAndALoneOrIdenticalPopulationIsMidSized() {
        assertArrayEquals(new double[] {0, 1, 1}, ReplicatorLook.sizeFractions(new double[] {1, 5, 5}), 1e-9);
        assertArrayEquals(new double[] {0.5, 0.5, 0.5}, ReplicatorLook.sizeFractions(new double[] {3, 3, 3}), 1e-9);
        assertArrayEquals(new double[] {0.5}, ReplicatorLook.sizeFractions(new double[] {7}), 1e-9);
        assertEquals(0, ReplicatorLook.sizeFractions(new double[0]).length);
    }

    @Test
    void overflowedStrengthsStillGiveSizesBetweenZeroAndOne() {
        double[] sizes = ReplicatorLook.sizeFractions(new double[] {1, Double.NaN, Double.POSITIVE_INFINITY, 2});

        for (double size : sizes) {
            assertTrue(size >= 0 && size <= 1);
        }
    }
}
