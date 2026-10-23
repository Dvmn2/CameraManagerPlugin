package net.dvmn2.cameramanagerplugin.util;

import net.dvmn2.cameramanagerplugin.api.ShakeParams;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Channel names and encoders of the plugin to mod protocol. Stateless.
 *
 * <p>S2C {@code dvmn2:cm_shake}: start a shake. Several shakes add up.
 * <pre>
 * VarInt  protocol
 * Float   angle       peak-to-peak rotation swing, degrees
 * Float   position    peak-to-peak position swing, blocks
 * VarInt  duration    milliseconds
 * </pre>
 *
 * <p>S2C {@code dvmn2:cm_shake_stop}: stop all active shakes.
 * <pre>
 * VarInt  protocol
 * </pre>
 *
 * <p>The layout MUST match the payload codecs of the client mod byte for byte.
 */
public final class ShakePayloads {

    /** Protocol version; increased on any format change. */
    public static final int PROTOCOL = 1;

    public static final String CHANNEL_SHAKE = "dvmn2:cm_shake";
    public static final String CHANNEL_SHAKE_STOP = "dvmn2:cm_shake_stop";

    private ShakePayloads() {
    }

    /** Encodes a start packet for {@link #CHANNEL_SHAKE}. */
    public static byte[] encodeShake(ShakeParams params) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            Wire.writeVarInt(out, PROTOCOL);
            out.writeFloat(params.angleDegrees());
            out.writeFloat(params.positionBlocks());
            Wire.writeVarInt(out, params.durationMillis());
        } catch (IOException ex) {
            // Unreachable: ByteArrayOutputStream never throws.
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    /** Encodes a stop packet for {@link #CHANNEL_SHAKE_STOP}. */
    public static byte[] encodeStop() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try {
            Wire.writeVarInt(new DataOutputStream(bytes), PROTOCOL);
        } catch (IOException ex) {
            // Unreachable: ByteArrayOutputStream never throws.
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }
}
