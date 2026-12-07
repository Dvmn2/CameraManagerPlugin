package net.dvmn2.cameramanagerplugin.api;

/** Easing curve of the attack and release phases. The constant order is the wire value and MUST NOT be changed. */
public enum Curve {

    /** Constant speed. */
    LINEAR,

    /** Gentle start and end (half cosine). */
    SINE,

    /** Quadratic ease in and out. */
    QUAD,

    /** Cubic ease in and out; the most pronounced start and end. */
    CUBIC
}
