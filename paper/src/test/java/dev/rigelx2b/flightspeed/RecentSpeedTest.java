package dev.rigelx2b.flightspeed;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class RecentSpeedTest {

    @Test
    void theHighestSpeedOfTheLastSecond() {
        RecentSpeed recent = new RecentSpeed();
        assertEquals(0.0, recent.top(0));
        recent.add(5, 17.0);
        for (int tick = 6; tick <= 25; tick++) {
            recent.add(tick, 3.4);
            assertEquals(17.0, recent.top(tick));
        }
        assertEquals(3.4, recent.top(26), "seen 21 ticks ago");
        assertEquals(3.4, recent.top(45));
        assertEquals(0.0, recent.top(46));
        recent.add(100, 5.0);
        recent.clear();
        assertEquals(0.0, recent.top(100));
    }
}
