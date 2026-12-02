package dev.huskuraft.universal.api.math;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MathUtilsTest {

    @Test
    void clamp() {
        assertEquals(2, MathUtils.clamp(1, 2, 5));
        assertEquals(5, MathUtils.clamp(9, 2, 5));
        assertEquals(3, MathUtils.clamp(3, 2, 5));
        assertEquals(2L, MathUtils.clamp(1L, 2L, 5L));
        assertEquals(2.0, MathUtils.clamp(1.0, 2.0, 5.0));
        assertEquals(5.0f, MathUtils.clamp(9.0f, 2.0f, 5.0f));
    }

    @Test
    void lerp() {
        assertEquals(15.0, MathUtils.lerp(0.5, 10.0, 20.0), 1e-9);
        assertEquals(10.0, MathUtils.lerp(0.0, 10.0, 20.0), 1e-9);
        assertEquals(20.0f, MathUtils.lerp(1.0f, 10.0f, 20.0f), 1e-6f);
        // Bilinear: the centre of a unit square whose corners are 0, 1, 2, 3.
        assertEquals(1.5, MathUtils.lerp2(0.5, 0.5, 0, 1, 2, 3), 1e-9);
    }

    @Test
    void equalUsesASmallTolerance() {
        assertTrue(MathUtils.equal(1.0, 1.000001));
        assertFalse(MathUtils.equal(1.0, 1.001));
        assertTrue(MathUtils.equal(1.0f, 1.000001f));
    }

    @Test
    void roundingAndAngles() {
        assertEquals(-2.0, MathUtils.floor(-1.5));
        assertEquals(-1.0, MathUtils.ceil(-1.5));
        assertEquals(2L, MathUtils.round(1.5));
        assertEquals(-1.0, MathUtils.sign(-3.0));
        assertEquals(Math.PI, MathUtils.rad(180), 1e-12);
        assertEquals(180, MathUtils.deg(Math.PI), 1e-12);
    }

    @Test
    void minMaxAbs() {
        assertEquals(3, MathUtils.max(3, -4));
        assertEquals(-4, MathUtils.min(3, -4));
        assertEquals(4, MathUtils.abs(-4));
        assertEquals(4.5, MathUtils.abs(-4.5));
    }

}
