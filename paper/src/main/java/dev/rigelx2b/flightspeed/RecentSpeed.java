package dev.rigelx2b.flightspeed;

import java.util.Arrays;

/** The boost speeds a player was given in the last second. Late move packets may still come from any of them. */
final class RecentSpeed {

    static final int TICKS = 20;

    private final double[] speeds = new double[TICKS + 1];
    private final int[] ticks = new int[TICKS + 1];

    RecentSpeed() {
        clear();
    }

    /** @param speed in blocks per tick, once per tick */
    void add(int tick, double speed) {
        int slot = tick % speeds.length;
        speeds[slot] = speed;
        ticks[slot] = tick;
    }

    /** The highest speed of this tick and the {@link #TICKS} before it, or 0. */
    double top(int tick) {
        double top = 0.0;
        for (int slot = 0; slot < speeds.length; slot++) {
            if (tick - ticks[slot] <= TICKS) {
                top = Math.max(top, speeds[slot]);
            }
        }
        return top;
    }

    void clear() {
        Arrays.fill(speeds, 0.0);
    }
}
