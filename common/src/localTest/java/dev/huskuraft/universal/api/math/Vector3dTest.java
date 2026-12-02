package dev.huskuraft.universal.api.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class Vector3dTest {

    private static final double EPSILON = 1e-9;

    private static void assertVector(double x, double y, double z, Vector3d actual) {
        assertEquals(x, actual.x(), EPSILON, "x of " + actual);
        assertEquals(y, actual.y(), EPSILON, "y of " + actual);
        assertEquals(z, actual.z(), EPSILON, "z of " + actual);
    }

    @Test
    void arithmetic() {
        var a = new Vector3d(1, 2, 3);
        var b = new Vector3d(4, -5, 6);
        assertVector(5, -3, 9, a.add(b));
        assertVector(-3, 7, -3, a.sub(b));
        assertVector(4, -10, 18, a.mul(b));
        assertVector(2, 4, 6, a.mul(2));
        assertVector(0.5, 1, 1.5, a.div(2));
        assertVector(0.25, -0.4, 0.5, a.div(b));
        assertVector(-1, -2, -3, a.reverse());
        assertVector(6, 0, 12, a.add(b, new Vector3d(1, 3, 3)));
        assertVector(-4, 6, -6, a.sub(b, new Vector3d(1, 1, 3)));
    }

    @Test
    void withComponents() {
        var a = new Vector3d(1, 2, 3);
        assertVector(9, 2, 3, a.withX(9));
        assertVector(1, 9, 3, a.withY(9));
        assertVector(1, 2, 9, a.withZ(9));
    }

    @Test
    void lengthsAndDistances() {
        var a = new Vector3d(3, 0, 4);
        assertEquals(5, a.length(), EPSILON);
        assertEquals(25, a.lengthSq(), EPSILON);
        assertEquals(5, Vector3d.at(1, 1, 1).distance(Vector3d.at(4, 1, 5)), EPSILON);
        assertEquals(25, Vector3d.at(1, 1, 1).distanceSq(Vector3d.at(4, 1, 5)), EPSILON);
        assertVector(0.6, 0, 0.8, a.normalize());
        assertEquals(1, a.normalize().length(), EPSILON);
    }

    @Test
    void dotAndCross() {
        var x = new Vector3d(1, 0, 0);
        var y = new Vector3d(0, 1, 0);
        assertEquals(0, x.dot(y), EPSILON);
        assertEquals(32, new Vector3d(1, 2, 3).dot(new Vector3d(4, 5, 6)), EPSILON);
        assertVector(0, 0, 1, x.cross(y));
        assertVector(0, 0, -1, y.cross(x));
    }

    @Test
    void rounding() {
        var a = new Vector3d(-0.5, 1.5, 2.49);
        assertVector(-1, 1, 2, a.floor());
        assertVector(0, 2, 3, a.ceil());
        assertVector(0, 2, 2, a.round());
        assertVector(0.5, 1.5, 2.49, a.abs());
    }

    @Test
    void toVector3iFloorsTowardsNegativeInfinity() {
        assertEquals(new Vector3i(-1, 1, -1), new Vector3d(-0.5, 1.9, -1.0).toVector3i());
    }

    @Test
    void containedWithinIsInclusive() {
        var min = new Vector3d(0, 0, 0);
        var max = new Vector3d(1, 1, 1);
        assertTrue(new Vector3d(0, 1, 0.5).containedWithin(min, max));
        assertFalse(new Vector3d(0, 1.0001, 0.5).containedWithin(min, max));
    }

    @Test
    void clampY() {
        var a = new Vector3d(1, 5, 1);
        assertSame(a, a.clampY(0, 10));
        assertVector(1, 3, 1, a.clampY(0, 3));
        assertVector(1, 7, 1, a.clampY(7, 9));
        assertThrows(IllegalArgumentException.class, () -> a.clampY(3, 2));
    }

    @Test
    void minimumAndMaximum() {
        var a = new Vector3d(1, 5, -2);
        var b = new Vector3d(3, -1, -4);
        assertVector(1, -1, -4, a.getMinimum(b));
        assertVector(3, 5, -2, a.getMaximum(b));
    }

    /** Minecraft's yaw: 0 is south (+Z), 90 west (-X), 180 north, 270 east. */
    @Test
    void yawFollowsMinecraft() {
        assertEquals(0, new Vector3d(0, 0, 1).toYaw(), 1e-6);
        assertEquals(90, new Vector3d(-1, 0, 0).toYaw(), 1e-6);
        assertEquals(180, new Vector3d(0, 0, -1).toYaw(), 1e-6);
        assertEquals(270, new Vector3d(1, 0, 0).toYaw(), 1e-6);
    }

    /** Minecraft's pitch: negative looks up. */
    @Test
    void pitchFollowsMinecraft() {
        assertEquals(-90, new Vector3d(0, 1, 0).toPitch(), 1e-6);
        assertEquals(90, new Vector3d(0, -1, 0).toPitch(), 1e-6);
        assertEquals(-45, new Vector3d(1, 1, 0).toPitch(), 1e-6);
        assertEquals(0, new Vector3d(0, 0, 1).toPitch(), 1e-6);
    }

    @Test
    void volume() {
        assertEquals(24, new Vector3d(2, 3, 4).volume(), EPSILON);
    }

}
