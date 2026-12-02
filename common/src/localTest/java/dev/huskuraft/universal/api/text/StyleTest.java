package dev.huskuraft.universal.api.text;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StyleTest {

    @Test
    void formatsSetTheirFlag() {
        var style = Style.EMPTY.applyFormat(ChatFormatting.BOLD, ChatFormatting.ITALIC, ChatFormatting.UNDERLINE,
                ChatFormatting.STRIKETHROUGH, ChatFormatting.OBFUSCATED);
        assertEquals(new Style(null, true, true, true, true, true), style);
    }

    @Test
    void coloursReplaceTheColourOnly() {
        var style = Style.EMPTY.applyFormat(ChatFormatting.BOLD).applyFormat(ChatFormatting.RED).applyFormat(ChatFormatting.BLUE);
        assertEquals(ChatFormatting.BLUE.getColor(), style.color());
        assertTrue(style.bold());
        assertEquals(0x123456, style.withColor(0x123456).color());
        assertEquals(ChatFormatting.GOLD.getColor(), style.withColor(ChatFormatting.GOLD).color());
    }

    @Test
    void resetClearsEverything() {
        var style = Style.EMPTY.applyFormat(ChatFormatting.BOLD, ChatFormatting.RED, ChatFormatting.RESET);
        assertSame(Style.EMPTY, style);
    }

    @Test
    void chatFormattingLookups() {
        assertSame(ChatFormatting.DARK_BLUE, ChatFormatting.getByName("dark_blue"));
        assertSame(ChatFormatting.DARK_BLUE, ChatFormatting.getByName("Dark Blue"));
        assertNull(ChatFormatting.getByName(null));
        assertSame(ChatFormatting.GREEN, ChatFormatting.getByCode('a'));
        assertSame(ChatFormatting.GREEN, ChatFormatting.getByCode('A'));
        assertSame(ChatFormatting.RESET, ChatFormatting.getById(-1));
        for (var formatting : ChatFormatting.values()) {
            assertSame(formatting, ChatFormatting.getByCode(formatting.getChar()));
            if (formatting.getId() >= 0) {
                assertSame(formatting, ChatFormatting.getById(formatting.getId()));
            }
        }
    }

    @Test
    void coloursAndFormatsAreDisjoint() {
        assertTrue(ChatFormatting.RED.isColor());
        assertFalse(ChatFormatting.RED.isFormat());
        assertTrue(ChatFormatting.BOLD.isFormat());
        assertFalse(ChatFormatting.BOLD.isColor());
        assertEquals(0xFF5555, ChatFormatting.RED.getColor());
    }

    @Test
    void stripFormatting() {
        assertEquals("Hello world", ChatFormatting.stripFormatting("§aHello §lworld§r"));
        assertNull(ChatFormatting.stripFormatting(null));
    }

}
