package dev.rigelx2b.flightspeed.api;

/**
 * What a {@link SpeedModifier} changes. More may be added, so give a {@code switch} over these a
 * {@code default}.
 */
public enum SpeedProperty {

    /** How many times vanilla's speed a rocket reaches. Vanilla's is about 33 m/s. */
    ROCKET_SPEED(1.0, 1.0, 10.0),
    /**
     * How many times as long as vanilla a rocket burns. Read once, when the rocket is fired. No
     * rocket burns longer than 400 ticks.
     */
    ROCKET_TIME(1.0, 0.1, 10.0),
    /**
     * Ticks for which the flyer keeps part of the extra speed after a rocket. 0 leaves the
     * slow-down to vanilla. It has no effect on a rocket at vanilla speed.
     */
    FADE_TICKS(0.0, 0.0, 200.0),
    /**
     * How many times vanilla's speed a glide without a rocket has, in every direction: twice the
     * speed also sinks twice as fast, so the glide angle stays the same.
     */
    GLIDE_SPEED(1.0, 0.1, 4.0);

    private final double vanilla;
    private final double min;
    private final double max;

    SpeedProperty(double vanilla, double min, double max) {
        this.vanilla = vanilla;
        this.min = min;
        this.max = max;
    }

    public double vanilla() {
        return vanilla;
    }

    /** The lowest value a flyer can end up with. */
    public double min() {
        return min;
    }

    /** The highest value a flyer can end up with. */
    public double max() {
        return max;
    }
}
