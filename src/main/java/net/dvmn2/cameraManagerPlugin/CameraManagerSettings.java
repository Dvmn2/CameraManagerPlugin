package net.dvmn2.cameramanagerplugin;

import net.dvmn2.cameramanagerplugin.api.ShakeParams;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Immutable snapshot of config.yml.
 *
 * @param language shake message language: "ru", "en" or "auto"
 * @param defaults parameters used when a command omits them
 * @param maximum  upper limits; larger requests are reduced to these values
 */
public record CameraManagerSettings(String language, ShakeParams defaults, ShakeParams maximum) {

    private static final String ROOT = "settings.";
    private static final String DEFAULT_LANGUAGE = "auto";
    private static final Set<String> LANGUAGES = Set.of("auto", "ru", "en");

    private static final float MILLIS_PER_SECOND = 1000f;
    private static final float MIN_DURATION_SECONDS = ShakeParams.MIN_DURATION_MILLIS / MILLIS_PER_SECOND;
    private static final float MAX_DURATION_SECONDS = ShakeParams.MAX_DURATION_MILLIS / MILLIS_PER_SECOND;

    private static final float DEFAULT_MAX_ANGLE_DEGREES = 90f;
    private static final float DEFAULT_MAX_POSITION_BLOCKS = 2f;
    private static final float DEFAULT_MAX_DURATION_SECONDS = 60f;

    /** Reads the snapshot; invalid values are reported to the log and replaced with defaults. */
    public static CameraManagerSettings parse(ConfigurationSection config, Logger log) {
        ShakeParams base = ShakeParams.defaults();

        float maxAngle = readFloat(config, log, "max-angle-degrees",
                DEFAULT_MAX_ANGLE_DEGREES, 0f, ShakeParams.MAX_ANGLE_DEGREES);
        float maxPosition = readFloat(config, log, "max-position-blocks",
                DEFAULT_MAX_POSITION_BLOCKS, 0f, ShakeParams.MAX_POSITION_BLOCKS);
        float maxDuration = readFloat(config, log, "max-duration-seconds",
                DEFAULT_MAX_DURATION_SECONDS, MIN_DURATION_SECONDS, MAX_DURATION_SECONDS);

        float angle = readFloat(config, log, "default-angle-degrees",
                Math.min(base.angleDegrees(), maxAngle), 0f, maxAngle);
        float position = readFloat(config, log, "default-position-blocks",
                Math.min(base.positionBlocks(), maxPosition), 0f, maxPosition);
        float duration = readFloat(config, log, "default-duration-seconds",
                Math.min(base.durationMillis() / MILLIS_PER_SECOND, maxDuration),
                MIN_DURATION_SECONDS, maxDuration);

        return new CameraManagerSettings(
                readLanguage(config, log),
                new ShakeParams(angle, position, toMillis(duration)),
                new ShakeParams(maxAngle, maxPosition, toMillis(maxDuration)));
    }

    private static String readLanguage(ConfigurationSection config, Logger log) {
        String value = config.getString(ROOT + "language", DEFAULT_LANGUAGE).toLowerCase(Locale.ROOT);
        if (!LANGUAGES.contains(value)) {
            log.warning(ROOT + "language must be one of " + LANGUAGES + ", got \"" + value
                    + "\"; using " + DEFAULT_LANGUAGE);
            return DEFAULT_LANGUAGE;
        }
        return value;
    }

    private static float readFloat(ConfigurationSection config, Logger log, String key,
                                   float fallback, float min, float max) {
        String path = ROOT + key;
        double value = config.getDouble(path, fallback);
        if (Double.isNaN(value) || value < min || value > max) {
            log.warning(path + " must be in " + min + ".." + max + ", got " + value + "; using " + fallback);
            return fallback;
        }
        return (float) value;
    }

    private static int toMillis(float seconds) {
        return Math.round(seconds * MILLIS_PER_SECOND);
    }
}
