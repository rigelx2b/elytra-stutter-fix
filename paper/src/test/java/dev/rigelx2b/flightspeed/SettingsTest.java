package dev.rigelx2b.flightspeed;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.rigelx2b.flightspeed.api.SpeedProperty;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

class SettingsTest {

    private final List<String> warnings = new ArrayList<>();

    private Settings read(String yaml) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(yaml);
        return Settings.read(config, warnings::add);
    }

    @Test
    void theShippedConfigIsVanilla() {
        Settings settings = Settings.read(YamlConfiguration.loadConfiguration(new InputStreamReader(
            SettingsTest.class.getResourceAsStream("/config.yml"), StandardCharsets.UTF_8)), warnings::add);
        for (SpeedProperty property : SpeedProperty.values()) {
            assertEquals(property.vanilla(), settings.value(property, permission -> true));
        }
        assertEquals(List.of(), warnings);
    }

    @Test
    void theFirstGroupThatFitsWins() throws InvalidConfigurationException {
        Settings settings = read("""
            default: {rocket-speed: 1.5, glide-speed: 2}
            groups:
              vip: {rocket-speed: 3, fade-seconds: 4}
              member: {rocket-speed: 2}
            """);
        Set<String> both = Set.of("elytraflightspeed.group.vip", "elytraflightspeed.group.member");
        assertEquals(3.0, settings.value(SpeedProperty.ROCKET_SPEED, both::contains));
        assertEquals(80.0, settings.value(SpeedProperty.FADE_TICKS, both::contains));
        assertEquals(2.0, settings.value(SpeedProperty.GLIDE_SPEED, both::contains), "from default");
        assertEquals(1.5, settings.value(SpeedProperty.ROCKET_SPEED, permission -> false));
        assertEquals(List.of(), warnings);
    }

    @Test
    void badValuesAreReportedAndSkipped() throws InvalidConfigurationException {
        Settings settings = read("default: {rocket-speed: 0.5, rocket-time: fast, glide-speed: .nan, rocketspeed: 2}");
        for (SpeedProperty property : SpeedProperty.values()) {
            assertEquals(property.vanilla(), settings.value(property, permission -> false));
        }
        assertEquals(4, warnings.size());
        assertTrue(warnings.getFirst().contains("default.rocket-speed"), warnings.getFirst());
    }
}
