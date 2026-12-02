package dev.huskuraft.universal.api.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import dev.huskuraft.universal.api.math.Vector3d;

class DirectionTest {

    @ParameterizedTest
    @EnumSource(Direction.class)
    void oppositeIsAnInvolutionWithOppositeNormal(Direction direction) {
        assertSame(direction, direction.getOpposite().getOpposite());
        assertEquals(direction.getNormal().mul(-1), direction.getOpposite().getNormal());
        assertSame(direction.getAxis(), direction.getOpposite().getAxis());
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void dataValuesRoundTrip(Direction direction) {
        assertSame(direction, Direction.from3DDataValue(direction.get3DDataValue()));
        if (direction.getAxis().isHorizontal()) {
            assertSame(direction, Direction.from2DDataValue(direction.get2DDataValue()));
        }
    }

    @ParameterizedTest
    @EnumSource(Direction.class)
    void normalMatchesSteps(Direction direction) {
        var normal = direction.getNormal();
        assertEquals(normal.x(), direction.getStepX());
        assertEquals(normal.y(), direction.getStepY());
        assertEquals(normal.z(), direction.getStepZ());
        assertEquals(1, normal.lengthSq());
        assertSame(direction, Direction.get(direction.getAxisDirection(), direction.getAxis()));
    }

    @Test
    void horizontalClockwiseCycle() {
        assertSame(Direction.EAST, Direction.NORTH.getClockWise());
        assertSame(Direction.SOUTH, Direction.EAST.getClockWise());
        assertSame(Direction.WEST, Direction.SOUTH.getClockWise());
        assertSame(Direction.NORTH, Direction.WEST.getClockWise());
        for (var direction : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST}) {
            assertSame(direction, direction.getClockWise().getCounterClockWise());
        }
        assertThrows(IllegalStateException.class, Direction.UP::getClockWise);
    }

    @Test
    void clockwiseAboutAnAxisLeavesThatAxisAlone() {
        assertSame(Direction.UP, Direction.UP.getClockWise(Axis.Y));
        assertSame(Direction.EAST, Direction.EAST.getClockWise(Axis.X));
        assertSame(Direction.NORTH, Direction.NORTH.getClockWise(Axis.Z));
        for (var axis : Axis.values()) {
            for (var direction : Direction.values()) {
                assertSame(direction, direction.getClockWise(axis).getCounterClockWise(axis), direction + " about " + axis);
            }
        }
    }

    /** Minecraft's yaw: 0 is south, 90 west, 180 north, 270 (or -90) east. */
    @Test
    void fromYRot() {
        assertSame(Direction.SOUTH, Direction.fromYRot(0));
        assertSame(Direction.WEST, Direction.fromYRot(90));
        assertSame(Direction.NORTH, Direction.fromYRot(180));
        assertSame(Direction.EAST, Direction.fromYRot(-90));
        assertSame(Direction.EAST, Direction.fromYRot(270));
        assertSame(Direction.SOUTH, Direction.fromYRot(44));
        assertSame(Direction.WEST, Direction.fromYRot(46));
    }

    @Test
    void nearest() {
        assertSame(Direction.UP, Direction.getNearest(new Vector3d(0.1, 0.9, 0)));
        assertSame(Direction.WEST, Direction.getNearest(-5, 1, 2));
        assertSame(Direction.SOUTH, Direction.getNearest(0, -0.2, 0.3));
    }

    @Test
    void getRejectsNothingValid() {
        for (var axis : Axis.values()) {
            for (var axisDirection : AxisDirection.values()) {
                assertSame(axis, Direction.get(axisDirection, axis).getAxis());
            }
        }
    }

}
