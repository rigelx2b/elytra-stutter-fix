package dev.rigelx2b.stutterfix;

/**
 * The slow-down after a boosted rocket. It gives back part of the glide drag under a ceiling that
 * only falls, so it never adds speed.
 */
public final class Fade {

    private final int ticks;
    private int tick;
    private double gain = 1.0;
    private double ceiling;

    /** @param speed the last speed while the rocket burned, in blocks per tick */
    public Fade(int ticks, double speed, double multiplier) {
        this.ticks = ticks;
        this.ceiling = Math.min(speed, Flight.VANILLA_ROCKET_SPEED * multiplier);
    }

    /** Starts the next tick. Returns false when the fade is over. */
    public boolean advance() {
        if (++tick > ticks) {
            return false;
        }
        gain = Flight.fadeGain(tick, ticks);
        ceiling *= Flight.GLIDE_DRAG * gain;
        return true;
    }

    /** The highest speed this tick may give. */
    public double ceiling() {
        return ceiling;
    }

    /** The speed to fly at, for a flyer now at {@code speed}. A dive above the ceiling is left alone. */
    public double hold(double speed) {
        if (speed > ceiling) {
            return speed;
        }
        ceiling = Math.min(speed * gain, ceiling);
        return ceiling;
    }
}
