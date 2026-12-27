package dev.rigelx2b.stutterfix;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FlightTest {

    /** The rule for a server without the client mod is the client's own, so both fly alike. */
    @Test
    void scalesVanillasPush() {
        for (double multiplier : new double[] {1.0, 2.5, 10.0}) {
            double v = 1.3;
            double look = 0.6;
            double scaled = v + look * 0.1 * multiplier + (look * 1.5 * multiplier - v) * 0.5;
            assertEquals(scaled, Flight.push(v, look, multiplier), 1.0E-12);
        }
    }

    @Test
    void aFadeNeverAddsSpeed() {
        Fade fade = new Fade(80, 12.0, 5.0);
        double speed = 8.5; // the target; the reading of 12 is above it
        int ticks = 0;
        while (fade.advance()) {
            ticks++;
            double after = fade.hold(speed * Flight.GLIDE_DRAG);
            assertTrue(after <= speed, "tick " + ticks);
            speed = after;
        }
        assertEquals(80, ticks);
        assertTrue(speed > 8.5 * Math.pow(Flight.GLIDE_DRAG, 80), "slower to fall than vanilla");
    }

    @Test
    void noFadeTicksMeansNoFade() {
        assertEquals(false, new Fade(0, 5.0, 3.0).advance());
    }
}
