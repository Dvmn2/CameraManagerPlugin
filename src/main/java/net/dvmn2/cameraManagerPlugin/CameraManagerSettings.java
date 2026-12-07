package net.dvmn2.cameramanagerplugin;

import net.dvmn2.cameramanagerplugin.api.CameraEffect;
import net.dvmn2.cameramanagerplugin.api.Curve;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Immutable snapshot of config.yml.
 *
 * @param language message language: "ru", "en" or "auto"
 * @param defaults values used when a command omits them
 * @param limits   upper limits; larger requests are reduced to these values
 */
public record CameraManagerSettings(String language, Defaults defaults, Limits limits) {

    /**
     * Values used when a command omits them.
     *
     * @param angleDegrees   shake swing of yaw and pitch, degrees
     * @param positionBlocks shake swing right and up, blocks
     * @param durationMillis duration, milliseconds
     * @param attackMillis   rise time, milliseconds
     * @param releaseMillis  fall time, milliseconds
     * @param frequencyHz    shake frequency, hertz
     * @param curve          easing curve
     */
    public record Defaults(float angleDegrees, float positionBlocks, int durationMillis, int attackMillis,
                           int releaseMillis, float frequencyHz, Curve curve) {
    }

    /**
     * Upper limits applied to every effect before it is sent.
     *
     * @param maxAngleDegrees   limit of every rotation axis, degrees
     * @param maxPositionBlocks limit of every position axis, blocks
     * @param maxDurationMillis limit of the duration, milliseconds
     * @param maxFrequencyHz    limit of the shake frequency, hertz
     */
    public record Limits(float maxAngleDegrees, float maxPositionBlocks, int maxDurationMillis,
                         float maxFrequencyHz) {
    }

    private static final String ROOT = "settings.";
    private static final String DEFAULT_LANGUAGE = "auto";
    private static final Set<String> LANGUAGES = Set.of("auto", "ru", "en");

    private static final float MILLIS_PER_SECOND = 1000f;
    private static final float MIN_DURATION_SECONDS = CameraEffect.MIN_DURATION_MILLIS / MILLIS_PER_SECOND;
    private static final float MAX_DURATION_SECONDS = CameraEffect.MAX_DURATION_MILLIS / MILLIS_PER_SECOND;

    private static final float DEFAULT_MAX_ANGLE_DEGREES = 90f;
    private static final float DEFAULT_MAX_POSITION_BLOCKS = 2f;
    private static final float DEFAULT_MAX_DURATION_SECONDS = 60f;
    private static final float DEFAULT_MAX_FREQUENCY_HZ = 30f;

    private static final float DEFAULT_ANGLE_DEGREES = 20f;
    private static final float DEFAULT_POSITION_BLOCKS = 0.2f;
    private static final float DEFAULT_DURATION_SECONDS = 1f;
    private static final float DEFAULT_ATTACK_SECONDS = 0.05f;
    private static final float DEFAULT_RELEASE_SECONDS = 0.5f;
    private static final float DEFAULT_FREQUENCY_HZ = 8f;
    private static final Curve DEFAULT_CURVE = Curve.SINE;

    /** Reads the snapshot; invalid values are reported to the log and replaced with defaults. */
    public static CameraManagerSettings parse(ConfigurationSection config, Logger log) {
        float maxAngle = readFloat(config, log, "max-angle-degrees",
                DEFAULT_MAX_ANGLE_DEGREES, 0f, CameraEffect.MAX_ANGLE_DEGREES);
        float maxPosition = readFloat(config, log, "max-position-blocks",
                DEFAULT_MAX_POSITION_BLOCKS, 0f, CameraEffect.MAX_POSITION_BLOCKS);
        float maxDuration = readFloat(config, log, "max-duration-seconds",
                DEFAULT_MAX_DURATION_SECONDS, MIN_DURATION_SECONDS, MAX_DURATION_SECONDS);
        float maxFrequency = readFloat(config, log, "max-frequency-hz",
                DEFAULT_MAX_FREQUENCY_HZ, CameraEffect.MIN_FREQUENCY_HZ, CameraEffect.MAX_FREQUENCY_HZ);

        float angle = readFloat(config, log, "default-angle-degrees",
                Math.min(DEFAULT_ANGLE_DEGREES, maxAngle), 0f, maxAngle);
        float position = readFloat(config, log, "default-position-blocks",
                Math.min(DEFAULT_POSITION_BLOCKS, maxPosition), 0f, maxPosition);
        float duration = readFloat(config, log, "default-duration-seconds",
                Math.min(DEFAULT_DURATION_SECONDS, maxDuration), MIN_DURATION_SECONDS, maxDuration);
        float attack = readFloat(config, log, "default-attack-seconds",
                Math.min(DEFAULT_ATTACK_SECONDS, maxDuration), 0f, maxDuration);
        float release = readFloat(config, log, "default-release-seconds",
                Math.min(DEFAULT_RELEASE_SECONDS, maxDuration), 0f, maxDuration);
        float frequency = readFloat(config, log, "default-frequency-hz",
                Math.min(DEFAULT_FREQUENCY_HZ, maxFrequency), CameraEffect.MIN_FREQUENCY_HZ, maxFrequency);

        return new CameraManagerSettings(
                readLanguage(config, log),
                new Defaults(angle, position, toMillis(duration), toMillis(attack), toMillis(release),
                        frequency, readCurve(config, log)),
                new Limits(maxAngle, maxPosition, toMillis(maxDuration), maxFrequency));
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

    private static Curve readCurve(ConfigurationSection config, Logger log) {
        String value = config.getString(ROOT + "default-curve", DEFAULT_CURVE.name());
        try {
            return Curve.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            log.warning(ROOT + "default-curve must be one of linear, sine, quad, cubic, got \"" + value
                    + "\"; using " + DEFAULT_CURVE.name().toLowerCase(Locale.ROOT));
            return DEFAULT_CURVE;
        }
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
