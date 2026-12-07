package net.dvmn2.cameramanagerplugin.api;

/**
 * Coordinate space of the position axes of a camera effect. Rotation axes are not affected. The constant order
 * is the wire value and MUST NOT be changed.
 */
public enum Space {

    /** X is right, Y is up, Z is forward, all relative to the current view direction. */
    CAMERA,

    /** X is east (+X), Y is up, Z is south (+Z) in world coordinates. */
    WORLD
}
