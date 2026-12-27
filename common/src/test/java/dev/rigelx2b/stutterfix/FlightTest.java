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

    /** Above the ceiling only the drag stays, and the speed never comes out below the ceiling. */
    @Test
    void theCeilingIsNotAStep() {
        for (double part = 0.9905; part < 1.03; part += 0.0005) {
            Fade fade = new Fade(80, 9.0, 5.88);
            assertTrue(fade.advance());
            double ceiling = fade.ceiling();
            double speed = ceiling * part;
            double after = fade.hold(speed);
            assertEquals(Math.max(speed, ceiling), after, ceiling * 1.0E-3, "at " + part);
        }
    }

    @Test
    void noFadeTicksMeansNoFade() {
        assertEquals(false, new Fade(0, 5.0, 3.0).advance());
    }
}
