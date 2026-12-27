package dev.rigelx2b.stutterfix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.ByteBuffer;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Level flight along one axis: glide drag 0.99, then vanilla's rocket push. Lift and gravity are left out. */
class BoostStateTest {

    private static final int ROCKET = 7;
    private static final int NEXT = 8;

    private final BoostState state = new BoostState();
    private double v = 1.67;

    @BeforeEach
    void hello() {
        assertTrue(state.greet(true));
    }

    private static byte[] boost(float multiplier, int burn, int fade) {
        return boost(ROCKET, multiplier, burn, fade);
    }

    private static byte[] boost(int rocket, float multiplier, int burn, int fade) {
        return ByteBuffer.allocate(9).put((byte) 1).put((byte) 1).put((byte) rocket).putFloat(multiplier)
            .put((byte) burn).put((byte) fade).array();
    }

    private double tick(boolean rocket) {
        return rocket ? tickWith(ROCKET) : tickWith();
    }

    /** One client tick in which these rockets push in this order; returns the distance moved. */
    private double tickWith(int... rockets) {
        v *= 0.99;
        v *= state.glide(v);
        double moved = v;
        for (int rocket : rockets) {
            v += 0.1 + (1.5 - v) * 0.5 + state.rocketPush(rocket);
        }
        state.endTick(true, IntStream.of(rockets).anyMatch(rocket -> rocket == state.rocketId()));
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

    /** Entities tick in the order they were added, but nothing promises it. */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void overlappingRocketsNeverGiveAVanillaPush(boolean oldFirst) {
        state.receive(boost(5.88F, 45, 80));
        double before = fly(40);
        state.receive(boost(NEXT, 5.88F, 45, 80));
        assertEquals(before, tick(true), before * 1.0E-3, "told, but the new rocket is not there yet");
        for (int i = 0; i < 5; i++) {
            double now = oldFirst ? tickWith(ROCKET, NEXT) : tickWith(NEXT, ROCKET);
            assertTrue(now > before * 0.999, "tick " + i + ": " + before + " to " + now);
        }
        for (int i = 0; i < 30; i++) {
            double now = tickWith(NEXT);
            assertTrue(now > before * 0.999, "old rocket gone, tick " + i + ": " + before + " to " + now);
        }
    }

    @Test
    void theFadeGoesOnUntilTheNextRocketPushes() {
        state.receive(boost(5.88F, 45, 80));
        fly(40);
        double before = 0;
        for (int i = 0; i < 6; i++) {
            before = tick(false);
        }
        state.receive(boost(NEXT, 5.88F, 45, 80));
        for (int i = 0; i < 4; i++) {
            double now = i < 2 ? tickWith() : tickWith(NEXT);
            assertTrue(now > before * 0.995, "tick " + i + ": " + before + " to " + now);
            before = now;
        }
    }

    @Test
    void aBoostWhoseRocketNeverComesLeavesTheOldOne() {
        state.receive(boost(3.0F, 100, 80));
        fly(5);
        state.receive(boost(NEXT, 2.0F, 10, 80));
        double before = fly(20);
        assertEquals(before, fly(20), before * 1.0E-3);
        assertEquals(0.85 * 2, state.rocketPush(NEXT), 1.0E-6, "too late: only the old boost is left");
    }

    @Test
    void aRepeatedBoostDoesNotStartTheBurnAgain() {
        for (int i = 0; i < 31; i++) {
            state.receive(boost(3.0F, 10, 80));
            tick(true);
        }
        assertEquals(-1, state.rocketId(), "outlived its burn time");
    }

    @Test
    void aRepeatedBoostChangesTheMultiplierAtOnce() {
        state.receive(boost(3.0F, 45, 80));
        fly(5);
        state.receive(boost(2.0F, 45, 80));
        assertEquals(0.85, state.rocketPush(NEXT), 1.0E-6, "even when another rocket pushes first");
    }

    @Test
    void waitingForTheRocketIsNotPartOfTheBurn() {
        state.receive(boost(3.0F, 10, 80));
        for (int i = 0; i < 25; i++) {
            tick(false);
        }
        fly(25);
        assertTrue(state.rocketPush(ROCKET) > 0);
    }

    /** A teleport that takes the speed away ends the fade by itself. */
    @Test
    void aFadeEndsWithTheSpeed() {
        state.receive(boost(5.88F, 45, 80));
        fly(40);
        tick(false);
        tick(false);
        assertEquals(1.0, state.glide(0.1));
        assertEquals(1.0, state.glide(5.0));
    }

    @Test
    void helloGoesOutOncePerAnnouncement() {
        assertFalse(state.greet(true), "already sent");
        assertFalse(state.greet(false));
        assertTrue(state.greet(true), "announced again");
        state.forget();
        assertFalse(state.greet(false), "a new connection waits for the server");
        assertTrue(state.greet(true));
    }

    @Test
    void withdrawingTheChannelEndsTheBoost() {
        state.receive(boost(3.0F, 45, 80));
        fly(5);
        state.greet(false);
        assertEquals(0.0, state.rocketPush(ROCKET));
        state.receive(boost(3.0F, 45, 80));
        assertEquals(0.0, state.rocketPush(ROCKET), "no HELLO, no BOOST");
        state.greet(true);
        state.receive(boost(3.0F, 45, 80));
        assertTrue(state.rocketPush(ROCKET) > 0);
    }

    @Test
    void aBoostBeforeHelloIsIgnored() {
        BoostState joined = new BoostState();
        joined.receive(boost(3.0F, 45, 80));
        assertTrue(joined.greet(true));
        assertEquals(0.0, joined.rocketPush(ROCKET));
    }
}
