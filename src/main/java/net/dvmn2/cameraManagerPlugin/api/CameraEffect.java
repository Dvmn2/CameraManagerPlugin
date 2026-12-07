package net.dvmn2.cameramanagerplugin.api;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Immutable description of one camera effect.
 *
 * <p>Timeline: the effect lasts {@code durationMillis}. Its strength rises from 0 to 1 during
 * {@code attackMillis}, stays at 1, and falls to 0 during the last {@code releaseMillis}, both phases shaped by
 * {@code curve}. If attack and release together exceed the duration, the client scales them down proportionally.
 *
 * <p>Axes: yaw turns right when positive, pitch looks down when positive, roll tilts the horizon when positive.
 * Position axes are given in {@code space}. For {@link EffectType#SHAKE} each axis value is a peak-to-peak swing
 * and its sign is ignored; for {@link EffectType#OFFSET} each value is the offset reached at the peak and the sign
 * is the direction.
 *
 * <p>The compact constructor clamps all values to the absolute ranges below and throws
 * {@link IllegalArgumentException} if an axis value or the frequency is NaN, or if the id is invalid. Server
 * limits from config.yml are applied later, when the effect is sent.
 *
 * @param id              identifier used to replace or stop the effect, up to {@link #MAX_ID_LENGTH} characters of
 *                        {@code [a-z0-9_.-]}; empty means anonymous (cannot be stopped individually)
 * @param type            effect kind
 * @param durationMillis  total duration, milliseconds, {@link #MIN_DURATION_MILLIS}..{@link #MAX_DURATION_MILLIS}
 * @param attackMillis    rise time, milliseconds, 0..{@link #MAX_DURATION_MILLIS}
 * @param releaseMillis   fall time, milliseconds, 0..{@link #MAX_DURATION_MILLIS}
 * @param curve           easing of the attack and release phases
 * @param space           coordinate space of the position axes
 * @param yawDegrees      yaw, degrees, &plusmn;{@link #MAX_ANGLE_DEGREES}
 * @param pitchDegrees    pitch, degrees, &plusmn;{@link #MAX_ANGLE_DEGREES}
 * @param rollDegrees     roll, degrees, &plusmn;{@link #MAX_ANGLE_DEGREES}
 * @param xBlocks         position along X (right in {@link Space#CAMERA}), blocks,
 *                        &plusmn;{@link #MAX_POSITION_BLOCKS}
 * @param yBlocks         position along Y (up), blocks, &plusmn;{@link #MAX_POSITION_BLOCKS}
 * @param zBlocks         position along Z (forward in {@link Space#CAMERA}), blocks,
 *                        &plusmn;{@link #MAX_POSITION_BLOCKS}
 * @param frequencyHz     shake pace, hertz, {@link #MIN_FREQUENCY_HZ}..{@link #MAX_FREQUENCY_HZ}; unused by offsets
 * @param noise           shake waveform; unused by offsets
 */
public record CameraEffect(
        String id,
        EffectType type,
        int durationMillis,
        int attackMillis,
        int releaseMillis,
        Curve curve,
        Space space,
        float yawDegrees,
        float pitchDegrees,
        float rollDegrees,
        float xBlocks,
        float yBlocks,
        float zBlocks,
        float frequencyHz,
        NoiseMode noise) {

    /** Absolute bound of every rotation axis, degrees. */
    public static final float MAX_ANGLE_DEGREES = 180f;

    /** Absolute bound of every position axis, blocks. */
    public static final float MAX_POSITION_BLOCKS = 16f;

    /** Absolute lower bound of the duration, milliseconds (one game tick). */
    public static final int MIN_DURATION_MILLIS = 50;

    /** Absolute upper bound of the duration, milliseconds (ten minutes). */
    public static final int MAX_DURATION_MILLIS = 600_000;

    /** Absolute lower bound of the shake frequency, hertz. */
    public static final float MIN_FREQUENCY_HZ = 0.1f;

    /** Absolute upper bound of the shake frequency, hertz. */
    public static final float MAX_FREQUENCY_HZ = 60f;

    /** Maximum length of an effect id, characters. */
    public static final int MAX_ID_LENGTH = 64;

    private static final Pattern ID_PATTERN = Pattern.compile("[a-z0-9_.-]*");

    private static final int DEFAULT_DURATION_MILLIS = 1000;
    private static final int DEFAULT_SHAKE_ATTACK_MILLIS = 50;
    private static final int DEFAULT_SHAKE_RELEASE_MILLIS = 500;
    private static final int DEFAULT_OFFSET_FADE_MILLIS = 300;
    private static final float DEFAULT_SHAKE_ANGLE_DEGREES = 20f;
    private static final float DEFAULT_SHAKE_POSITION_BLOCKS = 0.2f;
    private static final float DEFAULT_FREQUENCY_HZ = 8f;

    public CameraEffect {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(curve, "curve");
        Objects.requireNonNull(space, "space");
        Objects.requireNonNull(noise, "noise");
        if (!isValidId(id)) {
            throw new IllegalArgumentException("Invalid effect id: " + id);
        }
        durationMillis = Math.clamp(durationMillis, MIN_DURATION_MILLIS, MAX_DURATION_MILLIS);
        attackMillis = Math.clamp(attackMillis, 0, MAX_DURATION_MILLIS);
        releaseMillis = Math.clamp(releaseMillis, 0, MAX_DURATION_MILLIS);
        yawDegrees = bounded("yawDegrees", yawDegrees, MAX_ANGLE_DEGREES);
        pitchDegrees = bounded("pitchDegrees", pitchDegrees, MAX_ANGLE_DEGREES);
        rollDegrees = bounded("rollDegrees", rollDegrees, MAX_ANGLE_DEGREES);
        xBlocks = bounded("xBlocks", xBlocks, MAX_POSITION_BLOCKS);
        yBlocks = bounded("yBlocks", yBlocks, MAX_POSITION_BLOCKS);
        zBlocks = bounded("zBlocks", zBlocks, MAX_POSITION_BLOCKS);
        if (Float.isNaN(frequencyHz)) {
            throw new IllegalArgumentException("frequencyHz must not be NaN");
        }
        frequencyHz = Math.clamp(frequencyHz, MIN_FREQUENCY_HZ, MAX_FREQUENCY_HZ);
    }

    /**
     * Returns a shake with the defaults: 20 degrees of yaw and pitch, 0.2 blocks right and up, one second, smooth
     * noise at 8 Hz.
     */
    public static CameraEffect shake() {
        return new CameraEffect("", EffectType.SHAKE, DEFAULT_DURATION_MILLIS, DEFAULT_SHAKE_ATTACK_MILLIS,
                DEFAULT_SHAKE_RELEASE_MILLIS, Curve.SINE, Space.CAMERA,
                DEFAULT_SHAKE_ANGLE_DEGREES, DEFAULT_SHAKE_ANGLE_DEGREES, 0f,
                DEFAULT_SHAKE_POSITION_BLOCKS, DEFAULT_SHAKE_POSITION_BLOCKS, 0f,
                DEFAULT_FREQUENCY_HZ, NoiseMode.SMOOTH);
    }

    /**
     * Returns a default shake with the same swing on yaw and pitch and the same swing right and up.
     *
     * @param angleDegrees   peak-to-peak swing of yaw and pitch, degrees
     * @param positionBlocks peak-to-peak swing right and up, blocks
     * @param durationMillis duration, milliseconds
     * @throws IllegalArgumentException if {@code angleDegrees} or {@code positionBlocks} is NaN
     */
    public static CameraEffect shake(float angleDegrees, float positionBlocks, int durationMillis) {
        return shake()
                .withRotation(angleDegrees, angleDegrees, 0f)
                .withPosition(positionBlocks, positionBlocks, 0f)
                .withDurationMillis(durationMillis);
    }

    /** Returns an offset that moves nothing: one second, 0.3 s attack and release, eased with a sine. */
    public static CameraEffect offset() {
        return new CameraEffect("", EffectType.OFFSET, DEFAULT_DURATION_MILLIS, DEFAULT_OFFSET_FADE_MILLIS,
                DEFAULT_OFFSET_FADE_MILLIS, Curve.SINE, Space.CAMERA, 0f, 0f, 0f, 0f, 0f, 0f,
                DEFAULT_FREQUENCY_HZ, NoiseMode.SMOOTH);
    }

    /** Returns true if {@code id} is empty or consists of at most {@link #MAX_ID_LENGTH} characters of [a-z0-9_.-]. */
    public static boolean isValidId(String id) {
        return id.length() <= MAX_ID_LENGTH && ID_PATTERN.matcher(id).matches();
    }

    /** Returns a copy with another id. */
    public CameraEffect withId(String value) {
        return new CameraEffect(value, type, durationMillis, attackMillis, releaseMillis, curve, space,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, frequencyHz, noise);
    }

    /** Returns a copy with another duration. */
    public CameraEffect withDurationMillis(int value) {
        return new CameraEffect(id, type, value, attackMillis, releaseMillis, curve, space,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, frequencyHz, noise);
    }

    /** Returns a copy with another attack time. */
    public CameraEffect withAttackMillis(int value) {
        return new CameraEffect(id, type, durationMillis, value, releaseMillis, curve, space,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, frequencyHz, noise);
    }

    /** Returns a copy with another release time. */
    public CameraEffect withReleaseMillis(int value) {
        return new CameraEffect(id, type, durationMillis, attackMillis, value, curve, space,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, frequencyHz, noise);
    }

    /** Returns a copy with another easing curve. */
    public CameraEffect withCurve(Curve value) {
        return new CameraEffect(id, type, durationMillis, attackMillis, releaseMillis, value, space,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, frequencyHz, noise);
    }

    /** Returns a copy with another position space. */
    public CameraEffect withSpace(Space value) {
        return new CameraEffect(id, type, durationMillis, attackMillis, releaseMillis, curve, value,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, frequencyHz, noise);
    }

    /** Returns a copy with other rotation axes. */
    public CameraEffect withRotation(float yaw, float pitch, float roll) {
        return new CameraEffect(id, type, durationMillis, attackMillis, releaseMillis, curve, space,
                yaw, pitch, roll, xBlocks, yBlocks, zBlocks, frequencyHz, noise);
    }

    /** Returns a copy with other position axes. */
    public CameraEffect withPosition(float x, float y, float z) {
        return new CameraEffect(id, type, durationMillis, attackMillis, releaseMillis, curve, space,
                yawDegrees, pitchDegrees, rollDegrees, x, y, z, frequencyHz, noise);
    }

    /** Returns a copy with another shake frequency. */
    public CameraEffect withFrequencyHz(float value) {
        return new CameraEffect(id, type, durationMillis, attackMillis, releaseMillis, curve, space,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, value, noise);
    }

    /** Returns a copy with another shake waveform. */
    public CameraEffect withNoise(NoiseMode value) {
        return new CameraEffect(id, type, durationMillis, attackMillis, releaseMillis, curve, space,
                yawDegrees, pitchDegrees, rollDegrees, xBlocks, yBlocks, zBlocks, frequencyHz, value);
    }

    private static float bounded(String name, float value, float max) {
        if (Float.isNaN(value)) {
            throw new IllegalArgumentException(name + " must not be NaN");
        }
        return Math.clamp(value, -max, max);
    }
}
