package dev.huskuraft.universal.api.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;

import org.junit.jupiter.api.Test;

class ColorUtilsTest {

    @Test
    void pack() {
        assertEquals(0x123456, ColorUtils.pack(0x12, 0x34, 0x56));
        assertEquals(0x80123456, ColorUtils.pack(0x12, 0x34, 0x56, 0x80));
        assertEquals(0xFF00FF, ColorUtils.pack(1.0, 0.0, 1.0));
        assertEquals(0x7FFF0000, ColorUtils.pack(1.0, 0.0, 0.0, 0.5));
    }

    @Test
    void setAlphaKeepsTheColour() {
        assertEquals(0x80123456, ColorUtils.setAlpha(0xFF123456, 0x80));
        assertEquals(0x00123456, ColorUtils.setAlpha(0xFF123456, 0));
        assertEquals(0x7F123456, ColorUtils.setAlpha(0x123456, 0.5));
        assertEquals(new Color(0x12, 0x34, 0x56, 0x40), ColorUtils.setAlpha(new Color(0x123456), 0x40));
    }

    @Test
    void hex() {
        assertEquals("#FF123456", ColorUtils.getHex(new Color(0x123456)));
        assertEquals(new Color(0x123456), ColorUtils.fromHex("#123456"));
        assertEquals(new Color(0xABCDEF), ColorUtils.fromHex("0xabcdef"));
    }

    @Test
    void difference() {
        assertEquals(0, ColorUtils.getDifference(Color.RED, Color.RED), 1e-9);
        var nearRed = new Color(250, 5, 5);
        var blue = Color.BLUE;
        assertTrue(ColorUtils.getDifference(Color.RED, nearRed) < ColorUtils.getDifference(Color.RED, blue));
    }

}
