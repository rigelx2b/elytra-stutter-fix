package dev.rigelx2b.stutterfix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Level flight along one axis: glide drag 0.99, then vanilla's rocket push. Lift and gravity are left out. */
class BoostStateTest {

    private static final int ROCKET = 7;

    private final BoostState state = new BoostState();
    private double v = 1.67;

    private static byte[] boost(float multiplier, int burn, int fade) {
        return ByteBuffer.allocate(9).put((byte) 1).put((byte) 1).put((byte) ROCKET).putFloat(multiplier)
            .put((byte) burn).put((byte) fade).array();
    }

    /** One client tick; returns the distance moved. */
    private double tick(boolean rocket) {
        v *= 0.99;
        v *= state.glide(v);
        double moved = v;
        if (rocket) {
            v += 0.1 + (1.5 - v) * 0.5 + state.rocketPush(ROCKET);
        }
        state.endTick(true, rocket);
        return moved;
    }

    private double fly(int ticks) {
        double moved = 0;
        for (int i = 0; i < ticks; i++) {
            moved = tick(true);
        }
        return moved;
    }

    @Test
    void vanillaWithoutTheServer() {
        for (int i = 0; i < 40; i++) {
            assertEquals(0.0, state.rocketPush(ROCKET));
            assertEquals(1.0, state.glide(1.6));
            state.endTick(true, true);
        }
    }

    @Test
    void multiplierOneIsVanilla() {
        state.receive(boost(1.0F, 45, 80));
        assertEquals(0.0, state.rocketPush(ROCKET));
    }

    @ParameterizedTest
    @ValueSource(floats = {1.84F, 2.69F, 3.53F, 2.63F, 4.25F, 5.88F})
    void reachesTheMultiple(float multiplier) {
        double vanilla = fly(30);
        state.receive(boost(multiplier, 45, 80));
        assertEquals(vanilla * multiplier, fly(30), 0.01 * multiplier);
    }

    @Test
    void fadeOnlySlowsDownAndEnds() {
        state.receive(boost(5.88F, 45, 80));
        double before = fly(40);
        tick(true);
        for (int i = 0; i < 80; i++) {
            double now = tick(false);
            assertTrue(now <= before + 1.0E-9 && now >= before * 0.98, "tick " + i + ": " + before + " to " + now);
            before = now;
        }
        assertTrue(before * 20 > 120 && before * 20 < 145, "about 133 m/s after 4 s, was " + before * 20);
        tick(false);
        assertEquals(1.0, state.glide(5.0), "fade over");
    }

    @Test
    void aDiveIsLeftAlone() {
        state.receive(boost(3.53F, 45, 80));
        fly(30);
        tick(false);
        assertEquals(1.0, state.glide(9.0));
    }

    @Test
    void anotherRocketDoesNotStartTheBoost() {
        state.receive(boost(3.0F, 45, 80));
        assertEquals(0.0, state.rocketPush(ROCKET + 1));
        assertTrue(state.rocketPush(ROCKET) > 0);
        assertTrue(state.rocketPush(ROCKET + 1) > 0, "then every attached rocket gets it");
    }

    @Test
    void endsWithTheFlightStopAndTimeout() {
        state.receive(boost(3.0F, 45, 80));
        fly(5);
        state.endTick(false, true);
        assertEquals(0.0, state.rocketPush(ROCKET), "landed");

        state.receive(boost(3.0F, 45, 80));
        fly(5);
        state.receive(new byte[] {2});
        assertEquals(0.0, state.rocketPush(ROCKET), "STOP");

        state.receive(boost(3.0F, 10, 80));
        fly(31);
        assertEquals(0.0, state.rocketPush(ROCKET), "outlived its burn time");
        assertEquals(-1, state.rocketId());
    }

    @Test
    void brokenMessageKeepsTheBoost() {
        state.receive(boost(3.0F, 45, 80));
        fly(5);
        state.receive(new byte[] {1, 1});
        assertTrue(state.rocketPush(ROCKET) > 0);
    }
}
