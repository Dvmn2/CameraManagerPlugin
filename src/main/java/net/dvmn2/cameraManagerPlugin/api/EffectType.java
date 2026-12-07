package net.dvmn2.cameramanagerplugin.api;

/** Kind of a camera effect. The constant order is the wire value and MUST NOT be changed. */
public enum EffectType {

    /** Continuous oscillation around the normal camera pose; every axis value is a peak-to-peak swing. */
    SHAKE,

    /** Smooth move or tilt to a fixed offset; every axis value is the offset reached at the peak. */
    OFFSET
}
