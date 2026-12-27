package dev.rigelx2b.stutterfix;

/**
 * The local player's current boost. Does nothing until the server sends a BOOST.
 *
 * <p>Used from the client thread only. Per client tick the player glides first ({@link #glide}),
 * then attached rockets push ({@link #rocketPush}), then {@link #endTick} runs.
 */
public final class BoostState {

    /** How long a rocket may outlive its announced burn time before the boost is dropped. */
    static final int GRACE_TICKS = 20;

    private enum Phase { IDLE, BURNING, FADING }

    private boolean helloSent;

    private Phase phase = Phase.IDLE;
    /** The boost that burns or fades. */
    private Protocol.Boost boost;
    private int age;
    private double lastSpeed;
    private Fade fade;

    /** A boost whose rocket has not pushed yet. Until it does, {@link #boost} goes on. */
    private Protocol.Boost next;
    private int waited;

    /**
     * Call every tick while connected.
     *
     * @param serverListens whether the server has announced our channel and not withdrawn it
     * @return whether to send HELLO now
     */
    public boolean greet(boolean serverListens) {
        if (!serverListens) {
            forget();
            return false;
        }
        boolean first = !helloSent;
        helloSent = true;
        return first;
    }

    /** Joined or left a server: nothing counts until the next HELLO. */
    public void forget() {
        helloSent = false;
        reset();
    }

    public void receive(byte[] bytes) {
        if (!helloSent) {
            return;
        }
        switch (Protocol.read(bytes)) {
            case Protocol.Boost message -> receive(message);
            case Protocol.Stop stop -> reset();
            case null -> { }
        }
    }

    private void receive(Protocol.Boost message) {
        if (phase == Phase.BURNING && message.rocketId() == boost.rocketId()) {
            boost = message; // new values for the same burn
            next = null;
            return;
        }
        if (next == null || message.rocketId() != next.rocketId()) {
            waited = 0;
        }
        next = message;
    }

    public void reset() {
        end();
        next = null;
    }

    private void end() {
        phase = Phase.IDLE;
        boost = null;
        fade = null;
    }

    /** The entity to look up for {@link #endTick}, or -1 when no boosted rocket burns. */
    public int rocketId() {
        return phase == Phase.BURNING ? boost.rocketId() : -1;
    }

    /**
     * A rocket attached to the local player pushes them.
     *
     * @return how much of the look vector to add to vanilla's push, 0 for vanilla
     */
    public double rocketPush(int entityId) {
        if (next != null && entityId == next.rocketId()) {
            end();
            boost = next;
            next = null;
            age = 0;
            phase = Phase.BURNING;
        }
        return phase == Phase.BURNING ? Flight.extraPush(boost.multiplier()) : 0.0;
    }

    /**
     * The local player's glide step ran and gave a velocity of length {@code speed}.
     *
     * @return the factor for that velocity, 1 for vanilla
     */
    public double glide(double speed) {
        lastSpeed = speed;
        if (phase != Phase.FADING) {
            return 1.0;
        }
        if (speed <= Flight.VANILLA_ROCKET_SPEED || !fade.advance()) {
            end();
            return 1.0;
        }
        lastSpeed = fade.hold(speed);
        return lastSpeed / speed;
    }

    /**
     * @param gliding       the local player still glides, out of water
     * @param rocketPresent the entity {@link #rocketId} names is a rocket in the world
     */
    public void endTick(boolean gliding, boolean rocketPresent) {
        if (!gliding) {
            reset();
            return;
        }
        if (next != null && ++waited > next.burnTicks() + GRACE_TICKS) {
            next = null;
        }
        if (phase != Phase.BURNING) {
            return;
        }
        if (++age > boost.burnTicks() + GRACE_TICKS) {
            end();
        } else if (!rocketPresent) {
            phase = Phase.FADING;
            fade = new Fade(boost.fadeTicks(), lastSpeed, boost.multiplier());
        }
    }
}
