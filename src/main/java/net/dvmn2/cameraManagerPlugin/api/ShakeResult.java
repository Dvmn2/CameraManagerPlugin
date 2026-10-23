package net.dvmn2.cameramanagerplugin.api;

/** Outcome of a camera shake operation for one player. */
public enum ShakeResult {

    /** The packet was sent to the client. */
    SUCCESS,

    /** The player has no CameraManager mod installed; nothing was sent. */
    NO_MOD
}
