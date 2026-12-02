package dev.huskuraft.universal.api.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class QuaternionfAndRangeTest {

    @Test
    void rotateAboutAnAxis() {
        var half = (float) Math.sqrt(0.5);
        var degrees = Quaternionf.rotate(new Vector3f(0, 1, 0), 90, true);
        assertEquals(0, degrees.x(), 1e-6f);
        assertEquals(half, degrees.y(), 1e-6f);
        assertEquals(0, degrees.z(), 1e-6f);
        assertEquals(half, degrees.w(), 1e-6f);
        var radians = Quaternionf.rotate(new Vector3f(0, 1, 0), (float) (Math.PI / 2), false);
        assertEquals(degrees.y(), radians.y(), 1e-6f);
        assertEquals(degrees.w(), radians.w(), 1e-6f);
    }

    @Test
    void zeroRotationIsIdentity() {
        var identity = Quaternionf.rotate(new Vector3f(1, 0, 0), 0, true);
        assertEquals(new Quaternionf(0, 0, 0, 1), identity);
    }

    @Test
    void rangeIsInclusive() {
        var range = new Range1i(2, 5);
        assertTrue(range.contains(2));
        assertTrue(range.contains(5));
        assertFalse(range.contains(6));
        assertTrue(range.isBelow(1));
        assertTrue(range.isAbove(6));
        assertFalse(range.isBelow(2));
        assertTrue(Range1i.UNBOUNDED.contains(Integer.MIN_VALUE));
    }

}
