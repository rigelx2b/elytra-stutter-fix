package dev.rigelx2b.stutterfix;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void theServerWritesTheSameExamples() {
        assertArrayEquals(hex("01 01 AC 02 40 20 00 00 2D 50"), Protocol.write(new Protocol.Boost(300, 2.5F, 45, 80)));
        assertArrayEquals(hex("02"), Protocol.write(new Protocol.Stop()));
        Protocol.Boost largest = new Protocol.Boost(Integer.MAX_VALUE, 10.0F, 400, 200);
        assertEquals(largest, Protocol.read(Protocol.write(largest)));
    }

    @Test
    void theServerChecksTheVersionRange() {
        assertTrue(Protocol.sharesVersion(Protocol.hello()));
        assertTrue(Protocol.sharesVersion(hex("00 01 AC 02")), "a newer client that still knows ours");
        assertFalse(Protocol.sharesVersion(hex("00 02 03")));
        assertFalse(Protocol.sharesVersion(hex("00 01")));
        assertFalse(Protocol.sharesVersion(hex("02 01 01")));
        assertFalse(Protocol.sharesVersion(new byte[0]));
    }

    @Test
    void impossibleVersionRangesAreRefused() {
        assertFalse(Protocol.sharesVersion(hex("00 00 01")), "versions start at 1");
        assertFalse(Protocol.sharesVersion(hex("00 FF FF FF FF 0F 01")), "lowest version -1");
        assertFalse(Protocol.sharesVersion(hex("00 01 FF FF FF FF 17")), "more than 32 bits");
    }

    @Test
    void aVarIntHasAtMost32Bits() {
        assertNull(Protocol.read(hex("01 81 80 80 80 10 01 40 20 00 00 2D 50")), "version 1 plus 2^32");
        assertNull(Protocol.read(hex("01 01 AC 82 80 80 70 40 20 00 00 2D 50")), "rocket 300 plus more");
        assertInstanceOf(Protocol.Boost.class, Protocol.read(hex("01 01 FF FF FF FF 07 40 20 00 00 2D 50")), "2^31 - 1");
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
