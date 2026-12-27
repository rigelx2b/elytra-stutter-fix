package dev.rigelx2b.stutterfix;

/**
 * The local player's current boost. Does nothing until the server sends a BOOST.
 *
 * <p>Used from the client thread only. Per client tick the player glides first ({@link #glide}),
 * then attached rockets push ({@link #rocketPush}), then {@link #endTick} runs.
 */
public final class BoostState {

    /** Vanilla's steady rocket speed in blocks per tick. */
    static final double VANILLA_ROCKET_SPEED = 1.7;
    static final double GLIDE_DRAG = 0.99;
    /** Vanilla's push along the look per rocket and tick: 0.1 + 1.5 * 0.5. */
    static final double PUSH = 0.85;
    /** How long a rocket may outlive its announced burn time before the boost is dropped. */
    static final int GRACE_TICKS = 20;

    private enum Phase { IDLE, WAITING, BURNING, FADING }

    private Phase phase = Phase.IDLE;
    private Protocol.Boost boost;
    private int age;
    private int fadeTick;
    private double lastSpeed;
    private double ceiling;

    public void receive(byte[] bytes) {
        switch (Protocol.read(bytes)) {
            case Protocol.Boost next -> {
                boost = next;
                age = 0;
                phase = Phase.WAITING;
            }
            case Protocol.Stop stop -> reset();
            case null -> { }
        }
    }

    public void reset() {
        phase = Phase.IDLE;
        boost = null;
    }

    /** The entity to look up for {@link #endTick}, or -1 when no boost waits for a rocket or burns. */
    public int rocketId() {
        return phase == Phase.WAITING || phase == Phase.BURNING ? boost.rocketId() : -1;
    }

    /**
     * A rocket attached to the local player pushes them.
     *
     * @return how much of the look vector to add to vanilla's push, 0 for vanilla
     */
    public double rocketPush(int entityId) {
        if (phase == Phase.WAITING && entityId == boost.rocketId()) {
            phase = Phase.BURNING;
        }
        return phase == Phase.BURNING ? PUSH * (boost.multiplier() - 1.0) : 0.0;
    }

    /**
     * The local player's glide step ran and gave a velocity of length {@code speed}.
     *
     * @return the factor for that velocity, 1 for vanilla
     */
    public double glide(double speed) {
        if (phase != Phase.FADING) {
            lastSpeed = speed;
            return 1.0;
        }
        fadeTick++;
        if (fadeTick > boost.fadeTicks() || speed <= VANILLA_ROCKET_SPEED) {
            reset();
            return 1.0;
        }
        double gain = fadeGain(fadeTick, boost.fadeTicks());
        double limit = ceiling * GLIDE_DRAG * gain;
        ceiling = limit;
        if (speed > limit) {
            return 1.0; // a dive, or the last push: vanilla's drag alone
        }
        ceiling = Math.min(speed * gain, limit);
        return ceiling / speed;
    }

    /**
     * @param gliding       the local player still glides, out of water
     * @param rocketPresent the entity {@link #rocketId} names is a rocket in the world
     */
    public void endTick(boolean gliding, boolean rocketPresent) {
        if (phase == Phase.IDLE) {
            return;
        }
        if (!gliding || phase != Phase.FADING && ++age > boost.burnTicks() + GRACE_TICKS) {
            reset();
        } else if (phase == Phase.BURNING && !rocketPresent) {
            phase = Phase.FADING;
            fadeTick = 0;
            ceiling = Math.min(lastSpeed, VANILLA_ROCKET_SPEED * boost.multiplier());
        }
    }

    static double fadeGain(int tick, int fadeTicks) {
        double weight = (1.0 + Math.cos(Math.PI * tick / fadeTicks)) / 2.0;
        return 1.0 + (1.0 / GLIDE_DRAG - 1.0) * weight;
    }
}
