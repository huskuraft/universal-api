package dev.huskuraft.universal.api.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Vector3iTest {

    @Test
    void arithmetic() {
        var a = new Vector3i(2, 4, 6);
        var b = new Vector3i(1, -2, 3);
        assertEquals(new Vector3i(3, 2, 9), a.add(b));
        assertEquals(new Vector3i(1, 6, 3), a.sub(b));
        assertEquals(new Vector3i(2, -8, 18), a.mul(b));
        assertEquals(new Vector3i(6, 12, 18), a.mul(3));
        assertEquals(new Vector3i(1, 2, 3), a.div(2));
        assertEquals(new Vector3i(2, -2, 2), a.div(b));
        assertEquals(new Vector3i(4, 6, 12), a.add(b, new Vector3i(1, 4, 3)));
    }

    @Test
    void shifts() {
        assertEquals(new Vector3i(1, -1, 2), new Vector3i(16, -1, 32).shr(4));
        assertEquals(new Vector3i(16, -16, 32), new Vector3i(1, -1, 2).shl(4));
    }

    @Test
    void atFloors() {
        assertEquals(new Vector3i(-1, 0, 2), Vector3i.at(-0.1, 0.9, 2.0));
        assertEquals(new Vector3i(-1, 0, 2), Vector3i.at(new Vector3d(-0.1, 0.9, 2.0)));
    }

    @Test
    void lengthsDotCross() {
        var a = new Vector3i(3, 4, 0);
        assertEquals(5, a.length(), 1e-9);
        assertEquals(25, a.lengthSq());
        assertEquals(25, new Vector3i(1, 1, 1).distanceSq(new Vector3i(4, 1, 5)));
        assertEquals(11, a.dot(new Vector3i(1, 2, 3)), 1e-9);
        assertEquals(new Vector3i(0, 0, 1), new Vector3i(1, 0, 0).cross(new Vector3i(0, 1, 0)));
    }

    @Test
    void normalizeKeepsAxisUnitVectors() {
        assertEquals(new Vector3i(0, 0, -1), new Vector3i(0, 0, -5).normalize());
        assertEquals(new Vector3i(1, 0, 0), new Vector3i(9, 0, 0).normalize());
    }

    @Test
    void containedWithinIsInclusive() {
        var min = new Vector3i(0, 0, 0);
        var max = new Vector3i(2, 2, 2);
        assertTrue(new Vector3i(2, 0, 1).containedWithin(min, max));
        assertFalse(new Vector3i(3, 0, 1).containedWithin(min, max));
    }

    @Test
    void abs() {
        assertEquals(new Vector3i(1, 2, 3), new Vector3i(-1, 2, -3).abs());
    }

}
