package net.dvmn2.cameramanagerplugin.util;

import java.io.DataOutput;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** Minecraft-compatible wire encoding helpers for plugin messages. Stateless. */
public final class Wire {

    private static final int SEGMENT_MASK = 0x7F;
    private static final int CONTINUE_BIT = 0x80;
    private static final int SEGMENT_BITS = 7;

    private Wire() {
    }

    /** Writes a VarInt exactly as the Minecraft protocol does. */
    public static void writeVarInt(DataOutput out, int value) throws IOException {
        int rest = value;
        while ((rest & ~SEGMENT_MASK) != 0) {
            out.writeByte((rest & SEGMENT_MASK) | CONTINUE_BIT);
            rest >>>= SEGMENT_BITS;
        }
        out.writeByte(rest);
    }

    /** Writes a string exactly as the Minecraft protocol does: VarInt byte length, then UTF-8 bytes. */
    public static void writeString(DataOutput out, String value) throws IOException {
        byte[] data = value.getBytes(StandardCharsets.UTF_8);
        writeVarInt(out, data.length);
        out.write(data);
    }
}
