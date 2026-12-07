package net.dvmn2.cameramanagerplugin.api;

/** Outcome of a camera effect operation for one player. */
public enum EffectResult {

    /** The packet was sent to the client. */
    SUCCESS,

    /** The player has no CameraManager mod installed; nothing was sent. */
    NO_MOD,

    /** Another plugin cancelled the {@link PlayerCameraEffectEvent}; nothing was sent. */
    CANCELLED
}
