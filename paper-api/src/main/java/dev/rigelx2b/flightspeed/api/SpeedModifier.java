package dev.rigelx2b.flightspeed.api;

import java.time.Instant;
import java.util.Objects;
import org.bukkit.NamespacedKey;
import org.jspecify.annotations.Nullable;

/**
 * One named change to one {@link SpeedProperty} of one player. Immutable.
 *
 * <p>A value starts at the server's configuration. Its modifiers are then applied from the lowest
 * {@link #priority()} to the highest, and by key within one priority: {@link Operation#MULTIPLY}
 * scales the value, {@link Operation#SET} replaces whatever came before it. The result is clamped
 * to the property's range at the end. When a modifier was added makes no difference.
 */
public final class SpeedModifier {

    public enum Operation { MULTIPLY, SET }

    private final NamespacedKey key;
    private final SpeedProperty property;
    private final Operation operation;
    private final double amount;
    private final int priority;
    private final @Nullable Instant expiresAt;

    private SpeedModifier(NamespacedKey key, SpeedProperty property, Operation operation, double amount,
                          int priority, @Nullable Instant expiresAt) {
        this.key = Objects.requireNonNull(key, "key");
        this.property = Objects.requireNonNull(property, "property");
        this.operation = operation;
        if (!Double.isFinite(amount) || amount < 0) {
            throw new IllegalArgumentException("amount must be 0 or more: " + amount);
        }
        this.amount = amount;
        this.priority = priority;
        this.expiresAt = expiresAt;
    }

    /**
     * Scales the value, with priority 0 and no end.
     *
     * @param key names the modifier; its namespace must be the owning plugin's, as
     *            {@code new NamespacedKey(plugin, "name")} makes it
     */
    public static SpeedModifier multiply(NamespacedKey key, SpeedProperty property, double factor) {
        return new SpeedModifier(key, property, Operation.MULTIPLY, factor, 0, null);
    }

    /**
     * Replaces the value, with priority 0 and no end.
     *
     * @param key see {@link #multiply}
     */
    public static SpeedModifier set(NamespacedKey key, SpeedProperty property, double value) {
        return new SpeedModifier(key, property, Operation.SET, value, 0, null);
    }

    /** A copy with this priority. Higher priorities are applied later. */
    public SpeedModifier withPriority(int priority) {
        return new SpeedModifier(key, property, operation, amount, priority, expiresAt);
    }

    /** A copy that ends at this moment of real time, whatever the server's tick rate. */
    public SpeedModifier until(Instant expiresAt) {
        return new SpeedModifier(key, property, operation, amount, priority, Objects.requireNonNull(expiresAt, "expiresAt"));
    }

    public NamespacedKey key() {
        return key;
    }

    public SpeedProperty property() {
        return property;
    }

    public Operation operation() {
        return operation;
    }

    public double amount() {
        return amount;
    }

    public int priority() {
        return priority;
    }

    /** When the modifier ends, or null if it does not end by itself. */
    public @Nullable Instant expiresAt() {
        return expiresAt;
    }

    @Override
    public String toString() {
        return key + " " + property + " " + operation + " " + amount + " priority " + priority
            + (expiresAt == null ? "" : " until " + expiresAt);
    }
}
