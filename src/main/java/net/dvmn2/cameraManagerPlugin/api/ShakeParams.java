package net.dvmn2.cameramanagerplugin.api;

/**
 * Immutable camera shake parameters.
 *
 * <p>Values are clamped by the compact constructor to the protocol-wide absolute ranges. Server limits from
 * config.yml are applied later, when the shake is sent. The constructor throws
 * {@link IllegalArgumentException} if {@code angleDegrees} or {@code positionBlocks} is NaN.
 *
 * @param angleDegrees   peak-to-peak swing of the camera rotation, degrees, 0..{@link #MAX_ANGLE_DEGREES}
 * @param positionBlocks peak-to-peak swing of the camera position, blocks, 0..{@link #MAX_POSITION_BLOCKS}
 * @param durationMillis shake duration, milliseconds,
 *                       {@link #MIN_DURATION_MILLIS}..{@link #MAX_DURATION_MILLIS}
 */
public record ShakeParams(float angleDegrees, float positionBlocks, int durationMillis) {

    /** Absolute upper bound of the rotation swing, degrees. */
    public static final float MAX_ANGLE_DEGREES = 180f;

    /** Absolute upper bound of the position swing, blocks. */
    public static final float MAX_POSITION_BLOCKS = 16f;

    /** Absolute lower bound of the duration, milliseconds (one game tick). */
    public static final int MIN_DURATION_MILLIS = 50;

    /** Absolute upper bound of the duration, milliseconds (ten minutes). */
    public static final int MAX_DURATION_MILLIS = 600_000;

    private static final float DEFAULT_ANGLE_DEGREES = 20f;
    private static final float DEFAULT_POSITION_BLOCKS = 0.2f;
    private static final int DEFAULT_DURATION_MILLIS = 1000;

    public ShakeParams {
        if (Float.isNaN(angleDegrees) || Float.isNaN(positionBlocks)) {
            throw new IllegalArgumentException("angleDegrees and positionBlocks must not be NaN");
        }
        angleDegrees = Math.clamp(angleDegrees, 0f, MAX_ANGLE_DEGREES);
        positionBlocks = Math.clamp(positionBlocks, 0f, MAX_POSITION_BLOCKS);
        durationMillis = Math.clamp(durationMillis, MIN_DURATION_MILLIS, MAX_DURATION_MILLIS);
    }

    /** Returns the default parameters: 20 degrees, 0.2 blocks, one second. */
    public static ShakeParams defaults() {
        return new ShakeParams(DEFAULT_ANGLE_DEGREES, DEFAULT_POSITION_BLOCKS, DEFAULT_DURATION_MILLIS);
    }

    /** Returns a copy with another rotation swing. */
    public ShakeParams withAngleDegrees(float value) {
        return new ShakeParams(value, positionBlocks, durationMillis);
    }

    /** Returns a copy with another position swing. */
    public ShakeParams withPositionBlocks(float value) {
        return new ShakeParams(angleDegrees, value, durationMillis);
    }

    /** Returns a copy with another duration. */
    public ShakeParams withDurationMillis(int value) {
        return new ShakeParams(angleDegrees, positionBlocks, value);
    }
}
