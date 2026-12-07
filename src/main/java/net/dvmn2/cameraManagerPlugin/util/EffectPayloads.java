package net.dvmn2.cameramanagerplugin.util;

import net.dvmn2.cameramanagerplugin.api.CameraEffect;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Channel names and encoders of the plugin to mod protocol. Stateless.
 *
 * <p>S2C {@code dvmn2:cm_effect}: start a camera effect. An effect with a non-empty id replaces the active
 * effect of the same id; effects with different ids add up.
 * <pre>
 * VarInt  protocol
 * String  id          up to 64 characters, empty = anonymous
 * VarInt  type        EffectType ordinal
 * VarInt  duration    milliseconds
 * VarInt  attack      milliseconds
 * VarInt  release     milliseconds
 * VarInt  curve       Curve ordinal
 * VarInt  space       Space ordinal
 * VarInt  noise       NoiseMode ordinal
 * Float   yaw         degrees
 * Float   pitch       degrees
 * Float   roll        degrees
 * Float   x           blocks
 * Float   y           blocks
 * Float   z           blocks
 * Float   frequency   hertz
 * </pre>
 *
 * <p>S2C {@code dvmn2:cm_stop}: stop effects.
 * <pre>
 * VarInt  protocol
 * String  id          effect id; empty = stop all effects
 * </pre>
 *
 * <p>The layout MUST match the payload codecs of the client mod byte for byte.
 */
public final class EffectPayloads {

    /** Protocol version; increased on any format change. */
    public static final int PROTOCOL = 2;

    public static final String CHANNEL_EFFECT = "dvmn2:cm_effect";
    public static final String CHANNEL_STOP = "dvmn2:cm_stop";

    private EffectPayloads() {
    }

    /** Encodes a start packet for {@link #CHANNEL_EFFECT}. */
    public static byte[] encodeEffect(CameraEffect effect) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            Wire.writeVarInt(out, PROTOCOL);
            Wire.writeString(out, effect.id());
            Wire.writeVarInt(out, effect.type().ordinal());
            Wire.writeVarInt(out, effect.durationMillis());
            Wire.writeVarInt(out, effect.attackMillis());
            Wire.writeVarInt(out, effect.releaseMillis());
            Wire.writeVarInt(out, effect.curve().ordinal());
            Wire.writeVarInt(out, effect.space().ordinal());
            Wire.writeVarInt(out, effect.noise().ordinal());
            out.writeFloat(effect.yawDegrees());
            out.writeFloat(effect.pitchDegrees());
            out.writeFloat(effect.rollDegrees());
            out.writeFloat(effect.xBlocks());
            out.writeFloat(effect.yBlocks());
            out.writeFloat(effect.zBlocks());
            out.writeFloat(effect.frequencyHz());
        } catch (IOException ex) {
            // Unreachable: ByteArrayOutputStream never throws.
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }

    /** Encodes a stop packet for {@link #CHANNEL_STOP}; an empty id stops all effects. */
    public static byte[] encodeStop(String id) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        try {
            Wire.writeVarInt(out, PROTOCOL);
            Wire.writeString(out, id);
        } catch (IOException ex) {
            // Unreachable: ByteArrayOutputStream never throws.
            throw new UncheckedIOException(ex);
        }
        return bytes.toByteArray();
    }
}
