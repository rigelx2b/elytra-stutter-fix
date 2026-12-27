package dev.rigelx2b.flightspeed;

import static dev.rigelx2b.flightspeed.api.SpeedProperty.GLIDE_SPEED;
import static dev.rigelx2b.flightspeed.api.SpeedProperty.ROCKET_SPEED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rigelx2b.flightspeed.api.SpeedModifier;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.bukkit.NamespacedKey;
import org.junit.jupiter.api.Test;

class ModifiersTest {

    private static final Instant NOW = Instant.parse("2026-12-27T00:00:00Z");

    private final Modifiers modifiers = new Modifiers();

    private static NamespacedKey key(String plugin, String name) {
        return new NamespacedKey(plugin, name);
    }

    private double rocketSpeed() {
        return modifiers.value(ROCKET_SPEED, 1.0, NOW);
    }

    @Test
    void theOrderOfAddingMakesNoDifference() {
        List<SpeedModifier> all = new ArrayList<>(List.of(
            SpeedModifier.multiply(key("a", "x"), ROCKET_SPEED, 1.1),
            SpeedModifier.multiply(key("b", "x"), ROCKET_SPEED, 1.3),
            SpeedModifier.set(key("b", "set"), ROCKET_SPEED, 2.0),
            SpeedModifier.set(key("a", "set"), ROCKET_SPEED, 3.0),
            SpeedModifier.multiply(key("c", "late"), ROCKET_SPEED, 1.7).withPriority(5),
            SpeedModifier.set(key("d", "early"), ROCKET_SPEED, 9.0).withPriority(-5)));
        // a:set 3, a:x 3.3, b:set 2, b:x 2.6, then 1.7.
        double expected = 2.0 * 1.3 * 1.7;
        Random random = new Random(1);
        for (int i = 0; i < 50; i++) {
            Collections.shuffle(all, random);
            Modifiers shuffled = new Modifiers();
            all.forEach(modifier -> shuffled.set("owner", modifier));
            assertEquals(expected, shuffled.value(ROCKET_SPEED, 1.0, NOW), 0.0);
        }
    }

    @Test
    void sameKeyReplacesAndOtherPropertiesStay() {
        modifiers.set("p", SpeedModifier.multiply(key("p", "x"), ROCKET_SPEED, 2.0));
        modifiers.set("p", SpeedModifier.multiply(key("p", "x"), ROCKET_SPEED, 3.0));
        assertEquals(3.0, rocketSpeed());
        assertEquals(1.0, modifiers.value(GLIDE_SPEED, 1.0, NOW));
        assertTrue(modifiers.remove(key("p", "x")));
        assertFalse(modifiers.remove(key("p", "x")));
        assertEquals(1.0, rocketSpeed());
    }

    @Test
    void endsAtItsTime() {
        modifiers.set("p", SpeedModifier.multiply(key("p", "x"), ROCKET_SPEED, 2.0).until(NOW.plusMillis(1)));
        assertEquals(2.0, rocketSpeed());
        assertEquals(1.0, modifiers.value(ROCKET_SPEED, 1.0, NOW.plusMillis(1)));
        assertEquals(1.0, rocketSpeed(), "forgotten for good");
    }

    @Test
    void leavesWithItsPlugin() {
        Object a = new Object();
        modifiers.set(a, SpeedModifier.multiply(key("a", "x"), ROCKET_SPEED, 2.0));
        modifiers.setForRocket(a, SpeedModifier.multiply(key("a", "y"), ROCKET_SPEED, 2.0));
        modifiers.set("b", SpeedModifier.multiply(key("b", "x"), ROCKET_SPEED, 1.5));
        modifiers.removeOwner(a);
        assertEquals(1.5, rocketSpeed());
    }

    @Test
    void aRocketModifierStandsInForTheRocket() {
        modifiers.set("p", SpeedModifier.multiply(key("p", "x"), ROCKET_SPEED, 2.0));
        modifiers.setForRocket("p", SpeedModifier.multiply(key("p", "x"), ROCKET_SPEED, 4.0));
        assertEquals(4.0, rocketSpeed());
        modifiers.endRocket();
        assertEquals(2.0, rocketSpeed());
    }

    @Test
    void resultsStayInRange() {
        modifiers.set("p", SpeedModifier.set(key("p", "x"), ROCKET_SPEED, 1.0E308));
        modifiers.set("p", SpeedModifier.multiply(key("p", "y"), ROCKET_SPEED, 1.0E308));
        assertEquals(10.0, rocketSpeed());
        modifiers.set("p", SpeedModifier.multiply(key("p", "z"), ROCKET_SPEED, 0.0));
        assertEquals(1.0, rocketSpeed());
        assertThrows(IllegalArgumentException.class, () -> SpeedModifier.set(key("p", "x"), ROCKET_SPEED, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> SpeedModifier.set(key("p", "x"), ROCKET_SPEED, -1));
    }
}
