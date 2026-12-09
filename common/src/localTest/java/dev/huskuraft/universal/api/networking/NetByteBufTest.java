package dev.huskuraft.universal.api.networking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.GZIPOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import dev.huskuraft.universal.api.core.Direction;
import dev.huskuraft.universal.api.math.Vector2d;
import dev.huskuraft.universal.api.math.Vector2i;
import dev.huskuraft.universal.api.math.Vector3d;
import dev.huskuraft.universal.api.math.Vector3i;
import dev.huskuraft.universal.api.text.ChatFormatting;
import dev.huskuraft.universal.api.text.Style;
import dev.huskuraft.universal.api.text.Text;

class NetByteBufTest {

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 127, 128, 255, 300, 16383, 16384, 2097151, 2097152, Integer.MAX_VALUE, -1, Integer.MIN_VALUE})
    void varIntRoundTripsInItsPredictedSize(int value) {
        var buf = NetByteBuf.newBuffer();
        buf.writeVarInt(value);
        assertEquals(VarInt.getByteSize(value), buf.readableBytes(), "bytes for " + value);
        assertEquals(value, buf.readVarInt());
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void varIntSizes() {
        assertEquals(1, VarInt.getByteSize(127));
        assertEquals(2, VarInt.getByteSize(128));
        assertEquals(5, VarInt.getByteSize(-1));
    }

    @Test
    void oversizedVarIntIsRejected() {
        var buf = NetByteBuf.newBuffer();
        for (int i = 0; i < 6; i++) {
            buf.writeByte(0x80);
        }
        assertThrows(RuntimeException.class, buf::readVarInt);
    }

    @ParameterizedTest
    @ValueSource(longs = {0, 1, 127, 128, 1L << 35, Long.MAX_VALUE, -1, Long.MIN_VALUE})
    void varLongRoundTrips(long value) {
        var buf = NetByteBuf.newBuffer();
        buf.writeVarLong(value);
        assertEquals(VarLong.getByteSize(value), buf.readableBytes(), "bytes for " + value);
        assertEquals(value, buf.readVarLong());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "hello", "naïve café", "日本語テキスト", "emoji 🧱🪓"})
    void stringsRoundTrip(String value) {
        var buf = NetByteBuf.newBuffer();
        buf.writeString(value);
        assertEquals(value, buf.readString());
    }

    @Test
    void tooLongStringsAreRejectedBothWays() {
        var buf = NetByteBuf.newBuffer();
        assertThrows(EncoderException.class, () -> buf.writeString("x".repeat(1025)));
        Utf8String.write(buf, "x".repeat(20), 20);
        assertThrows(DecoderException.class, () -> Utf8String.read(buf, 10));
    }

    @Test
    void truncatedStringIsRejected() {
        var buf = NetByteBuf.newBuffer();
        buf.writeVarInt(10);
        buf.writeBytes(new byte[]{'a', 'b'});
        assertThrows(DecoderException.class, buf::readString);
    }

    @Test
    void scalarsAndVectors() {
        var buf = NetByteBuf.newBuffer();
        var uuid = UUID.randomUUID();
        buf.writeUUID(uuid);
        buf.writeEnum(Direction.WEST);
        buf.writeVector3d(new Vector3d(1.5, -2.25, 3));
        buf.writeVector3i(new Vector3i(-1, 2, -3));
        buf.writeVector2d(new Vector2d(0.5, -0.5));
        buf.writeVector2i(new Vector2i(7, -8));
        assertEquals(uuid, buf.readUUID());
        assertEquals(Direction.WEST, buf.readEnum(Direction.class));
        assertEquals(new Vector3d(1.5, -2.25, 3), buf.readVector3d());
        assertEquals(new Vector3i(-1, 2, -3), buf.readVector3i());
        assertEquals(new Vector2d(0.5, -0.5), buf.readVector2d());
        assertEquals(new Vector2i(7, -8), buf.readVector2i());
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void nullableListAndMap() {
        var buf = NetByteBuf.newBuffer();
        buf.writeNullable(null, NetByteBuf::writeString);
        buf.writeNullable("present", NetByteBuf::writeString);
        buf.writeList(List.of(3, 1, 2), NetByteBuf::writeVarInt);
        var map = new LinkedHashMap<String, Integer>();
        map.put("b", 2);
        map.put("a", 1);
        buf.writeMap(map, NetByteBuf::writeString, NetByteBuf::writeVarInt);

        assertNull(buf.readNullable(NetByteBuf::readString));
        assertEquals("present", buf.readNullable(NetByteBuf::readString));
        var list = buf.readList(NetByteBuf::readVarInt);
        assertEquals(List.of(3, 1, 2), list);
        assertThrows(UnsupportedOperationException.class, () -> list.add(4));
        Map<String, Integer> read = buf.readMap(NetByteBuf::readString, NetByteBuf::readVarInt);
        assertEquals(List.of("b", "a"), List.copyOf(read.keySet()), "insertion order is kept");
        assertEquals(map, read);
    }

    @Test
    void styledTextRoundTrips() {
        var buf = NetByteBuf.newBuffer();
        var text = Text.text("Hello").withStyle(ChatFormatting.BOLD, ChatFormatting.RED);
        buf.writeText(text);
        var read = buf.readText();
        assertEquals("Hello", read.getString());
        assertEquals(text.getStyle(), read.getStyle());
        assertEquals(0, buf.readableBytes());
    }

    // getString includes the siblings, so sending it would repeat their text
    @Test
    void textWithSiblingsRoundTrips() {
        var buf = NetByteBuf.newBuffer();
        var text = Text.text("Hello").append(Text.text(", world").withStyle(new Style(0xFF0000, null, true, null, null, null)));
        buf.writeText(text);
        var read = buf.readText();
        assertEquals("Hello, world", read.getString());
        assertEquals(1, read.getSiblings().size());
        assertEquals(text.getSiblings().iterator().next().getStyle(), read.getSiblings().iterator().next().getStyle());
    }

    @ParameterizedTest
    @ValueSource(ints = {Integer.MAX_VALUE, 5, -1})
    void recordTagLongerThanTheBufferIsRejected(int length) {
        var buf = NetByteBuf.newBuffer();
        buf.writeVarInt(length);
        buf.writeBytes(new byte[4]);
        assertThrows(DecoderException.class, buf::readRecordTag);
    }

    @Test
    void recordTagInflatingPastTheLimitIsRejected() throws IOException {
        var compressed = new ByteArrayOutputStream();
        try (var output = new GZIPOutputStream(compressed)) {
            output.write(new byte[3 * 1024 * 1024]);
        }
        var buf = NetByteBuf.newBuffer();
        buf.writeVarInt(compressed.size());
        buf.writeBytes(compressed.toByteArray());
        assertThrows(DecoderException.class, buf::readRecordTag);
    }

}
