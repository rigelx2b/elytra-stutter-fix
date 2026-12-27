package dev.rigelx2b.stutterfix;

/** The numbers of vanilla's elytra flight, used by the client mod and by the server plugin. */
public final class Flight {

    /** Vanilla's steady rocket speed in blocks per tick. */
    public static final double VANILLA_ROCKET_SPEED = 1.7;
    static final double GLIDE_DRAG = 0.99;
    /** Vanilla's push along the look per rocket and tick: 0.1 + 1.5 * 0.5. */
    static final double PUSH = 0.85;

    private Flight() {}

    /** How much of the look vector to add to vanilla's push. */
    public static double extraPush(double multiplier) {
        return PUSH * (multiplier - 1.0);
    }

    /**
     * One rocket tick of a velocity along one axis: vanilla's push plus {@link #extraPush}.
     *
     * @param look the look vector's part on that axis
     */
    public static double push(double velocity, double look, double multiplier) {
        return velocity + look * 0.1 + (look * 1.5 - velocity) * 0.5 + look * extraPush(multiplier);
    }

    /** What a velocity is multiplied by to give back this fade tick's share of the glide drag. */
    static double fadeGain(int tick, int fadeTicks) {
        double weight = (1.0 + Math.cos(Math.PI * tick / fadeTicks)) / 2.0;
        return 1.0 + (1.0 / GLIDE_DRAG - 1.0) * weight;
    }
}
