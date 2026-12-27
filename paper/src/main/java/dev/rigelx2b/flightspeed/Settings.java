package dev.rigelx2b.flightspeed;

import dev.rigelx2b.flightspeed.api.SpeedProperty;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import org.bukkit.configuration.ConfigurationSection;
import org.jspecify.annotations.Nullable;

/** config.yml: the default values and the permission groups, first match first. */
record Settings(Map<SpeedProperty, Double> defaults, List<Group> groups) {

    static final String GROUP_PERMISSION = "elytraflightspeed.group.";

    record Group(String permission, Map<SpeedProperty, Double> values) {}

    /** The configured value for someone with these permissions. */
    double value(SpeedProperty property, Predicate<String> hasPermission) {
        for (Group group : groups) {
            if (hasPermission.test(group.permission)) {
                return group.values.get(property);
            }
        }
        return defaults.get(property);
    }

    static Settings read(ConfigurationSection config, Consumer<String> warn) {
        Map<SpeedProperty, Double> vanilla = new EnumMap<>(SpeedProperty.class);
        for (SpeedProperty property : SpeedProperty.values()) {
            vanilla.put(property, property.vanilla());
        }
        Map<SpeedProperty, Double> defaults = values(config.getConfigurationSection("default"), "default", vanilla, warn);
        List<Group> groups = new ArrayList<>();
        ConfigurationSection section = config.getConfigurationSection("groups");
        if (section != null) {
            for (String name : section.getKeys(false)) {
                groups.add(new Group(GROUP_PERMISSION + name.toLowerCase(Locale.ROOT),
                    values(section.getConfigurationSection(name), "groups." + name, defaults, warn)));
            }
        }
        return new Settings(defaults, List.copyOf(groups));
    }

    private static Map<SpeedProperty, Double> values(@Nullable ConfigurationSection section, String path,
                                                     Map<SpeedProperty, Double> fallback, Consumer<String> warn) {
        Map<SpeedProperty, Double> out = new EnumMap<>(fallback);
        if (section == null) {
            return out;
        }
        for (String key : section.getKeys(false)) {
            SpeedProperty property = switch (key) {
                case "rocket-speed" -> SpeedProperty.ROCKET_SPEED;
                case "rocket-time" -> SpeedProperty.ROCKET_TIME;
                case "fade-seconds" -> SpeedProperty.FADE_TICKS;
                case "glide-speed" -> SpeedProperty.GLIDE_SPEED;
                default -> null;
            };
            if (property == null) {
                warn.accept(path + "." + key + " is not a setting");
                continue;
            }
            double unit = property == SpeedProperty.FADE_TICKS ? 20.0 : 1.0;
            double value = section.get(key) instanceof Number number ? number.doubleValue() * unit : Double.NaN;
            if (value >= property.min() && value <= property.max()) { // false for NaN
                out.put(property, value);
            } else {
                warn.accept(path + "." + key + " must be a number from " + property.min() / unit + " to "
                    + property.max() / unit + "; using " + fallback.get(property) / unit);
            }
        }
        return out;
    }
}
