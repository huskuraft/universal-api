package dev.huskuraft.universal.api.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.math.Vector3i;

class PositionTest {

    @Test
    void atFloorsNegativeCoordinates() {
        assertEquals(new BlockPosition(-1, 0, -2), BlockPosition.at(-0.5, 0.99, -1.01));
        assertEquals(new BlockPosition(-1, 0, -2), BlockPosition.at(new Vector3d(-0.5, 0.99, -1.01)));
    }

    @Test
    void neighbours() {
        var origin = BlockPosition.ZERO;
        assertEquals(new BlockPosition(0, 1, 0), origin.above());
        assertEquals(new BlockPosition(0, -3, 0), origin.below(3));
        assertEquals(new BlockPosition(0, 0, -1), origin.north());
        assertEquals(new BlockPosition(0, 0, 2), origin.south(2));
        assertEquals(new BlockPosition(-1, 0, 0), origin.west());
        assertEquals(new BlockPosition(4, 0, 0), origin.east(4));
        assertEquals(new BlockPosition(0, 0, 5), origin.relative(Axis.Z, 5));
        assertSame(origin, origin.relative(Direction.UP, 0));
        assertSame(origin, origin.offset(0, 0, 0));
    }

    @Test
    void arithmetic() {
        var a = new BlockPosition(1, 2, 3);
        assertEquals(new BlockPosition(2, 4, 6), a.mul(2));
        assertSame(BlockPosition.ZERO, a.mul(0));
        assertSame(a, a.mul(1));
        assertEquals(new BlockPosition(0, 0, 0), a.sub(a));
        assertEquals(new BlockPosition(2, 3, 4), a.add(BlockPosition.ONE));
        assertEquals(new BlockPosition(0, 1, 2), a.sub(new Vector3i(1, 1, 1)));
        assertEquals(new BlockPosition(9, 2, 3), a.withX(9));
        assertEquals(new BlockPosition(1, 9, 3), a.withY(9));
        assertEquals(new BlockPosition(1, 2, 9), a.withZ(9));
        assertEquals(new Vector3d(1.5, 2.5, 3.5), a.getCenter());
        assertEquals(2, a.get(Axis.Y));
        assertEquals(6, a.volume());
    }

    @ParameterizedTest
    @EnumSource(Revolve.class)
    void rotatingAPositionMatchesRotatingADirection(Revolve revolve) {
        for (var direction : new Direction[]{Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.UP}) {
            var rotated = BlockPosition.at(direction.getNormal()).rotate(revolve);
            assertEquals(BlockPosition.at(revolve.rotate(direction).getNormal()), rotated, direction + " " + revolve);
        }
    }

    @Test
    void fourQuarterTurnsAreIdentity() {
        var position = new BlockPosition(3, -2, 7);
        var rotated = position;
        for (int i = 0; i < 4; i++) {
            rotated = rotated.rotate(Revolve.CLOCKWISE_90);
        }
        assertEquals(position, rotated);
        assertEquals(position, position.rotate(Revolve.CLOCKWISE_90).rotate(Revolve.COUNTERCLOCKWISE_90));
    }

    @Test
    void revolveComposition() {
        assertSame(Revolve.CLOCKWISE_180, Revolve.CLOCKWISE_90.getRotated(Revolve.CLOCKWISE_90));
        assertSame(Revolve.NONE, Revolve.CLOCKWISE_90.getRotated(Revolve.COUNTERCLOCKWISE_90));
        assertSame(Revolve.COUNTERCLOCKWISE_90, Revolve.CLOCKWISE_180.getRotated(Revolve.CLOCKWISE_90));
        for (var revolve : Revolve.values()) {
            assertSame(revolve, revolve.getRotated(Revolve.NONE));
        }
    }

    @Test
    void chunkCoordinates() {
        assertEquals(-1, ChunkPosition.blockToSectionCoordinate(-1));
        assertEquals(0, ChunkPosition.blockToSectionCoordinate(15));
        assertEquals(1, ChunkPosition.blockToSectionCoordinate(16));
        assertEquals(-16, ChunkPosition.sectionToBlockCoordinate(-1));
        var chunk = new ChunkPosition(new BlockPosition(-1, 64, 17));
        assertEquals(new ChunkPosition(-1, 1), chunk);
        assertEquals(-16, chunk.getMinBlockX());
        assertEquals(-1, chunk.getMaxBlockX());
        assertEquals(16, chunk.getMinBlockZ());
        assertEquals(31, chunk.getMaxBlockZ());
        assertEquals(-8, chunk.getMiddleBlockX());
    }

    @Test
    void chunkPositionFromPackedLong() {
        int x = -7;
        int z = 123456;
        long packed = ((long) z << 32) | (x & 0xFFFFFFFFL);
        assertEquals(new ChunkPosition(x, z), new ChunkPosition(packed));
    }

}
