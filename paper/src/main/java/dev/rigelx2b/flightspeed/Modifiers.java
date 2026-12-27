package dev.rigelx2b.flightspeed;

import dev.rigelx2b.flightspeed.api.SpeedModifier;
import dev.rigelx2b.flightspeed.api.SpeedProperty;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.bukkit.NamespacedKey;

/** One player's modifiers. The result depends on which ones there are, never on when they came. */
final class Modifiers {

    private static final Comparator<SpeedModifier> ORDER = Comparator.comparingInt(SpeedModifier::priority)
        .thenComparing(modifier -> modifier.key().toString());

    /** {@code owner} is the plugin; it is only compared. */
    private record Entry(Object owner, SpeedModifier modifier) {}

    private final Map<NamespacedKey, Entry> lasting = new HashMap<>();
    /** Modifiers of the burning rocket; they stand in for the lasting ones with the same key. */
    private final Map<NamespacedKey, Entry> rocket = new HashMap<>();

    void set(Object owner, SpeedModifier modifier) {
        rocket.remove(modifier.key());
        lasting.put(modifier.key(), new Entry(owner, modifier));
    }

    void setForRocket(Object owner, SpeedModifier modifier) {
        rocket.put(modifier.key(), new Entry(owner, modifier));
    }

    void endRocket() {
        rocket.clear();
    }

    boolean remove(NamespacedKey key) {
        return rocket.remove(key) != null | lasting.remove(key) != null;
    }

    void removeOwner(Object owner) {
        rocket.values().removeIf(entry -> entry.owner == owner);
        lasting.values().removeIf(entry -> entry.owner == owner);
    }

    /** What applies at {@code now}, in order. Forgets what has expired. */
    List<SpeedModifier> list(Instant now) {
        rocket.values().removeIf(entry -> expired(entry, now));
        lasting.values().removeIf(entry -> expired(entry, now));
        if (rocket.isEmpty() && lasting.isEmpty()) {
            return List.of();
        }
        Map<NamespacedKey, Entry> all = new HashMap<>(lasting);
        all.putAll(rocket);
        return all.values().stream().map(Entry::modifier).sorted(ORDER).toList();
    }

    double value(SpeedProperty property, double configured, Instant now) {
        double value = configured;
        for (SpeedModifier modifier : list(now)) {
            if (modifier.property() == property) {
                value = switch (modifier.operation()) {
                    case SET -> modifier.amount();
                    case MULTIPLY -> value * modifier.amount();
                };
            }
        }
        // Infinity times 0 is NaN, which no clamp catches.
        return Double.isNaN(value) ? property.vanilla() : Math.clamp(value, property.min(), property.max());
    }

    private static boolean expired(Entry entry, Instant now) {
        Instant end = entry.modifier.expiresAt();
        return end != null && !end.isAfter(now);
    }
}
