package dev.rigelx2b.stutterfix;

import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;

/** The messages of PROTOCOL.md, as plain bytes, for both sides. */
public final class Protocol {

    public static final String NAMESPACE = "elytra_stutter_fix";
    public static final String PATH = "main";
    public static final int VERSION = 1;

    public static final float MAX_MULTIPLIER = 10.0F;
    public static final int MAX_BURN_TICKS = 400;
    public static final int MAX_FADE_TICKS = 200;
    /** The most bytes of a message that mean anything: a BOOST with four 5-byte VarInts and the float. */
    public static final int MAX_BYTES = 1 + 4 * 5 + Float.BYTES;

    private static final byte HELLO = 0;
    private static final byte BOOST = 1;
    private static final byte STOP = 2;

    private Protocol() {}

    /** A message from the server. */
    public sealed interface Message permits Boost, Stop {}

    public record Boost(int rocketId, float multiplier, int burnTicks, int fadeTicks) implements Message {}

    public record Stop() implements Message {}

    public static byte[] hello() {
        return new byte[] {HELLO, VERSION, VERSION};
    }

    /** Whether {@code message} is a HELLO from a client that knows our version. */
    public static boolean sharesVersion(byte[] message) {
        ByteBuffer in = ByteBuffer.wrap(message);
        try {
            if (in.get() != HELLO) {
                return false;
            }
            int lowest = varInt(in);
            int highest = varInt(in);
            return lowest >= 1 && lowest <= VERSION && highest >= VERSION;
        } catch (BufferUnderflowException | IllegalArgumentException e) {
            return false;
        }
    }

    public static byte[] write(Message message) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        switch (message) {
            case Boost boost -> {
                out.write(BOOST);
                varInt(out, VERSION);
                varInt(out, boost.rocketId);
                out.writeBytes(ByteBuffer.allocate(Float.BYTES).putFloat(boost.multiplier).array());
                varInt(out, boost.burnTicks);
                varInt(out, boost.fadeTicks);
            }
            case Stop stop -> out.write(STOP);
        }
        return out.toByteArray();
    }

    /** The server's message, or null when it is broken, unknown or out of range. */
    public static Message read(byte[] bytes) {
        ByteBuffer in = ByteBuffer.wrap(bytes);
        try {
            return switch (in.get()) {
                case BOOST -> readBoost(in);
                case STOP -> new Stop();
                default -> null;
            };
        } catch (BufferUnderflowException | IllegalArgumentException e) {
            return null;
        }
    }

    private static Boost readBoost(ByteBuffer in) {
        if (varInt(in) != VERSION) {
            return null;
        }
        Boost boost = new Boost(varInt(in), in.getFloat(), varInt(in), varInt(in));
        // Written so that NaN fails.
        boolean valid = boost.multiplier >= 1.0F && boost.multiplier <= MAX_MULTIPLIER
            && boost.burnTicks >= 0 && boost.burnTicks <= MAX_BURN_TICKS
            && boost.fadeTicks >= 0 && boost.fadeTicks <= MAX_FADE_TICKS;
        return valid ? boost : null;
    }

    private static int varInt(ByteBuffer in) {
        int value = 0;
        for (int shift = 0; shift < 35; shift += 7) {
            byte b = in.get();
            if (shift == 28 && (b & 0xF0) != 0) {
                break; // more than 32 bits, or a sixth byte
            }
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalArgumentException("VarInt is too long");
    }

    private static void varInt(ByteArrayOutputStream out, int value) {
        while ((value & ~0x7F) != 0) {
            out.write(value & 0x7F | 0x80);
            value >>>= 7;
        }
        out.write(value);
    }
}
