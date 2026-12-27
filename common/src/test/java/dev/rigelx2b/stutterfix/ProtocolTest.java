package dev.rigelx2b.stutterfix;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HexFormat;
import org.junit.jupiter.api.Test;

class ProtocolTest {

    static byte[] hex(String s) {
        return HexFormat.of().parseHex(s.replace(" ", ""));
    }

    @Test
    void documentedExamples() {
        assertArrayEquals(hex("00 01 01"), Protocol.hello());
        assertEquals(new Protocol.Boost(300, 2.5F, 45, 80), Protocol.read(hex("01 01 AC 02 40 20 00 00 2D 50")));
        assertInstanceOf(Protocol.Stop.class, Protocol.read(hex("02")));
    }

    @Test
    void laterFieldsAreIgnored() {
        assertEquals(new Protocol.Boost(300, 2.5F, 45, 80), Protocol.read(hex("01 01 AC 02 40 20 00 00 2D 50 07")));
    }

    @Test
    void brokenMessagesAreDropped() {
        assertNull(Protocol.read(new byte[0]));
        assertNull(Protocol.read(hex("09")), "unknown type");
        assertNull(Protocol.read(hex("01 01 AC 02 40 20 00")), "cut short");
        assertNull(Protocol.read(hex("01 02 AC 02 40 20 00 00 2D 50")), "unknown version");
        assertNull(Protocol.read(hex("01 FF FF FF FF FF 01")), "endless VarInt");
    }

    @Test
    void valuesOutOfRangeAreDropped() {
        assertNull(Protocol.read(hex("01 01 01 7F C0 00 00 2D 50")), "NaN");
        assertNull(Protocol.read(hex("01 01 01 7F 80 00 00 2D 50")), "infinity");
        assertNull(Protocol.read(hex("01 01 01 41 30 00 00 2D 50")), "multiplier 11");
        assertNull(Protocol.read(hex("01 01 01 3F 00 00 00 2D 50")), "multiplier 0.5");
        assertNull(Protocol.read(hex("01 01 01 40 20 00 00 91 03 50")), "burn 401");
        assertNull(Protocol.read(hex("01 01 01 40 20 00 00 2D C9 01")), "fade 201");
    }
}
