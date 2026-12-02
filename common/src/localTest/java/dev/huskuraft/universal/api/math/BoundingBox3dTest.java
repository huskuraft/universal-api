package dev.huskuraft.universal.api.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

class BoundingBox3dTest {

    private static final double EPSILON = 1e-9;

    private static void assertBox(double x0, double y0, double z0, double x1, double y1, double z1, BoundingBox3d box) {
        assertEquals(new BoundingBox3d(x0, y0, z0, x1, y1, z1), box);
    }

    @Test
    void ofCoordinatesSortsCorners() {
        assertBox(0, 1, 2, 3, 4, 5, BoundingBox3d.of(3, 4, 5, 0, 1, 2));
    }

    /** Like vanilla's AABB(Vec3, Vec3), any two opposite corners describe the same box. */
    @Test
    void ofVectorsSortsCorners() {
        assertBox(0, 0, 0, 1, 1, 1, BoundingBox3d.of(new Vector3d(1, 1, 1), new Vector3d(0, 0, 0)));
        assertBox(0, 0, 0, 1, 1, 1, BoundingBox3d.of(new Vector3i(1, 1, 1), new Vector3i(0, 0, 0)));
    }

    @Test
    void blockConstructors() {
        assertBox(1, 2, 3, 2, 3, 4, BoundingBox3d.of(new Vector3i(1, 2, 3)));
        assertBox(-1, 0, 0, 3, 2, 1, BoundingBox3d.fromLowerCornersOf(new Vector3i(-1, 0, 0), new Vector3i(2, 1, 0)));
        assertBox(0, 0, 0, 3, 3, 3, BoundingBox3d.of(new BoundingBox3i(0, 0, 0, 2, 2, 2)));
        assertBox(-1, -2, -3, 1, 2, 3, BoundingBox3d.ofSize(new Vector3d(0, 0, 0), 2, 4, 6));
        assertBox(-1, 0, 2, 4, 5, 3, BoundingBox3d.of(new Vector3d(4, 0, 3), new Vector3d(-1, 5, 2), new Vector3d(0, 1, 2.5)));
    }

    @Test
    void containsIsHalfOpenAndContainsInIsClosed() {
        var box = BoundingBox3d.of(0, 0, 0, 1, 1, 1);
        assertTrue(box.contains(0, 0, 0));
        assertFalse(box.contains(1, 0.5, 0.5));
        assertTrue(box.containsIn(1, 0.5, 0.5));
        assertFalse(box.containsIn(1.01, 0.5, 0.5));
    }

    @Test
    void touchingBoxesDoNotIntersect() {
        var a = BoundingBox3d.of(0, 0, 0, 1, 1, 1);
        assertFalse(a.intersects(BoundingBox3d.of(1, 0, 0, 2, 1, 1)));
        assertTrue(a.intersects(BoundingBox3d.of(0.5, 0.5, 0.5, 2, 2, 2)));
        assertTrue(a.intersects(new Vector3d(2, 2, 2), new Vector3d(0.5, 0.5, 0.5)));
    }

    @Test
    void intersectAndMinmax() {
        var a = BoundingBox3d.of(0, 0, 0, 2, 2, 2);
        var b = BoundingBox3d.of(1, -1, 1, 3, 1, 3);
        assertBox(1, 0, 1, 2, 1, 2, a.intersect(b));
        assertBox(0, -1, 0, 3, 2, 3, a.minmax(b));
    }

    @Test
    void growAndShrink() {
        var box = BoundingBox3d.of(0, 0, 0, 2, 2, 2);
        assertBox(-1, -1, -1, 3, 3, 3, box.inflate(1));
        assertBox(0.5, 0.5, 0.5, 1.5, 1.5, 1.5, box.deflate(0.5));
        assertBox(-1, 0, 0, 2, 3, 2, box.expandTowards(-1, 1, 0));
        assertBox(1, 0, 0, 2, 1, 2, box.contract(-1, 1, 0));
        assertBox(1, 2, 3, 3, 4, 5, box.move(1, 2, 3));
    }

    @Test
    void measurements() {
        var box = BoundingBox3d.of(0, 0, 0, 2, 4, 6);
        assertEquals(new Vector3d(2, 4, 6), box.getSize());
        assertEquals(new Vector3d(1, 2, 3), box.getCenter());
        assertEquals(0, box.distanceSq(new Vector3d(1, 1, 1)), EPSILON);
        assertEquals(1 + 4, box.distanceSq(new Vector3d(3, 0, 8)), EPSILON);
    }

    @Test
    void forAllCornersVisitsEightDistinctCorners() {
        Set<Vector3d> corners = new HashSet<>();
        BoundingBox3d.of(0, 0, 0, 1, 2, 3).forAllCorners(corners::add);
        assertEquals(8, corners.size());
        assertTrue(corners.contains(new Vector3d(1, 2, 3)));
        assertTrue(corners.contains(new Vector3d(0, 0, 0)));
    }

}
