package dev.rigelx2b.stutterfix;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;

/** The messages of PROTOCOL.md, as plain bytes. */
public final class Protocol {

    public static final String NAMESPACE = "elytra_stutter_fix";
    public static final String PATH = "main";
    public static final int VERSION = 1;

    public static final float MAX_MULTIPLIER = 10.0F;
    public static final int MAX_BURN_TICKS = 400;
    public static final int MAX_FADE_TICKS = 200;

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
            value |= (b & 0x7F) << shift;
            if ((b & 0x80) == 0) {
                return value;
            }
        }
        throw new IllegalArgumentException("VarInt is too long");
    }
}
